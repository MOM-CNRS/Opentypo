-- Carte légère (listes, fil d'Ariane) : identité + libellés + descriptions + image principale.
CREATE OR REPLACE FUNCTION fn_entity_card_json(
    p_entity_id BIGINT,
    p_parent_id BIGINT DEFAULT NULL,
    p_display_order INTEGER DEFAULT NULL
) RETURNS JSONB
LANGUAGE sql
STABLE
AS $$
    SELECT jsonb_build_object(
        'id', e.id,
        'statut', e.statut,
        'displayOrder', e.display_order,
        'entityType', jsonb_build_object('id', et.id, 'code', et.code),
        'metadata', (
            SELECT jsonb_build_object(
                'id', em.id,
                'code', em.code,
                'tpq', em.tpq,
                'taq', em.taq,
                'commentaire', em.commentaire
            )
            FROM entity_metadata em
            WHERE em.entity_id = e.id
        ),
        'labels', COALESCE((
            SELECT jsonb_agg(
                jsonb_build_object(
                    'id', lb.id,
                    'nom', lb.nom,
                    'langue', jsonb_build_object('code', lg.code, 'nom', lg.nom)
                )
                ORDER BY lg.code
            )
            FROM label lb
            JOIN langue lg ON lg.code = lb.code_langue
            WHERE lb.entity_id = e.id
        ), '[]'::jsonb),
        'descriptions', COALESCE((
            SELECT jsonb_agg(
                jsonb_build_object(
                    'id', d.id,
                    'valeur', d.valeur,
                    'langue', jsonb_build_object('code', lg.code, 'nom', lg.nom)
                )
                ORDER BY lg.code
            )
            FROM description d
            JOIN langue lg ON lg.code = d.code_langue
            WHERE d.entity_id = e.id
        ), '[]'::jsonb),
        'images', COALESCE((
            SELECT jsonb_agg(
                jsonb_build_object('id', i.id, 'url', i.url, 'legende', i.legende)
                ORDER BY i.id
            )
            FROM image i
            WHERE i.entity_id = e.id
        ), '[]'::jsonb),
        'parentId', p_parent_id,
        'relationOrder', p_display_order
    )
    FROM entity e
    JOIN entity_type et ON et.id = e.entity_type_id
    WHERE e.id = p_entity_id;
$$;

-- Enfants directs pour les listes catalogue (ordonnés).
CREATE OR REPLACE FUNCTION fn_entity_children_for_catalog(p_parent_id BIGINT)
RETURNS JSONB
LANGUAGE plpgsql
STABLE
AS $$
DECLARE
    v_type_code TEXT;
    v_types TEXT[];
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

    RETURN COALESCE((
        SELECT jsonb_agg(
            fn_entity_card_json(er.child_id, er.parent_id, er.display_order)
            ORDER BY COALESCE(er.display_order, 999999) ASC,
                     LOWER(COALESCE(em.code, '')) ASC,
                     er.child_id ASC
        )
        FROM entity_relation er
        JOIN entity e ON e.id = er.child_id
        JOIN entity_type et ON et.id = e.entity_type_id
        LEFT JOIN entity_metadata em ON em.entity_id = e.id
        WHERE er.parent_id = p_parent_id
          AND et.code = ANY (v_types)
    ), '[]'::jsonb);
END;
$$;

-- Chemin ancêtre racine → entité (fil d'Ariane).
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
    )
    SELECT COALESCE(jsonb_agg(
        fn_entity_card_json(ordered.entity_id, NULL, NULL)
        ORDER BY ordered.lvl DESC
    ), '[]'::jsonb)
    FROM path_up ordered;
$$;

-- Contexte complet : fiche + fil d'Ariane + listes enfants (1 appel SQL).
CREATE OR REPLACE FUNCTION fn_entity_catalog_context(
    p_entity_id BIGINT,
    p_include_children BOOLEAN DEFAULT TRUE
) RETURNS JSONB
LANGUAGE sql
STABLE
AS $$
    SELECT jsonb_build_object(
        'entity', fn_entity_full_detail(p_entity_id),
        'ancestors', fn_entity_ancestors_for_catalog(p_entity_id),
        'children', CASE
            WHEN COALESCE(p_include_children, TRUE) THEN fn_entity_children_for_catalog(p_entity_id)
            ELSE '[]'::jsonb
        END
    );
$$;

COMMENT ON FUNCTION fn_entity_catalog_context(BIGINT, BOOLEAN) IS
    'Charge fiche (fn_entity_full_detail), fil d''Ariane et enfants légers pour la navigation catalogue.';
