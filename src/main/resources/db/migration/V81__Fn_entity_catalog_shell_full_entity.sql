-- Shell catalogue : option pour inclure fn_entity_full_detail (1 SQL au lieu de shell + full).

DROP FUNCTION IF EXISTS fn_entity_catalog_shell(BIGINT, BOOLEAN);

CREATE OR REPLACE FUNCTION fn_entity_catalog_shell(
    p_entity_id BIGINT,
    p_include_children BOOLEAN DEFAULT FALSE,
    p_include_full_entity BOOLEAN DEFAULT FALSE
)
RETURNS JSONB
LANGUAGE sql
STABLE
AS $$
    SELECT jsonb_build_object(
        'entity', CASE
            WHEN COALESCE(p_include_full_entity, FALSE) THEN fn_entity_full_detail(p_entity_id)
            ELSE fn_entity_shell_detail(p_entity_id)
        END,
        'ancestors', fn_entity_ancestors_for_catalog(p_entity_id),
        'children', CASE
            WHEN COALESCE(p_include_children, FALSE) THEN fn_entity_children_for_catalog(p_entity_id)
            ELSE '[]'::jsonb
        END
    );
$$;

COMMENT ON FUNCTION fn_entity_catalog_shell(BIGINT, BOOLEAN, BOOLEAN) IS
    'Navigation catalogue : shell ou full (fn_entity_full_detail) + fil d''Ariane + enfants optionnels.';
