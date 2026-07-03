-- Fonction utilitaire : référence OpenTheso → JSON (camelCase pour l'hydratation Java).
CREATE OR REPLACE FUNCTION fn_ref_opentheso_to_json(p_id BIGINT)
RETURNS JSONB
LANGUAGE sql
STABLE
AS $$
    SELECT CASE
        WHEN p_id IS NULL THEN NULL::jsonb
        ELSE (
            SELECT jsonb_build_object(
                'id', r.id,
                'code', r.code,
                'valeur', r.valeur,
                'url', r.url,
                'conceptId', r.concept_id,
                'thesaurusId', r.thesaurus_id,
                'collectionId', r.collection_id
            )
            FROM "reference-opentheso" r
            WHERE r.id = p_id
        )
    END;
$$;

COMMENT ON FUNCTION fn_ref_opentheso_to_json(BIGINT) IS
    'Sérialise une ligne reference-opentheso en JSON pour fn_entity_full_detail.';
