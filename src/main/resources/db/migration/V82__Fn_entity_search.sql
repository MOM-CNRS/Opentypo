-- Recherche catalogue : 1 appel SQL (texte + filtres + visibilité + cartes légères).
-- Remplace les requêtes JPQL + filtrage Java + parcours récursif des collections.

CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- Accélère CONTAINS / STARTS_WITH sur code et libellé
CREATE INDEX IF NOT EXISTS idx_label_nom_trgm
    ON label USING gin (LOWER(nom) gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_entity_metadata_code_trgm
    ON entity_metadata USING gin (LOWER(code) gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_label_langue_entity
    ON label (code_langue, entity_id);

CREATE OR REPLACE FUNCTION fn_entity_search(
    p_search_term TEXT,
    p_lang_code TEXT DEFAULT 'fr',
    p_match_mode TEXT DEFAULT 'CONTAINS',
    p_type_code TEXT DEFAULT NULL,
    p_statut_filter TEXT DEFAULT NULL,
    p_collection_id BIGINT DEFAULT NULL,
    p_is_authenticated BOOLEAN DEFAULT FALSE,
    p_is_admin BOOLEAN DEFAULT FALSE,
    p_allowed_collection_ids BIGINT[] DEFAULT '{}',
    p_result_limit INT DEFAULT 500
)
RETURNS JSONB
LANGUAGE plpgsql
STABLE
AS $$
DECLARE
    v_term TEXT := NULLIF(BTRIM(p_search_term), '');
    v_lang TEXT := COALESCE(NULLIF(BTRIM(p_lang_code), ''), 'fr');
    v_mode TEXT := UPPER(COALESCE(NULLIF(BTRIM(p_match_mode), ''), 'CONTAINS'));
    v_limit INT := LEAST(GREATEST(COALESCE(p_result_limit, 500), 1), 1000);
    v_specs JSONB;
BEGIN
    IF v_term IS NULL OR LENGTH(v_term) < 2 THEN
        RETURN '[]'::jsonb;
    END IF;

    WITH RECURSIVE
    collection_subtree AS (
        SELECT p_collection_id AS entity_id
        WHERE p_collection_id IS NOT NULL
        UNION ALL
        SELECT er.child_id
        FROM entity_relation er
        INNER JOIN collection_subtree cs ON er.parent_id = cs.entity_id
        WHERE p_collection_id IS NOT NULL
    ),
    text_matched AS (
        SELECT DISTINCT e.id AS entity_id
        FROM entity e
        LEFT JOIN entity_metadata em ON em.entity_id = e.id
        LEFT JOIN label lb ON lb.entity_id = e.id AND lb.code_langue = v_lang
        WHERE (
            CASE v_mode
                WHEN 'EXACT' THEN
                    LOWER(COALESCE(em.code, '')) = LOWER(v_term)
                    OR LOWER(COALESCE(lb.nom, '')) = LOWER(v_term)
                WHEN 'STARTS_WITH' THEN
                    LOWER(COALESCE(em.code, '')) LIKE LOWER(v_term) || '%'
                    OR LOWER(COALESCE(lb.nom, '')) LIKE LOWER(v_term) || '%'
                ELSE
                    LOWER(COALESCE(em.code, '')) LIKE '%' || LOWER(v_term) || '%'
                    OR LOWER(COALESCE(lb.nom, '')) LIKE '%' || LOWER(v_term) || '%'
            END
        )
    ),
    walk_up AS (
        SELECT
            tm.entity_id AS origin_id,
            e.id AS current_id,
            et.code AS current_type,
            e.statut AS current_statut,
            CASE WHEN et.code = 'COLLECTION' THEN e.id END AS collection_id,
            CASE WHEN et.code = 'COLLECTION' THEN e.statut END AS collection_statut,
            0 AS depth
        FROM text_matched tm
        JOIN entity e ON e.id = tm.entity_id
        JOIN entity_type et ON et.id = e.entity_type_id
        UNION ALL
        SELECT
            w.origin_id,
            e.id,
            et.code,
            e.statut,
            COALESCE(w.collection_id, CASE WHEN et.code = 'COLLECTION' THEN e.id END),
            COALESCE(w.collection_statut, CASE WHEN et.code = 'COLLECTION' THEN e.statut END),
            w.depth + 1
        FROM walk_up w
        JOIN entity_relation er ON er.child_id = w.current_id
        JOIN entity e ON e.id = er.parent_id
        JOIN entity_type et ON et.id = e.entity_type_id
        WHERE w.collection_id IS NULL
          AND w.depth < 20
    ),
    entity_collection AS (
        SELECT DISTINCT ON (origin_id)
            origin_id AS entity_id,
            collection_id,
            collection_statut
        FROM walk_up
        WHERE collection_id IS NOT NULL
        ORDER BY origin_id, depth ASC
    ),
    filtered AS (
        SELECT
            tm.entity_id,
            LOWER(COALESCE(lb.nom, em.code, '')) AS sort_label
        FROM text_matched tm
        JOIN entity e ON e.id = tm.entity_id
        JOIN entity_type et ON et.id = e.entity_type_id
        LEFT JOIN entity_metadata em ON em.entity_id = e.id
        LEFT JOIN label lb ON lb.entity_id = e.id AND lb.code_langue = v_lang
        LEFT JOIN entity_collection ec ON ec.entity_id = tm.entity_id
        WHERE (p_type_code IS NULL OR BTRIM(p_type_code) = '' OR et.code = BTRIM(p_type_code))
          AND (
              p_collection_id IS NULL
              OR tm.entity_id IN (SELECT entity_id FROM collection_subtree)
          )
          AND (
              p_statut_filter IS NULL
              OR BTRIM(p_statut_filter) = ''
              OR (BTRIM(p_statut_filter) = 'public' AND e.statut = 'PUBLIQUE')
              OR (BTRIM(p_statut_filter) = 'prive' AND e.statut = 'PRIVEE')
              OR (BTRIM(p_statut_filter) = 'brouillon' AND e.statut = 'PROPOSITION')
          )
          AND (
              COALESCE(p_is_admin, FALSE)
              OR (
                  e.statut <> 'REFUSE'
                  AND (
                      (NOT COALESCE(p_is_authenticated, FALSE) AND e.statut = 'PUBLIQUE')
                      OR (
                          COALESCE(p_is_authenticated, FALSE)
                          AND (
                              et.code = 'COLLECTION'
                              OR ec.collection_statut = 'PUBLIQUE'
                              OR (
                                  ec.collection_id IS NOT NULL
                                  AND ec.collection_id = ANY(COALESCE(p_allowed_collection_ids, '{}'::BIGINT[]))
                              )
                          )
                      )
                  )
              )
          )
    ),
    ordered AS (
        SELECT entity_id, sort_label
        FROM filtered
        ORDER BY sort_label DESC, entity_id DESC
        LIMIT v_limit
    )
    SELECT COALESCE(
        jsonb_agg(
            jsonb_build_object('entityId', o.entity_id)
            ORDER BY o.sort_label DESC, o.entity_id DESC
        ),
        '[]'::jsonb
    )
    INTO v_specs
    FROM ordered o;

    IF v_specs IS NULL OR v_specs = '[]'::jsonb THEN
        RETURN '[]'::jsonb;
    END IF;

    RETURN fn_entity_cards_json(v_specs);
END;
$$;

COMMENT ON FUNCTION fn_entity_search(TEXT, TEXT, TEXT, TEXT, TEXT, BIGINT, BOOLEAN, BOOLEAN, BIGINT[], INT) IS
    'Recherche typologie : correspondance code/libellé, filtres type/statut/collection, visibilité utilisateur, cartes catalogue (fn_entity_cards_json).';

ANALYZE label;
ANALYZE entity_metadata;
