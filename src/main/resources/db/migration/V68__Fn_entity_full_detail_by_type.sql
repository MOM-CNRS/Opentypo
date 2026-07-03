-- Charge les données d'une entité en tenant compte de son type hiérarchique :
--   LIGHT  → COLLECTION, REFERENTIEL, CATEGORIE (peu de rubriques typologiques)
--   FULL   → GROUPE, SERIE, TYPE (fiche typologique complète)

CREATE OR REPLACE FUNCTION fn_entity_full_detail(p_entity_id BIGINT)
RETURNS JSONB
LANGUAGE plpgsql
STABLE
AS $$
DECLARE
    v_type_code TEXT;
    v_detail_level TEXT;
    v_base JSONB;
BEGIN
    SELECT et.code
    INTO v_type_code
    FROM entity e
    JOIN entity_type et ON et.id = e.entity_type_id
    WHERE e.id = p_entity_id;

    IF v_type_code IS NULL THEN
        RETURN NULL;
    END IF;

    IF v_type_code IN ('GROUPE', 'SERIE', 'TYPE') THEN
        v_detail_level := 'FULL';
    ELSE
        v_detail_level := 'LIGHT';
    END IF;

    SELECT jsonb_build_object(
        'detailLevel', v_detail_level,
        'id', e.id,
        'statut', e.statut,
        'idArk', e.id_ark,
        'displayOrder', e.display_order,
        'createDate', to_jsonb(e.create_date),
        'createBy', e.create_by,
        'entityType', jsonb_build_object('id', et.id, 'code', et.code),
        'metadata', (
            SELECT jsonb_build_object(
                'id', em.id,
                'code', em.code,
                'commentaireDatation', em.commentaire_datation,
                'bibliographie', em.bibliographie,
                'zoteroItemKeys', em.zotero_item_keys,
                'rereferenceBibliographique', em.rereference_bibliographique,
                'alignementExterne', em.alignement_externe,
                'reference', em.reference,
                'typologieScientifique', em.typologie_scientifique,
                'identifiantPerenne', em.identifiant_perenne,
                'ancienneVersion', em.ancienne_version,
                'tpq', em.tpq,
                'taq', em.taq,
                'relationExterne', em.relation_externe,
                'relationImitation', CASE WHEN v_detail_level = 'FULL' THEN em.relation_imitation END,
                'denominationInstrumentum', CASE WHEN v_detail_level = 'FULL' THEN em.denomination_instrumentum END,
                'ateliers', CASE WHEN v_detail_level = 'FULL' THEN em.ateliers END,
                'attestations', CASE WHEN v_detail_level = 'FULL' THEN em.attestations END,
                'sitesArcheologiques', CASE WHEN v_detail_level = 'FULL' THEN em.sites_archeologiques END,
                'corpusExterne', CASE WHEN v_detail_level = 'FULL' THEN em.corpus_externe END,
                'corpusLies', em.corpus_lies,
                'commentaire', em.commentaire,
                'interne', CASE WHEN v_detail_level = 'FULL' THEN em.interne END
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
        ), '[]'::jsonb)
    )
    INTO v_base
    FROM entity e
    JOIN entity_type et ON et.id = e.entity_type_id
    WHERE e.id = p_entity_id;

    IF v_base IS NULL THEN
        RETURN NULL;
    END IF;

    IF v_detail_level = 'LIGHT' THEN
        RETURN v_base || jsonb_build_object(
            'categorieFonctionnelle', NULL::jsonb,
            'referencesOpentheso', COALESCE((
                SELECT jsonb_agg(
                    jsonb_build_object(
                        'id', r.id,
                        'code', r.code,
                        'valeur', r.valeur,
                        'url', r.url,
                        'conceptId', r.concept_id,
                        'thesaurusId', r.thesaurus_id,
                        'collectionId', r.collection_id
                    )
                    ORDER BY r.id
                )
                FROM "reference-opentheso" r
                WHERE r.entity_id = p_entity_id
                  AND r.code = 'PERIODE'
            ), '[]'::jsonb),
            'descriptionDetail', NULL::jsonb,
            'descriptionPate', NULL::jsonb,
            'descriptionMonnaie', NULL::jsonb,
            'caracteristiquePhysique', NULL::jsonb,
            'caracteristiquePhysiqueMonnaie', NULL::jsonb,
            'auteursScientifiques', '[]'::jsonb,
            'commentaires', '[]'::jsonb
        );
    END IF;

    RETURN v_base || jsonb_build_object(
        'categorieFonctionnelle', fn_ref_opentheso_to_json((
            SELECT e.categorie_fonctionnelle FROM entity e WHERE e.id = p_entity_id
        )),
        'referencesOpentheso', COALESCE((
            SELECT jsonb_agg(
                jsonb_build_object(
                    'id', r.id,
                    'code', r.code,
                    'valeur', r.valeur,
                    'url', r.url,
                    'conceptId', r.concept_id,
                    'thesaurusId', r.thesaurus_id,
                    'collectionId', r.collection_id
                )
                ORDER BY r.code, r.id
            )
            FROM "reference-opentheso" r
            WHERE r.entity_id = p_entity_id
        ), '[]'::jsonb),
        'descriptionDetail', (
            SELECT jsonb_build_object(
                'id', dd.id,
                'decors', dd.decors,
                'marques', dd.marques,
                'metrologie', dd.metrologie
            )
            FROM description_detail dd
            WHERE dd.entity_id = p_entity_id
        ),
        'descriptionPate', (
            SELECT jsonb_build_object('id', dp.id, 'description', dp.description)
            FROM description_pate dp
            WHERE dp.entity_id = p_entity_id
        ),
        'descriptionMonnaie', (
            SELECT jsonb_build_object(
                'id', dm.id,
                'droit', dm.droit,
                'legendeDroit', dm.legende_droit,
                'revers', dm.revers,
                'legendeRevers', dm.legende_revers
            )
            FROM description_monnaie dm
            WHERE dm.entity_id = p_entity_id
        ),
        'caracteristiquePhysique', (
            SELECT jsonb_build_object(
                'id', cp.id,
                'metrologie', fn_ref_opentheso_to_json(cp.metrologie_id),
                'materiaux', fn_ref_opentheso_to_json(cp.materiaux_id),
                'forme', fn_ref_opentheso_to_json(cp.forme_id),
                'dimensions', fn_ref_opentheso_to_json(cp.dimensions_id),
                'technique', fn_ref_opentheso_to_json(cp.technique_id)
            )
            FROM caracteristique_physique cp
            WHERE cp.entity_id = p_entity_id
        ),
        'caracteristiquePhysiqueMonnaie', (
            SELECT jsonb_build_object(
                'id', cpm.id,
                'metrologie', cpm.metrologie,
                'materiaux', fn_ref_opentheso_to_json(cpm.materiau_id),
                'denomination', fn_ref_opentheso_to_json(cpm.denomination_id),
                'valeur', fn_ref_opentheso_to_json(cpm.valeur_id),
                'technique', fn_ref_opentheso_to_json(cpm.technique_id)
            )
            FROM caracteristique_physique_monnaie cpm
            WHERE cpm.entity_id = p_entity_id
        ),
        'auteursScientifiques', COALESCE((
            SELECT jsonb_agg(
                jsonb_build_object(
                    'id', a.id,
                    'nom', a.nom,
                    'prenom', a.prenom,
                    'active', a.active
                )
                ORDER BY a.nom, a.prenom, a.id
            )
            FROM entity_auteur_scientifique eas
            JOIN auteur_scientifique a ON a.id = eas.auteur_scientifique_id
            WHERE eas.entity_id = p_entity_id
        ), '[]'::jsonb),
        'commentaires', COALESCE((
            SELECT jsonb_agg(
                jsonb_build_object(
                    'id', c.id,
                    'contenu', c.contenu,
                    'dateCreation', to_jsonb(c.date_creation)
                )
                ORDER BY c.date_creation, c.id
            )
            FROM commentaire c
            WHERE c.entity_id = p_entity_id
        ), '[]'::jsonb)
    );
END;
$$;

COMMENT ON FUNCTION fn_entity_full_detail(BIGINT) IS
    'Retourne en JSON les données d''une entité. LIGHT (COLLECTION/REFERENTIEL/CATEGORIE) ou FULL (GROUPE/SERIE/TYPE).';
