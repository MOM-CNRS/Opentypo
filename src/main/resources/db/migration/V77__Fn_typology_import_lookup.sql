-- Hiérarchie typologique complète sous un référentiel (warm cache import CSV en un seul aller-retour).

CREATE OR REPLACE FUNCTION fn_typology_import_lookup(p_reference_id BIGINT)
RETURNS JSONB
LANGUAGE sql
STABLE
AS $$
    WITH RECURSIVE tree AS (
        SELECT
            er.child_id AS entity_id,
            er.parent_id,
            et.code AS type_code,
            em.code AS entity_code,
            em.code AS cat_code,
            NULL::TEXT AS group_code,
            NULL::TEXT AS serie_code,
            NULL::BIGINT AS group_id
        FROM entity_relation er
        JOIN entity e ON e.id = er.child_id
        JOIN entity_type et ON et.id = e.entity_type_id
        LEFT JOIN entity_metadata em ON em.entity_id = e.id
        WHERE er.parent_id = p_reference_id
          AND et.code = 'CATEGORIE'

        UNION ALL

        SELECT
            er.child_id,
            er.parent_id,
            et.code,
            em.code,
            t.cat_code,
            CASE WHEN et.code = 'GROUPE' THEN em.code ELSE t.group_code END,
            CASE WHEN et.code = 'SERIE' THEN em.code ELSE t.serie_code END,
            CASE WHEN et.code = 'GROUPE' THEN er.child_id ELSE t.group_id END
        FROM tree t
        JOIN entity_relation er ON er.parent_id = t.entity_id
        JOIN entity e ON e.id = er.child_id
        JOIN entity_type et ON et.id = e.entity_type_id
        LEFT JOIN entity_metadata em ON em.entity_id = e.id
        WHERE (
                t.type_code = 'CATEGORIE' AND et.code = 'GROUPE'
            OR (t.type_code = 'GROUPE' AND et.code IN ('SERIE', 'TYPE'))
            OR (t.type_code = 'SERIE' AND et.code = 'TYPE')
        )
    )
    SELECT COALESCE(
        jsonb_agg(
            jsonb_build_object(
                'kind', type_code,
                'entityId', entity_id,
                'code', entity_code,
                'catCode', cat_code,
                'groupCode', group_code,
                'serieCode', serie_code,
                'groupId', group_id,
                'parentId', parent_id
            )
            ORDER BY
                CASE type_code
                    WHEN 'CATEGORIE' THEN 0
                    WHEN 'GROUPE' THEN 1
                    WHEN 'SERIE' THEN 2
                    WHEN 'TYPE' THEN 3
                    ELSE 9
                END,
                cat_code,
                group_code,
                serie_code NULLS FIRST,
                entity_code,
                entity_id
        ),
        '[]'::jsonb
    )
    FROM tree
    WHERE entity_code IS NOT NULL
      AND BTRIM(entity_code) <> '';
$$;

COMMENT ON FUNCTION fn_typology_import_lookup(BIGINT) IS
    'Liste plate catégorie/groupe/série/type sous un référentiel pour le cache d''import typologique.';
