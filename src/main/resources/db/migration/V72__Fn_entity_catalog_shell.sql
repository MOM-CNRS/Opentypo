-- Fiche « shell » : identité + libellés + descriptions + images (sans rubriques typologiques lourdes).
CREATE OR REPLACE FUNCTION fn_entity_shell_detail(p_entity_id BIGINT)
RETURNS JSONB
LANGUAGE sql
STABLE
AS $$
    SELECT jsonb_build_object(
        'detailLevel', 'SHELL',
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
                'corpusLies', em.corpus_lies,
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
        'categorieFonctionnelle', NULL::jsonb,
        'referencesOpentheso', '[]'::jsonb,
        'descriptionDetail', NULL::jsonb,
        'descriptionPate', NULL::jsonb,
        'descriptionMonnaie', NULL::jsonb,
        'caracteristiquePhysique', NULL::jsonb,
        'caracteristiquePhysiqueMonnaie', NULL::jsonb,
        'auteursScientifiques', '[]'::jsonb,
        'commentaires', '[]'::jsonb
    )
    FROM entity e
    JOIN entity_type et ON et.id = e.entity_type_id
    WHERE e.id = p_entity_id;
$$;

-- Navigation catalogue rapide : shell + fil d'Ariane (sans enfants ni rubriques FULL).
CREATE OR REPLACE FUNCTION fn_entity_catalog_shell(p_entity_id BIGINT)
RETURNS JSONB
LANGUAGE sql
STABLE
AS $$
    SELECT jsonb_build_object(
        'entity', fn_entity_shell_detail(p_entity_id),
        'ancestors', fn_entity_ancestors_for_catalog(p_entity_id),
        'children', '[]'::jsonb
    );
$$;

COMMENT ON FUNCTION fn_entity_catalog_shell(BIGINT) IS
    'Charge identité + fil d''Ariane pour affichage immédiat (GROUPE/SERIE/TYPE). Rubriques FULL en second temps.';
