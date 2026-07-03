-- Shell catalogue : option pour inclure les enfants légers en un seul appel (évite le 2e AJAX lazy).

DROP FUNCTION IF EXISTS fn_entity_catalog_shell(BIGINT);

CREATE OR REPLACE FUNCTION fn_entity_catalog_shell(
    p_entity_id BIGINT,
    p_include_children BOOLEAN DEFAULT FALSE
)
RETURNS JSONB
LANGUAGE sql
STABLE
AS $$
    SELECT jsonb_build_object(
        'entity', fn_entity_shell_detail(p_entity_id),
        'ancestors', fn_entity_ancestors_for_catalog(p_entity_id),
        'children', CASE
            WHEN COALESCE(p_include_children, FALSE) THEN fn_entity_children_for_catalog(p_entity_id)
            ELSE '[]'::jsonb
        END
    );
$$;

COMMENT ON FUNCTION fn_entity_catalog_shell(BIGINT, BOOLEAN) IS
    'Navigation catalogue rapide : identité (fn_entity_shell_detail) + fil d''Ariane. '
    'Si p_include_children=true, enfants légers inclus (1 aller-retour au clic arbre). '
    'Rubriques FULL en second temps pour GROUPE/SERIE/TYPE uniquement.';
