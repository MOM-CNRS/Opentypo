package fr.cnrs.opentypo.presentation.bean;

import fr.cnrs.opentypo.application.dto.ReferenceOpenthesoEnum;
import fr.cnrs.opentypo.application.dto.pactols.*;
import fr.cnrs.opentypo.application.service.CollectionService;
import fr.cnrs.opentypo.application.service.GroupService;
import fr.cnrs.opentypo.application.service.PactolsService;
import fr.cnrs.opentypo.domain.entity.Entity;
import fr.cnrs.opentypo.domain.entity.Parametrage;
import fr.cnrs.opentypo.domain.entity.ReferenceOpentheso;
import fr.cnrs.opentypo.domain.entity.CaracteristiquePhysique;
import fr.cnrs.opentypo.domain.entity.CaracteristiquePhysiqueMonnaie;
import fr.cnrs.opentypo.domain.entity.DescriptionPate;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import fr.cnrs.opentypo.infrastructure.persistence.ParametrageRepository;
import fr.cnrs.opentypo.infrastructure.persistence.ReferenceOpenthesoRepository;
import fr.cnrs.opentypo.presentation.bean.candidats.CandidatBean;
import fr.cnrs.opentypo.presentation.i18n.JsfMessages;

import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.primefaces.PrimeFaces;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Bean pour gérer la boîte de dialogue de recherche PACTOLS
 * Réutilisable et dynamique pour différents champs
 */
@Named("openThesoDialogBean")
@SessionScoped
@Getter
@Setter
@Slf4j
public class OpenThesoDialogBean implements Serializable {

    @Autowired
    private PactolsService pactolsService;

    @Autowired
    private ReferenceOpenthesoRepository referenceOpenthesoRepository;

    @Autowired
    private ParametrageRepository parametrageRepository;

    @Autowired
    private EntityRepository entityRepository;

    @Autowired
    private CollectionService collectionService;

    @Autowired
    @Lazy
    private CandidatBean candidatBeanForAutocomplete;

    @Autowired
    private GroupService groupService;

    @Autowired
    private ApplicationBean applicationBean;

    // État de la boîte de dialogue
    private String dialogWidgetVar;
    private String targetFieldId; // ID du champ cible où insérer la valeur
    private Consumer<String> onValidateCallback; // Callback appelé lors de la validation
    private ReferenceOpenthesoEnum referenceCode; // Code pour la référence (PRODUCTION, PERIODE, etc.)
    private Long entityId; // ID de l'entité à mettre à jour
    private ReferenceOpentheso createdReference; // Référence créée lors de la validation

    // Données du formulaire
    private String searchValue = "";
    private List<PactolsConcept> searchResults = new ArrayList<>();
    private PactolsConcept selectedConcept;
    /** Valeur saisie manuellement lorsque la recherche ne retourne aucun résultat (enregistrée dans reference-opentheso.valeur). */
    private String manualValue = "";
    /** Dernière requête saisie dans l'autocomplete Période (pour enregistrement en texte libre si aucun résultat). */
    private String lastPeriodeQuery = "";
    /** Dernière requête par type de thésaurus (pour enregistrement en texte libre si aucun résultat). */
    private final Map<String, String> lastQueryByType = new HashMap<>();
    private CandidatBean candidatBean;
    private Parametrage collectionParametrage;

    /**
     * Charge les thésaurus disponibles (appelé avant l'ouverture de la boîte de dialogue)
     * @param code Code de la référence à créer (PRODUCTION, PERIODE, etc.)
     * @param entityId ID de l'entité à mettre à jour
     */
    public void loadThesaurus(CandidatBean candidatBean, String code, Long entityId) {

        this.candidatBean = candidatBean;
        this.referenceCode = ReferenceOpenthesoEnum.fromString(code);
        this.entityId = entityId;
        
        // Recharger les thésaurus avec la langue sélectionnée
        Optional<Entity> groupeParent = groupService.findGroupByEntityId(entityId);
        if (groupeParent.isPresent()) {
            Optional<Parametrage> parametrage = parametrageRepository.findByEntityId(groupeParent.get().getId());
            if (parametrage.isEmpty()) {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("common.growl.warn"),
                                JsfMessages.format("opentheso.collectionNotConfigured", groupeParent.get().getCode())));
                return;
            }
            collectionParametrage = parametrage.get();
            // Réinitialiser l'état
            resetDialog();
        }
    }

    /**
     * Charge les thésaurus disponibles (appelé avant l'ouverture de la boîte de dialogue)
     * @param code Code de la référence à créer (PRODUCTION, PERIODE, etc.)
     */
    public void loadThesaurus(String code) {
        loadThesaurus(candidatBean, code, null);
    }

    /**
     * Charge les thésaurus disponibles (appelé avant l'ouverture de la boîte de dialogue)
     * Utilise "PRODUCTION" par défaut
     */
    public void loadThesaurus() {
        loadThesaurus(candidatBean, ReferenceOpenthesoEnum.PRODUCTION.name(), null);
    }

    /**
     * Initialise l'interface du dialog à l'ouverture
     */
    public void initializeDialog() {
        // Réinitialiser tous les champs
        resetDialog();
        
        // Mettre à jour l'interface
        PrimeFaces.current().ajax().update(":createCandidatForm:openThesoForm2");
    }

    /**
     * Ouvre la boîte de dialogue (les thésaurus doivent être déjà chargés)
     * @param widgetVar Widget var de la boîte de dialogue
     * @param fieldId ID du champ cible
     * @param callback Callback appelé lors de la validation
     */
    public void openDialog(String widgetVar, String fieldId, Consumer<String> callback) {
        this.dialogWidgetVar = widgetVar;
        this.targetFieldId = fieldId;
        this.onValidateCallback = callback;

        // Ouvrir la boîte de dialogue (les thésaurus sont déjà chargés)
        PrimeFaces.current().executeScript("setTimeout(function() { PF('" + widgetVar + "').show(); }, 100);");
    }

    /**
     * Réinitialise l'état de la boîte de dialogue
     */
    private void resetDialog() {
        searchValue = "";
        searchResults = new ArrayList<>();
        selectedConcept = null;
        manualValue = "";
        createdReference = null;
    }

    /**
     * Recherche les concepts
     */
    public void onConceptSearch() {
        if (collectionParametrage == null) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("common.growl.warn"),
                            JsfMessages.get("opentheso.thesaurusNotConfigured")));
            return;
        }

        if (collectionParametrage.getIdTheso() == null) {
            FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("common.growl.warn"),
                        JsfMessages.get("opentheso.warn.selectThesaurus")));
            return;
        }

        if (collectionParametrage.getIdGroupe() == null) {
            FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("common.growl.warn"),
                        JsfMessages.get("opentheso.warn.selectCollection")));
            return;
        }

        if (collectionParametrage.getIdLangue() == null) {
            FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("common.growl.warn"),
                        JsfMessages.get("opentheso.warn.selectLanguage")));
            return;
        }

        if (searchValue == null || searchValue.trim().isEmpty()) {
            FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("common.growl.warn"),
                        JsfMessages.get("opentheso.warn.searchTermRequired")));
            return;
        }
        
        searchResults = pactolsService.searchConcepts(collectionParametrage.getIdTheso(), searchValue.trim(),
                collectionParametrage.getIdLangue(),
                collectionParametrage.getIdGroupe());

        PrimeFaces.current().ajax().update(":openThesoForm:conceptsTable :growl");
    }

    /**
     * Méthode de complétion pour l'autocomplete Période.
     * Même logique que onConceptSearch - recherche dans le thésaurus Pactols.
     */
    public List<PactolsConcept> completePeriode(String query) {
        if (candidatBeanForAutocomplete == null
                || candidatBeanForAutocomplete.getCurrentEntity() == null
                || candidatBeanForAutocomplete.getCurrentEntity().getId() == null) {
            return new ArrayList<>();
        }
        ensurePeriodeThesaurusLoaded(candidatBeanForAutocomplete);
        if (collectionParametrage == null || collectionParametrage.getIdTheso() == null
                || collectionParametrage.getIdGroupe() == null || collectionParametrage.getIdLangue() == null) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, JsfMessages.get("opentheso.connection.title"),
                            JsfMessages.get("opentheso.connection.managerMustConfigureGroup")));
            PrimeFaces.current().ajax().update(":growl");
            return new ArrayList<>();
        }
        String term = (query != null && !query.trim().isEmpty()) ? query.trim() : "";
        if (term.isEmpty()) {
            lastPeriodeQuery = "";
            return new ArrayList<>();
        }
        lastPeriodeQuery = term;
        return pactolsService.searchConcepts(collectionParametrage.getIdTheso(), term,
                collectionParametrage.getIdLangue(), collectionParametrage.getIdGroupe());
    }

    /**
     * Recherche dans OpenTheso pour l'autocomplete (période, production, etc.).
     * Utilise le paramétrage du groupe si l'entité est un groupe/série/type, sinon celui de la référence
     * (pour référence et catégorie).
     */
    public List<PactolsConcept> searchInOpenTheso(String query) {
        if (applicationBean == null || applicationBean.getSelectedEntity() == null
                || applicationBean.getSelectedEntity().getId() == null) {
            return new ArrayList<>();
        }

        Entity selectedEntity = applicationBean.getSelectedEntity();
        Long parametrageEntityId = null;

        Optional<Entity> groupeOpt = groupService.findGroupByEntityId(selectedEntity.getId());
        if (groupeOpt.isPresent()) {
            parametrageEntityId = groupeOpt.get().getId();
        } else {
            Entity reference = applicationBean.getSelectedReference();
            if (reference != null && reference.getId() != null) {
                parametrageEntityId = reference.getId();
            }
        }

        if (parametrageEntityId == null) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, JsfMessages.get("opentheso.connection.title"),
                            JsfMessages.get("opentheso.connection.managerMustConfigure")));
            PrimeFaces.current().ajax().update(":growl");
            return new ArrayList<>();
        }

        Optional<Parametrage> parametrageOpt = parametrageRepository.findByEntityId(parametrageEntityId);
        if (parametrageOpt.isEmpty()) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, JsfMessages.get("opentheso.connection.title"),
                            JsfMessages.get("opentheso.connection.managerMustConfigure")));
            PrimeFaces.current().ajax().update(":growl");
            return new ArrayList<>();
        }

        Parametrage parametrage = parametrageOpt.get();
        if (parametrage.getIdTheso() == null || parametrage.getIdTheso().isBlank()
                || parametrage.getIdLangue() == null || parametrage.getIdLangue().isBlank()
                || parametrage.getIdGroupe() == null || parametrage.getIdGroupe().isBlank()) {
            return new ArrayList<>();
        }

        String term = (query != null && !query.trim().isEmpty()) ? query.trim() : "";
        if (term.isEmpty()) {
            return new ArrayList<>();
        }

        try {
            return pactolsService.searchConcepts(parametrage.getIdTheso(), term,
                    parametrage.getIdLangue(), parametrage.getIdGroupe());
        } catch (Exception e) {
            log.warn("searchInOpenTheso failed for query [{}]: {}", term, e.getMessage());
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("opentheso.search.title"),
                            JsfMessages.get("opentheso.search.failedFreeEntry")));
            PrimeFaces.current().ajax().update(":growl");
            return new ArrayList<>();
        }
    }

    private void ensurePeriodeThesaurusLoaded(CandidatBean cb) {
        ensureThesaurusLoaded(cb, ReferenceOpenthesoEnum.PERIODE);
    }

    /**
     * Charge le thésaurus pour un type donné si pas déjà chargé pour cette entité.
     */
    private void ensureThesaurusLoaded(CandidatBean cb, ReferenceOpenthesoEnum type) {
        if (collectionParametrage != null && referenceCode == type && entityId != null
                && cb.getCurrentEntity() != null && cb.getCurrentEntity().getId() != null
                && entityId.equals(cb.getCurrentEntity().getId())) {
            return;
        }
        Long eid = (cb.getCurrentEntity() != null && cb.getCurrentEntity().getId() != null)
                ? cb.getCurrentEntity().getId() : null;
        loadThesaurus(cb, type.name(), eid);
    }

    /**
     * Méthode de complétion générique pour un type de thésaurus.
     */
    private List<PactolsConcept> completeThesaurus(ReferenceOpenthesoEnum type, String query) {
        CandidatBean cb = candidatBeanForAutocomplete;
        if (cb == null || cb.getCurrentEntity() == null || cb.getCurrentEntity().getId() == null) {
            return new ArrayList<>();
        }
        ensureThesaurusLoaded(cb, type);
        if (collectionParametrage == null || collectionParametrage.getIdTheso() == null
                || collectionParametrage.getIdGroupe() == null || collectionParametrage.getIdLangue() == null) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, JsfMessages.get("opentheso.connection.title"),
                            JsfMessages.get("opentheso.connection.managerMustConfigureGroup")));
            PrimeFaces.current().ajax().update(":growl");
            return new ArrayList<>();
        }
        String term = (query != null && !query.trim().isEmpty()) ? query.trim() : "";
        if (term.isEmpty()) {
            lastQueryByType.put(type.name(), "");
            return new ArrayList<>();
        }
        lastQueryByType.put(type.name(), term);
        try {
            return pactolsService.searchConcepts(collectionParametrage.getIdTheso(), term,
                    collectionParametrage.getIdLangue(), collectionParametrage.getIdGroupe());
        } catch (Exception e) {
            log.warn("completeThesaurus {} failed for [{}]: {}", type, term, e.getMessage());
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("opentheso.search.title"),
                            JsfMessages.get("opentheso.search.failedFreeValue")));
            PrimeFaces.current().ajax().update(":growl");
            return new ArrayList<>();
        }
    }

    public List<PactolsConcept> completeProduction(String query) { return completeThesaurus(ReferenceOpenthesoEnum.PRODUCTION, query); }
    public List<PactolsConcept> completeAireCirculation(String query) { return completeThesaurus(ReferenceOpenthesoEnum.AIRE_CIRCULATION, query); }
    public List<PactolsConcept> completeFonctionUsage(String query) { return completeThesaurus(ReferenceOpenthesoEnum.FONCTION_USAGE, query); }
    public List<PactolsConcept> completeMetrologie(String query) { return completeThesaurus(ReferenceOpenthesoEnum.METROLOGIE, query); }
    public List<PactolsConcept> completeFabricationFaconnage(String query) { return completeThesaurus(ReferenceOpenthesoEnum.FABRICATION_FACONNAGE, query); }
    public List<PactolsConcept> completeCouleurPate(String query) { return completeThesaurus(ReferenceOpenthesoEnum.COULEUR_PATE, query); }
    public List<PactolsConcept> completeNaturePate(String query) { return completeThesaurus(ReferenceOpenthesoEnum.NATURE_PATE, query); }
    public List<PactolsConcept> completeInclusions(String query) { return completeThesaurus(ReferenceOpenthesoEnum.INCLUSIONS, query); }
    public List<PactolsConcept> completeCuissonPostCuisson(String query) { return completeThesaurus(ReferenceOpenthesoEnum.CUISSON_POST_CUISSON, query); }
    public List<PactolsConcept> completeMateriaux(String query) { return completeThesaurus(ReferenceOpenthesoEnum.MATERIAUX, query); }
    public List<PactolsConcept> completeDenomination(String query) { return completeThesaurus(ReferenceOpenthesoEnum.DENOMINATION, query); }
    public List<PactolsConcept> completeValeur(String query) { return completeThesaurus(ReferenceOpenthesoEnum.VALEUR, query); }
    public List<PactolsConcept> completeTechnique(String query) { return completeThesaurus(ReferenceOpenthesoEnum.TECHNIQUE, query); }
    public List<PactolsConcept> completeFabrication(String query) { return completeThesaurus(ReferenceOpenthesoEnum.FABRICATION, query); }

    /** Retourne la dernière requête saisie pour un type (pour enregistrement en texte libre). */
    public String getLastQueryFor(String typeCode) {
        return lastQueryByType.getOrDefault(typeCode != null ? typeCode : "", "");
    }

    public String getEmptyMessageFor(String typeCode) {
        return isOpenThesoParametrageMissing()
                ? JsfMessages.get("opentheso.empty.notConfigured")
                : JsfMessages.get("opentheso.empty.noResults");
    }

    /**
     * Indique si le paramétrage OpenTheso est manquant pour le groupe de l'entité en cours.
     * Utilisé pour afficher un message d'information dans le champ Période.
     */
    public boolean isOpenThesoParametrageMissing() {
        CandidatBean cb = candidatBeanForAutocomplete;
        if (cb == null || cb.getCurrentEntity() == null || cb.getCurrentEntity().getId() == null) {
            return false;
        }
        Optional<Entity> groupeOpt = groupService.findGroupByEntityId(cb.getCurrentEntity().getId());
        if (groupeOpt.isEmpty()) {
            return false;
        }
        Optional<Parametrage> pOpt = parametrageRepository.findByEntityId(groupeOpt.get().getId());
        if (pOpt.isEmpty()) {
            return true;
        }
        Parametrage p = pOpt.get();
        return p.getIdTheso() == null || p.getIdTheso().trim().isEmpty()
                || p.getIdLangue() == null || p.getIdLangue().trim().isEmpty()
                || p.getIdGroupe() == null || p.getIdGroupe().trim().isEmpty();
    }

    /**
     * Message à afficher dans la liste vide de l'autocomplete Période.
     * Différencie le cas « paramétrage manquant » du cas « aucun résultat ».
     */
    public String getPeriodeEmptyMessage() {
        return isOpenThesoParametrageMissing()
                ? JsfMessages.get("opentheso.empty.notConfigured")
                : JsfMessages.get("opentheso.empty.noResults");
    }

    /**
     * Enregistre une période sélectionnée depuis l'autocomplete.
     */
    public void savePeriodeFromConcept(PactolsConcept concept) {
        saveThesaurusFromConcept(ReferenceOpenthesoEnum.PERIODE, concept, "période");
    }

    /**
     * Enregistre un concept sélectionné depuis l'autocomplete pour un type de thésaurus donné.
     * @param type   type de référence (PRODUCTION, AIRE_CIRCULATION, etc.)
     * @param concept concept sélectionné ou null pour utiliser la dernière requête saisie
     * @param label   libellé pour les messages (ex: "production", "aire de circulation")
     */
    public void saveThesaurusFromConcept(ReferenceOpenthesoEnum type, PactolsConcept concept, String label) {
        CandidatBean cb = candidatBeanForAutocomplete;
        if (cb == null || cb.getCurrentEntity() == null || cb.getCurrentEntity().getId() == null) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, JsfMessages.get("common.growl.error"),
                            JsfMessages.get("opentheso.error.noEntity")));
            return;
        }
        PactolsConcept conceptToSave = concept;
        if (conceptToSave == null) {
            String lastQuery = lastQueryByType.getOrDefault(type.name(), "");
            if (lastQuery != null && !lastQuery.trim().isEmpty()) {
                conceptToSave = new PactolsConcept(null, null, lastQuery.trim());
            }
        }
        if (conceptToSave == null) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("common.growl.warn"),
                            JsfMessages.format("opentheso.warn.selectOrEnter",
                                    label != null ? label : JsfMessages.get("opentheso.defaultFieldLabel"))));
            return;
        }
        ensureThesaurusLoaded(cb, type);
        if (collectionParametrage == null) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("common.growl.warn"),
                            JsfMessages.get("opentheso.warn.thesaurusNotConfiguredShort")));
            return;
        }
        this.candidatBean = cb;
        this.referenceCode = type;
        this.entityId = cb.getCurrentEntity().getId();
        this.selectedConcept = conceptToSave;
        this.manualValue = null;
        validateSelection();
        lastQueryByType.put(type.name(), "");
    }

    /**
     * Valide la sélection (concept issu de la recherche ou valeur manuelle) et crée une instance de ReferenceOpentheso.
     * Si un concept est sélectionné, il est utilisé ; sinon la valeur manuelle est enregistrée dans reference-opentheso.valeur.
     */
    public void validateSelection() {
        if (referenceCode == null) {
            log.error("referenceCode est null, impossible de créer la référence");
            FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, JsfMessages.get("common.growl.error"),
                        JsfMessages.get("opentheso.error.referenceCodeMissing")));
            PrimeFaces.current().ajax().update(":growl");
            return;
        }

        if (entityId == null) {
            log.error("entityId est null, impossible de lier la référence à une entité");
            FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, JsfMessages.get("common.growl.error"),
                        JsfMessages.get("opentheso.error.entityIdMissing")));
            PrimeFaces.current().ajax().update(":growl");
            return;
        }

        Entity entity = entityRepository.findById(entityId).orElse(null);
        if (entity == null) {
            log.error("Aucun element trouvée avec l'id {}", entityId);
            FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, JsfMessages.get("common.growl.error"),
                        JsfMessages.get("opentheso.error.entityNotFound")));
            PrimeFaces.current().ajax().update(":growl");
            return;
        }

        String valueToSave;
        ReferenceOpentheso referenceOpentheso = new ReferenceOpentheso();
        referenceOpentheso.setCode(referenceCode.name());
        referenceOpentheso.setEntity(entity);

        if (selectedConcept != null) {
            // Cas : sélection d'un concept issu de la recherche
            if (collectionParametrage == null || collectionParametrage.getIdTheso() == null || collectionParametrage.getIdTheso().trim().isEmpty()) {
                FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("common.growl.warn"),
                            JsfMessages.get("opentheso.warn.thesaurusNotSelected")));
                PrimeFaces.current().ajax().update(":growl");
                return;
            }

            valueToSave = selectedConcept.getSelectedTerm();
            if (valueToSave == null || valueToSave.trim().isEmpty()) {
                valueToSave = selectedConcept.getIdConcept();
            }

            referenceOpentheso.setValeur(valueToSave);
            referenceOpentheso.setConceptId(selectedConcept.getIdConcept());
            referenceOpentheso.setThesaurusId(collectionParametrage.getIdTheso());
            referenceOpentheso.setCollectionId(collectionParametrage.getIdGroupe());
            referenceOpentheso.setUrl(selectedConcept.getUri());
        } else if (manualValue != null && !manualValue.trim().isEmpty()) {
            // Cas : saisie manuelle (aucun résultat ou choix de l'utilisateur)
            valueToSave = manualValue.trim();
            referenceOpentheso.setValeur(valueToSave);
            // thesaurusId, conceptId, collectionId, url restent null
        } else {
            FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("common.growl.warn"),
                    JsfMessages.get("opentheso.warn.selectConceptOrManual")));
            PrimeFaces.current().ajax().update(":growl");
            return;
        }

        final String valueForCallbackAndLambda = valueToSave;

        // PRODUCTION / PERIODE : liste reference-opentheso ; autres cas selon le switch.
        switch (referenceCode) {
            case ReferenceOpenthesoEnum.PRODUCTION:
                referenceOpentheso.setEntity(entity);
                createdReference = referenceOpenthesoRepository.save(referenceOpentheso);
                if (entity.getProductions() == null) {
                    entity.setProductions(new ArrayList<>());
                }
                entity.getProductions().add(createdReference);
                entityRepository.save(entity);
                candidatBean.updateProductionFromOpenTheso();
                break;
            case ReferenceOpenthesoEnum.PERIODE:
                referenceOpentheso.setEntity(entity);
                createdReference = referenceOpenthesoRepository.save(referenceOpentheso);
                if (entity.getPeriodes() == null) {
                    entity.setPeriodes(new ArrayList<>());
                }
                entity.getPeriodes().add(createdReference);
                entityRepository.save(entity);
                candidatBean.updatePeriodeFromOpenTheso();
                break;
            case ReferenceOpenthesoEnum.CATEGORIE:
                referenceOpentheso.setEntity(entity);
                createdReference = referenceOpenthesoRepository.save(referenceOpentheso);
                entity.setCategorieFonctionnelle(createdReference);
                entityRepository.save(entity);
                break;
            case ReferenceOpenthesoEnum.CATEGORIE_FONCTIONNELLE:
                referenceOpentheso.setEntity(entity);
                createdReference = referenceOpenthesoRepository.save(referenceOpentheso);
                if (entity.getCategoriesFonctionnelles() == null) {
                    entity.setCategoriesFonctionnelles(new ArrayList<>());
                }
                entity.getCategoriesFonctionnelles().add(createdReference);
                entityRepository.save(entity);
                break;
            case ReferenceOpenthesoEnum.AIRE_CIRCULATION:
                referenceOpentheso.setEntity(entity);
                /* Ne jamais remplacer la collection : avec orphanRemoval, setXxx(new ArrayList())
                   provoquerait l'erreur "collection no longer referenced". Toujours modifier en place. */
                List<ReferenceOpentheso> aires = entity.getAiresCirculation();
                if (aires == null) {
                    entity.setAiresCirculation(aires = new ArrayList<>());
                }
                aires.add(referenceOpentheso);
                // Sauvegarder l'entité (cascade ALL sauvegardera aussi la référence)
                Entity savedEntity = entityRepository.save(entity);
                // Récupérer la référence sauvegardée (par valeur, pour gérer concept ou saisie manuelle)
                if (savedEntity.getAiresCirculation() != null && !savedEntity.getAiresCirculation().isEmpty()) {
                    createdReference = savedEntity.getAiresCirculation().stream()
                            .filter(ref -> valueForCallbackAndLambda.equals(ref.getValeur()))
                            .findFirst()
                            .orElse(referenceOpentheso);
                } else {
                    createdReference = referenceOpentheso;
                }
                candidatBean.updateAireCirculationFromOpenTheso();
                log.info("Référence AIRE_CIRCULATION sauvegardée avec ID: {}", createdReference.getId());
                break;
            case ReferenceOpenthesoEnum.FONCTION_USAGE:
                referenceOpentheso.setEntity(entity);
                createdReference = referenceOpenthesoRepository.save(referenceOpentheso);
                if (entity.getFonctionsUsage() == null) {
                    entity.setFonctionsUsage(new ArrayList<>());
                }
                entity.getFonctionsUsage().add(createdReference);
                entityRepository.save(entity);
                candidatBean.updateFonctionUsageFromOpenTheso();
                break;
            case ReferenceOpenthesoEnum.METROLOGIE:
                referenceOpentheso.setEntity(entity);
                // Sauvegarder la référence d'abord
                createdReference = referenceOpenthesoRepository.save(referenceOpentheso);
                if (entity.getCaracteristiquePhysique() == null) {
                    entity.setCaracteristiquePhysique(new CaracteristiquePhysique());
                    entity.getCaracteristiquePhysique().setEntity(entity);
                }
                entity.getCaracteristiquePhysique().setMetrologie(createdReference);
                entityRepository.save(entity);
                candidatBean.updateMetrologieFromOpenTheso();
                break;
            case ReferenceOpenthesoEnum.FABRICATION_FACONNAGE:
                referenceOpentheso.setEntity(entity);
                createdReference = referenceOpenthesoRepository.save(referenceOpentheso);
                if (entity.getFabricationsFaconnage() == null) {
                    entity.setFabricationsFaconnage(new ArrayList<>());
                }
                entity.getFabricationsFaconnage().add(createdReference);
                entityRepository.save(entity);
                candidatBean.updateFabricationFaconnageFromOpenTheso();
                break;
            case ReferenceOpenthesoEnum.COULEUR_PATE:
                referenceOpentheso.setEntity(entity);
                createdReference = referenceOpenthesoRepository.save(referenceOpentheso);
                if (entity.getCouleursPate() == null) {
                    entity.setCouleursPate(new ArrayList<>());
                }
                entity.getCouleursPate().add(createdReference);
                entityRepository.save(entity);
                candidatBean.updateCouleurPateFromOpenTheso();
                break;
            case ReferenceOpenthesoEnum.NATURE_PATE:
                referenceOpentheso.setEntity(entity);
                createdReference = referenceOpenthesoRepository.save(referenceOpentheso);
                if (entity.getNaturesPate() == null) {
                    entity.setNaturesPate(new ArrayList<>());
                }
                entity.getNaturesPate().add(createdReference);
                entityRepository.save(entity);
                candidatBean.updateNaturePateFromOpenTheso();
                break;
            case ReferenceOpenthesoEnum.INCLUSIONS:
                referenceOpentheso.setEntity(entity);
                createdReference = referenceOpenthesoRepository.save(referenceOpentheso);
                if (entity.getInclusionsPate() == null) {
                    entity.setInclusionsPate(new ArrayList<>());
                }
                entity.getInclusionsPate().add(createdReference);
                entityRepository.save(entity);
                candidatBean.updateInclusionsFromOpenTheso();
                break;
            case ReferenceOpenthesoEnum.CUISSON_POST_CUISSON:
                referenceOpentheso.setEntity(entity);
                createdReference = referenceOpenthesoRepository.save(referenceOpentheso);
                if (entity.getCuissonsPostCuisson() == null) {
                    entity.setCuissonsPostCuisson(new ArrayList<>());
                }
                entity.getCuissonsPostCuisson().add(createdReference);
                entityRepository.save(entity);
                candidatBean.updateCuissonPostCuissonFromOpenTheso();
                break;
            case ReferenceOpenthesoEnum.MATERIAUX:
                referenceOpentheso.setEntity(entity);
                createdReference = referenceOpenthesoRepository.save(referenceOpentheso);
                if (entity.getCaracteristiquePhysiqueMonnaie() != null) {
                    entity.getCaracteristiquePhysiqueMonnaie().setMateriaux(createdReference);
                    candidatBean.updateMateriauFromOpenTheso();
                } else if (entity.getCaracteristiquePhysique() != null) {
                    entity.getCaracteristiquePhysique().setMateriaux(createdReference);
                } else {
                    CaracteristiquePhysique cp = new CaracteristiquePhysique();
                    cp.setEntity(entity);
                    cp.setMateriaux(createdReference);
                    entity.setCaracteristiquePhysique(cp);
                }
                entityRepository.save(entity);
                break;
            case ReferenceOpenthesoEnum.DENOMINATION:
            case ReferenceOpenthesoEnum.VALEUR:
            case ReferenceOpenthesoEnum.TECHNIQUE:
            case ReferenceOpenthesoEnum.FABRICATION:
                createdReference = saveToCaracteristiquePhysiqueMonnaie(entity, referenceOpentheso, referenceCode);
                break;
            default:
                log.warn("Code de référence non géré: {}", referenceCode);
                // Sauvegarder la référence sans lien spécifique
                referenceOpentheso.setEntity(entity);
                createdReference = referenceOpenthesoRepository.save(referenceOpentheso);
                break;
        }
        // Appeler le callback si défini avec la valeur enregistrée
        if (onValidateCallback != null) {
            onValidateCallback.accept(valueForCallbackAndLambda);
        }

        // Fermer la boîte de dialogue
        PrimeFaces.current().executeScript("setTimeout(function() { PF('openthesoDialog').hide(); }, 100);");

        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, JsfMessages.get("common.growl.success"),
                        JsfMessages.format("opentheso.success.referenceCreated", referenceCode)));

        log.info("Référence ReferenceOpentheso créée avec succès - ID: {}, Code: '{}', Valeur: '{}', Entity ID: {}",
                createdReference.getId(), referenceCode, valueForCallbackAndLambda, entityId);
    }

    private ReferenceOpentheso saveToCaracteristiquePhysiqueMonnaie(Entity entity, ReferenceOpentheso ref, ReferenceOpenthesoEnum code) {
        if (entity == null || ref == null) return null;
        ref.setEntity(entity);
        CaracteristiquePhysiqueMonnaie cpm = entity.getCaracteristiquePhysiqueMonnaie();
        if (cpm == null) {
            cpm = new CaracteristiquePhysiqueMonnaie();
            cpm.setEntity(entity);
            entity.setCaracteristiquePhysiqueMonnaie(cpm);
        }
        ref = referenceOpenthesoRepository.save(ref);
        switch (code) {
            case MATERIAUX -> { cpm.setMateriaux(ref); candidatBean.updateMateriauFromOpenTheso(); }
            case DENOMINATION -> { cpm.setDenomination(ref); candidatBean.updateDenominationFromOpenTheso(); }
            case VALEUR -> { cpm.setValeur(ref); candidatBean.updateValeurFromOpenTheso(); }
            case TECHNIQUE -> { cpm.setTechnique(ref); candidatBean.updateTechniqueFromOpenTheso(); }
            default -> { }
        }
        entityRepository.save(entity);
        return ref;
    }

    /**
     * Annule et ferme la boîte de dialogue
     */
    public void cancelDialog() {
        resetDialog();
        PrimeFaces.current().executeScript("PF('" + dialogWidgetVar + "').hide();");
    }
}
