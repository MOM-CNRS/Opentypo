-- Import typologique : plusieurs lignes en un seul aller-retour JDBC (traitement séquentiel côté PL/pgSQL).

CREATE OR REPLACE FUNCTION fn_typology_import_rows(p_payloads JSONB)
RETURNS JSONB
LANGUAGE plpgsql
AS $$
DECLARE
    v_entity_ids JSONB := '[]'::jsonb;
    v_idx INT := 0;
    v_elem JSONB;
    v_row_result JSONB;
BEGIN
    IF p_payloads IS NULL OR jsonb_typeof(p_payloads) != 'array' THEN
        RETURN jsonb_build_object('error', 'Tableau JSON requis');
    END IF;

    IF jsonb_array_length(p_payloads) = 0 THEN
        RETURN jsonb_build_object('entityIds', '[]'::jsonb);
    END IF;

    FOR v_elem IN SELECT value FROM jsonb_array_elements(p_payloads) LOOP
        v_row_result := fn_typology_import_row(v_elem);
        IF v_row_result ? 'error' THEN
            RETURN jsonb_build_object(
                'error', v_row_result->>'error',
                'failedIndex', v_idx,
                'targetCode', v_elem->>'targetCode'
            );
        END IF;
        v_entity_ids := v_entity_ids || jsonb_build_array(v_row_result->'entityId');
        v_idx := v_idx + 1;
    END LOOP;

    RETURN jsonb_build_object('entityIds', v_entity_ids);
EXCEPTION
    WHEN OTHERS THEN
        RETURN jsonb_build_object('error', SQLERRM, 'failedIndex', v_idx);
END;
$$;

COMMENT ON FUNCTION fn_typology_import_rows(JSONB) IS
    'Import typologique par lot : appelle fn_typology_import_row pour chaque élément du tableau JSON (ordre préservé).';
