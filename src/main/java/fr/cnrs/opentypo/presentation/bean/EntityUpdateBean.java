package fr.cnrs.opentypo.presentation.bean;

import fr.cnrs.opentypo.application.dto.DescriptionItem;
import fr.cnrs.opentypo.application.dto.GroupEnum;
import fr.cnrs.opentypo.application.dto.NameItem;
import fr.cnrs.opentypo.application.dto.PermissionRoleEnum;
import fr.cnrs.opentypo.application.dto.ReferenceOpenthesoEnum;
import fr.cnrs.opentypo.application.dto.pactols.PactolsConcept;
import fr.cnrs.opentypo.application.dto.zotero.ZoteroSearchHit;
import fr.cnrs.opentypo.application.service.ZoteroApiService;
import fr.cnrs.opentypo.common.constant.EntityConstants;
import fr.cnrs.opentypo.presentation.i18n.JsfMessages;
import fr.cnrs.opentypo.domain.entity.CaracteristiquePhysique;
import fr.cnrs.opentypo.domain.entity.CaracteristiquePhysiqueMonnaie;
import fr.cnrs.opentypo.domain.entity.AuteurScientifique;
import fr.cnrs.opentypo.domain.entity.Description;
import fr.cnrs.opentypo.domain.entity.DescriptionDetail;
import fr.cnrs.opentypo.domain.entity.DescriptionMonnaie;
import fr.cnrs.opentypo.domain.entity.DescriptionPate;
import fr.cnrs.opentypo.domain.entity.Entity;
import fr.cnrs.opentypo.domain.entity.EntityMetadata;
import fr.cnrs.opentypo.domain.entity.ExternalAlignment;
import fr.cnrs.opentypo.domain.entity.Image;
import fr.cnrs.opentypo.domain.entity.InternalAlignment;
import fr.cnrs.opentypo.domain.entity.Label;
import fr.cnrs.opentypo.domain.entity.Langue;
import fr.cnrs.opentypo.domain.entity.Parametrage;
import fr.cnrs.opentypo.domain.entity.ReferenceOpentheso;
import fr.cnrs.opentypo.domain.entity.UserPermission;
import fr.cnrs.opentypo.domain.entity.Utilisateur;
import fr.cnrs.opentypo.infrastructure.persistence.CaracteristiquePhysiqueMonnaieRepository;
import fr.cnrs.opentypo.infrastructure.persistence.CaracteristiquePhysiqueRepository;
import fr.cnrs.opentypo.infrastructure.persistence.AuteurScientifiqueRepository;
import fr.cnrs.opentypo.infrastructure.persistence.DescriptionDetailRepository;
import fr.cnrs.opentypo.infrastructure.persistence.DescriptionMonnaieRepository;
import fr.cnrs.opentypo.application.service.EntityAuthorityService;
import fr.cnrs.opentypo.application.service.EntityImageService;
import fr.cnrs.opentypo.infrastructure.persistence.DescriptionPateRepository;
import fr.cnrs.opentypo.infrastructure.persistence.EntityMetadataRepository;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRelationRepository;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import fr.cnrs.opentypo.infrastructure.persistence.ImageRepository;
import fr.cnrs.opentypo.infrastructure.persistence.ExternalAlignmentRepository;
import fr.cnrs.opentypo.infrastructure.persistence.InternalAlignmentRepository;
import fr.cnrs.opentypo.infrastructure.persistence.LangueRepository;
import fr.cnrs.opentypo.infrastructure.persistence.ParametrageRepository;
import fr.cnrs.opentypo.infrastructure.persistence.ReferenceOpenthesoRepository;
import fr.cnrs.opentypo.infrastructure.persistence.UserPermissionRepository;
import fr.cnrs.opentypo.infrastructure.persistence.UtilisateurRepository;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.servlet.http.Part;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.ActionEvent;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.event.SelectEvent;
import org.primefaces.model.DualListModel;
import org.primefaces.PrimeFaces;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.Serializable;
import java.net.HttpURLConnection;
import java.net.URI;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;


@Getter
@Setter
@SessionScoped
@Named(value = "entityUpdateBean")
@Slf4j
public class EntityUpdateBean implements Serializable {

    private final ReferenceBean referenceBean;
    @Autowired
    private LoginBean loginBean;

    @Autowired
    private LangueRepository langueRepository;

    @Autowired
    private ApplicationBean applicationBean;

    @Autowired
    private EntityRepository entityRepository;

    @Autowired
    private EntityRelationRepository entityRelationRepository;

    @Autowired
    private ReferenceOpenthesoRepository referenceOpenthesoRepository;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private UserPermissionRepository userPermissionRepository;

    @Autowired
    private EntityAuthorityService entityAuthorityService;

    @Autowired
    private DescriptionDetailRepository descriptionDetailRepository;

    @Autowired
    private TreeBean treeBean;

    @Autowired
    private SearchBean searchBean;

    @Autowired
    private DescriptionMonnaieRepository descriptionMonnaieRepository;

    @Autowired
    private CaracteristiquePhysiqueRepository caracteristiquePhysiqueRepository;

    @Autowired
    private DescriptionPateRepository descriptionPateRepository;
    
    @Autowired
    private EntityMetadataRepository entityMetadataRepository;
    
    @Autowired
    private CaracteristiquePhysiqueMonnaieRepository caracteristiquePhysiqueMonnaieRepository;

    @Autowired
    private CollectionBean collectionBean;

    @Autowired
    private EntityImageService entityImageService;

    @Autowired
    private ImageRepository imageRepository;

    @Autowired
    private InternalAlignmentRepository internalAlignmentRepository;

    @Autowired
    private ExternalAlignmentRepository externalAlignmentRepository;

    @Autowired
    private AuteurScientifiqueRepository auteurScientifiqueRepository;

    @Autowired
    private ZoteroApiService zoteroApiService;

    @Autowired
    private ParametrageRepository parametrageRepository;

    /** Images en cours d'édition (URL + légende) */
    private List<EditingImageItem> editingImages = new ArrayList<>();

    /** Retourne la liste des images sans doublons d'URL (évite duplication après rafraîchissement). */
    public List<EditingImageItem> getEditingImages() {
        if (editingImages == null) return new ArrayList<>();
        List<EditingImageItem> deduped = new ArrayList<>();
        Set<String> seenUrls = new HashSet<>();
        for (EditingImageItem item : editingImages) {
            if (item != null && StringUtils.hasText(item.getUrl())) {
                String url = item.getUrl().trim();
                if (!seenUrls.contains(url)) {
                    seenUrls.add(url);
                    deduped.add(item);
                }
            }
        }
        if (deduped.size() != editingImages.size()) {
            editingImages = deduped;
        }
        return new ArrayList<>(editingImages);
    }
    /** URL saisie pour ajouter une nouvelle image */
    private String newImageUrlInput;
    /** Auteurs scientifiques disponibles (groupe, série, type). */
    private List<AuteurScientifique> availableScientificAuthors = new ArrayList<>();
    /** Évite un findAll auteurs à chaque ouverture de l'éditeur (groupe/série/type). */
    private boolean availableScientificAuthorsLoaded;
    /** Auteurs scientifiques sélectionnés (IDs, groupe, série, type). */
    private List<Long> selectedScientificAuthorIds = new ArrayList<>();
    /** Emplacements pour fichiers en attente (stockage serveur à la validation uniquement) */
    private List<PendingFileSlot> pendingFileSlots = new ArrayList<>();
    /** Holder pour fichiers multiples (classe simple non proxied, évite PropertyNotWritableException). */
    private final PendingFilePartsHolder pendingFilePartsHolder = new PendingFilePartsHolder();

    public PendingFilePartsHolder getPendingFilePartsHolder() {
        return pendingFilePartsHolder;
    }

    /** Délégation pour lier h:inputFile (évite PropertyNotWritableException sur holder.parts). */
    public List<Part> getPendingFileParts() {
        return pendingFilePartsHolder != null ? pendingFilePartsHolder.getParts() : new ArrayList<>();
    }
    public void setPendingFileParts(List<Part> parts) {
        if (pendingFilePartsHolder != null) pendingFilePartsHolder.setParts(parts);
    }
    /** URLs ajoutées depuis pendingFileSlots lors de prepareSave (à annuler si l'utilisateur annule) */
    private List<String> uploadedUrlsToRevertOnCancel = new ArrayList<>();
    /** URLs des images déjà présentes à l'ouverture de l'édition. */
    private Set<String> initialEditingImageUrlKeys = new HashSet<>();
    /** URLs d'images supprimées par l'utilisateur ; les fichiers physiques seront effacés à l'enregistrement */
    private List<String> removedImageUrlsToDeleteOnSave = new ArrayList<>();
    /** Hash SHA-256 des fichiers uploadés (pour détecter les doublons) */
    private Map<String, String> uploadedFileUrlToHash = new HashMap<>();

    private List<Long> assignedRedacteurIds = new ArrayList<>();
    private List<Long> assignedValidateurIds = new ArrayList<>();
    private List<Long> assignedRelecteurIds = new ArrayList<>();
    private DualListModel<Long> gestionnairesPickList;

    private List<NameItem> noms = new ArrayList<>();
    private List<DescriptionItem> descriptions = new ArrayList<>();
    private List<Langue> availableTmpLanguagesForLabel, availableTmpLanguagesForDefinition;

    private boolean editingEntity;
    private String code;
    private String newLabelLangueCode;
    private String newLabelValue;
    private String newDescriptionLangueCode;
    private String newDescriptionValue;
    private String bibliographie;
    /** Sélection autocomplétion Zotero (clé item). */
    private String zoteroPendingKey;
    /** Références Zotero attachées à la fiche (ordre d'affichage). */
    private List<ZoteroAttachedLine> zoteroAttachedItems = new ArrayList<>();
    private Map<String, String> zoteroAutocompleteLabelCache = new HashMap<>();
    /** Affiché après une recherche Zotero si l'URL bibliographie n'est pas paramétrée. */
    private boolean zoteroBibliographieSearchConfigMissing;
    private String commentaire;
    private String commentaireDatation;
    private String decors;
    private String identifiantPerenne;
    private String typologieScientifique;
    private String ancienneVersion;
    private Long selectedInternalAlignmentTypeId;
    private String selectedInternalAlignmentMatchType = "ExactMatch";
    private List<InternalAlignmentItem> internalAlignments = new ArrayList<>();
    private String selectedExternalAlignmentLabel;
    private String selectedExternalAlignmentUrl;
    private String selectedExternalAlignmentMatchType = "ExactMatch";
    private List<ExternalAlignmentItem> externalAlignments = new ArrayList<>();
    private String ateliersValue;
    private List<String> ateliers;
    private String referentielValue;
    private List<String> referentiels;
    private String siteArcheologiqueValue;
    private List<String> sitesArcheologiques;
    private String attestationValue;
    private List<String> attestations;
    private List<Langue> availableLanguages;
    private List<ReferenceOpentheso> airesCirculation;
    private List<ReferenceOpentheso> appellationsUsuelles;
    /** Marques / estampilles (texte libre, colonne description_detail.marques). */
    private String marques;
    private String descriptionPate;
    private String corpusExterne;
    private String corpusLieLabel;
    private String corpusLieUrl;
    private List<CorpusLinkItem> corpusLies = new ArrayList<>();
    private String alignementExterne;
    private String periode;
    private Integer tpq;
    private Integer taq;
    private String metrologie;
    private String droit;
    private String legendeDroit;
    private String revers;
    private String legendeRevers;
    private List<String> referenceBibliographiqueList;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InternalAlignmentItem implements Serializable {
        private Long targetTypeId;
        private String targetTypeCode;
        private String targetTypeLabel;
        private String matchType;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExternalAlignmentItem implements Serializable {
        private Long id;
        private String label;
        private String url;
        private String matchType;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CorpusLinkItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private String label;
        private String url;
    }

    private PactolsConcept periodeAutocompleteSelection = new PactolsConcept();
    private PactolsConcept productionAutocompleteSelection = new PactolsConcept();
    /** Périodes (reference-opentheso PERIODE). */
    private List<ReferenceOpentheso> periodes = new ArrayList<>();
    /** Édition des aires de production (persistées comme reference-opentheso PRODUCTION). */
    private List<ReferenceOpentheso> productions = new ArrayList<>();
    private PactolsConcept appellationAutocompleteSelection = new PactolsConcept();
    private PactolsConcept aireCirculationAutocompleteSelection = new PactolsConcept();
    private PactolsConcept fonctionUsageAutocompleteSelection = new PactolsConcept();
    private List<ReferenceOpentheso> fonctionsUsage = new ArrayList<>();
    private List<ReferenceOpentheso> fabricationsFaconnage = new ArrayList<>();
    private List<ReferenceOpentheso> couleursPate = new ArrayList<>();
    private List<ReferenceOpentheso> naturesPate = new ArrayList<>();
    private List<ReferenceOpentheso> inclusionsPate = new ArrayList<>();
    private List<ReferenceOpentheso> cuissonsPostCuisson = new ArrayList<>();
    private PactolsConcept categorieFonctionnelleAutocompleteSelection = new PactolsConcept();
    private List<ReferenceOpentheso> categoriesFonctionnelles = new ArrayList<>();
    private PactolsConcept relationImitationAutocompleteSelection = new PactolsConcept();
    private PactolsConcept denominationInstrumentumAutocompleteSelection = new PactolsConcept();
    private PactolsConcept metrologieAutocompleteSelection = new PactolsConcept();
    private PactolsConcept fabricationFaconnageAutocompleteSelection = new PactolsConcept();
    private PactolsConcept couleurPateAutocompleteSelection = new PactolsConcept();
    private PactolsConcept naturePateAutocompleteSelection = new PactolsConcept();
    private PactolsConcept inclusionsAutocompleteSelection = new PactolsConcept();
    private PactolsConcept dimensionsAutocompleteSelection = new PactolsConcept();
    private PactolsConcept cuissonPostCuissonAutocompleteSelection = new PactolsConcept();
    private PactolsConcept materiauxAutocompleteSelection = new PactolsConcept();
    private PactolsConcept denominationAutocompleteSelection = new PactolsConcept();
    private PactolsConcept valeurAutocompleteSelection = new PactolsConcept();
    private PactolsConcept techniqueAutocompleteSelection = new PactolsConcept();
    private PactolsConcept fabricationAutocompleteSelection = new PactolsConcept();
    private PactolsConcept formeAutocompleteSelection = new PactolsConcept();

    @Inject
    public EntityUpdateBean(@Named("referenceBean") ReferenceBean referenceBean) {
        this.referenceBean = referenceBean;
    }


    /** Active le mode édition in-place pour le groupe sélectionné (comme ReferenceBean.startEditingReference). */
    public void startEditing() {
        Entity entity = applicationBean != null ? applicationBean.getSelectedEntity() : null;
        if (entity == null || loginBean == null || loginBean.getCurrentUser() == null
                || !entityAuthorityService.canUpdate(loginBean.getCurrentUser(), entity)) {
            addErrorMessage(JsfMessages.get("modifier.msg.noEditRights"));
            PrimeFaces.current().ajax().update(":growl");
            return;
        }
        editingEntity = true;
        code = entity.getCode() != null ? entity.getCode() : "";

        newLabelValue = "";
        newDescriptionValue = "";
        bibliographie = entity.getBibliographie();
        zoteroPendingKey = null;
        zoteroAutocompleteLabelCache.clear();
        zoteroBibliographieSearchConfigMissing = false;
        zoteroAttachedItems = loadZoteroAttachedItemsForEdit(entity);
        commentaire = entity.getMetadataCommentaire() == null ? "" : entity.getMetadataCommentaire();

        List<ReferenceOpentheso> airesSrc = entity.getAiresCirculation();
        if (airesSrc == null) airesSrc = new ArrayList<>();
        airesCirculation = airesSrc.stream()
                .filter(ref -> ReferenceOpenthesoEnum.AIRE_CIRCULATION.name().equals(ref.getCode()))
                .collect(Collectors.toCollection(ArrayList::new));

        ateliersValue = entity.getAteliers();
        if (entity.getAteliers() != null && !entity.getAteliers().isEmpty()) {
            ateliers = new ArrayList<>(java.util.Arrays.asList(entity.getAteliers().split(";\\s*")));
        } else {
            ateliers = new ArrayList<>();
        }

        attestationValue = entity.getAttestations();
        if (entity.getAttestations() != null && !entity.getAttestations().isEmpty()) {
            attestations = new ArrayList<>(java.util.Arrays.asList(entity.getAttestations().split(";\\s*")));
        } else {
            attestations = new ArrayList<>();
        }

        siteArcheologiqueValue = entity.getSitesArcheologiques();
        if (entity.getSitesArcheologiques() != null && !entity.getSitesArcheologiques().isEmpty()) {
            sitesArcheologiques = new ArrayList<>(java.util.Arrays.asList(entity.getSitesArcheologiques().split(";\\s*")));
        } else {
            sitesArcheologiques = new ArrayList<>();
        }

        referentielValue = entity.getReference();
        if (entity.getReference() != null && !entity.getReference().isEmpty()) {
            referentiels = new ArrayList<>(java.util.Arrays.asList(entity.getReference().split(";\\s*")));
        } else {
            referentiels = new ArrayList<>();
        }

        decors = entity.getDescriptionDetail() == null ? "" : (entity.getDescriptionDetail().getDecors() != null ? entity.getDescriptionDetail().getDecors() : "");
        List<ReferenceOpentheso> appSrc = entity.getAppellationsUsuelles();
        appellationsUsuelles = appSrc != null ? new ArrayList<>(appSrc) : new ArrayList<>();
        appellationAutocompleteSelection = new PactolsConcept();
        identifiantPerenne = entity.getIdentifiantPerenne() == null ? "" : entity.getIdentifiantPerenne();
        typologieScientifique = entity.getTypologieScientifique() == null ? "" : entity.getTypologieScientifique();

        ancienneVersion = entity.getAncienneVersion() == null ? "" : entity.getAncienneVersion();
        selectedInternalAlignmentTypeId = null;
        selectedInternalAlignmentMatchType = "ExactMatch";
        internalAlignments = new ArrayList<>();
        selectedExternalAlignmentLabel = null;
        selectedExternalAlignmentUrl = null;
        selectedExternalAlignmentMatchType = "ExactMatch";
        externalAlignments = new ArrayList<>();
        if (entity.getEntityType() != null && "TYPE".equals(entity.getEntityType().getCode())
                && internalAlignmentRepository != null && entity.getId() != null) {
            internalAlignments = internalAlignmentRepository.findBySourceTypeIdWithTarget(entity.getId()).stream()
                    .filter(alignment -> alignment.getTargetType() != null && alignment.getTargetType().getId() != null)
                    .map(alignment -> new InternalAlignmentItem(
                            alignment.getTargetType().getId(),
                            alignment.getTargetType().getCode(),
                            applicationBean.getEntityLabel(alignment.getTargetType()),
                            StringUtils.hasText(alignment.getMatchType()) ? alignment.getMatchType() : "ExactMatch"))
                    .collect(Collectors.toCollection(ArrayList::new));
        }
        if (entity.getEntityType() != null && "TYPE".equals(entity.getEntityType().getCode())
                && externalAlignmentRepository != null && entity.getId() != null) {
            externalAlignments = externalAlignmentRepository.findBySourceType_IdOrderByIdAsc(entity.getId()).stream()
                    .map(alignment -> new ExternalAlignmentItem(
                            alignment.getId(),
                            alignment.getLabel(),
                            alignment.getUrl(),
                            StringUtils.hasText(alignment.getMatchType()) ? alignment.getMatchType() : "ExactMatch"))
                    .collect(Collectors.toCollection(ArrayList::new));
        }
        commentaireDatation = entity.getCommentaireDatation() == null ? "" : entity.getCommentaireDatation();

        marques = entity.getDescriptionDetail() == null ? ""
                : (entity.getDescriptionDetail().getMarques() != null ? entity.getDescriptionDetail().getMarques() : "");

        List<ReferenceOpentheso> prodSrc = entity.getProductions();
        productions = prodSrc != null && !prodSrc.isEmpty() ? new ArrayList<>(prodSrc) : new ArrayList<>();
        productionAutocompleteSelection = new PactolsConcept();
        List<ReferenceOpentheso> fu = entity.getFonctionsUsage();
        fonctionsUsage = fu != null && !fu.isEmpty() ? new ArrayList<>(fu) : new ArrayList<>();
        fonctionUsageAutocompleteSelection = new PactolsConcept();
        List<ReferenceOpentheso> fab = entity.getFabricationsFaconnage();
        fabricationsFaconnage = fab != null && !fab.isEmpty() ? new ArrayList<>(fab) : new ArrayList<>();
        fabricationFaconnageAutocompleteSelection = new PactolsConcept();
        List<ReferenceOpentheso> cpList = entity.getCouleursPate();
        couleursPate = cpList != null && !cpList.isEmpty() ? new ArrayList<>(cpList) : new ArrayList<>();
        couleurPateAutocompleteSelection = new PactolsConcept();
        List<ReferenceOpentheso> npList = entity.getNaturesPate();
        naturesPate = npList != null && !npList.isEmpty() ? new ArrayList<>(npList) : new ArrayList<>();
        naturePateAutocompleteSelection = new PactolsConcept();
        List<ReferenceOpentheso> incList = entity.getInclusionsPate();
        inclusionsPate = incList != null && !incList.isEmpty() ? new ArrayList<>(incList) : new ArrayList<>();
        inclusionsAutocompleteSelection = new PactolsConcept();
        List<ReferenceOpentheso> cqList = entity.getCuissonsPostCuisson();
        cuissonsPostCuisson = cqList != null && !cqList.isEmpty() ? new ArrayList<>(cqList) : new ArrayList<>();
        cuissonPostCuissonAutocompleteSelection = new PactolsConcept();
        List<ReferenceOpentheso> catFonc = entity.getCategoriesFonctionnelles();
        categoriesFonctionnelles = catFonc != null && !catFonc.isEmpty() ? new ArrayList<>(catFonc) : new ArrayList<>();
        if (categoriesFonctionnelles.isEmpty() && entity.getCategorieFonctionnelle() != null) {
            categoriesFonctionnelles.add(entity.getCategorieFonctionnelle());
        }
        categorieFonctionnelleAutocompleteSelection = new PactolsConcept();
        relationImitationAutocompleteSelection = new PactolsConcept();
        if (entity.getMetadata() != null && StringUtils.hasText(entity.getMetadata().getRelationImitation())) {
            relationImitationAutocompleteSelection.setSelectedTerm(entity.getMetadata().getRelationImitation());
        }
        denominationInstrumentumAutocompleteSelection = new PactolsConcept();
        if (entity.getMetadata() != null && StringUtils.hasText(entity.getMetadata().getDenominationInstrumentum())) {
            denominationInstrumentumAutocompleteSelection.setSelectedTerm(entity.getMetadata().getDenominationInstrumentum());
        }
        metrologie = entity.getCaracteristiquePhysiqueMonnaie() == null ? "" : entity.getCaracteristiquePhysiqueMonnaie().getMetrologie();
        descriptionPate = entity.getDescriptionPate() == null ? "" : (entity.getDescriptionPate().getDescription() != null ? entity.getDescriptionPate().getDescription() : "");

        List<ReferenceOpentheso> periodesSrc = entity.getPeriodes();
        periodes = periodesSrc != null && !periodesSrc.isEmpty() ? new ArrayList<>(periodesSrc) : new ArrayList<>();
        periodeAutocompleteSelection = new PactolsConcept();
        metrologieAutocompleteSelection = refToConcept(entity.getCaracteristiquePhysique() != null ? entity.getCaracteristiquePhysique().getMetrologie() : null);
        dimensionsAutocompleteSelection = refToConcept(entity.getCaracteristiquePhysique() != null ? entity.getCaracteristiquePhysique().getDimensions() : null);
        formeAutocompleteSelection = refToConcept(entity.getCaracteristiquePhysique() != null ? entity.getCaracteristiquePhysique().getForme() : null);
        materiauxAutocompleteSelection = refToConcept(entity.getCaracteristiquePhysique() != null ? entity.getCaracteristiquePhysique().getMateriaux() : null);
        techniqueAutocompleteSelection = refToConcept(entity.getCaracteristiquePhysique() != null ? entity.getCaracteristiquePhysique().getTechnique() : null);

        noms = entity.getLabels().stream()
                .map(element -> NameItem.builder()
                        .nom(element.getNom())
                        .langueCode(element.getLangue().getCode())
                        .langue(element.getLangue())
                        .build())
                .collect(Collectors.toCollection(ArrayList::new));

        descriptions = entity.getDescriptions().stream()
                .map(element -> DescriptionItem.builder()
                        .valeur(element.getValeur())
                        .langueCode(element.getLangue().getCode())
                        .langue(element.getLangue())
                        .build())
                .collect(Collectors.toCollection(ArrayList::new));

        tpq = entity.getTpq();
        taq = entity.getTaq();
        corpusExterne = entity.getMetadata() != null ? entity.getMetadata().getCorpusExterne() : null;
        corpusLieLabel = null;
        corpusLieUrl = null;
        corpusLies = parseCorpusLies(entity.getMetadata() != null ? entity.getMetadata().getCorpusLies() : null);
        alignementExterne = entity.getMetadata() != null ? entity.getMetadata().getAlignementExterne() : null;

        droit = entity.getDescriptionMonnaie() != null ? entity.getDescriptionMonnaie().getDroit() : null;
        legendeDroit = entity.getDescriptionMonnaie() != null ? entity.getDescriptionMonnaie().getLegendeDroit() : null;
        revers = entity.getDescriptionMonnaie() != null ? entity.getDescriptionMonnaie().getRevers() : null;
        legendeRevers = entity.getDescriptionMonnaie() != null ? entity.getDescriptionMonnaie().getLegendeRevers() : null;

        referenceBibliographiqueList = new ArrayList<>();
        if ( entity.getReferenceBibliographique() != null && ! entity.getReferenceBibliographique().isEmpty()) {
            referenceBibliographiqueList = Arrays.stream( entity.getReferenceBibliographique().split("[;；]"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
        }

        Long entityTypeId = entity.getEntityType() != null ? entity.getEntityType().getId() : null;
        String entityTypeCode = entity.getEntityType() != null ? entity.getEntityType().getCode() : null;

        // Images : UI limitée au référentiel (1) et au type (5)
        if (imageRepository != null && entity.getId() != null
                && (Objects.equals(entityTypeId, 1L) || Objects.equals(entityTypeId, 5L))) {
            List<Image> images = imageRepository.findByEntity_Id(entity.getId());
            editingImages = images != null
                    ? images.stream()
                            .filter(img -> img != null && img.getUrl() != null && !img.getUrl().isBlank())
                            .map(img -> new EditingImageItem(img.getUrl(), img.getLegende()))
                            .collect(Collectors.toList())
                    : new ArrayList<>();
        } else {
            editingImages = new ArrayList<>();
        }
        initialEditingImageUrlKeys = editingImages.stream()
                .filter(Objects::nonNull)
                .map(EditingImageItem::getUrl)
                .map(this::normalizeUrlKey)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        newImageUrlInput = null;
        pendingFileSlots = new ArrayList<>();
        for (int i = 0; i < 10; i++) pendingFileSlots.add(new PendingFileSlot());
        if (pendingFilePartsHolder != null) pendingFilePartsHolder.setParts(new ArrayList<>());
        uploadedFileUrlToHash = new HashMap<>();
        removedImageUrlsToDeleteOnSave = new ArrayList<>();

        // Habilitations : UI groupe uniquement
        if (Objects.equals(entityTypeId, 3L) && canManageGroupHabilitations()) {
            initHabilitationsAssignedIds(entity.getId());
        } else {
            assignedRedacteurIds = new ArrayList<>();
            assignedValidateurIds = new ArrayList<>();
            assignedRelecteurIds = new ArrayList<>();
        }
        updateAvailableTmpLanguagesForLabel();
        updateAvailableTmpLanguagesForDefinition();

        if (availableTmpLanguagesForLabel.stream().anyMatch(element -> element.getCode().equals(searchBean.getLangSelected()))) {
            newLabelLangueCode = searchBean.getLangSelected();
        } else {
            newLabelLangueCode = CollectionUtils.isEmpty(availableTmpLanguagesForLabel)
                    ? "" : availableTmpLanguagesForLabel.stream().findFirst().get().getCode();
        }


        if (availableTmpLanguagesForLabel.stream().anyMatch(element -> element.getCode().equals(searchBean.getLangSelected()))) {
            newDescriptionLangueCode = searchBean.getLangSelected();
        } else {
            newDescriptionLangueCode = CollectionUtils.isEmpty(availableTmpLanguagesForLabel)
                    ? "" : availableTmpLanguagesForLabel.stream().findFirst().get().getCode();
        }

        if (Objects.equals(entityTypeId, 6L)) {
            collectionBean.initEditingGestionnairesPickList(entity);
        } else if (Objects.equals(entityTypeId, 1L)) {
            referenceBean.initEditingGestionnairesPickListForEdit(entity.getId());
        }

        loadScientificAuthorsForEdit(entity, entityTypeCode);
    }

    public void resetCategoryDialogForm() {
        code = null;
        newLabelLangueCode = null;
        newLabelValue = null;
        noms = new ArrayList<>();
        descriptions = new ArrayList<>();
        newDescriptionLangueCode = null;
        newDescriptionValue = null;
        bibliographie = null;
        zoteroPendingKey = null;
        zoteroAttachedItems = new ArrayList<>();
        zoteroAutocompleteLabelCache.clear();
        zoteroBibliographieSearchConfigMissing = false;
        commentaire = null;
        decors = null;
        commentaireDatation = null;
        typologieScientifique = null;
        identifiantPerenne = null;
        ancienneVersion = null;
        selectedInternalAlignmentTypeId = null;
        selectedInternalAlignmentMatchType = "ExactMatch";
        internalAlignments = new ArrayList<>();
        selectedExternalAlignmentLabel = null;
        selectedExternalAlignmentUrl = null;
        selectedExternalAlignmentMatchType = "ExactMatch";
        externalAlignments = new ArrayList<>();
        descriptionPate = null;
        ateliers = new ArrayList<>();
        ateliersValue = null;
        attestationValue = null;
        attestations = new ArrayList<>();
        referentielValue = null;
        referentiels = new ArrayList<>();
        siteArcheologiqueValue = null;
        sitesArcheologiques = new ArrayList<>();
        metrologie = null;
        airesCirculation = new ArrayList<>();
        appellationsUsuelles = new ArrayList<>();
        marques = null;
        periodeAutocompleteSelection = new PactolsConcept();
        periodes = new ArrayList<>();
        productionAutocompleteSelection = new PactolsConcept();
        productions = new ArrayList<>();
        appellationAutocompleteSelection = new PactolsConcept();
        fonctionUsageAutocompleteSelection = new PactolsConcept();
        fonctionsUsage = new ArrayList<>();
        fabricationsFaconnage = new ArrayList<>();
        couleursPate = new ArrayList<>();
        naturesPate = new ArrayList<>();
        inclusionsPate = new ArrayList<>();
        cuissonsPostCuisson = new ArrayList<>();
        categorieFonctionnelleAutocompleteSelection = new PactolsConcept();
        categoriesFonctionnelles = new ArrayList<>();
        relationImitationAutocompleteSelection = new PactolsConcept();
        denominationInstrumentumAutocompleteSelection = new PactolsConcept();
        aireCirculationAutocompleteSelection = new PactolsConcept();
        metrologieAutocompleteSelection = new PactolsConcept();
        fabricationFaconnageAutocompleteSelection = new PactolsConcept();
        couleurPateAutocompleteSelection = new PactolsConcept();
        naturePateAutocompleteSelection = new PactolsConcept();
        inclusionsAutocompleteSelection = new PactolsConcept();
        cuissonPostCuissonAutocompleteSelection = new PactolsConcept();
        dimensionsAutocompleteSelection = new PactolsConcept();
        formeAutocompleteSelection = new PactolsConcept();
        materiauxAutocompleteSelection = new PactolsConcept();
        techniqueAutocompleteSelection = new PactolsConcept();
        tpq = null;
        taq = null;
        corpusExterne = null;
        corpusLieLabel = null;
        corpusLieUrl = null;
        corpusLies = new ArrayList<>();
        alignementExterne = null;
        droit = null;
        legendeDroit = null;
        revers = null;
        legendeRevers = null;
        assignedRedacteurIds = new ArrayList<>();
        assignedValidateurIds = new ArrayList<>();
        assignedRelecteurIds = new ArrayList<>();
        referenceBibliographiqueList = new ArrayList<>();
        editingImages = new ArrayList<>();
        initialEditingImageUrlKeys = new HashSet<>();
        newImageUrlInput = null;
        // Ne pas vider le cache session availableScientificAuthors (réutilisé entre éditions).
        selectedScientificAuthorIds = new ArrayList<>();
        pendingFileSlots = new ArrayList<>();
        for (int i = 0; i < 10; i++) pendingFileSlots.add(new PendingFileSlot());
        if (pendingFilePartsHolder != null) pendingFilePartsHolder.setParts(new ArrayList<>());
        uploadedFileUrlToHash = new HashMap<>();
        removedImageUrlsToDeleteOnSave = new ArrayList<>();
    }

    /**
     * Habilitations (rédacteurs, validateurs, relecteurs) : administrateurs technique/fonctionnel
     * ou gestionnaire du référentiel parent.
     */
    public boolean canManageGroupHabilitations() {
        if (loginBean == null || !loginBean.isAuthenticated() || loginBean.getCurrentUser() == null) {
            return false;
        }
        if (loginBean.isAdminTechniqueOrFonctionnel()) {
            return true;
        }
        Entity reference = applicationBean != null ? applicationBean.getSelectedReference() : null;
        if (reference == null || reference.getId() == null || userPermissionRepository == null) {
            return false;
        }
        return userPermissionRepository.existsByUserIdAndEntityIdAndRole(
                loginBean.getCurrentUser().getId(),
                reference.getId(),
                PermissionRoleEnum.GESTIONNAIRE_REFERENTIEL.getLabel());
    }

    private void initHabilitationsAssignedIds(Long entityId) {
        if (userPermissionRepository == null) {
            assignedRedacteurIds = new ArrayList<>();
            assignedValidateurIds = new ArrayList<>();
            assignedRelecteurIds = new ArrayList<>();
            return;
        }
        assignedRedacteurIds = entityId != null
                ? new ArrayList<>(userPermissionRepository.findUserIdsByEntityIdAndRole(
                        entityId, PermissionRoleEnum.REDACTEUR.getLabel()))
                : new ArrayList<>();
        assignedValidateurIds = entityId != null
                ? new ArrayList<>(userPermissionRepository.findUserIdsByEntityIdAndRole(
                        entityId, PermissionRoleEnum.VALIDEUR.getLabel()))
                : new ArrayList<>();
        assignedRelecteurIds = entityId != null
                ? new ArrayList<>(userPermissionRepository.findUserIdsByEntityIdAndRole(
                        entityId, PermissionRoleEnum.RELECTEUR.getLabel()))
                : new ArrayList<>();
    }

    private void initHabilitationsPickLists(Long entityId) {
        initHabilitationsAssignedIds(entityId);
    }

    public List<Utilisateur> getEligibleHabilitationsUsers() {
        return utilisateurRepository != null
                ? utilisateurRepository.findByGroupeNom(GroupEnum.UTILISATEUR.getLabel())
                : new ArrayList<>();
    }

    public String getHabilitationSelectionLabel(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return JsfMessages.get("modifier.habilitations.selectUsers");
        }
        return JsfMessages.format("modifier.habilitations.selectedCount", userIds.size());
    }

    public String getUtilisateurDisplayName(Long userId) {
        if (userId == null || utilisateurRepository == null) return "";
        return utilisateurRepository.findById(userId)
                .map(u -> ((u.getPrenom() != null ? u.getPrenom() : "") + " " + (u.getNom() != null ? u.getNom().toUpperCase() : "")).trim())
                .orElse("");
    }

    public boolean isLangueAlreadyUsedInNames(String code, NameItem exclude) {
        if (noms == null || code == null) return false;
        return noms.stream()
                .filter(element -> element != exclude && element.getLangueCode() != null)
                .anyMatch(element -> element.getLangueCode().equalsIgnoreCase(code));
    }

    public void addTempLabel() {

        if (newLabelValue == null || newLabelValue.trim().isEmpty()) {
            addErrorMessage(JsfMessages.get("modifier.msg.labelRequired"));
            return;
        }
        if (newLabelLangueCode == null || newLabelLangueCode.trim().isEmpty()) {
            addErrorMessage(JsfMessages.get("modifier.msg.languageRequired"));
            return;
        }

        if (noms == null) noms = new ArrayList<>();
        noms.add(NameItem.builder().nom(newLabelValue).langueCode(newLabelLangueCode)
                .langue(langueRepository.findByCode(newLabelLangueCode)).build());
        updateAvailableTmpLanguagesForLabel();
        newLabelValue = null;
        newLabelLangueCode = null;
        addInfoMessage(JsfMessages.get("modifier.msg.labelAdded"));
    }

    public boolean isLangueAlreadyUsedInLabels(String langueCode, List<NameItem> candidatLabels) {
        if (langueCode == null || langueCode.isEmpty() || candidatLabels == null) return false;
        return candidatLabels.stream()
                .filter(element -> element.getLangueCode() != null)
                .anyMatch(element -> element.getLangueCode().equalsIgnoreCase(langueCode));
    }

    public void addTempDescription() {

        if (descriptions == null) descriptions = new ArrayList<>();

        if (newDescriptionValue == null || newDescriptionValue.trim().isEmpty()) {
            addErrorMessage(JsfMessages.get("modifier.msg.descriptionRequired"));
            return;
        }

        if (newDescriptionLangueCode == null || newDescriptionLangueCode.trim().isEmpty()) {
            addErrorMessage(JsfMessages.get("modifier.msg.languageRequired"));
            return;
        }

        descriptions.add(DescriptionItem.builder().valeur(newDescriptionValue)
                .langueCode(newDescriptionLangueCode).langue(langueRepository.findByCode(newDescriptionLangueCode)).build());

        updateAvailableTmpLanguagesForDefinition();
        newDescriptionValue = null;
        newDescriptionLangueCode = null;
        addInfoMessage(JsfMessages.get("modifier.msg.descriptionAdded"));
    }

    public boolean isLangueAlreadyUsedInDescriptions(String langueCode, List<DescriptionItem> descriptions) {
        if (langueCode == null || langueCode.isEmpty() || descriptions == null) return false;

        return descriptions.stream()
                .filter(element -> element.getLangueCode() != null)
                .anyMatch(element -> element.getLangueCode().equalsIgnoreCase(langueCode));
    }

    public void removeTmpDescription(DescriptionItem descriptionItem) {
        if (descriptions != null && descriptionItem != null) {
            descriptions.remove(descriptionItem);
        }
        updateAvailableTmpLanguagesForDefinition();
        addInfoMessage(JsfMessages.get("modifier.msg.descriptionRemoved"));
        PrimeFaces.current().ajax().update("@form:modifierDefinitionsPanel", ":growl");
    }

    public void removeTempLabel(NameItem labelItem) {

        if (noms != null) noms.remove(labelItem);
        updateAvailableTmpLanguagesForLabel();
        addInfoMessage(JsfMessages.get("modifier.msg.labelRemoved"));
        PrimeFaces.current().ajax().update("@form:modifierLabelsPanel", ":growl");
    }

    /** Indique si l'édition est autorisée (toujours true en mode modification catalogue). */
    public boolean canEditCurrentBrouillon() {
        return editingEntity;
    }

    private void addErrorMessage(String msg) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, JsfMessages.get("common.growl.error"), msg));
    }

    private void addInfoMessage(String msg) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, JsfMessages.get("common.growl.success"), msg));
    }

    private void addWarnMessage(String msg) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("common.growl.warn"), msg));
    }

    /**
     * Gère l'upload immédiat d'un fichier image (p:fileUpload).
     * Sauvegarde sur le serveur et ajoute l'URL à editingImageUrls.
     */
    public void handleFileUpload(FileUploadEvent event) {
        if (event == null || event.getFile() == null || entityImageService == null) {
            addErrorMessage(JsfMessages.get("modifier.msg.imageAddFailed"));
            PrimeFaces.current().ajax().update(":contentPanels", ":growl");
            return;
        }
        try {
            String contextPath = FacesContext.getCurrentInstance().getExternalContext().getRequestContextPath();
            String url = entityImageService.saveUploadedImage(event.getFile(), contextPath);
            if (editingImages == null) editingImages = new ArrayList<>();
            if (editingImages.stream().anyMatch(i -> i != null && i.getUrl() != null && i.getUrl().trim().equalsIgnoreCase(url))) {
                addWarnMessage(JsfMessages.get("modifier.msg.imageAlreadyAdded"));
            } else {
                editingImages.add(new EditingImageItem(url, null));
                if (uploadedUrlsToRevertOnCancel == null) uploadedUrlsToRevertOnCancel = new ArrayList<>();
                uploadedUrlsToRevertOnCancel.add(url);
                addInfoMessage(JsfMessages.get("modifier.msg.imageAdded"));
            }
        } catch (Exception e) {
            log.error("Erreur lors de l'upload d'une image", e);
            addErrorMessage(JsfMessages.format("modifier.msg.imageSaveFailed",
                    e.getMessage() != null ? e.getMessage() : JsfMessages.get("common.error.unknown")));
        }
        PrimeFaces.current().ajax().update(":contentPanels", ":growl");
    }

    /** Ajoute une image par URL. */
    public void addImageFromUrl() {
        if (newImageUrlInput == null || newImageUrlInput.trim().isEmpty()) {
            addErrorMessage(JsfMessages.get("modifier.msg.urlRequired"));
            return;
        }
        String url = newImageUrlInput.trim();
        if (!isValidRemoteImageUrl(url)) {
            addErrorMessage(JsfMessages.get("modifier.msg.urlInvalid"));
            PrimeFaces.current().ajax().update(":contentPanels", ":growl");
            return;
        }
        if (editingImages == null) {
            editingImages = new ArrayList<>();
        }
        if (editingImages.stream().anyMatch(i -> i != null && i.getUrl() != null && i.getUrl().trim().equalsIgnoreCase(url))) {
            addErrorMessage(JsfMessages.get("modifier.msg.urlAlreadyAdded"));
            PrimeFaces.current().ajax().update(":contentPanels", ":growl");
            return;
        }
        editingImages.add(new EditingImageItem(url, null));
        newImageUrlInput = null;
        addInfoMessage(JsfMessages.get("modifier.msg.imageAdded"));
        PrimeFaces.current().ajax().update(":contentPanels", ":growl");
    }

    private boolean isValidRemoteImageUrl(String rawUrl) {
        URI uri;
        try {
            uri = URI.create(rawUrl);
        } catch (IllegalArgumentException e) {
            return false;
        }
        String scheme = uri.getScheme();
        if (scheme == null || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))) {
            return false;
        }
        String host = uri.getHost();
        if (!StringUtils.hasText(host)) {
            return false;
        }

        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) uri.toURL().openConnection();
            connection.setInstanceFollowRedirects(true);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setRequestMethod("HEAD");

            int status = connection.getResponseCode();
            if (status < 200 || status >= 400) {
                if (status == HttpURLConnection.HTTP_BAD_METHOD) {
                    return isValidRemoteImageUrlWithGet(uri);
                }
                return false;
            }
            String contentType = connection.getContentType();
            if (isImageContentType(contentType)) {
                return true;
            }
            return isLikelyImagePath(uri.getPath());
        } catch (IOException e) {
            log.warn("Impossible de vérifier l'URL image {}", rawUrl, e);
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private boolean isValidRemoteImageUrlWithGet(URI uri) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) uri.toURL().openConnection();
            connection.setInstanceFollowRedirects(true);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Range", "bytes=0-1024");

            int status = connection.getResponseCode();
            if (status < 200 || status >= 400) {
                return false;
            }

            String contentType = connection.getContentType();
            if (isImageContentType(contentType)) {
                return true;
            }
            return isLikelyImagePath(uri.getPath());
        } catch (IOException e) {
            log.warn("Impossible de vérifier l'URL image (GET) {}", uri, e);
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private boolean isImageContentType(String contentType) {
        if (!StringUtils.hasText(contentType)) {
            return false;
        }
        String normalized = contentType.toLowerCase().split(";")[0].trim();
        return normalized.startsWith("image/");
    }

    private boolean isLikelyImagePath(String path) {
        if (!StringUtils.hasText(path)) {
            return false;
        }
        String lowerPath = path.toLowerCase();
        return lowerPath.endsWith(".jpg")
                || lowerPath.endsWith(".jpeg")
                || lowerPath.endsWith(".png")
                || lowerPath.endsWith(".gif")
                || lowerPath.endsWith(".webp");
    }

    /**
     * Appelé quand l'utilisateur sélectionne un fichier : enregistre immédiatement et ajoute un nouveau slot.
     * Un seul slot vide reste affiché pour la prochaine sélection.
     * Vérifie les doublons par hash du contenu.
     */
    public void addImageFromFileAndAddSlot() {
        if (pendingFileSlots == null || pendingFileSlots.isEmpty() || entityImageService == null) {
            addErrorMessage(JsfMessages.get("modifier.msg.imageAddFailed"));
            PrimeFaces.current().ajax().update(":centerContent", ":growl");
            return;
        }
        PendingFileSlot slot = pendingFileSlots.get(0);
        if (slot.getPart() == null || slot.getPart().getSize() == 0) {
            addErrorMessage(JsfMessages.get("modifier.msg.fileRequired"));
            PrimeFaces.current().ajax().update(":centerContent", ":growl");
            return;
        }
        try {
            byte[] content = slot.getPart().getInputStream().readAllBytes();
            String hash = computeSha256Hex(content);
            if (uploadedFileUrlToHash != null && uploadedFileUrlToHash.containsValue(hash)) {
                addErrorMessage(JsfMessages.get("modifier.msg.fileAlreadyAdded"));
                pendingFileSlots.set(0, new PendingFileSlot());
                PrimeFaces.current().ajax().update(":centerContent", ":growl");
                return;
            }
            String contextPath = FacesContext.getCurrentInstance().getExternalContext().getRequestContextPath();
            String filename = slot.getPart().getSubmittedFileName();
            String contentType = slot.getPart().getContentType();
            String url = entityImageService.saveUploadedImage(content, filename, contentType, contextPath);
            if (editingImages == null) editingImages = new ArrayList<>();
            editingImages.add(new EditingImageItem(url, null));
            if (uploadedUrlsToRevertOnCancel == null) uploadedUrlsToRevertOnCancel = new ArrayList<>();
            uploadedUrlsToRevertOnCancel.add(url);
            if (uploadedFileUrlToHash == null) uploadedFileUrlToHash = new HashMap<>();
            uploadedFileUrlToHash.put(url, hash);
            addInfoMessage(JsfMessages.get("modifier.msg.imageAdded"));
        } catch (IOException e) {
            log.error("Erreur lors de la lecture du fichier", e);
            addErrorMessage(JsfMessages.get("modifier.msg.fileReadFailed"));
        } catch (Exception e) {
            log.error("Erreur lors de l'enregistrement de l'image", e);
            addErrorMessage(JsfMessages.format("modifier.msg.imageSaveFailed",
                    e.getMessage() != null ? e.getMessage() : JsfMessages.get("common.error.unknown")));
        }
        pendingFileSlots.set(0, new PendingFileSlot());
        PrimeFaces.current().ajax().update(":centerContent", ":growl");
    }

    private static String computeSha256Hex(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 non disponible", e);
        }
    }

    /**
     * Upload les fichiers en attente et les fusionne dans editingImageUrls.
     * Appelé par ConfirmSaveBean dans prepareSaveForSelectedEntity (car Part n'est valide que pendant la requête).
     */
    public void uploadPendingFilesAndMergeToEditingUrls() {
        if (entityImageService == null) return;
        uploadedUrlsToRevertOnCancel = new ArrayList<>();
        String contextPath = FacesContext.getCurrentInstance().getExternalContext().getRequestContextPath();
        if (editingImages == null) editingImages = new ArrayList<>();
        if (uploadedFileUrlToHash == null) uploadedFileUrlToHash = new HashMap<>();

        List<Part> toProcess = new ArrayList<>();
        if (pendingFilePartsHolder != null && pendingFilePartsHolder.getParts() != null && !pendingFilePartsHolder.getParts().isEmpty()) {
            toProcess.addAll(pendingFilePartsHolder.getParts());
        }
        List<PendingFileSlot> slots = pendingFileSlots != null ? pendingFileSlots : new ArrayList<>();
        for (PendingFileSlot slot : slots) {
            if (slot != null && slot.getPart() != null && slot.getPart().getSize() > 0) {
                toProcess.add(slot.getPart());
            }
        }

        for (Part part : toProcess) {
            if (part == null || part.getSize() <= 0) continue;
            try {
                byte[] content = part.getInputStream().readAllBytes();
                String hash = computeSha256Hex(content);
                if (uploadedFileUrlToHash != null && uploadedFileUrlToHash.containsValue(hash)) continue;
                String url = entityImageService.saveUploadedImage(content, part.getSubmittedFileName(),
                        part.getContentType(), contextPath);
                editingImages.add(new EditingImageItem(url, null));
                uploadedUrlsToRevertOnCancel.add(url);
                if (uploadedFileUrlToHash != null) uploadedFileUrlToHash.put(url, hash);
            } catch (Exception e) {
                log.error("Erreur lors de l'upload d'une image en attente", e);
                addErrorMessage(JsfMessages.format("modifier.msg.fileSaveFailed",
                        e.getMessage() != null ? e.getMessage() : JsfMessages.get("common.error.unknown")));
            }
        }
        if (pendingFilePartsHolder != null) pendingFilePartsHolder.setParts(new ArrayList<>());
        pendingFileSlots = new ArrayList<>();
        for (int i = 0; i < 10; i++) pendingFileSlots.add(new PendingFileSlot());
    }

    /** Annule les uploads effectués lors du dernier prepareSave (si l'utilisateur a cliqué Annuler). */
    public void revertPendingFileUploads() {
        if (uploadedUrlsToRevertOnCancel != null && editingImages != null) {
            editingImages.removeIf(item -> item != null && uploadedUrlsToRevertOnCancel.contains(item.getUrl()));
            if (entityImageService != null) {
                for (String url : uploadedUrlsToRevertOnCancel) {
                    entityImageService.deletePhysicalFileByUrl(url);
                }
            }
            if (uploadedFileUrlToHash != null) {
                uploadedUrlsToRevertOnCancel.forEach(uploadedFileUrlToHash::remove);
            }
            uploadedUrlsToRevertOnCancel = new ArrayList<>();
        }
    }

    /** Supprime l'image à l'index donné. */
    public void removeImageAtIndex(int index) {
        if (editingImages != null && index >= 0 && index < editingImages.size()) {
            editingImages.remove(index);
            addInfoMessage(JsfMessages.get("modifier.msg.imageRemoved"));
        }
        PrimeFaces.current().ajax().update(":contentPanels", ":growl");
    }

    /** Retire l'image de la liste d'édition. La suppression physique du fichier est reportée à l'enregistrement. */
    public void removeImageByUrl(String url) {
        if (editingImages != null && url != null && editingImages.removeIf(item -> item != null && url.equals(item.getUrl()))) {
            if (url.contains("/uploaded-images/") && removedImageUrlsToDeleteOnSave != null) {
                removedImageUrlsToDeleteOnSave.add(url);
            }
            if (uploadedUrlsToRevertOnCancel != null) uploadedUrlsToRevertOnCancel.remove(url);
            if (uploadedFileUrlToHash != null) uploadedFileUrlToHash.remove(url);
            addInfoMessage(JsfMessages.get("modifier.msg.imageRemovedPending"));
        }
        PrimeFaces.current().ajax().update(":contentPanels", ":growl");
    }

    public boolean isRecentlyAddedImage(String url) {
        String key = normalizeUrlKey(url);
        return key != null && !initialEditingImageUrlKeys.contains(key);
    }

    public List<Entity> completeInternalAlignmentTypes(String query) {
        if (entityRepository == null) {
            return new ArrayList<>();
        }
        String q = query != null ? query.trim() : "";
        if (q.isEmpty()) {
            return new ArrayList<>();
        }
        String langCode = (searchBean != null && StringUtils.hasText(searchBean.getLangSelected()))
                ? searchBean.getLangSelected() : "fr";
        List<Entity> candidates = entityRepository.searchByCodeOrLabelContains(q, langCode);
        Long currentId = applicationBean != null && applicationBean.getSelectedEntity() != null
                ? applicationBean.getSelectedEntity().getId() : null;
        Set<Long> alreadySelectedIds = internalAlignments == null ? new HashSet<>()
                : internalAlignments.stream()
                .filter(Objects::nonNull)
                .map(InternalAlignmentItem::getTargetTypeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return candidates.stream()
                .filter(Objects::nonNull)
                .filter(e -> e.getEntityType() != null && "TYPE".equals(e.getEntityType().getCode()))
                .filter(e -> currentId == null || !currentId.equals(e.getId()))
                .filter(e -> e.getId() == null || !alreadySelectedIds.contains(e.getId()))
                .limit(20)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public String internalAlignmentTypeToLabel(Entity entity) {
        if (entity == null) {
            return "";
        }

        String label = applicationBean.getEntityLabel(entity);
        String code = entity.getCode() != null ? entity.getCode() : "";
        if (StringUtils.hasText(code) && StringUtils.hasText(label) && !label.equalsIgnoreCase("Non renseigné")) {
            return code + " (" + label + ")";
        }
        return StringUtils.hasText(code) ? code : label;
    }

    public String getMatchTypeLabel(String matchType) {
        if ("CloseMatch".equals(matchType)) {
            return "CloseMatch";
        }
        return "ExactMatch";
    }

    public String matchTypeLabel(String matchType) {
        return getMatchTypeLabel(matchType);
    }

    public void addInternalAlignment() {
        if (selectedInternalAlignmentTypeId == null) {
            addWarnMessage(JsfMessages.get("modifier.msg.alignmentTypeRequired"));
            PrimeFaces.current().ajax().update(":contentPanels", ":growl");
            return;
        }
        Long targetId = selectedInternalAlignmentTypeId;
        Long currentId = applicationBean != null && applicationBean.getSelectedEntity() != null
                ? applicationBean.getSelectedEntity().getId() : null;
        if (currentId != null && currentId.equals(targetId)) {
            addWarnMessage(JsfMessages.get("modifier.msg.alignmentSelf"));
            PrimeFaces.current().ajax().update(":contentPanels", ":growl");
            return;
        }
        if (internalAlignments == null) {
            internalAlignments = new ArrayList<>();
        }
        boolean exists = internalAlignments.stream().anyMatch(item -> item != null && targetId.equals(item.getTargetTypeId()));
        if (exists) {
            addWarnMessage(JsfMessages.get("modifier.msg.alignmentDuplicate"));
            PrimeFaces.current().ajax().update(":contentPanels", ":growl");
            return;
        }
        Entity targetEntity = entityRepository != null ? entityRepository.findById(targetId).orElse(null) : null;
        internalAlignments.add(new InternalAlignmentItem(
                targetId,
                targetEntity != null ? targetEntity.getCode() : null,
                targetEntity != null && applicationBean != null ? applicationBean.getEntityLabel(targetEntity) : null,
                StringUtils.hasText(selectedInternalAlignmentMatchType) ? selectedInternalAlignmentMatchType : "ExactMatch"
        ));
        selectedInternalAlignmentTypeId = null;
        selectedInternalAlignmentMatchType = "ExactMatch";
        PrimeFaces.current().ajax().update(":contentPanels");
    }

    public void removeInternalAlignment(Long targetTypeId) {
        if (internalAlignments == null || targetTypeId == null) {
            return;
        }
        internalAlignments.removeIf(item -> item != null && targetTypeId.equals(item.getTargetTypeId()));
        PrimeFaces.current().ajax().update(":contentPanels");
    }

    public void addExternalAlignment() {
        String label = normalizeExternalAlignmentLabel(selectedExternalAlignmentLabel);
        String url = normalizeExternalAlignmentUrl(selectedExternalAlignmentUrl);
        if (!StringUtils.hasText(label) || !StringUtils.hasText(url)) {
            addWarnMessage(JsfMessages.get("modifier.msg.externalAlignmentRequired"));
            PrimeFaces.current().ajax().update(":contentPanels", ":growl");
            return;
        }
        if (!isValidHttpUrl(url)) {
            addWarnMessage(JsfMessages.get("modifier.msg.externalAlignmentUrlInvalid"));
            PrimeFaces.current().ajax().update(":contentPanels", ":growl");
            return;
        }
        if (externalAlignments == null) {
            externalAlignments = new ArrayList<>();
        }
        final String normalizedUrlKey = normalizeExternalAlignmentUrlForComparison(url);
        boolean exists = externalAlignments.stream().anyMatch(item -> item != null
                && normalizedUrlKey.equals(normalizeExternalAlignmentUrlForComparison(item.getUrl())));
        if (exists) {
            addWarnMessage(JsfMessages.get("modifier.msg.externalAlignmentDuplicate"));
            PrimeFaces.current().ajax().update(":contentPanels", ":growl");
            return;
        }
        externalAlignments.add(new ExternalAlignmentItem(
                null,
                label,
                url,
                "CloseMatch".equals(selectedExternalAlignmentMatchType) ? "CloseMatch" : "ExactMatch"));
        selectedExternalAlignmentLabel = null;
        selectedExternalAlignmentUrl = null;
        selectedExternalAlignmentMatchType = "ExactMatch";
        PrimeFaces.current().ajax().update(":contentPanels");
    }

    public void removeExternalAlignment(Integer index) {
        if (externalAlignments == null || index == null || index < 0 || index >= externalAlignments.size()) {
            return;
        }
        externalAlignments.remove(index.intValue());
        PrimeFaces.current().ajax().update(":contentPanels");
    }

    private void saveInternalAlignments(Entity sourceType) {
        Long sourceTypeId = sourceType.getId();
        if (sourceTypeId == null) {
            return;
        }
        List<Long> oldTargets = internalAlignmentRepository.findTargetIdsBySourceTypeId(sourceTypeId);
        internalAlignmentRepository.deleteBySourceTypeId(sourceTypeId);
        for (Long oldTargetId : oldTargets) {
            if (oldTargetId != null) {
                internalAlignmentRepository.deleteBySourceTypeIdAndTargetTypeId(oldTargetId, sourceTypeId);
            }
        }

        if (internalAlignments == null || internalAlignments.isEmpty()) {
            return;
        }

        for (InternalAlignmentItem item : internalAlignments) {
            if (item == null || item.getTargetTypeId() == null || item.getTargetTypeId().equals(sourceTypeId)) {
                continue;
            }
            Entity targetType = entityRepository.findById(item.getTargetTypeId()).orElse(null);
            if (targetType == null || targetType.getEntityType() == null || !"TYPE".equals(targetType.getEntityType().getCode())) {
                continue;
            }
            String matchType = "CloseMatch".equals(item.getMatchType()) ? "CloseMatch" : "ExactMatch";

            InternalAlignment direct = new InternalAlignment();
            direct.setId(new InternalAlignment.InternalAlignmentId(sourceTypeId, targetType.getId()));
            direct.setSourceType(sourceType);
            direct.setTargetType(targetType);
            direct.setMatchType(matchType);
            internalAlignmentRepository.save(direct);

            InternalAlignment reverse = new InternalAlignment();
            reverse.setId(new InternalAlignment.InternalAlignmentId(targetType.getId(), sourceTypeId));
            reverse.setSourceType(targetType);
            reverse.setTargetType(sourceType);
            reverse.setMatchType(matchType);
            internalAlignmentRepository.save(reverse);
        }
    }

    private void saveExternalAlignments(Entity sourceType) {
        if (sourceType == null || sourceType.getId() == null || externalAlignmentRepository == null) {
            return;
        }
        externalAlignmentRepository.deleteBySourceTypeId(sourceType.getId());
        if (externalAlignments == null || externalAlignments.isEmpty()) {
            return;
        }
        for (ExternalAlignmentItem item : externalAlignments) {
            if (item == null) {
                continue;
            }
            String label = normalizeExternalAlignmentLabel(item.getLabel());
            String url = normalizeExternalAlignmentUrl(item.getUrl());
            if (!StringUtils.hasText(label) || !StringUtils.hasText(url) || !isValidHttpUrl(url)) {
                continue;
            }
            ExternalAlignment alignment = new ExternalAlignment();
            alignment.setSourceType(sourceType);
            alignment.setLabel(label);
            alignment.setUrl(url);
            alignment.setMatchType("CloseMatch".equals(item.getMatchType()) ? "CloseMatch" : "ExactMatch");
            externalAlignmentRepository.save(alignment);
        }
    }

    private boolean isValidHttpUrl(String rawUrl) {
        if (!StringUtils.hasText(rawUrl)) {
            return false;
        }
        try {
            URI uri = URI.create(rawUrl.trim());
            String scheme = uri.getScheme();
            return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && StringUtils.hasText(uri.getHost());
        } catch (Exception ignored) {
            return false;
        }
    }

    private String normalizeExternalAlignmentLabel(String rawLabel) {
        if (!StringUtils.hasText(rawLabel)) {
            return "";
        }
        return rawLabel.trim().replaceAll("\\s+", " ");
    }

    private String normalizeExternalAlignmentUrl(String rawUrl) {
        if (!StringUtils.hasText(rawUrl)) {
            return "";
        }
        return rawUrl.trim();
    }

    private String normalizeExternalAlignmentUrlForComparison(String rawUrl) {
        String normalized = normalizeExternalAlignmentUrl(rawUrl).toLowerCase();
        if (normalized.endsWith("/")) {
            return normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private String normalizeUrlKey(String url) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        return url.trim().toLowerCase();
    }

    /**
     * Sauvegarde les modifications du référentiel.
     * Enregistre : code, label (selon langue choisie), description (selon langue choisie),
     * référence bibliographique ; ajoute l'utilisateur courant aux auteurs s'il n'y figure pas.
     */
    @Transactional
    public boolean saveModification() {

        Entity entityToUpdate = entityRepository.findById(applicationBean.getSelectedEntity().getId()).get();

        if (loginBean == null || loginBean.getCurrentUser() == null
                || !entityAuthorityService.canUpdate(loginBean.getCurrentUser(), entityToUpdate)) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    JsfMessages.get("common.growl.error"), JsfMessages.get("modifier.msg.noEditRights")));
            return false;
        }

        // Corpus externe (metadata)
        entityToUpdate.setMetadata(saveEntityMetadata(entityToUpdate));

        // Période(s) (remplacer la liste)
        entityToUpdate.getPeriodes().clear();
        if (periodes != null) {
            for (ReferenceOpentheso ref : periodes) {
                ReferenceOpentheso r = ReferenceOpentheso.builder()
                        .valeur(ref.getValeur())
                        .conceptId(ref.getConceptId())
                        .url(ref.getUrl())
                        .code(ReferenceOpenthesoEnum.PERIODE.name())
                        .entity(entityToUpdate)
                        .build();
                entityToUpdate.getPeriodes().add(referenceOpenthesoRepository.save(r));
            }
        }

        // Aire(s) de production (remplacer la liste)
        entityToUpdate.getProductions().clear();
        if (productions != null) {
            for (ReferenceOpentheso ref : productions) {
                ReferenceOpentheso r = ReferenceOpentheso.builder()
                        .valeur(ref.getValeur())
                        .conceptId(ref.getConceptId())
                        .url(ref.getUrl())
                        .code(ReferenceOpenthesoEnum.PRODUCTION.name())
                        .entity(entityToUpdate)
                        .build();
                entityToUpdate.getProductions().add(referenceOpenthesoRepository.save(r));
            }
        }

        // Aires de circulation (remplacer la liste)
        entityToUpdate.getAiresCirculation().clear();
        if (airesCirculation != null) {
            for (ReferenceOpentheso ref : airesCirculation) {
                ReferenceOpentheso r = ReferenceOpentheso.builder()
                        .valeur(ref.getValeur())
                        .conceptId(ref.getConceptId())
                        .url(ref.getUrl())
                        .code(ReferenceOpenthesoEnum.AIRE_CIRCULATION.name())
                        .entity(entityToUpdate)
                        .build();
                entityToUpdate.getAiresCirculation().add(referenceOpenthesoRepository.save(r));
            }
        }

        entityToUpdate.getAppellationsUsuelles().clear();
        if (appellationsUsuelles != null) {
            for (ReferenceOpentheso ref : appellationsUsuelles) {
                ReferenceOpentheso r = ReferenceOpentheso.builder()
                        .valeur(ref.getValeur())
                        .conceptId(ref.getConceptId())
                        .url(ref.getUrl())
                        .code(ReferenceOpenthesoEnum.APPELLATION_USUELLE.name())
                        .entity(entityToUpdate)
                        .build();
                entityToUpdate.getAppellationsUsuelles().add(referenceOpenthesoRepository.save(r));
            }
        }

        replaceEntityOpenthesoList(entityToUpdate, fonctionsUsage, ReferenceOpenthesoEnum.FONCTION_USAGE, Entity::getFonctionsUsage);
        if (entityToUpdate.getId() != null && referenceOpenthesoRepository != null) {
            referenceOpenthesoRepository.clearEntityCategorieFonctionnelleRefsToAires(entityToUpdate.getId());
        }
        entityToUpdate.setCategorieFonctionnelle(null);
        replaceEntityOpenthesoList(entityToUpdate, categoriesFonctionnelles, ReferenceOpenthesoEnum.CATEGORIE_FONCTIONNELLE,
                Entity::getCategoriesFonctionnelles);
        replaceEntityOpenthesoList(entityToUpdate, fabricationsFaconnage, ReferenceOpenthesoEnum.FABRICATION_FACONNAGE, Entity::getFabricationsFaconnage);
        replaceEntityOpenthesoList(entityToUpdate, couleursPate, ReferenceOpenthesoEnum.COULEUR_PATE, Entity::getCouleursPate);
        replaceEntityOpenthesoList(entityToUpdate, naturesPate, ReferenceOpenthesoEnum.NATURE_PATE, Entity::getNaturesPate);
        replaceEntityOpenthesoList(entityToUpdate, inclusionsPate, ReferenceOpenthesoEnum.INCLUSIONS, Entity::getInclusionsPate);
        replaceEntityOpenthesoList(entityToUpdate, cuissonsPostCuisson, ReferenceOpenthesoEnum.CUISSON_POST_CUISSON, Entity::getCuissonsPostCuisson);

        String newBib = (referenceBibliographiqueList != null && !referenceBibliographiqueList.isEmpty())
                ? referenceBibliographiqueList.stream()
                .filter(s -> s != null && !s.trim().isEmpty())
                .map(String::trim)
                .collect(Collectors.joining("; "))
                : null;
        entityToUpdate.setReferenceBibliographique((newBib != null && newBib.isEmpty()) ? null : newBib);

        // DescriptionDetail
        entityToUpdate.setDescriptionDetail(saveDescriptionDetail(entityToUpdate));

        // CaracteristiquePhysique
        entityToUpdate.setCaracteristiquePhysique(saveCaracteristiquePhysique(entityToUpdate));

        // DescriptionPate
        entityToUpdate.setDescriptionPate(saveDescriptionPate(entityToUpdate));

        // Description - Monnaies
        entityToUpdate.setDescriptionMonnaie(saveDescriptionMonnaie(entityToUpdate));

        //caracteristiquePhysiqueMonnaie -------
        entityToUpdate.setCaracteristiquePhysiqueMonnaie(saveCaracteristiquePhysiqueMonnaie(entityToUpdate));

        // Mise à jour des labels (remplacer, pas ajouter)
        if (entityToUpdate.getLabels() == null) {
            entityToUpdate.setLabels(new ArrayList<>());
        }
        entityToUpdate.getLabels().clear();
        if (noms != null) {
            for (NameItem item : noms) {
                if (item.getLangue() != null && StringUtils.hasText(item.getNom())) {
                    Label lbl = new Label();
                    lbl.setNom(item.getNom().trim());
                    lbl.setLangue(item.getLangue());
                    lbl.setEntity(entityToUpdate);
                    entityToUpdate.getLabels().add(lbl);
                }
            }
        }

        // Mise à jour des descriptions (remplacer, pas ajouter)
        if (entityToUpdate.getDescriptions() == null) {
            entityToUpdate.setDescriptions(new ArrayList<>());
        }
        entityToUpdate.getDescriptions().clear();
        if (descriptions != null) {
            for (DescriptionItem item : descriptions) {
                if (item.getLangue() != null && StringUtils.hasText(item.getValeur())) {
                    Description desc = new Description();
                    desc.setValeur(item.getValeur().trim());
                    desc.setLangue(item.getLangue());
                    desc.setEntity(entityToUpdate);
                    entityToUpdate.getDescriptions().add(desc);
                }
            }
        }

        // Ajouter l'utilisateur courant aux auteurs s'il n'y figure pas
        Utilisateur currentUser = loginBean != null ? loginBean.getCurrentUser() : null;
        if (currentUser != null && currentUser.getId() != null && utilisateurRepository != null) {
            Utilisateur managedUser = utilisateurRepository.findById(currentUser.getId()).orElse(null);
            if (managedUser != null) {
                List<Utilisateur> auteurs = entityToUpdate.getAuteurs();
                if (auteurs == null) {
                    entityToUpdate.setAuteurs(new ArrayList<>());
                    auteurs = entityToUpdate.getAuteurs();
                }
                boolean alreadyAuthor = auteurs.stream()
                        .anyMatch(u -> u.getId() != null && u.getId().equals(managedUser.getId()));
                if (!alreadyAuthor) {
                    auteurs.add(managedUser);
                }
            }
        }

        // Mise à jour des images (orphanRemoval : clear() déclenche la suppression des anciennes)
        if (entityToUpdate.getImages() != null) {
            entityToUpdate.getImages().clear();
        } else {
            entityToUpdate.setImages(new ArrayList<>());
        }
        if (editingImages != null) {
            for (EditingImageItem item : editingImages) {
                if (item != null && StringUtils.hasText(item.getUrl())) {
                    Image image = new Image();
                    image.setEntity(entityToUpdate);
                    image.setUrl(item.getUrl().trim());
                    image.setLegende(StringUtils.hasText(item.getLegende()) ? item.getLegende().trim() : null);
                    entityToUpdate.getImages().add(image);
                }
            }
        }

        // Mise à jour des auteurs scientifiques (groupe, série, type)
        List<AuteurScientifique> selectedScientificAuthors = resolveSelectedScientificAuthors();
        String savedEntityTypeCode = entityToUpdate.getEntityType() != null
                ? entityToUpdate.getEntityType().getCode() : null;
        if (supportsScientificAuthors(savedEntityTypeCode)) {
            applyScientificAuthorsToEntity(entityToUpdate, selectedScientificAuthors);
        }

        Entity entitySaved = entityRepository.save(entityToUpdate);

        if (EntityConstants.ENTITY_TYPE_GROUP.equals(savedEntityTypeCode)) {
            propagateScientificAuthors(entitySaved.getId(), selectedScientificAuthors, Set.of(
                    EntityConstants.ENTITY_TYPE_SERIES,
                    EntityConstants.ENTITY_TYPE_TYPE));
        } else if (EntityConstants.ENTITY_TYPE_SERIES.equals(savedEntityTypeCode)) {
            propagateScientificAuthors(entitySaved.getId(), selectedScientificAuthors, Set.of(
                    EntityConstants.ENTITY_TYPE_TYPE));
        }

        if (entitySaved.getEntityType() != null
                && "TYPE".equals(entitySaved.getEntityType().getCode())
                && internalAlignmentRepository != null
                && entityRepository != null) {
            saveInternalAlignments(entitySaved);
            saveExternalAlignments(entitySaved);
        }

        // Supprimer les fichiers physiques des images retirées par l'utilisateur
        if (entityImageService != null && removedImageUrlsToDeleteOnSave != null && !removedImageUrlsToDeleteOnSave.isEmpty()) {
            for (String url : removedImageUrlsToDeleteOnSave) {
                if (url != null && url.contains("/uploaded-images/")) {
                    entityImageService.deletePhysicalFileByUrl(url);
                }
            }
            removedImageUrlsToDeleteOnSave.clear();
        }

        if (entityToUpdate.getEntityType() != null && entityToUpdate.getEntityType().getId() != null) {
            long typeId = entityToUpdate.getEntityType().getId();
            if (typeId == 6) {
                collectionBean.saveCollectionGestionnaires(entitySaved);
            } else if (typeId == 1) {
                referenceBean.saveReferenceGestionnaires(entitySaved);
            } else if (typeId == 3 && canManageGroupHabilitations()) {
                saveUserPermissionsForGroup(entitySaved);
            }
        }

        applicationBean.setSelectedEntity(entitySaved);
        applicationBean.invalidateCatalogNavigationCache(entitySaved.getId());
        applicationBean.refreshZoteroBibliographyPresentation();

        editingEntity = false;
        resetCategoryDialogForm();

        treeBean.updateEntityInTree(entitySaved);
        treeBean.expandPathAndSelectEntity(entitySaved);

        applicationBean.getBreadCrumbElements().set(applicationBean.getBreadCrumbElements().size() - 1, entitySaved);

        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                JsfMessages.get("common.growl.success"), JsfMessages.get("common.save.success.detail")));

        log.info("Groupe mis à jour avec succès: {}", applicationBean.getSelectedEntity().getCode());
        return true;
    }

    private CaracteristiquePhysiqueMonnaie saveCaracteristiquePhysiqueMonnaie(Entity entityToUpdate) {
        CaracteristiquePhysiqueMonnaie caracteristiquePhysiqueMonnaie = entityToUpdate.getCaracteristiquePhysiqueMonnaie();
        if (caracteristiquePhysiqueMonnaie == null) {
            caracteristiquePhysiqueMonnaie = new CaracteristiquePhysiqueMonnaie();
            caracteristiquePhysiqueMonnaie.setEntity(entityToUpdate);
        }

        if (materiauxAutocompleteSelection != null && StringUtils.hasText(materiauxAutocompleteSelection.getSelectedTerm())) {
            ReferenceOpentheso m = conceptToReferenceOpentheso(materiauxAutocompleteSelection, ReferenceOpenthesoEnum.MATERIAUX.name(), entityToUpdate);
            caracteristiquePhysiqueMonnaie.setMateriaux(referenceOpenthesoRepository.save(m));
        } else {
            caracteristiquePhysiqueMonnaie.setMateriaux(null);
        }

        if (denominationAutocompleteSelection != null && StringUtils.hasText(denominationAutocompleteSelection.getSelectedTerm())) {
            ReferenceOpentheso m = conceptToReferenceOpentheso(denominationAutocompleteSelection, ReferenceOpenthesoEnum.DENOMINATION.name(), entityToUpdate);
            caracteristiquePhysiqueMonnaie.setDenomination(referenceOpenthesoRepository.save(m));
        } else {
            caracteristiquePhysiqueMonnaie.setDenomination(null);
        }

        caracteristiquePhysiqueMonnaie.setMetrologie(metrologie);

        if (valeurAutocompleteSelection != null && StringUtils.hasText(valeurAutocompleteSelection.getSelectedTerm())) {
            ReferenceOpentheso m = conceptToReferenceOpentheso(valeurAutocompleteSelection, ReferenceOpenthesoEnum.VALEUR.name(), entityToUpdate);
            caracteristiquePhysiqueMonnaie.setValeur(referenceOpenthesoRepository.save(m));
        } else {
            caracteristiquePhysiqueMonnaie.setValeur(null);
        }

        if (techniqueAutocompleteSelection != null && StringUtils.hasText(techniqueAutocompleteSelection.getSelectedTerm())) {
            ReferenceOpentheso m = conceptToReferenceOpentheso(techniqueAutocompleteSelection, ReferenceOpenthesoEnum.TECHNIQUE.name(), entityToUpdate);
            caracteristiquePhysiqueMonnaie.setTechnique(referenceOpenthesoRepository.save(m));
        } else {
            caracteristiquePhysiqueMonnaie.setTechnique(null);
        }

        return caracteristiquePhysiqueMonnaieRepository.save(caracteristiquePhysiqueMonnaie);
    }

    private EntityMetadata saveEntityMetadata(Entity entityToUpdate) {

        EntityMetadata entityMetadata = entityToUpdate.getMetadata();
        if (entityMetadata == null) {
            entityMetadata = new EntityMetadata();
            entityMetadata.setEntity(entityToUpdate);
        }

        String newCode = code != null ? code.trim() : null;
        if (!Objects.equals(newCode, entityToUpdate.getCode()) && newCode != null && !newCode.isEmpty()) {
            entityMetadata.setCode(newCode);
        }

        entityMetadata.setCommentaireDatation(commentaireDatation);

        String newBibliographie = bibliographie != null ? bibliographie.trim() : null;
        if (!Objects.equals(newBibliographie, entityToUpdate.getBibliographie())) {
            entityMetadata.setBibliographie(newBibliographie);
        }

        if (zoteroApiService != null) {
            String zJson = zoteroApiService.serializeItemKeysJson(
                    zoteroAttachedItems.stream()
                            .map(ZoteroAttachedLine::getKey)
                            .filter(k -> k != null && !k.isBlank())
                            .map(String::trim)
                            .toList());
            entityMetadata.setZoteroItemKeys(zJson);
        }

        entityMetadata.setAlignementExterne(alignementExterne != null && !alignementExterne.isBlank() ? alignementExterne.trim() : null);

        entityMetadata.setTypologieScientifique(typologieScientifique);

        entityMetadata.setIdentifiantPerenne(identifiantPerenne);

        entityMetadata.setAncienneVersion(ancienneVersion);

        entityMetadata.setTpq(tpq);

        entityMetadata.setTaq(taq);

        entityMetadata.setRelationImitation(
                relationImitationAutocompleteSelection != null
                        && StringUtils.hasText(relationImitationAutocompleteSelection.getSelectedTerm())
                        ? relationImitationAutocompleteSelection.getSelectedTerm().trim()
                        : null
        );
        entityMetadata.setDenominationInstrumentum(
                denominationInstrumentumAutocompleteSelection != null
                        && StringUtils.hasText(denominationInstrumentumAutocompleteSelection.getSelectedTerm())
                        ? denominationInstrumentumAutocompleteSelection.getSelectedTerm().trim()
                        : null
        );

        entityMetadata.setAteliers((ateliers != null && !ateliers.isEmpty())
                ? String.join("; ", ateliers.stream().filter(s -> s != null && !s.isBlank()).toList())
                : null);

        entityMetadata.setAttestations((attestations != null && !attestations.isEmpty())
                ? String.join("; ", attestations.stream().filter(s -> s != null && !s.isBlank()).toList())
                : null);

        entityMetadata.setSitesArcheologiques((sitesArcheologiques != null && !sitesArcheologiques.isEmpty())
                ? String.join("; ", sitesArcheologiques.stream().filter(s -> s != null && !s.isBlank()).toList())
                : null);

        entityMetadata.setReference((referentiels != null && !referentiels.isEmpty())
                ? String.join("; ", referentiels.stream().filter(s -> s != null && !s.isBlank()).toList())
                : null);

        entityMetadata.setCorpusExterne(corpusExterne != null && !corpusExterne.isBlank() ? corpusExterne.trim() : null);
        entityMetadata.setCorpusLies(serializeCorpusLies(corpusLies));

        String newCommentaire = commentaire != null ? commentaire.trim() : null;
        entityMetadata.setCommentaire(newCommentaire);

        return entityMetadataRepository.save(entityMetadata);
    }

    private CaracteristiquePhysique saveCaracteristiquePhysique(Entity entityToUpdate) {

        CaracteristiquePhysique caracteristiquePhysique = entityToUpdate.getCaracteristiquePhysique();
        if (caracteristiquePhysique == null) {
            caracteristiquePhysique = new CaracteristiquePhysique();
            caracteristiquePhysique.setEntity(entityToUpdate);
        }

        if (metrologieAutocompleteSelection != null && StringUtils.hasText(metrologieAutocompleteSelection.getSelectedTerm())) {
            ReferenceOpentheso m = conceptToReferenceOpentheso(metrologieAutocompleteSelection, ReferenceOpenthesoEnum.METROLOGIE.name(), entityToUpdate);
            caracteristiquePhysique.setMetrologie(referenceOpenthesoRepository.save(m));
        } else {
            caracteristiquePhysique.setMetrologie(null);
        }

        if (materiauxAutocompleteSelection != null && StringUtils.hasText(materiauxAutocompleteSelection.getSelectedTerm())) {
            ReferenceOpentheso m = conceptToReferenceOpentheso(materiauxAutocompleteSelection, ReferenceOpenthesoEnum.MATERIAUX.name(), entityToUpdate);
            caracteristiquePhysique.setMateriaux(referenceOpenthesoRepository.save(m));
        } else {
            caracteristiquePhysique.setMateriaux(null);
        }

        if (formeAutocompleteSelection != null && StringUtils.hasText(formeAutocompleteSelection.getSelectedTerm())) {
            ReferenceOpentheso f = conceptToReferenceOpentheso(formeAutocompleteSelection, ReferenceOpenthesoEnum.FORME.name(), entityToUpdate);
            caracteristiquePhysique.setForme(referenceOpenthesoRepository.save(f));
        } else {
            caracteristiquePhysique.setForme(null);
        }

        if (dimensionsAutocompleteSelection != null && StringUtils.hasText(dimensionsAutocompleteSelection.getSelectedTerm())) {
            ReferenceOpentheso f = conceptToReferenceOpentheso(dimensionsAutocompleteSelection, ReferenceOpenthesoEnum.DIMENSIONS.name(), entityToUpdate);
            caracteristiquePhysique.setDimensions(referenceOpenthesoRepository.save(f));
        } else {
            caracteristiquePhysique.setDimensions(null);
        }

        if (techniqueAutocompleteSelection != null && StringUtils.hasText(techniqueAutocompleteSelection.getSelectedTerm())) {
            ReferenceOpentheso f = conceptToReferenceOpentheso(techniqueAutocompleteSelection, ReferenceOpenthesoEnum.TECHNIQUE.name(), entityToUpdate);
            caracteristiquePhysique.setTechnique(referenceOpenthesoRepository.save(f));
        } else {
            caracteristiquePhysique.setTechnique(null);
        }

        return caracteristiquePhysiqueRepository.save(caracteristiquePhysique);
    }

    private DescriptionPate saveDescriptionPate(Entity entityToUpdate) {

        DescriptionPate descriptionPate = entityToUpdate.getDescriptionPate();
        if ( descriptionPate== null) {
            descriptionPate = new DescriptionPate();
            descriptionPate.setEntity(entityToUpdate);
        }

        descriptionPate.setDescription(this.descriptionPate);

        return descriptionPateRepository.save(descriptionPate);
    }

    private DescriptionDetail saveDescriptionDetail(Entity entityToUpdate) {

        DescriptionDetail descriptionDetail = entityToUpdate.getDescriptionDetail();
        if (descriptionDetail == null) {
            descriptionDetail = new DescriptionDetail();
            descriptionDetail.setEntity(entityToUpdate);
        }

        descriptionDetail.setDecors(decors != null && !decors.trim().isEmpty() ? decors.trim() : null);

        descriptionDetail.setMarques(marques != null && !marques.trim().isEmpty() ? marques.trim() : null);

        return descriptionDetailRepository.save(descriptionDetail);
    }

    private DescriptionMonnaie saveDescriptionMonnaie(Entity entityToUpdate) {
        DescriptionMonnaie dmToUpdate = entityToUpdate.getDescriptionMonnaie();
        if (dmToUpdate == null) {
            dmToUpdate = new DescriptionMonnaie();
        }
        dmToUpdate.setEntity(entityToUpdate);
        dmToUpdate.setDroit(droit);
        dmToUpdate.setLegendeDroit(legendeDroit);
        dmToUpdate.setRevers(revers);
        dmToUpdate.setLegendeRevers(legendeRevers);
        return descriptionMonnaieRepository.save(dmToUpdate);
    }

    /** Annule le mode édition et rafraîchit l'entité depuis la base. */
    public void cancelEditingGroupe() {
        editingEntity = false;
        resetCategoryDialogForm();
        if (applicationBean != null && applicationBean.getSelectedEntity() != null && applicationBean.getSelectedEntity().getId() != null) {
            applicationBean.setSelectedEntity(
                    entityRepository.findById(applicationBean.getSelectedEntity().getId())
                            .orElse(applicationBean.getSelectedEntity()));
            applicationBean.refreshZoteroBibliographyPresentation();
        }
    }

    private void updateAvailableTmpLanguagesForDefinition() {
        if (availableLanguages == null) {
            availableLanguages = langueRepository.findAllByOrderByNomAsc();
        }
        availableTmpLanguagesForDefinition = availableLanguages.stream()
                .filter(langue ->  !isLangueAlreadyUsedInDescriptions(langue.getCode(), descriptions))
                .toList();
    }

    private void updateAvailableTmpLanguagesForLabel() {
        if (availableLanguages == null) {
            availableLanguages = langueRepository.findAllByOrderByNomAsc();
        }
        availableTmpLanguagesForLabel = availableLanguages.stream()
                .filter(langue -> !isLangueAlreadyUsedInLabels(langue.getCode(), noms))
                .collect(Collectors.toList());
    }

    public void addAireCirculationFromAutocomplete() {
        if (aireCirculationAutocompleteSelection == null || aireCirculationAutocompleteSelection.getSelectedTerm() == null) return;
        String valeur = aireCirculationAutocompleteSelection.getSelectedTerm().trim();
        if (valeur.isEmpty()) return;
        if (airesCirculation == null) airesCirculation = new ArrayList<>();
        // Ne pas autoriser les doublons (comparaison insensible à la casse)
        boolean dejaPresent = airesCirculation.stream()
                .anyMatch(ref -> ref.getValeur() != null && ref.getValeur().equalsIgnoreCase(valeur));
        if (dejaPresent) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN,
                            JsfMessages.get("modifier.msg.valueAlreadyPresent.summary"),
                            JsfMessages.format("modifier.msg.valueAlreadyPresent.areasCirculation", valeur)));
            return;
        }
        airesCirculation.add(ReferenceOpentheso.builder()
                .code(ReferenceOpenthesoEnum.AIRE_CIRCULATION.name())
                .valeur(valeur)
                .conceptId(aireCirculationAutocompleteSelection.getIdConcept())
                .url(aireCirculationAutocompleteSelection.getUri())
                .build());
        aireCirculationAutocompleteSelection = new PactolsConcept();
    }

    public void deleteAireCirculation(String valeur) {
        if (airesCirculation == null) return;
        // Supprimer uniquement la première occurrence (liste mutable pour éviter UnsupportedOperationException)
        for (int i = 0; i < airesCirculation.size(); i++) {
            if (airesCirculation.get(i).getValeur() != null
                    && airesCirculation.get(i).getValeur().equalsIgnoreCase(valeur)) {
                airesCirculation.remove(i);
                break;
            }
        }
    }

    public void addPeriodeFromAutocomplete() {
        if (periodeAutocompleteSelection == null || periodeAutocompleteSelection.getSelectedTerm() == null) return;
        String valeur = periodeAutocompleteSelection.getSelectedTerm().trim();
        if (valeur.isEmpty()) return;
        if (periodes == null) periodes = new ArrayList<>();
        boolean dejaPresent = periodes.stream()
                .anyMatch(ref -> ref.getValeur() != null && ref.getValeur().equalsIgnoreCase(valeur));
        if (dejaPresent) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN,
                            JsfMessages.get("modifier.msg.valueAlreadyPresent.summary"),
                            JsfMessages.format("modifier.msg.valueAlreadyPresent.periods", valeur)));
            return;
        }
        periodes.add(ReferenceOpentheso.builder()
                .code(ReferenceOpenthesoEnum.PERIODE.name())
                .valeur(valeur)
                .conceptId(periodeAutocompleteSelection.getIdConcept())
                .url(periodeAutocompleteSelection.getUri())
                .build());
        periodeAutocompleteSelection = new PactolsConcept();
    }

    public void deletePeriode(String valeur) {
        if (periodes == null) return;
        for (int i = 0; i < periodes.size(); i++) {
            if (periodes.get(i).getValeur() != null
                    && periodes.get(i).getValeur().equalsIgnoreCase(valeur)) {
                periodes.remove(i);
                break;
            }
        }
    }

    public void addFonctionUsageFromAutocomplete() {
        if (fonctionsUsage == null) fonctionsUsage = new ArrayList<>();
        addOpenthesoFromAutocompleteList(fonctionsUsage, fonctionUsageAutocompleteSelection,
                ReferenceOpenthesoEnum.FONCTION_USAGE, "modifier.opentheso.list.fonctionsUsages");
        fonctionUsageAutocompleteSelection = new PactolsConcept();
    }

    public void deleteFonctionUsage(String valeur) {
        removeOpenthesoByValeurIgnoreCase(fonctionsUsage, valeur);
    }

    public void addCategorieFonctionnelleFromAutocomplete() {
        if (categoriesFonctionnelles == null) categoriesFonctionnelles = new ArrayList<>();
        addOpenthesoFromAutocompleteList(categoriesFonctionnelles, categorieFonctionnelleAutocompleteSelection,
                ReferenceOpenthesoEnum.CATEGORIE_FONCTIONNELLE, "modifier.opentheso.list.categoriesFonctionnelles");
        categorieFonctionnelleAutocompleteSelection = new PactolsConcept();
    }

    public void deleteCategorieFonctionnelle(String valeur) {
        removeOpenthesoByValeurIgnoreCase(categoriesFonctionnelles, valeur);
    }

    public void addFabricationFaconnageFromAutocomplete() {
        if (fabricationsFaconnage == null) fabricationsFaconnage = new ArrayList<>();
        addOpenthesoFromAutocompleteList(fabricationsFaconnage, fabricationFaconnageAutocompleteSelection,
                ReferenceOpenthesoEnum.FABRICATION_FACONNAGE, "modifier.opentheso.list.fabrications");
        fabricationFaconnageAutocompleteSelection = new PactolsConcept();
    }

    public void deleteFabricationFaconnage(String valeur) {
        removeOpenthesoByValeurIgnoreCase(fabricationsFaconnage, valeur);
    }

    public void addCouleurPateFromAutocomplete() {
        if (couleursPate == null) couleursPate = new ArrayList<>();
        addOpenthesoFromAutocompleteList(couleursPate, couleurPateAutocompleteSelection,
                ReferenceOpenthesoEnum.COULEUR_PATE, "modifier.opentheso.list.couleursPate");
        couleurPateAutocompleteSelection = new PactolsConcept();
    }

    public void deleteCouleurPate(String valeur) {
        removeOpenthesoByValeurIgnoreCase(couleursPate, valeur);
    }

    public void addNaturePateFromAutocomplete() {
        if (naturesPate == null) naturesPate = new ArrayList<>();
        addOpenthesoFromAutocompleteList(naturesPate, naturePateAutocompleteSelection,
                ReferenceOpenthesoEnum.NATURE_PATE, "modifier.opentheso.list.naturesPate");
        naturePateAutocompleteSelection = new PactolsConcept();
    }

    public void deleteNaturePate(String valeur) {
        removeOpenthesoByValeurIgnoreCase(naturesPate, valeur);
    }

    public void addInclusionsPateFromAutocomplete() {
        if (inclusionsPate == null) inclusionsPate = new ArrayList<>();
        addOpenthesoFromAutocompleteList(inclusionsPate, inclusionsAutocompleteSelection,
                ReferenceOpenthesoEnum.INCLUSIONS, "modifier.opentheso.list.inclusions");
        inclusionsAutocompleteSelection = new PactolsConcept();
    }

    public void deleteInclusionsPate(String valeur) {
        removeOpenthesoByValeurIgnoreCase(inclusionsPate, valeur);
    }

    public void addCuissonPostCuissonFromAutocomplete() {
        if (cuissonsPostCuisson == null) cuissonsPostCuisson = new ArrayList<>();
        addOpenthesoFromAutocompleteList(cuissonsPostCuisson, cuissonPostCuissonAutocompleteSelection,
                ReferenceOpenthesoEnum.CUISSON_POST_CUISSON, "modifier.opentheso.list.cuissons");
        cuissonPostCuissonAutocompleteSelection = new PactolsConcept();
    }

    public void deleteCuissonPostCuisson(String valeur) {
        removeOpenthesoByValeurIgnoreCase(cuissonsPostCuisson, valeur);
    }

    public void addProductionFromAutocomplete() {
        if (productionAutocompleteSelection == null || productionAutocompleteSelection.getSelectedTerm() == null) return;
        String valeur = productionAutocompleteSelection.getSelectedTerm().trim();
        if (valeur.isEmpty()) return;
        if (productions == null) productions = new ArrayList<>();
        boolean dejaPresent = productions.stream()
                .anyMatch(ref -> ref.getValeur() != null && ref.getValeur().equalsIgnoreCase(valeur));
        if (dejaPresent) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN,
                            JsfMessages.get("modifier.msg.valueAlreadyPresent.summary"),
                            JsfMessages.format("modifier.msg.valueAlreadyPresent.productionAreas", valeur)));
            return;
        }
        productions.add(ReferenceOpentheso.builder()
                .code(ReferenceOpenthesoEnum.PRODUCTION.name())
                .valeur(valeur)
                .conceptId(productionAutocompleteSelection.getIdConcept())
                .url(productionAutocompleteSelection.getUri())
                .build());
        productionAutocompleteSelection = new PactolsConcept();
    }

    public void deleteProduction(String valeur) {
        if (productions == null) return;
        for (int i = 0; i < productions.size(); i++) {
            if (productions.get(i).getValeur() != null
                    && productions.get(i).getValeur().equalsIgnoreCase(valeur)) {
                productions.remove(i);
                break;
            }
        }
    }

    public void addAppellationUsuelleFromAutocomplete() {
        if (appellationAutocompleteSelection == null || appellationAutocompleteSelection.getSelectedTerm() == null) return;
        String valeur = appellationAutocompleteSelection.getSelectedTerm().trim();
        if (valeur.isEmpty()) return;
        if (appellationsUsuelles == null) appellationsUsuelles = new ArrayList<>();
        boolean dejaPresent = appellationsUsuelles.stream()
                .anyMatch(ref -> ref.getValeur() != null && ref.getValeur().equalsIgnoreCase(valeur));
        if (dejaPresent) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN,
                            JsfMessages.get("modifier.msg.valueAlreadyPresent.summary"),
                            JsfMessages.format("modifier.msg.valueAlreadyPresent.usualNames", valeur)));
            return;
        }
        appellationsUsuelles.add(ReferenceOpentheso.builder()
                .code(ReferenceOpenthesoEnum.APPELLATION_USUELLE.name())
                .valeur(valeur)
                .conceptId(appellationAutocompleteSelection.getIdConcept())
                .url(appellationAutocompleteSelection.getUri())
                .build());
        appellationAutocompleteSelection = new PactolsConcept();
    }

    public void deleteAppellationUsuelle(String valeur) {
        if (appellationsUsuelles == null) return;
        for (int i = 0; i < appellationsUsuelles.size(); i++) {
            if (appellationsUsuelles.get(i).getValeur() != null
                    && appellationsUsuelles.get(i).getValeur().equalsIgnoreCase(valeur)) {
                appellationsUsuelles.remove(i);
                break;
            }
        }
    }

    /** Appelé quand l'utilisateur ajoute un atelier (compatibilité avec ancien flux). Les chips mettent à jour ateliers directement. */
    public void saveAteliers() {
        if (ateliersValue != null && !ateliersValue.isBlank()) {
            if (ateliers == null) ateliers = new ArrayList<>();
            ateliers.add(ateliersValue.trim());
            ateliersValue = "";
        }
    }

    public void saveReferences() {
        if (referentielValue != null && !referentielValue.isBlank()) {
            if (referentiels == null) referentiels = new ArrayList<>();
            referentiels.add(referentielValue.trim());
            referentielValue = "";
        }
    }

    public void saveAttestations() {
        if (attestationValue != null && !attestationValue.isBlank()) {
            if (attestations == null) attestations = new ArrayList<>();
            attestations.add(attestationValue.trim());
            attestationValue = "";
        }
    }

    public void saveSitesArcheologiques() {
        if (siteArcheologiqueValue != null && !siteArcheologiqueValue.isBlank()) {
            if (sitesArcheologiques == null) sitesArcheologiques = new ArrayList<>();
            sitesArcheologiques.add(siteArcheologiqueValue.trim());
            siteArcheologiqueValue = "";
        }
    }

    public void addCorpusLie() {
        String label = corpusLieLabel != null ? corpusLieLabel.trim() : "";
        String url = corpusLieUrl != null ? corpusLieUrl.trim() : "";
        if (!StringUtils.hasText(label) || !StringUtils.hasText(url)) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("modifier.corpus.title"),
                            JsfMessages.get("modifier.corpus.labelUrlRequired")));
            return;
        }
        String normalizedUrl = url;
        if (normalizedUrl.toLowerCase().startsWith("www.")) {
            normalizedUrl = "https://" + normalizedUrl;
        }
        if (!(normalizedUrl.startsWith("http://") || normalizedUrl.startsWith("https://"))) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("modifier.corpus.title"),
                            JsfMessages.get("modifier.corpus.urlInvalid")));
            return;
        }
        final String normalizedUrlFinal = normalizedUrl;
        if (corpusLies == null) corpusLies = new ArrayList<>();
        boolean duplicate = corpusLies.stream().anyMatch(it ->
                it != null
                        && it.getLabel() != null
                        && it.getUrl() != null
                        && it.getLabel().trim().equalsIgnoreCase(label)
                        && it.getUrl().trim().equalsIgnoreCase(normalizedUrlFinal));
        if (duplicate) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("modifier.corpus.title"),
                            JsfMessages.get("modifier.corpus.duplicate")));
            return;
        }
        corpusLies.add(new CorpusLinkItem(label, normalizedUrlFinal));
        corpusLieLabel = null;
        corpusLieUrl = null;
    }

    public void removeCorpusLieFromEvent(ActionEvent event) {
        if (corpusLies == null || corpusLies.isEmpty() || event == null || event.getComponent() == null) {
            return;
        }
        Object rawIndex = event.getComponent().getAttributes().get("corpusIndex");
        if (rawIndex == null) {
            return;
        }
        int index = rawIndex instanceof Number number ? number.intValue() : Integer.parseInt(String.valueOf(rawIndex));
        if (index < 0 || index >= corpusLies.size()) {
            return;
        }
        corpusLies.remove(index);
    }

    private static boolean safeEqualsIgnoreCaseTrim(String a, String b) {
        String aa = a != null ? a.trim() : "";
        String bb = b != null ? b.trim() : "";
        return aa.equalsIgnoreCase(bb);
    }

    private static List<CorpusLinkItem> parseCorpusLies(String raw) {
        if (!StringUtils.hasText(raw)) {
            return new ArrayList<>();
        }
        String[] entries = raw.split("[;；]");
        List<CorpusLinkItem> out = new ArrayList<>();
        for (String e : entries) {
            if (!StringUtils.hasText(e)) continue;
            String t = e.trim();
            if (t.isEmpty()) continue;
            String[] pair = t.split("\\|", 2);
            if (pair.length < 2) {
                // compat: ancien texte libre -> ignoré (nouveau champ exige label+url)
                continue;
            }
            String label = pair[0] != null ? pair[0].trim() : "";
            String url = pair[1] != null ? pair[1].trim() : "";
            if (!StringUtils.hasText(label) || !StringUtils.hasText(url)) continue;
            boolean dup = out.stream().anyMatch(it ->
                    it != null
                            && safeEqualsIgnoreCaseTrim(it.getLabel(), label)
                            && safeEqualsIgnoreCaseTrim(it.getUrl(), url));
            if (!dup) {
                out.add(new CorpusLinkItem(label, url));
            }
        }
        return out;
    }

    private static String serializeCorpusLies(List<CorpusLinkItem> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        List<String> parts = new ArrayList<>();
        for (CorpusLinkItem it : list) {
            if (it == null) continue;
            String label = it.getLabel() != null ? it.getLabel().trim() : "";
            String url = it.getUrl() != null ? it.getUrl().trim() : "";
            if (!StringUtils.hasText(label) || !StringUtils.hasText(url)) continue;
            // '|' et ';' sont réservés par le format de stockage
            label = label.replace("|", " ").replace(";", " ").replace("；", " ").trim();
            url = url.replace("|", "%7C").replace(";", "%3B").replace("；", "%3B").trim();
            parts.add(label + "|" + url);
        }
        if (parts.isEmpty()) {
            return null;
        }
        return String.join("; ", parts);
    }

    private static PactolsConcept refToConcept(ReferenceOpentheso ref) {
        return ref != null ? new PactolsConcept(ref.getConceptId(), ref.getUrl(), ref.getValeur()) : new PactolsConcept();
    }

    private boolean supportsScientificAuthors(String typeCode) {
        return EntityConstants.ENTITY_TYPE_GROUP.equals(typeCode)
                || EntityConstants.ENTITY_TYPE_SERIES.equals(typeCode)
                || EntityConstants.ENTITY_TYPE_TYPE.equals(typeCode);
    }

    /**
     * Réutilise le cache consultation Zotero si disponible ; sinon clés brutes (pas d'HTTP bloquant).
     */
    private List<ZoteroAttachedLine> loadZoteroAttachedItemsForEdit(Entity entity) {
        List<ZoteroAttachedLine> items = new ArrayList<>();
        if (entity == null || zoteroApiService == null || !StringUtils.hasText(entity.getZoteroItemKeys())) {
            return items;
        }
        List<String> keys = zoteroApiService.parseItemKeysJson(entity.getZoteroItemKeys());
        if (keys.isEmpty()) {
            return items;
        }
        Map<String, String> labelByKey = new HashMap<>();
        if (applicationBean != null
                && entity.getId() != null
                && entity.getId().equals(applicationBean.getSelectedEntity() != null
                        ? applicationBean.getSelectedEntity().getId() : null)) {
            List<ZoteroSearchHit> cachedHits = applicationBean.getZoteroBibliographyDisplayHits();
            if (cachedHits != null) {
                for (ZoteroSearchHit hit : cachedHits) {
                    if (hit != null && StringUtils.hasText(hit.getKey())) {
                        labelByKey.put(hit.getKey(), StringUtils.hasText(hit.getLabel()) ? hit.getLabel() : hit.getKey());
                    }
                }
            }
        }
        for (String key : keys) {
            if (!StringUtils.hasText(key)) {
                continue;
            }
            items.add(new ZoteroAttachedLine(key, labelByKey.getOrDefault(key, key)));
        }
        return items;
    }

    /**
     * Charge la liste des auteurs scientifiques uniquement pour groupe/série/type,
     * avec cache session pour éviter un {@code findAll} à chaque ouverture.
     */
    private void loadScientificAuthorsForEdit(Entity entity, String entityTypeCode) {
        if (!supportsScientificAuthors(entityTypeCode)) {
            // Ne pas vider le cache session availableScientificAuthors.
            selectedScientificAuthorIds = new ArrayList<>();
            return;
        }
        ensureAvailableScientificAuthorsLoaded();
        if (entity.getAuteursScientifiques() != null) {
            selectedScientificAuthorIds = entity.getAuteursScientifiques().stream()
                    .filter(Objects::nonNull)
                    .map(AuteurScientifique::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(ArrayList::new));
        } else {
            selectedScientificAuthorIds = new ArrayList<>();
        }
    }

    private void ensureAvailableScientificAuthorsLoaded() {
        if (availableScientificAuthorsLoaded) {
            return;
        }
        if (auteurScientifiqueRepository != null) {
            availableScientificAuthors = auteurScientifiqueRepository.findAllByOrderByNomAscPrenomAsc();
        } else {
            availableScientificAuthors = new ArrayList<>();
        }
        availableScientificAuthorsLoaded = true;
    }

    /** Invalide le cache session des auteurs scientifiques (après CRUD auteurs). */
    public void invalidateAvailableScientificAuthorsCache() {
        availableScientificAuthors = new ArrayList<>();
        availableScientificAuthorsLoaded = false;
    }

    private List<AuteurScientifique> resolveSelectedScientificAuthors() {
        if (auteurScientifiqueRepository == null || selectedScientificAuthorIds == null) {
            return new ArrayList<>();
        }
        List<AuteurScientifique> authors = new ArrayList<>();
        for (Long authorId : selectedScientificAuthorIds) {
            if (authorId == null) {
                continue;
            }
            auteurScientifiqueRepository.findById(authorId).ifPresent(authors::add);
        }
        return authors;
    }

    private void applyScientificAuthorsToEntity(Entity entity, List<AuteurScientifique> authors) {
        if (entity == null) {
            return;
        }
        if (entity.getAuteursScientifiques() == null) {
            entity.setAuteursScientifiques(new ArrayList<>());
        } else {
            entity.getAuteursScientifiques().clear();
        }
        if (authors != null && !authors.isEmpty()) {
            entity.getAuteursScientifiques().addAll(authors);
        }
    }

    private void propagateScientificAuthors(Long rootId, List<AuteurScientifique> authors, Set<String> targetTypeCodes) {
        if (rootId == null || entityRelationRepository == null || targetTypeCodes == null || targetTypeCodes.isEmpty()) {
            return;
        }
        List<Object[]> relations = entityRelationRepository.findAllDescendantRelations(rootId);
        if (relations == null || relations.isEmpty()) {
            return;
        }
        Set<Long> descendantIds = new HashSet<>();
        for (Object[] row : relations) {
            if (row != null && row.length > 1 && row[1] != null) {
                descendantIds.add(((Number) row[1]).longValue());
            }
        }
        if (descendantIds.isEmpty()) {
            return;
        }
        List<Entity> descendants = entityRepository.findByIdInWithEntityType(descendantIds);
        int updated = 0;
        for (Entity descendant : descendants) {
            if (descendant == null || descendant.getEntityType() == null) {
                continue;
            }
            if (!targetTypeCodes.contains(descendant.getEntityType().getCode())) {
                continue;
            }
            Entity managed = entityRepository.findById(descendant.getId()).orElse(null);
            if (managed == null) {
                continue;
            }
            applyScientificAuthorsToEntity(managed, authors);
            entityRepository.save(managed);
            updated++;
        }
        if (updated > 0) {
            log.info("{} entité(s) ont hérité des auteurs scientifiques de l'entité id={}", updated, rootId);
        }
    }

    private void saveUserPermissionsForGroup(Entity savedGroup) {
        if (userPermissionRepository == null || savedGroup == null || savedGroup.getId() == null) return;
        userPermissionRepository.deleteByEntityIdAndRole(savedGroup.getId(), PermissionRoleEnum.REDACTEUR.getLabel());
        userPermissionRepository.deleteByEntityIdAndRole(savedGroup.getId(), PermissionRoleEnum.VALIDEUR.getLabel());
        userPermissionRepository.deleteByEntityIdAndRole(savedGroup.getId(), PermissionRoleEnum.RELECTEUR.getLabel());
        Set<Long> alreadyAssigned = new HashSet<>();
        if (assignedRedacteurIds != null) {
            for (Long userId : assignedRedacteurIds) {
                Utilisateur u = resolveUtilisateur(userId);
                if (u != null && u.getId() != null && alreadyAssigned.add(u.getId())) {
                    saveUserPermission(savedGroup, u, PermissionRoleEnum.REDACTEUR.getLabel());
                }
            }
        }
        if (assignedValidateurIds != null) {
            for (Long userId : assignedValidateurIds) {
                Utilisateur u = resolveUtilisateur(userId);
                if (u != null && u.getId() != null && alreadyAssigned.add(u.getId())) {
                    saveUserPermission(savedGroup, u, PermissionRoleEnum.VALIDEUR.getLabel());
                }
            }
        }
        if (assignedRelecteurIds != null) {
            for (Long userId : assignedRelecteurIds) {
                Utilisateur u = resolveUtilisateur(userId);
                if (u != null && u.getId() != null && alreadyAssigned.add(u.getId())) {
                    saveUserPermission(savedGroup, u, PermissionRoleEnum.RELECTEUR.getLabel());
                }
            }
        }
    }

    private void saveUserPermission(Entity savedGroup, Utilisateur utilisateur, String role) {
        UserPermission.UserPermissionId id = new UserPermission.UserPermissionId();
        id.setUserId(utilisateur.getId());
        id.setEntityId(savedGroup.getId());
        if (!userPermissionRepository.existsById(id)) {
            UserPermission permission = new UserPermission();
            permission.setUtilisateur(utilisateur);
            permission.setEntity(savedGroup);
            permission.setId(id);
            permission.setRole(role);
            permission.setCreateDate(LocalDateTime.now());
            userPermissionRepository.save(permission);
        }
    }

    private Utilisateur resolveUtilisateur(Object value) {
        if (value == null || utilisateurRepository == null) return null;
        if (value instanceof Utilisateur u) return u;
        Long userId = null;
        if (value instanceof Long l) userId = l;
        else if (value instanceof Number n) userId = n.longValue();
        else if (value instanceof String s && !s.isBlank()) {
            try { userId = Long.parseLong(s.trim()); } catch (NumberFormatException e) { return null; }
        }
        return userId != null ? utilisateurRepository.findById(userId).orElse(null) : null;
    }

    private void replaceEntityOpenthesoList(Entity entityToUpdate, List<ReferenceOpentheso> edited,
                                            ReferenceOpenthesoEnum code,
                                            java.util.function.Function<Entity, List<ReferenceOpentheso>> listAccessor) {
        List<ReferenceOpentheso> target = listAccessor.apply(entityToUpdate);
        target.clear();
        if (edited == null) {
            return;
        }
        for (ReferenceOpentheso ref : edited) {
            ReferenceOpentheso r = ReferenceOpentheso.builder()
                    .valeur(ref.getValeur())
                    .conceptId(ref.getConceptId())
                    .url(ref.getUrl())
                    .code(code.name())
                    .entity(entityToUpdate)
                    .build();
            target.add(referenceOpenthesoRepository.save(r));
        }
    }

    private void addOpenthesoFromAutocompleteList(List<ReferenceOpentheso> list, PactolsConcept selection,
                                                  ReferenceOpenthesoEnum code, String listMessageKey) {
        if (selection == null || selection.getSelectedTerm() == null) return;
        String valeur = selection.getSelectedTerm().trim();
        if (valeur.isEmpty()) return;
        boolean dejaPresent = list.stream()
                .anyMatch(ref -> ref.getValeur() != null && ref.getValeur().equalsIgnoreCase(valeur));
        if (dejaPresent) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN,
                            JsfMessages.get("modifier.msg.valueAlreadyPresent.summary"),
                            JsfMessages.format("modifier.msg.valueAlreadyPresent.inList",
                                    valeur, JsfMessages.get(listMessageKey))));
            return;
        }
        list.add(ReferenceOpentheso.builder()
                .code(code.name())
                .valeur(valeur)
                .conceptId(selection.getIdConcept())
                .url(selection.getUri())
                .build());
    }

    private static void removeOpenthesoByValeurIgnoreCase(List<ReferenceOpentheso> list, String valeur) {
        if (list == null) return;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getValeur() != null && list.get(i).getValeur().equalsIgnoreCase(valeur)) {
                list.remove(i);
                break;
            }
        }
    }

    private ReferenceOpentheso conceptToReferenceOpentheso(PactolsConcept concept, String code, Entity entity) {
        String valeur = concept.getSelectedTerm() != null ? concept.getSelectedTerm().trim() : concept.getIdConcept();
        if (valeur == null || valeur.isEmpty()) return null;
        return ReferenceOpentheso.builder()
                .code(code)
                .valeur(valeur)
                .conceptId(concept.getIdConcept())
                .url(concept.getUri())
                .entity(entity)
                .build();
    }

    public void onLangChange() {
        log.info(">> " + newLabelLangueCode);
    }


    /**
     * Initialise le PickList des gestionnaires pour l'édition d'une collection existante.
     * Les gestionnaires actuels sont placés dans la liste cible (à droite).
     */
    private void initGestionnairesPickListForEdit(Long entityId) {
        List<Long> sourceIds = getGestionnairesList().stream()
                .map(Utilisateur::getId)
                .filter(Objects::nonNull)
                .toList();
        List<Long> targetIds = (entityId != null && userPermissionRepository != null)
                ? userPermissionRepository.findUserIdsByEntityIdAndRole(entityId, PermissionRoleEnum.GESTIONNAIRE_COLLECTION.getLabel())
                : new ArrayList<>();
        List<Long> sourceFiltered = sourceIds.stream().filter(id -> !targetIds.contains(id)).toList();
        gestionnairesPickList = new DualListModel<>(new ArrayList<>(sourceFiltered), new ArrayList<>(targetIds));
    }


    /** Liste des utilisateurs éligibles comme gestionnaires (groupe Utilisateur) */
    public List<Utilisateur> getGestionnairesList() {
        if (utilisateurRepository == null) return new ArrayList<>();
        List<Utilisateur> list = utilisateurRepository.findByGroupeNom(GroupEnum.UTILISATEUR.getLabel());
        return list != null ? list : new ArrayList<>();
    }

    /** Indique si l'URL Zotero (paramétrage collection / référentiel) permet la recherche API. */
    public boolean isZoteroBibliographieSearchConfigured() {
        return resolveZoteroScope().isPresent();
    }

    public List<ZoteroSearchHit> completeZoteroBibliographie(String query) {
        zoteroBibliographieSearchConfigMissing = false;
        if (zoteroApiService == null || query == null || query.trim().length() < 2) {
            return List.of();
        }
        Optional<ZoteroApiService.ZoteroScope> scopeOpt = resolveZoteroScope();
        if (scopeOpt.isEmpty()) {
            zoteroBibliographieSearchConfigMissing = true;
            String summary = JsfMessages.get("modifier.zotero.urlNotConfigured.summary");
            String detail = JsfMessages.get("modifier.zotero.urlNotConfigured");
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, summary, detail));
            return List.of();
        }
        List<ZoteroSearchHit> hits = zoteroApiService.searchTopLevelItems(query.trim(), 18, scopeOpt.get());
        for (ZoteroSearchHit h : hits) {
            zoteroAutocompleteLabelCache.put(h.getKey(), h.getLabel());
        }
        return hits;
    }

    /**
     * Libellé affiché dans la liste de suggestions Zotero.
     * Avec itemValue sur la clé, PrimeFaces peut exposer {@code hit} comme String dans itemLabel.
     */
    public String zoteroBibliographieHitLabel(Object hit) {
        if (hit instanceof ZoteroSearchHit zsh) {
            return StringUtils.hasText(zsh.getLabel()) ? zsh.getLabel() : zsh.getKey();
        }
        if (hit instanceof String key && StringUtils.hasText(key)) {
            return zoteroAutocompleteLabelCache.getOrDefault(key.trim(), key.trim());
        }
        return hit != null ? hit.toString() : "";
    }

    public void onZoteroBibliographieSelect(SelectEvent<?> event) {
        Object o = event.getObject();
        if (!(o instanceof String key) || !StringUtils.hasText(key)) {
            return;
        }
        String trimmed = key.trim();
        if (zoteroAttachedItems.stream().anyMatch(z -> trimmed.equals(z.getKey()))) {
            zoteroPendingKey = null;
            return;
        }
        String label = zoteroAutocompleteLabelCache.getOrDefault(trimmed, trimmed);
        zoteroAttachedItems.add(new ZoteroAttachedLine(trimmed, label));
        zoteroPendingKey = null;
    }

    public void removeZoteroBibliographieLineFromEvent(ActionEvent event) {
        if (event == null || event.getComponent() == null || zoteroAttachedItems == null) {
            return;
        }
        Object rawKey = event.getComponent().getAttributes().get("zoteroItemKey");
        if (rawKey == null) {
            return;
        }
        String itemKey = String.valueOf(rawKey).trim();
        if (!StringUtils.hasText(itemKey)) {
            return;
        }
        boolean removed = zoteroAttachedItems.removeIf(z -> itemKey.equals(z.getKey()));
        if (!removed) {
            return;
        }
        String panelClientId = findAncestorClientId(event.getComponent(), "zoteroAttachedItemsPanel");
        if (panelClientId != null) {
            PrimeFaces.current().ajax().update(panelClientId, ":growl");
        }
    }

    public void removeZoteroBibliographieLine(String itemKey) {
        if (itemKey == null) {
            return;
        }
        zoteroAttachedItems.removeIf(z -> itemKey.equals(z.getKey()));
    }

    private static String findAncestorClientId(UIComponent component, String id) {
        UIComponent current = component;
        while (current != null) {
            if (id.equals(current.getId())) {
                return current.getClientId();
            }
            current = current.getParent();
        }
        return null;
    }

    public long getZoteroGroupId() {
        return resolveZoteroScope()
                .map(ZoteroApiService.ZoteroScope::groupId)
                .orElseGet(() -> zoteroApiService != null ? zoteroApiService.getConfiguredGroupId() : 6519271L);
    }

    public String getZoteroCollectionUrl() {
        return findCurrentParametrage()
                .map(Parametrage::getBibliographieUrl)
                .filter(StringUtils::hasText)
                .orElse("https://www.zotero.org/groups/" + getZoteroGroupId());
    }

    /**
     * Nom du groupe Zotero utilisé pour la recherche bibliographique (API), avec repli sur l’identifiant.
     * Mis en cache tant que l’identifiant de groupe effectif ne change pas.
     */
    public String getZoteroBibliographySearchGroupLabel() {
        long gid = getZoteroGroupId();
        if (zoteroBibliographyHelpLabelGroupId != null
                && zoteroBibliographyHelpLabelGroupId == gid
                && StringUtils.hasText(zoteroBibliographyHelpGroupLabel)) {
            return zoteroBibliographyHelpGroupLabel;
        }
        if (zoteroApiService != null) {
            Optional<String> name = zoteroApiService.fetchGroupName(gid);
            zoteroBibliographyHelpGroupLabel = name.filter(StringUtils::hasText)
                    .orElse("groupe " + gid);
        } else {
            zoteroBibliographyHelpGroupLabel = "groupe " + gid;
        }
        zoteroBibliographyHelpLabelGroupId = gid;
        return zoteroBibliographyHelpGroupLabel;
    }

    private Long zoteroBibliographyHelpLabelGroupId;
    private String zoteroBibliographyHelpGroupLabel;

    private Optional<ZoteroApiService.ZoteroScope> resolveZoteroScope() {
        if (zoteroApiService == null) {
            return Optional.empty();
        }
        return findCurrentParametrage()
                .map(Parametrage::getBibliographieUrl)
                .filter(StringUtils::hasText)
                .flatMap(zoteroApiService::parseScopeFromCollectionUrl);
    }

    private Optional<Parametrage> findCurrentParametrage() {
        if (parametrageRepository == null || applicationBean == null) {
            return Optional.empty();
        }
        Long paramEntityId = null;
        if (applicationBean.getSelectedGroup() != null && applicationBean.getSelectedGroup().getId() != null) {
            paramEntityId = applicationBean.getSelectedGroup().getId();
        } else if (applicationBean.getSelectedReference() != null && applicationBean.getSelectedReference().getId() != null) {
            paramEntityId = applicationBean.getSelectedReference().getId();
        }
        if (paramEntityId == null) {
            return Optional.empty();
        }
        return parametrageRepository.findByEntityId(paramEntityId);
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ZoteroAttachedLine implements Serializable {
        private static final long serialVersionUID = 1L;
        private String key;
        private String label;
    }
}
