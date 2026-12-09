package fr.cnrs.opentypo.application.service;

import fr.cnrs.opentypo.application.dto.ReferenceOpenthesoEnum;
import fr.cnrs.opentypo.common.constant.EntityConstants;
import fr.cnrs.opentypo.domain.entity.CaracteristiquePhysique;
import fr.cnrs.opentypo.domain.entity.CaracteristiquePhysiqueMonnaie;
import fr.cnrs.opentypo.domain.entity.Commentaire;
import fr.cnrs.opentypo.domain.entity.Description;
import fr.cnrs.opentypo.domain.entity.DescriptionDetail;
import fr.cnrs.opentypo.domain.entity.DescriptionMonnaie;
import fr.cnrs.opentypo.domain.entity.DescriptionPate;
import fr.cnrs.opentypo.domain.entity.Entity;
import fr.cnrs.opentypo.domain.entity.EntityMetadata;
import fr.cnrs.opentypo.domain.entity.EntityRelation;
import fr.cnrs.opentypo.domain.entity.EntityType;
import fr.cnrs.opentypo.domain.entity.ExternalAlignment;
import fr.cnrs.opentypo.domain.entity.InternalAlignment;
import fr.cnrs.opentypo.domain.entity.Label;
import fr.cnrs.opentypo.domain.entity.ReferenceOpentheso;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRelationRepository;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import fr.cnrs.opentypo.infrastructure.persistence.EntityTypeRepository;
import fr.cnrs.opentypo.infrastructure.persistence.ExternalAlignmentRepository;
import fr.cnrs.opentypo.infrastructure.persistence.InternalAlignmentRepository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;


@Slf4j
@Service
@Transactional
public class TypeService implements Serializable {

    @Autowired
    private EntityRelationRepository entityRelationRepository;

    @Autowired
    private EntityRepository entityRepository;

    @Autowired
    private EntityTypeRepository entityTypeRepository;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private GroupService groupService;

    @Autowired
    private SerieService serieService;

    @Autowired
    private InternalAlignmentRepository internalAlignmentRepository;

    @Autowired
    private ExternalAlignmentRepository externalAlignmentRepository;


    /**
     * Charge les types rattachés au groupe sélectionné, ordonnés par display_order puis par code.
     * Ordre par défaut : alphabétique croissant quand display_order est null.
     */
    public List<Entity> loadGroupTypes(Entity selectedGroup) {
        return loadTypesOrdered(selectedGroup, EntityConstants.ENTITY_TYPE_TYPE);
    }

    /**
     * Charge les types rattachés à la série sélectionnée, ordonnés par display_order puis par code.
     * Ordre par défaut : alphabétique croissant quand display_order est null.
     */
    public List<Entity> loadSerieTypes(Entity selectedSerie) {
        return loadTypesOrdered(selectedSerie, EntityConstants.ENTITY_TYPE_TYPE);
    }

    private List<Entity> loadTypesOrdered(Entity parent, String typeCode) {
        if (parent == null || parent.getId() == null || typeCode == null) {
            return new ArrayList<>();
        }
        // Précharge type / metadata / labels (évite listes vides / proxies non initialisés en vue).
        List<Entity> children = entityRelationRepository.findChildrenByParentAndTypeOrdered(parent, typeCode);
        return children != null ? new ArrayList<>(children) : new ArrayList<>();
    }

    /**
     * Vérifie si le parent (groupe ou série) a des types avec un ordre personnalisé.
     */
    public boolean hasCustomTypesOrder(Entity parent) {
        if (parent == null || parent.getId() == null) return false;
        return entityRelationRepository.hasCustomOrderForChildren(parent.getId(), EntityConstants.ENTITY_TYPE_TYPE);
    }

    /**
     * Met à jour l'ordre d'affichage des types pour un parent donné.
     * @param parentId ID du parent (série ou groupe)
     * @param orderedChildIds Liste des IDs des types dans l'ordre souhaité
     */
    public void updateTypesDisplayOrder(Long parentId, List<Long> orderedChildIds) {
        if (parentId == null || orderedChildIds == null || orderedChildIds.isEmpty()) return;
        for (int i = 0; i < orderedChildIds.size(); i++) {
            final int order = i;
            Long childId = orderedChildIds.get(i);
            entityRelationRepository.findByParentIdAndChildId(parentId, childId)
                    .ifPresent(rel -> rel.setDisplayOrder(order));
        }
    }

    /**
     * Retourne la liste des groupes et séries pouvant être parents d'un type (même référentiel).
     */
    public List<Entity> getPossibleParentsForType(Entity type) {
        if (type == null) return new ArrayList<>();
        Entity reference = findReferenceAncestor(type);
        return getPossibleParentsForReference(reference);
    }

    /**
     * Retourne la liste des groupes et séries pouvant être parents d'un type pour un référentiel donné.
     */
    public List<Entity> getPossibleParentsForReference(Entity reference) {
        if (reference == null) return new ArrayList<>();
        List<Entity> result = new ArrayList<>();
        List<Entity> categories = categoryService.loadCategoriesByReference(reference);
        for (Entity category : categories) {
            List<Entity> groups = groupService.loadCategoryGroups(category);
            for (Entity group : groups) {
                result.add(group);
                List<Entity> series = serieService.loadGroupSeries(group);
                result.addAll(series);
            }
        }
        return result;
    }

    /** Retourne le référentiel ancêtre d'une entité (pour vérification des permissions). */
    public Entity findReferenceAncestor(Entity entity) {
        if (entity == null) return null;
        Entity current = entity;
        while (current != null) {
            if (current.getEntityType() != null
                    && EntityConstants.ENTITY_TYPE_REFERENCE.equals(current.getEntityType().getCode())) {
                return current;
            }
            List<Entity> parents = entityRelationRepository.findParentsByChild(current);
            if (parents == null || parents.isEmpty()) break;
            current = parents.get(0);
        }
        return null;
    }

    /**
     * Duplique un type : nouveau code, parent choisi, toutes les données copiées sauf les images.
     *
     * @param source Type source à dupliquer
     * @param newCode Nouveau code pour le type dupliqué
     * @param parent Parent (groupe ou série) auquel rattacher le nouveau type
     * @return Le type dupliqué créé
     */
    public Entity duplicateType(Entity source, String newCode, Entity parent) {
        if (source == null || newCode == null || newCode.isBlank() || parent == null) {
            throw new IllegalArgumentException("Paramètres invalides pour la duplication");
        }
        if (source.getEntityType() == null || !EntityConstants.ENTITY_TYPE_TYPE.equals(source.getEntityType().getCode())) {
            throw new IllegalArgumentException("Seuls les types peuvent être dupliqués");
        }

        Entity sourceLoaded = entityRepository.findById(source.getId())
                .orElseThrow(() -> new IllegalArgumentException("Type source introuvable"));
        initializeSourceForDuplication(sourceLoaded);
        source = sourceLoaded;

        EntityType typeEntityType = entityTypeRepository.findByCode(EntityConstants.ENTITY_TYPE_TYPE)
                .orElseThrow(() -> new IllegalStateException("Le type d'entité 'TYPE' n'existe pas."));

        Entity duplicate = new Entity();
        duplicate.setCode(newCode.trim());
        duplicate.setEntityType(typeEntityType);
        duplicate.setStatut(source.getStatut());
        duplicate.setCreateDate(LocalDateTime.now());
        duplicate.setCreateBy(source.getCreateBy());
        if (source.getPeriodes() != null) {
            for (ReferenceOpentheso srcPer : source.getPeriodes()) {
                duplicate.getPeriodes().add(ReferenceOpentheso.builder()
                        .code(ReferenceOpenthesoEnum.PERIODE.name())
                        .valeur(srcPer.getValeur())
                        .url(srcPer.getUrl())
                        .conceptId(srcPer.getConceptId())
                        .thesaurusId(srcPer.getThesaurusId())
                        .collectionId(srcPer.getCollectionId())
                        .entity(duplicate)
                        .build());
            }
        }
        if (source.getProductions() != null) {
            for (ReferenceOpentheso srcProd : source.getProductions()) {
                duplicate.getProductions().add(ReferenceOpentheso.builder()
                        .code(ReferenceOpenthesoEnum.PRODUCTION.name())
                        .valeur(srcProd.getValeur())
                        .url(srcProd.getUrl())
                        .conceptId(srcProd.getConceptId())
                        .thesaurusId(srcProd.getThesaurusId())
                        .collectionId(srcProd.getCollectionId())
                        .entity(duplicate)
                        .build());
            }
        }
        if (source.getAiresCirculation() != null) {
            for (ReferenceOpentheso srcAire : source.getAiresCirculation()) {
                duplicate.getAiresCirculation().add(ReferenceOpentheso.builder()
                        .code(ReferenceOpenthesoEnum.AIRE_CIRCULATION.name())
                        .valeur(srcAire.getValeur())
                        .url(srcAire.getUrl())
                        .conceptId(srcAire.getConceptId())
                        .thesaurusId(srcAire.getThesaurusId())
                        .collectionId(srcAire.getCollectionId())
                        .entity(duplicate)
                        .build());
            }
        }
        if (source.getCategoriesFonctionnelles() != null) {
            for (ReferenceOpentheso srcCat : source.getCategoriesFonctionnelles()) {
                if (srcCat == null) {
                    continue;
                }
                duplicate.getCategoriesFonctionnelles().add(ReferenceOpentheso.builder()
                        .code(ReferenceOpenthesoEnum.CATEGORIE_FONCTIONNELLE.name())
                        .valeur(srcCat.getValeur())
                        .url(srcCat.getUrl())
                        .conceptId(srcCat.getConceptId())
                        .thesaurusId(srcCat.getThesaurusId())
                        .collectionId(srcCat.getCollectionId())
                        .entity(duplicate)
                        .build());
            }
        }
        duplicate.setAuteurs(source.getAuteurs() != null ? new ArrayList<>(source.getAuteurs()) : new ArrayList<>());
        duplicate.setAuteursScientifiques(
                source.getAuteursScientifiques() != null
                        ? new ArrayList<>(source.getAuteursScientifiques())
                        : new ArrayList<>());
        duplicate.setImages(new ArrayList<>()); // Pas d'images

        // Métadonnées (sauf code déjà défini)
        EntityMetadata srcMeta = source.getMetadata();
        if (srcMeta != null) {
            EntityMetadata newMeta = new EntityMetadata();
            newMeta.setEntity(duplicate);
            newMeta.setCode(newCode.trim());
            newMeta.setCommentaireDatation(srcMeta.getCommentaireDatation());
            newMeta.setBibliographie(srcMeta.getBibliographie());
            newMeta.setZoteroItemKeys(srcMeta.getZoteroItemKeys());
            newMeta.setRereferenceBibliographique(srcMeta.getRereferenceBibliographique());
            newMeta.setAlignementExterne(srcMeta.getAlignementExterne());
            newMeta.setReference(srcMeta.getReference());
            newMeta.setTypologieScientifique(srcMeta.getTypologieScientifique());
            newMeta.setIdentifiantPerenne(srcMeta.getIdentifiantPerenne());
            newMeta.setAncienneVersion(srcMeta.getAncienneVersion());
            newMeta.setTpq(srcMeta.getTpq());
            newMeta.setTaq(srcMeta.getTaq());
            newMeta.setRelationExterne(srcMeta.getRelationExterne());
            newMeta.setRelationImitation(srcMeta.getRelationImitation());
            newMeta.setDenominationInstrumentum(srcMeta.getDenominationInstrumentum());
            newMeta.setAteliers(srcMeta.getAteliers());
            newMeta.setAttestations(srcMeta.getAttestations());
            newMeta.setCorpusLies(srcMeta.getCorpusLies());
            newMeta.setSitesArcheologiques(srcMeta.getSitesArcheologiques());
            newMeta.setCorpusExterne(srcMeta.getCorpusExterne());
            newMeta.setCommentaire(srcMeta.getCommentaire());
            newMeta.setInterne(srcMeta.getInterne());
            duplicate.setMetadata(newMeta);
        }

        if (source.getAppellationsUsuelles() != null) {
            for (ReferenceOpentheso srcApp : source.getAppellationsUsuelles()) {
                duplicate.getAppellationsUsuelles().add(ReferenceOpentheso.builder()
                        .code(ReferenceOpenthesoEnum.APPELLATION_USUELLE.name())
                        .valeur(srcApp.getValeur())
                        .url(srcApp.getUrl())
                        .conceptId(srcApp.getConceptId())
                        .thesaurusId(srcApp.getThesaurusId())
                        .collectionId(srcApp.getCollectionId())
                        .entity(duplicate)
                        .build());
            }
        }
        if (source.getFonctionsUsage() != null) {
            for (ReferenceOpentheso src : source.getFonctionsUsage()) {
                duplicate.getFonctionsUsage().add(ReferenceOpentheso.builder()
                        .code(ReferenceOpenthesoEnum.FONCTION_USAGE.name())
                        .valeur(src.getValeur()).url(src.getUrl()).conceptId(src.getConceptId())
                        .thesaurusId(src.getThesaurusId()).collectionId(src.getCollectionId())
                        .entity(duplicate).build());
            }
        }
        if (source.getFabricationsFaconnage() != null) {
            for (ReferenceOpentheso src : source.getFabricationsFaconnage()) {
                duplicate.getFabricationsFaconnage().add(ReferenceOpentheso.builder()
                        .code(ReferenceOpenthesoEnum.FABRICATION_FACONNAGE.name())
                        .valeur(src.getValeur()).url(src.getUrl()).conceptId(src.getConceptId())
                        .thesaurusId(src.getThesaurusId()).collectionId(src.getCollectionId())
                        .entity(duplicate).build());
            }
        }
        if (source.getCouleursPate() != null) {
            for (ReferenceOpentheso src : source.getCouleursPate()) {
                duplicate.getCouleursPate().add(ReferenceOpentheso.builder()
                        .code(ReferenceOpenthesoEnum.COULEUR_PATE.name())
                        .valeur(src.getValeur()).url(src.getUrl()).conceptId(src.getConceptId())
                        .thesaurusId(src.getThesaurusId()).collectionId(src.getCollectionId())
                        .entity(duplicate).build());
            }
        }
        if (source.getNaturesPate() != null) {
            for (ReferenceOpentheso src : source.getNaturesPate()) {
                duplicate.getNaturesPate().add(ReferenceOpentheso.builder()
                        .code(ReferenceOpenthesoEnum.NATURE_PATE.name())
                        .valeur(src.getValeur()).url(src.getUrl()).conceptId(src.getConceptId())
                        .thesaurusId(src.getThesaurusId()).collectionId(src.getCollectionId())
                        .entity(duplicate).build());
            }
        }
        if (source.getInclusionsPate() != null) {
            for (ReferenceOpentheso src : source.getInclusionsPate()) {
                duplicate.getInclusionsPate().add(ReferenceOpentheso.builder()
                        .code(ReferenceOpenthesoEnum.INCLUSIONS.name())
                        .valeur(src.getValeur()).url(src.getUrl()).conceptId(src.getConceptId())
                        .thesaurusId(src.getThesaurusId()).collectionId(src.getCollectionId())
                        .entity(duplicate).build());
            }
        }
        if (source.getCuissonsPostCuisson() != null) {
            for (ReferenceOpentheso src : source.getCuissonsPostCuisson()) {
                duplicate.getCuissonsPostCuisson().add(ReferenceOpentheso.builder()
                        .code(ReferenceOpenthesoEnum.CUISSON_POST_CUISSON.name())
                        .valeur(src.getValeur()).url(src.getUrl()).conceptId(src.getConceptId())
                        .thesaurusId(src.getThesaurusId()).collectionId(src.getCollectionId())
                        .entity(duplicate).build());
            }
        }

        // Labels
        if (source.getLabels() != null && !source.getLabels().isEmpty()) {
            List<Label> newLabels = new ArrayList<>();
            for (Label srcLabel : source.getLabels()) {
                Label nl = new Label();
                nl.setNom(srcLabel.getNom());
                nl.setEntity(duplicate);
                nl.setLangue(srcLabel.getLangue());
                newLabels.add(nl);
            }
            duplicate.setLabels(newLabels);
        }

        // Descriptions
        if (source.getDescriptions() != null && !source.getDescriptions().isEmpty()) {
            List<Description> newDescs = new ArrayList<>();
            for (Description srcDesc : source.getDescriptions()) {
                Description nd = new Description();
                nd.setValeur(srcDesc.getValeur());
                nd.setEntity(duplicate);
                nd.setLangue(srcDesc.getLangue());
                newDescs.add(nd);
            }
            duplicate.setDescriptions(newDescs);
        }

        // Commentaires
        if (source.getCommentaires() != null && !source.getCommentaires().isEmpty()) {
            List<Commentaire> newComms = new ArrayList<>();
            for (Commentaire srcComm : source.getCommentaires()) {
                Commentaire nc = new Commentaire();
                nc.setEntity(duplicate);
                nc.setContenu(srcComm.getContenu());
                nc.setUtilisateur(srcComm.getUtilisateur());
                nc.setDateCreation(LocalDateTime.now());
                newComms.add(nc);
            }
            duplicate.setCommentaires(newComms);
        }

        // DescriptionDetail
        DescriptionDetail srcDD = source.getDescriptionDetail();
        if (srcDD != null) {
            DescriptionDetail newDD = new DescriptionDetail();
            newDD.setEntity(duplicate);
            newDD.setDecors(srcDD.getDecors());
            newDD.setMarques(srcDD.getMarques());
            newDD.setMetrologie(srcDD.getMetrologie());
            duplicate.setDescriptionDetail(newDD);
        }

        // CaracteristiquePhysique
        CaracteristiquePhysique srcCP = source.getCaracteristiquePhysique();
        if (srcCP != null) {
            CaracteristiquePhysique newCP = new CaracteristiquePhysique();
            newCP.setEntity(duplicate);
            newCP.setMetrologie(srcCP.getMetrologie());
            newCP.setMateriaux(srcCP.getMateriaux());
            newCP.setForme(srcCP.getForme());
            newCP.setDimensions(srcCP.getDimensions());
            newCP.setTechnique(srcCP.getTechnique());
            duplicate.setCaracteristiquePhysique(newCP);
        }

        // DescriptionPate
        DescriptionPate srcDP = source.getDescriptionPate();
        if (srcDP != null) {
            DescriptionPate newDP = new DescriptionPate();
            newDP.setEntity(duplicate);
            newDP.setDescription(srcDP.getDescription());
            duplicate.setDescriptionPate(newDP);
        }

        // DescriptionMonnaie
        DescriptionMonnaie srcDM = source.getDescriptionMonnaie();
        if (srcDM != null) {
            DescriptionMonnaie newDM = new DescriptionMonnaie();
            newDM.setEntity(duplicate);
            newDM.setDroit(srcDM.getDroit());
            newDM.setLegendeDroit(srcDM.getLegendeDroit());
            newDM.setRevers(srcDM.getRevers());
            newDM.setLegendeRevers(srcDM.getLegendeRevers());
            duplicate.setDescriptionMonnaie(newDM);
        }

        // CaracteristiquePhysiqueMonnaie
        CaracteristiquePhysiqueMonnaie srcCPM = source.getCaracteristiquePhysiqueMonnaie();
        if (srcCPM != null) {
            CaracteristiquePhysiqueMonnaie newCPM = new CaracteristiquePhysiqueMonnaie();
            newCPM.setEntity(duplicate);
            newCPM.setMateriaux(srcCPM.getMateriaux());
            newCPM.setDenomination(srcCPM.getDenomination());
            newCPM.setMetrologie(srcCPM.getMetrologie());
            newCPM.setValeur(srcCPM.getValeur());
            newCPM.setTechnique(srcCPM.getTechnique());
            duplicate.setCaracteristiquePhysiqueMonnaie(newCPM);
        }

        Entity saved = entityRepository.save(duplicate);

        copyAlignmentsFromSource(source, saved);

        if (!entityRelationRepository.existsByParentAndChild(parent.getId(), saved.getId())) {
            EntityRelation relation = new EntityRelation();
            relation.setParent(parent);
            relation.setChild(saved);
            entityRelationRepository.save(relation);
        }

        return saved;
    }

    private void initializeSourceForDuplication(Entity source) {
        if (source.getPeriodes() != null) {
            source.getPeriodes().size();
        }
        if (source.getProductions() != null) {
            source.getProductions().size();
        }
        if (source.getAiresCirculation() != null) {
            source.getAiresCirculation().size();
        }
        if (source.getAppellationsUsuelles() != null) {
            source.getAppellationsUsuelles().size();
        }
        if (source.getFonctionsUsage() != null) {
            source.getFonctionsUsage().size();
        }
        if (source.getFabricationsFaconnage() != null) {
            source.getFabricationsFaconnage().size();
        }
        if (source.getCouleursPate() != null) {
            source.getCouleursPate().size();
        }
        if (source.getNaturesPate() != null) {
            source.getNaturesPate().size();
        }
        if (source.getInclusionsPate() != null) {
            source.getInclusionsPate().size();
        }
        if (source.getCuissonsPostCuisson() != null) {
            source.getCuissonsPostCuisson().size();
        }
        if (source.getLabels() != null) {
            source.getLabels().size();
        }
        if (source.getDescriptions() != null) {
            source.getDescriptions().size();
        }
        if (source.getCommentaires() != null) {
            source.getCommentaires().size();
        }
        if (source.getAuteurs() != null) {
            source.getAuteurs().size();
        }
        if (source.getAuteursScientifiques() != null) {
            source.getAuteursScientifiques().size();
        }
        if (source.getMetadata() != null) {
            source.getMetadata().getCode();
        }
    }

    private void copyAlignmentsFromSource(Entity source, Entity duplicate) {
        if (source == null || duplicate == null || source.getId() == null || duplicate.getId() == null) {
            return;
        }
        if (externalAlignmentRepository != null) {
            List<ExternalAlignment> externalAlignments =
                    externalAlignmentRepository.findBySourceType_IdOrderByIdAsc(source.getId());
            for (ExternalAlignment src : externalAlignments) {
                if (src == null) {
                    continue;
                }
                ExternalAlignment copy = new ExternalAlignment();
                copy.setSourceType(duplicate);
                copy.setLabel(src.getLabel());
                copy.setUrl(src.getUrl());
                copy.setMatchType(src.getMatchType());
                externalAlignmentRepository.save(copy);
            }
        }
        if (internalAlignmentRepository == null) {
            return;
        }
        List<InternalAlignment> asSource =
                internalAlignmentRepository.findBySourceTypeIdWithTarget(source.getId());
        for (InternalAlignment src : asSource) {
            if (src == null || src.getTargetType() == null || src.getTargetType().getId() == null) {
                continue;
            }
            saveInternalAlignmentPair(duplicate, src.getTargetType(), src.getMatchType());
        }
        List<InternalAlignment> asTarget =
                internalAlignmentRepository.findByTargetTypeIdWithSource(source.getId());
        for (InternalAlignment src : asTarget) {
            if (src == null || src.getSourceType() == null || src.getSourceType().getId() == null) {
                continue;
            }
            saveInternalAlignmentPair(src.getSourceType(), duplicate, src.getMatchType());
        }
    }

    private void saveInternalAlignmentPair(Entity sourceType, Entity targetType, String matchType) {
        if (sourceType == null || targetType == null
                || sourceType.getId() == null || targetType.getId() == null
                || sourceType.getId().equals(targetType.getId())) {
            return;
        }
        String normalizedMatchType = "CloseMatch".equals(matchType) ? "CloseMatch" : "ExactMatch";
        InternalAlignment.InternalAlignmentId directId =
                new InternalAlignment.InternalAlignmentId(sourceType.getId(), targetType.getId());
        if (!internalAlignmentRepository.existsById(directId)) {
            InternalAlignment direct = new InternalAlignment();
            direct.setId(directId);
            direct.setSourceType(sourceType);
            direct.setTargetType(targetType);
            direct.setMatchType(normalizedMatchType);
            internalAlignmentRepository.save(direct);
        }
        InternalAlignment.InternalAlignmentId reverseId =
                new InternalAlignment.InternalAlignmentId(targetType.getId(), sourceType.getId());
        if (!internalAlignmentRepository.existsById(reverseId)) {
            InternalAlignment reverse = new InternalAlignment();
            reverse.setId(reverseId);
            reverse.setSourceType(targetType);
            reverse.setTargetType(sourceType);
            reverse.setMatchType(normalizedMatchType);
            internalAlignmentRepository.save(reverse);
        }
    }

    /**
     * Change le parent d'un type : supprime l'ancienne relation et crée la nouvelle.
     */
    public void changeTypeParent(Entity type, Entity newParent) {
        if (type == null || newParent == null) return;
        List<Entity> oldParents = entityRelationRepository.findParentsByChild(type);
        for (Entity oldParent : oldParents) {
            entityRelationRepository.findByParentIdAndChildId(oldParent.getId(), type.getId())
                    .ifPresent(entityRelationRepository::delete);
        }
        if (!entityRelationRepository.existsByParentAndChild(newParent.getId(), type.getId())) {
            EntityRelation relation = new EntityRelation();
            relation.setParent(newParent);
            relation.setChild(type);
            entityRelationRepository.save(relation);
        }
    }
}
