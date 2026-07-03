-- Agrégation batch des cartes catalogue : 1 scan labels/descriptions/images/metadata
-- pour N entités au lieu de N × fn_entity_card_json (sous-requêtes corrélées).
--
-- p_specs : [{ "entityId": 1, "parentId": 2, "relationOrder": 0 }, ...]
-- L'ordre du tableau JSON est conservé dans le résultat.

CREATE OR REPLACE FUNCTION fn_entity_cards_json(p_specs JSONB)
RETURNS JSONB
LANGUAGE sql
STABLE
AS $$
    WITH ordered AS (
        SELECT
            (elem->>'entityId')::BIGINT AS entity_id,
            NULLIF(elem->>'parentId', '')::BIGINT AS parent_id,
            NULLIF(elem->>'relationOrder', '')::INTEGER AS relation_order,
            ord::INTEGER AS sort_order
        FROM jsonb_array_elements(COALESCE(p_specs, '[]'::jsonb)) WITH ORDINALITY AS t(elem, ord)
        WHERE (elem->>'entityId') IS NOT NULL
    ),
    entity_ids AS (
        SELECT DISTINCT entity_id FROM ordered
    ),
    metadata_agg AS (
        SELECT em.entity_id,
               jsonb_build_object(
                   'id', em.id,
                   'code', em.code,
                   'tpq', em.tpq,
                   'taq', em.taq,
                   'commentaire', em.commentaire
               ) AS metadata
        FROM entity_metadata em
        WHERE em.entity_id IN (SELECT entity_id FROM entity_ids)
    ),
    labels_agg AS (
        SELECT lb.entity_id,
               jsonb_agg(
                   jsonb_build_object(
                       'id', lb.id,
                       'nom', lb.nom,
                       'langue', jsonb_build_object('code', lg.code, 'nom', lg.nom)
                   )
                   ORDER BY lg.code
               ) AS labels
        FROM label lb
        JOIN langue lg ON lg.code = lb.code_langue
        WHERE lb.entity_id IN (SELECT entity_id FROM entity_ids)
        GROUP BY lb.entity_id
    ),
    descriptions_agg AS (
        SELECT d.entity_id,
               jsonb_agg(
                   jsonb_build_object(
                       'id', d.id,
                       'valeur', d.valeur,
                       'langue', jsonb_build_object('code', lg.code, 'nom', lg.nom)
                   )
                   ORDER BY lg.code
               ) AS descriptions
        FROM description d
        JOIN langue lg ON lg.code = d.code_langue
        WHERE d.entity_id IN (SELECT entity_id FROM entity_ids)
        GROUP BY d.entity_id
    ),
    images_agg AS (
        SELECT i.entity_id,
               jsonb_agg(
                   jsonb_build_object('id', i.id, 'url', i.url, 'legende', i.legende)
                   ORDER BY i.id
               ) AS images
        FROM image i
        WHERE i.entity_id IN (SELECT entity_id FROM entity_ids)
        GROUP BY i.entity_id
    )
    SELECT COALESCE(jsonb_agg(
        jsonb_build_object(
            'id', e.id,
            'statut', e.statut,
            'displayOrder', e.display_order,
            'entityType', jsonb_build_object('id', et.id, 'code', et.code),
            'metadata', ma.metadata,
            'labels', COALESCE(la.labels, '[]'::jsonb),
            'descriptions', COALESCE(da.descriptions, '[]'::jsonb),
            'images', COALESCE(ia.images, '[]'::jsonb),
            'parentId', o.parent_id,
            'relationOrder', o.relation_order
        )
        ORDER BY o.sort_order
    ), '[]'::jsonb)
    FROM ordered o
    JOIN entity e ON e.id = o.entity_id
    JOIN entity_type et ON et.id = e.entity_type_id
    LEFT JOIN metadata_agg ma ON ma.entity_id = e.id
    LEFT JOIN labels_agg la ON la.entity_id = e.id
    LEFT JOIN descriptions_agg da ON da.entity_id = e.id
    LEFT JOIN images_agg ia ON ia.entity_id = e.id;
$$;

-- Wrapper unitaire (compatibilité) : délègue au batch.
CREATE OR REPLACE FUNCTION fn_entity_card_json(
    p_entity_id BIGINT,
    p_parent_id BIGINT DEFAULT NULL,
    p_display_order INTEGER DEFAULT NULL
) RETURNS JSONB
LANGUAGE sql
STABLE
AS $$
    SELECT (
        SELECT elem
        FROM jsonb_array_elements(
            fn_entity_cards_json(
                jsonb_build_array(
                    jsonb_build_object(
                        'entityId', p_entity_id,
                        'parentId', p_parent_id,
                        'relationOrder', p_display_order
                    )
                )
            )
        ) AS elem
        LIMIT 1
    );
$$;

-- Enfants : 1 agrégation batch au lieu de N appels fn_entity_card_json.
CREATE OR REPLACE FUNCTION fn_entity_children_for_catalog(p_parent_id BIGINT)
RETURNS JSONB
LANGUAGE plpgsql
STABLE
AS $$
DECLARE
    v_type_code TEXT;
    v_types TEXT[];
    v_specs JSONB;
BEGIN
    SELECT et.code
    INTO v_type_code
    FROM entity e
    JOIN entity_type et ON et.id = e.entity_type_id
    WHERE e.id = p_parent_id;

    IF v_type_code IS NULL THEN
        RETURN '[]'::jsonb;
    END IF;

    v_types := CASE v_type_code
        WHEN 'COLLECTION' THEN ARRAY['REFERENTIEL']
        WHEN 'REFERENTIEL' THEN ARRAY['CATEGORIE']
        WHEN 'CATEGORIE' THEN ARRAY['GROUPE']
        WHEN 'GROUPE' THEN ARRAY['SERIE', 'TYPE']
        WHEN 'SERIE' THEN ARRAY['TYPE']
        ELSE ARRAY[]::TEXT[]
    END;

    IF array_length(v_types, 1) IS NULL THEN
        RETURN '[]'::jsonb;
    END IF;

    SELECT jsonb_agg(
        jsonb_build_object(
            'entityId', er.child_id,
            'parentId', er.parent_id,
            'relationOrder', er.display_order
        )
        ORDER BY COALESCE(er.display_order, 999999) ASC,
                 LOWER(COALESCE(em.code, '')) ASC,
                 er.child_id ASC
    )
    INTO v_specs
    FROM entity_relation er
    JOIN entity e ON e.id = er.child_id
    JOIN entity_type et ON et.id = e.entity_type_id
    LEFT JOIN entity_metadata em ON em.entity_id = e.id
    WHERE er.parent_id = p_parent_id
      AND et.code = ANY (v_types);

    IF v_specs IS NULL THEN
        RETURN '[]'::jsonb;
    END IF;

    RETURN fn_entity_cards_json(v_specs);
END;
$$;

-- Fil d'Ariane : 1 agrégation batch pour tout le chemin.
CREATE OR REPLACE FUNCTION fn_entity_ancestors_for_catalog(p_entity_id BIGINT)
RETURNS JSONB
LANGUAGE sql
STABLE
AS $$
    WITH RECURSIVE path_up AS (
        SELECT e.id AS entity_id, 0 AS lvl
        FROM entity e
        WHERE e.id = p_entity_id
        UNION ALL
        SELECT er.parent_id, pu.lvl + 1
        FROM path_up pu
        JOIN entity_relation er ON er.child_id = pu.entity_id
    ),
    specs AS (
        SELECT jsonb_agg(
            jsonb_build_object(
                'entityId', ordered.entity_id,
                'parentId', NULL,
                'relationOrder', NULL
            )
            ORDER BY ordered.lvl DESC
        ) AS payload
        FROM path_up ordered
    )
    SELECT COALESCE(fn_entity_cards_json(specs.payload), '[]'::jsonb)
    FROM specs;
$$;

COMMENT ON FUNCTION fn_entity_cards_json(JSONB) IS
    'Cartes catalogue légères en batch (listes, fil d''Ariane). Remplace N appels corrélés fn_entity_card_json.';
