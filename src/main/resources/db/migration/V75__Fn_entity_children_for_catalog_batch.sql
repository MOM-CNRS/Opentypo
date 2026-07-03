-- Enfants catalogue pour plusieurs parents en un seul aller-retour JDBC.
CREATE OR REPLACE FUNCTION fn_entity_children_for_catalog_batch(p_parent_ids BIGINT[])
RETURNS JSONB
LANGUAGE plpgsql
STABLE
AS $$
DECLARE
    pid BIGINT;
    result JSONB := '{}'::jsonb;
BEGIN
    IF p_parent_ids IS NULL OR array_length(p_parent_ids, 1) IS NULL THEN
        RETURN result;
    END IF;

    FOREACH pid IN ARRAY p_parent_ids LOOP
        result := result || jsonb_build_object(pid::text, fn_entity_children_for_catalog(pid));
    END LOOP;

    RETURN result;
END;
$$;

COMMENT ON FUNCTION fn_entity_children_for_catalog_batch(BIGINT[]) IS
    'Batch : { "parentId": [ cartes enfants… ], … } pour le préchargement arbre catalogue.';
