-- Import Instrumentum : remplacement propre de entity.categorie_fonctionnelle
-- (libérer la FK avant suppression des anciennes refs CATEGORIE_FONCTIONNELLE).

CREATE OR REPLACE FUNCTION fn_typology_insert_opentheso_ref(
    p_entity_id BIGINT,
    p_code TEXT,
    p_valeur TEXT,
    p_url TEXT
) RETURNS BIGINT
LANGUAGE plpgsql
AS $$
DECLARE
    v_ref_id BIGINT;
BEGIN
    IF NULLIF(BTRIM(p_code), '') IS NULL THEN
        RETURN NULL;
    END IF;
    IF NULLIF(BTRIM(p_valeur), '') IS NULL AND NULLIF(BTRIM(p_url), '') IS NULL THEN
        RETURN NULL;
    END IF;
    INSERT INTO "reference-opentheso" (code, valeur, url, entity_id)
    VALUES (
        NULLIF(BTRIM(p_code), ''),
        LEFT(COALESCE(NULLIF(BTRIM(p_valeur), ''), NULLIF(BTRIM(p_url), '')), 1000),
        LEFT(NULLIF(BTRIM(p_url), ''), 1000),
        p_entity_id
    )
    RETURNING id INTO v_ref_id;
    RETURN v_ref_id;
END;
$$;

CREATE OR REPLACE FUNCTION fn_typology_import_row(p JSONB)
RETURNS JSONB
LANGUAGE plpgsql
AS $$
DECLARE
    v_entity_id BIGINT;
    v_is_create BOOLEAN;
    v_parent_id BIGINT;
    v_type_id BIGINT;
    v_code TEXT;
    v_statut TEXT;
    v_create_by TEXT;
    v_user_id BIGINT;
    v_reparent BOOLEAN;
    v_meta JSONB;
    v_ref_id BIGINT;
    v_cp_id BIGINT;
    v_cpm_id BIGINT;
    r RECORD;
    v_key TEXT;
    v_val JSONB;
BEGIN
    IF p IS NULL OR p = 'null'::jsonb THEN
        RETURN jsonb_build_object('error', 'Payload JSON manquant');
    END IF;

    v_is_create := COALESCE((p->>'isCreate')::boolean, false);
    v_parent_id := NULLIF(p->>'parentId', '')::bigint;
    v_type_id := NULLIF(p->>'entityTypeId', '')::bigint;
    v_code := NULLIF(p->>'targetCode', '');
    v_statut := COALESCE(NULLIF(p->>'statut', ''), 'PROPOSITION');
    v_create_by := NULLIF(p->>'createBy', '');
    v_user_id := NULLIF(p->>'userId', '')::bigint;
    v_reparent := COALESCE((p->>'reparent')::boolean, false);
    v_entity_id := NULLIF(p->>'existingEntityId', '')::bigint;
    v_meta := COALESCE(p->'metadataPatch', '{}'::jsonb);

    IF v_type_id IS NULL OR v_code IS NULL THEN
        RETURN jsonb_build_object('error', 'entityTypeId et targetCode requis');
    END IF;

    IF v_is_create THEN
        INSERT INTO entity (entity_type_id, statut, create_date, create_by)
        VALUES (v_type_id, v_statut, NOW(), v_create_by)
        RETURNING id INTO v_entity_id;

        INSERT INTO entity_metadata (entity_id, code)
        VALUES (v_entity_id, v_code);

        IF v_user_id IS NOT NULL THEN
            INSERT INTO auteur (entity_id, user_id)
            VALUES (v_entity_id, v_user_id)
            ON CONFLICT (entity_id, user_id) DO NOTHING;
        END IF;
    ELSE
        IF v_entity_id IS NULL THEN
            RETURN jsonb_build_object('error', 'existingEntityId requis en mise à jour');
        END IF;
        IF p ? 'statut' THEN
            UPDATE entity SET statut = v_statut WHERE id = v_entity_id;
        END IF;
    END IF;

    IF v_meta != '{}'::jsonb THEN
        UPDATE entity_metadata em SET
            code = COALESCE(NULLIF(v_meta->>'code', ''), em.code),
            commentaire = CASE WHEN v_meta ? 'commentaire' THEN NULLIF(v_meta->>'commentaire', '') ELSE em.commentaire END,
            commentaire_datation = CASE WHEN v_meta ? 'commentaireDatation' THEN NULLIF(v_meta->>'commentaireDatation', '') ELSE em.commentaire_datation END,
            tpq = CASE WHEN v_meta ? 'tpq' THEN NULLIF(v_meta->>'tpq', '')::integer ELSE em.tpq END,
            taq = CASE WHEN v_meta ? 'taq' THEN NULLIF(v_meta->>'taq', '')::integer ELSE em.taq END,
            typologie_scientifique = CASE WHEN v_meta ? 'typologieScientifique' THEN NULLIF(v_meta->>'typologieScientifique', '') ELSE em.typologie_scientifique END,
            reference = CASE WHEN v_meta ? 'reference' THEN NULLIF(v_meta->>'reference', '') ELSE em.reference END,
            rereference_bibliographique = CASE WHEN v_meta ? 'rereferenceBibliographique' THEN NULLIF(v_meta->>'rereferenceBibliographique', '') ELSE em.rereference_bibliographique END,
            alignement_externe = CASE WHEN v_meta ? 'alignementExterne' THEN NULLIF(v_meta->>'alignementExterne', '') ELSE em.alignement_externe END,
            interne = CASE WHEN v_meta ? 'interne' THEN NULLIF(v_meta->>'interne', '') ELSE em.interne END,
            attestations = CASE WHEN v_meta ? 'attestations' THEN NULLIF(v_meta->>'attestations', '') ELSE em.attestations END,
            sites_archeologiques = CASE WHEN v_meta ? 'sitesArcheologiques' THEN NULLIF(v_meta->>'sitesArcheologiques', '') ELSE em.sites_archeologiques END,
            ateliers = CASE WHEN v_meta ? 'ateliers' THEN NULLIF(v_meta->>'ateliers', '') ELSE em.ateliers END,
            corpus_lies = CASE WHEN v_meta ? 'corpusLies' THEN NULLIF(v_meta->>'corpusLies', '') ELSE em.corpus_lies END,
            relation_imitation = CASE WHEN v_meta ? 'relationImitation' THEN NULLIF(v_meta->>'relationImitation', '') ELSE em.relation_imitation END,
            denomination_instrumentum = CASE WHEN v_meta ? 'denominationInstrumentum' THEN NULLIF(v_meta->>'denominationInstrumentum', '') ELSE em.denomination_instrumentum END
        WHERE em.entity_id = v_entity_id;
    END IF;

    IF v_parent_id IS NOT NULL THEN
        IF v_reparent THEN
            DELETE FROM entity_relation WHERE child_id = v_entity_id;
        END IF;
        INSERT INTO entity_relation (parent_id, child_id)
        VALUES (v_parent_id, v_entity_id)
        ON CONFLICT (parent_id, child_id) DO NOTHING;
    END IF;

    IF p ? 'labels' AND jsonb_typeof(p->'labels') = 'array' THEN
        FOR r IN SELECT * FROM jsonb_array_elements(p->'labels') LOOP
            DELETE FROM label
            WHERE entity_id = v_entity_id AND code_langue = r.value->>'lang';
            IF NULLIF(BTRIM(r.value->>'nom'), '') IS NOT NULL THEN
                INSERT INTO label (entity_id, code_langue, nom)
                VALUES (v_entity_id, r.value->>'lang', LEFT(r.value->>'nom', 1000));
            END IF;
        END LOOP;
    END IF;

    IF p ? 'descriptions' AND jsonb_typeof(p->'descriptions') = 'array' THEN
        FOR r IN SELECT * FROM jsonb_array_elements(p->'descriptions') LOOP
            DELETE FROM description
            WHERE entity_id = v_entity_id AND code_langue = r.value->>'lang';
            IF NULLIF(BTRIM(r.value->>'valeur'), '') IS NOT NULL THEN
                INSERT INTO description (entity_id, code_langue, valeur)
                VALUES (v_entity_id, r.value->>'lang', r.value->>'valeur');
            END IF;
        END LOOP;
    END IF;

    IF COALESCE((p->>'replaceImages')::boolean, false) THEN
        DELETE FROM image WHERE entity_id = v_entity_id;
        IF p ? 'images' AND jsonb_typeof(p->'images') = 'array' THEN
            FOR r IN SELECT * FROM jsonb_array_elements(p->'images') LOOP
                IF NULLIF(BTRIM(r.value->>'url'), '') IS NOT NULL THEN
                    INSERT INTO image (entity_id, url, legende)
                    VALUES (
                        v_entity_id,
                        LEFT(r.value->>'url', 1000),
                        COALESCE(LEFT(r.value->>'legende', 1000), '')
                    );
                END IF;
            END LOOP;
        END IF;
    END IF;

    IF COALESCE((p->>'replaceScientificAuthors')::boolean, false) THEN
        DELETE FROM entity_auteur_scientifique WHERE entity_id = v_entity_id;
        IF p ? 'scientificAuthorIds' AND jsonb_typeof(p->'scientificAuthorIds') = 'array' THEN
            FOR r IN SELECT * FROM jsonb_array_elements(p->'scientificAuthorIds') LOOP
                INSERT INTO entity_auteur_scientifique (entity_id, auteur_scientifique_id)
                VALUES (v_entity_id, (r.value)::bigint)
                ON CONFLICT (entity_id, auteur_scientifique_id) DO NOTHING;
            END LOOP;
        END IF;
    END IF;

    -- Libérer la FK avant tout DELETE de références OpenTheso (évite les violations si
    -- CATEGORIE_FONCTIONNELLE est dans replaceOpenthesoCodes ou remplacée ci-dessous).
    IF (p ? 'categorieFonctionnelleRef' AND p->'categorieFonctionnelleRef' IS NOT NULL
            AND p->'categorieFonctionnelleRef' != 'null'::jsonb)
        OR (p ? 'replaceOpenthesoCodes' AND jsonb_typeof(p->'replaceOpenthesoCodes') = 'array'
            AND EXISTS (
                SELECT 1 FROM jsonb_array_elements_text(p->'replaceOpenthesoCodes') c
                WHERE c = 'CATEGORIE_FONCTIONNELLE'
            )) THEN
        UPDATE entity SET categorie_fonctionnelle = NULL WHERE id = v_entity_id;
    END IF;

    IF p ? 'replaceOpenthesoCodes' AND jsonb_typeof(p->'replaceOpenthesoCodes') = 'array' THEN
        DELETE FROM "reference-opentheso" ro
        WHERE ro.entity_id = v_entity_id
          AND ro.code IN (
              SELECT jsonb_array_elements_text(p->'replaceOpenthesoCodes')
          );
    END IF;
    IF p ? 'openthesoRefs' AND jsonb_typeof(p->'openthesoRefs') = 'array' THEN
        FOR r IN SELECT * FROM jsonb_array_elements(p->'openthesoRefs') LOOP
            IF r.value IS NULL OR r.value = 'null'::jsonb THEN
                CONTINUE;
            END IF;
            PERFORM fn_typology_insert_opentheso_ref(
                v_entity_id,
                r.value->>'code',
                r.value->>'valeur',
                r.value->>'url'
            );
        END LOOP;
    END IF;

    IF p ? 'categorieFonctionnelleRef' AND p->'categorieFonctionnelleRef' IS NOT NULL
       AND p->'categorieFonctionnelleRef' != 'null'::jsonb THEN
        DELETE FROM "reference-opentheso" ro
        WHERE ro.entity_id = v_entity_id
          AND ro.code = 'CATEGORIE_FONCTIONNELLE';
        v_ref_id := fn_typology_insert_opentheso_ref(
            v_entity_id,
            p->'categorieFonctionnelleRef'->>'code',
            p->'categorieFonctionnelleRef'->>'valeur',
            p->'categorieFonctionnelleRef'->>'url'
        );
        IF v_ref_id IS NOT NULL THEN
            UPDATE entity SET categorie_fonctionnelle = v_ref_id WHERE id = v_entity_id;
        END IF;
    END IF;

    IF p ? 'descriptionDetailPatch' AND p->'descriptionDetailPatch' IS NOT NULL THEN
        SELECT id INTO v_cp_id FROM description_detail WHERE entity_id = v_entity_id;
        IF v_cp_id IS NULL THEN
            INSERT INTO description_detail (entity_id, decors, marques)
            VALUES (
                v_entity_id,
                NULLIF(p->'descriptionDetailPatch'->>'decors', ''),
                NULLIF(p->'descriptionDetailPatch'->>'marques', '')
            );
        ELSE
            UPDATE description_detail SET
                decors = CASE WHEN p->'descriptionDetailPatch' ? 'decors'
                    THEN NULLIF(p->'descriptionDetailPatch'->>'decors', '') ELSE decors END,
                marques = CASE WHEN p->'descriptionDetailPatch' ? 'marques'
                    THEN NULLIF(p->'descriptionDetailPatch'->>'marques', '') ELSE marques END
            WHERE entity_id = v_entity_id;
        END IF;
    END IF;

    IF p ? 'descriptionPatePatch' AND p->'descriptionPatePatch' IS NOT NULL THEN
        SELECT id INTO v_cp_id FROM description_pate WHERE entity_id = v_entity_id;
        IF v_cp_id IS NULL THEN
            INSERT INTO description_pate (entity_id, description)
            VALUES (v_entity_id, NULLIF(p->'descriptionPatePatch'->>'description', ''));
        ELSE
            UPDATE description_pate SET
                description = CASE WHEN p->'descriptionPatePatch' ? 'description'
                    THEN NULLIF(p->'descriptionPatePatch'->>'description', '') ELSE description END
            WHERE entity_id = v_entity_id;
        END IF;
    END IF;

    IF p ? 'descriptionMonnaiePatch' AND p->'descriptionMonnaiePatch' IS NOT NULL THEN
        SELECT id INTO v_cp_id FROM description_monnaie WHERE entity_id = v_entity_id;
        IF v_cp_id IS NULL THEN
            INSERT INTO description_monnaie (entity_id, droit, legende_droit, revers, legende_revers)
            VALUES (
                v_entity_id,
                NULLIF(p->'descriptionMonnaiePatch'->>'droit', ''),
                NULLIF(p->'descriptionMonnaiePatch'->>'legendeDroit', ''),
                NULLIF(p->'descriptionMonnaiePatch'->>'revers', ''),
                NULLIF(p->'descriptionMonnaiePatch'->>'legendeRevers', '')
            );
        ELSE
            UPDATE description_monnaie SET
                droit = CASE WHEN p->'descriptionMonnaiePatch' ? 'droit'
                    THEN NULLIF(p->'descriptionMonnaiePatch'->>'droit', '') ELSE droit END,
                legende_droit = CASE WHEN p->'descriptionMonnaiePatch' ? 'legendeDroit'
                    THEN NULLIF(p->'descriptionMonnaiePatch'->>'legendeDroit', '') ELSE legende_droit END,
                revers = CASE WHEN p->'descriptionMonnaiePatch' ? 'revers'
                    THEN NULLIF(p->'descriptionMonnaiePatch'->>'revers', '') ELSE revers END,
                legende_revers = CASE WHEN p->'descriptionMonnaiePatch' ? 'legendeRevers'
                    THEN NULLIF(p->'descriptionMonnaiePatch'->>'legendeRevers', '') ELSE legende_revers END
            WHERE entity_id = v_entity_id;
        END IF;
    END IF;

    IF p ? 'caracteristiquePhysiqueSlots' AND p->'caracteristiquePhysiqueSlots' IS NOT NULL THEN
        SELECT id INTO v_cp_id FROM caracteristique_physique WHERE entity_id = v_entity_id;
        IF v_cp_id IS NULL THEN
            INSERT INTO caracteristique_physique (entity_id) VALUES (v_entity_id) RETURNING id INTO v_cp_id;
        END IF;
        FOR v_key, v_val IN SELECT * FROM jsonb_each(p->'caracteristiquePhysiqueSlots') LOOP
            IF v_val IS NULL OR v_val = 'null'::jsonb THEN
                CONTINUE;
            END IF;
            v_ref_id := fn_typology_insert_opentheso_ref(
                v_entity_id,
                v_val->>'code',
                v_val->>'valeur',
                v_val->>'url'
            );
            IF v_ref_id IS NULL THEN
                CONTINUE;
            END IF;
            CASE v_key
                WHEN 'forme' THEN
                    UPDATE caracteristique_physique SET forme_id = v_ref_id WHERE entity_id = v_entity_id;
                WHEN 'metrologie' THEN
                    UPDATE caracteristique_physique SET metrologie_id = v_ref_id WHERE entity_id = v_entity_id;
                WHEN 'materiaux' THEN
                    UPDATE caracteristique_physique SET materiaux_id = v_ref_id WHERE entity_id = v_entity_id;
                WHEN 'dimensions' THEN
                    UPDATE caracteristique_physique SET dimensions_id = v_ref_id WHERE entity_id = v_entity_id;
                WHEN 'technique' THEN
                    UPDATE caracteristique_physique SET technique_id = v_ref_id WHERE entity_id = v_entity_id;
                ELSE NULL;
            END CASE;
        END LOOP;
    END IF;

    IF (p ? 'caracteristiquePhysiqueMonnaiePatch' AND p->'caracteristiquePhysiqueMonnaiePatch' IS NOT NULL)
        OR (p ? 'caracteristiquePhysiqueMonnaieSlots' AND p->'caracteristiquePhysiqueMonnaieSlots' IS NOT NULL) THEN
        SELECT id INTO v_cpm_id FROM caracteristique_physique_monnaie WHERE entity_id = v_entity_id;
        IF v_cpm_id IS NULL THEN
            INSERT INTO caracteristique_physique_monnaie (entity_id) VALUES (v_entity_id) RETURNING id INTO v_cpm_id;
        END IF;
        IF p ? 'caracteristiquePhysiqueMonnaiePatch' THEN
            UPDATE caracteristique_physique_monnaie SET
                metrologie = CASE WHEN p->'caracteristiquePhysiqueMonnaiePatch' ? 'metrologie'
                    THEN NULLIF(p->'caracteristiquePhysiqueMonnaiePatch'->>'metrologie', '') ELSE metrologie END
            WHERE entity_id = v_entity_id;
        END IF;
        IF p ? 'caracteristiquePhysiqueMonnaieSlots' THEN
            FOR v_key, v_val IN SELECT * FROM jsonb_each(p->'caracteristiquePhysiqueMonnaieSlots') LOOP
                IF v_val IS NULL OR v_val = 'null'::jsonb THEN
                    CONTINUE;
                END IF;
                v_ref_id := fn_typology_insert_opentheso_ref(
                    v_entity_id,
                    v_val->>'code',
                    v_val->>'valeur',
                    v_val->>'url'
                );
                IF v_ref_id IS NULL THEN
                    CONTINUE;
                END IF;
                CASE v_key
                    WHEN 'materiaux' THEN
                        UPDATE caracteristique_physique_monnaie SET materiau_id = v_ref_id WHERE entity_id = v_entity_id;
                    WHEN 'denomination' THEN
                        UPDATE caracteristique_physique_monnaie SET denomination_id = v_ref_id WHERE entity_id = v_entity_id;
                    WHEN 'valeur' THEN
                        UPDATE caracteristique_physique_monnaie SET valeur_id = v_ref_id WHERE entity_id = v_entity_id;
                    WHEN 'technique' THEN
                        UPDATE caracteristique_physique_monnaie SET technique_id = v_ref_id WHERE entity_id = v_entity_id;
                    ELSE NULL;
                END CASE;
            END LOOP;
        END IF;
    END IF;

    RETURN jsonb_build_object('entityId', v_entity_id);
EXCEPTION
    WHEN OTHERS THEN
        RETURN jsonb_build_object('error', SQLERRM);
END;
$$;

COMMENT ON FUNCTION fn_typology_import_row(JSONB) IS
    'Import typologique CSV : upsert entité + données liées (dont categorie_fonctionnelle Instrumentum).';
