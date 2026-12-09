package fr.cnrs.opentypo.presentation.bean;

import fr.cnrs.opentypo.application.dto.CatalogNavigationCache;
import fr.cnrs.opentypo.application.dto.EntitySearchSecurityContext;
import fr.cnrs.opentypo.application.dto.EntityCatalogChildren;
import fr.cnrs.opentypo.application.dto.EntityCatalogContext;
import fr.cnrs.opentypo.application.dto.EntityStatusEnum;
import fr.cnrs.opentypo.application.dto.PermissionRoleEnum;
import fr.cnrs.opentypo.application.dto.SerieWithTypes;
import fr.cnrs.opentypo.application.service.ArkIdentifierService;
import fr.cnrs.opentypo.application.service.AuditService;
import fr.cnrs.opentypo.application.service.CategoryService;
import fr.cnrs.opentypo.application.service.CollectionService;
import fr.cnrs.opentypo.application.service.EntityCatalogContextService;
import fr.cnrs.opentypo.application.service.EntityFullDetailService;
import fr.cnrs.opentypo.application.service.EntityDeletionService;
import fr.cnrs.opentypo.application.service.EntityStatusCascadeService;
import fr.cnrs.opentypo.application.service.EntityImageService;
import fr.cnrs.opentypo.application.service.GroupService;
import fr.cnrs.opentypo.application.service.ReferenceService;
import fr.cnrs.opentypo.application.service.SerieService;
import fr.cnrs.opentypo.application.service.TypeService;
import fr.cnrs.opentypo.application.dto.zotero.ZoteroSearchHit;
import fr.cnrs.opentypo.application.service.ZoteroApiService;
import fr.cnrs.opentypo.common.constant.EntityConstants;
import fr.cnrs.opentypo.common.models.Language;
import fr.cnrs.opentypo.domain.entity.Description;
import fr.cnrs.opentypo.domain.entity.Entity;
import fr.cnrs.opentypo.domain.entity.Image;
import fr.cnrs.opentypo.domain.entity.Label;
import fr.cnrs.opentypo.domain.entity.Langue;
import fr.cnrs.opentypo.domain.entity.Parametrage;
import fr.cnrs.opentypo.domain.entity.UserPermission;
import fr.cnrs.opentypo.domain.entity.Utilisateur;
import fr.cnrs.opentypo.infrastructure.config.OpentypoCatalogProperties;
import fr.cnrs.opentypo.infrastructure.persistence.AuteurRepository;
import fr.cnrs.opentypo.infrastructure.persistence.CaracteristiquePhysiqueMonnaieRepository;
import fr.cnrs.opentypo.infrastructure.persistence.CaracteristiquePhysiqueRepository;
import fr.cnrs.opentypo.infrastructure.persistence.CommentaireRepository;
import fr.cnrs.opentypo.infrastructure.persistence.DescriptionDetailRepository;
import fr.cnrs.opentypo.infrastructure.persistence.DescriptionMonnaieRepository;
import fr.cnrs.opentypo.infrastructure.persistence.DescriptionPateRepository;
import fr.cnrs.opentypo.infrastructure.persistence.DescriptionRepository;
import fr.cnrs.opentypo.infrastructure.persistence.EntityMetadataRepository;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRelationRepository;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import fr.cnrs.opentypo.infrastructure.persistence.EntityTypeRepository;
import fr.cnrs.opentypo.infrastructure.persistence.ExternalAlignmentRepository;
import fr.cnrs.opentypo.infrastructure.persistence.ImageRepository;
import fr.cnrs.opentypo.infrastructure.persistence.InternalAlignmentRepository;
import fr.cnrs.opentypo.infrastructure.persistence.LabelRepository;
import fr.cnrs.opentypo.infrastructure.persistence.LangueRepository;
import fr.cnrs.opentypo.infrastructure.persistence.ParametrageRepository;
import fr.cnrs.opentypo.infrastructure.persistence.ReferenceOpenthesoRepository;
import fr.cnrs.opentypo.infrastructure.persistence.UserPermissionRepository;
import fr.cnrs.opentypo.infrastructure.persistence.UtilisateurRepository;
import fr.cnrs.opentypo.presentation.bean.candidats.CandidatBean;
import fr.cnrs.opentypo.presentation.bean.candidats.service.CandidatReferenceTreeService;
import fr.cnrs.opentypo.presentation.i18n.JsfMessages;
import fr.cnrs.opentypo.presentation.bean.photos.Photo;
import fr.cnrs.opentypo.presentation.bean.util.PanelStateManager;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.inject.Provider;
import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.primefaces.PrimeFaces;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.io.Serializable;
import java.text.Collator;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Map;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Getter
@Setter
@SessionScoped
@Named("applicationBean")
public class ApplicationBean implements Serializable {

    @Inject
    private transient Provider<SearchBean> searchBeanProvider;

    @Inject
    private transient LangueRepository langueRepository;

    @Inject
    private transient UtilisateurRepository utilisateurRepository;

    @Inject
    private transient EntityRepository entityRepository;

    @Inject
    private transient EntityFullDetailService entityFullDetailService;

    @Inject
    private transient EntityCatalogContextService entityCatalogContextService;

    @Inject
    private transient EntityTypeRepository entityTypeRepository;

    @Inject
    private transient EntityRelationRepository entityRelationRepository;

    @Inject
    private transient EntityStatusCascadeService entityStatusCascadeService;

    @Inject
    private transient ReferenceService referenceService;

    @Inject
    private transient CategoryService categoryService;

    @Inject
    private transient GroupService groupService;

    @Inject
    private transient SerieService serieService;

    @Inject
    private transient TypeService typeService;

    @Inject
    private transient SearchBean searchBean;

    @Inject
    private transient LoginBean loginBean;

    @Inject
    private UserPermissionRepository userPermissionRepository;

    @Inject
    private InternalAlignmentRepository internalAlignmentRepository;

    @Inject
    private ExternalAlignmentRepository externalAlignmentRepository;

    @Inject
    @Lazy
    private CollectionBean collectionBean;

    @Inject
    private Provider<TreeBean> treeBeanProvider;

    @Inject
    private UserBean userBean;

    @Inject
    private Provider<CandidatBean> candidatBeanProvider;

    @Autowired
    private CollectionService collectionService;

    @Autowired
    private ParametrageRepository parametrageRepository;

    @Autowired
    private CandidatReferenceTreeService candidatReferenceTreeService;

    @Autowired
    private ReferenceOpenthesoRepository referenceOpenthesoRepository;

    @Autowired
    private AuteurRepository auteurRepository;

    @Autowired
    private CommentaireRepository commentaireRepository;

    @Autowired
    private DescriptionRepository descriptionRepository;

    @Autowired
    private ImageRepository imageRepository;

    @Autowired
    private EntityImageService entityImageService;

    @Autowired
    private LabelRepository labelRepository;

    @Autowired
    private EntityMetadataRepository entityMetadataRepository;

    @Autowired
    private DescriptionDetailRepository descriptionDetailRepository;

    @Autowired
    private CaracteristiquePhysiqueRepository caracteristiquePhysiqueRepository;

    @Autowired
    private DescriptionPateRepository descriptionPateRepository;

    @Autowired
    private DescriptionMonnaieRepository descriptionMonnaieRepository;

    @Autowired
    private CaracteristiquePhysiqueMonnaieRepository caracteristiquePhysiqueMonnaieRepository;

    @Autowired
    private EntityDeletionService entityDeletionService;

    @Autowired
    private AuditService auditService;

    @Autowired
    private ZoteroApiService zoteroApiService;

    @Autowired
    private ArkIdentifierService arkIdentifierService;

    @Autowired
    private OpentypoCatalogProperties catalogProperties;

    private static final DateTimeFormatter ENTITY_AUDIT_DATETIME_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PanelStateManager panelState = new PanelStateManager();
    private List<Language> languages;
    private List<Entity> breadCrumbElements, references, collections;
    
    /** Entité actuellement sélectionnée (collection, référentiel, catégorie, groupe, série ou type). */
    private Entity selectedEntity;

    /** Enfants directs de l'entité sélectionnée (référentiels, catégories, groupes, séries ou types selon le niveau). */
    private List<Entity> childs = new ArrayList<>();

    /** parentId par enfant (contexte catalogue SQL) — regroupe types par série sans N+1. */
    private Map<Long, Long> childParentIds = new HashMap<>();

    /** Enfants par parent (cache arbre + expandPath sans requêtes redondantes). */
    private Map<Long, List<Entity>> childrenByParentId = new HashMap<>();

    /** Cache LRU session des contextes shell catalogue (re-visite sans SQL). */
    private transient CatalogNavigationCache catalogNavigationCache;

    /** Cache requête Zotero (évite des appels HTTP répétés lors du rendu JSF). */
    private Long cachedZoteroEntityId;
    private String cachedZoteroBibliographyHtml;
    private List<ZoteroSearchHit> cachedZoteroBibliographyDisplayHits;
    private ZoteroApiService.ZoteroScope cachedZoteroScope;
    private Long cachedZoteroScopeEntityId;

    /** Bibliographie Zotero : chargée en AJAX après la fiche (évite HTTP bloquant au rendu). */
    private boolean zoteroBibliographyPendingLoad;

    /** Enfants (catégories, groupes, séries/types…) : chargés en second temps via AJAX après la fiche. */
    private boolean entityChildrenPendingLoad;

    /** Rubriques typologiques FULL : chargées en AJAX après le shell (GROUPE/SERIE/TYPE). */
    private boolean entityDetailHeavyPendingLoad;

    /** Ordre manuel des listes enfants déduit du JSON catalogue (évite hasCustomOrderForChildren). */
    private boolean catalogChildrenOrderKnown;

    /** Filtre de recherche pour les référentiels de la collection. */
    private String referencesSearchQuery = "";
    /** Page courante pour la pagination des référentiels (1-based). */
    private int referencesCurrentPage = 1;
    /** Afficher tous les référentiels en une seule page. */
    private boolean referencesViewAll = false;
    private static final int REFERENCES_PAGE_SIZE = 6;

    /** Filtre de recherche pour les catégories du référentiel. */
    private String categoriesSearchQuery = "";
    /** Page courante pour la pagination des catégories (1-based). */
    private int categoriesCurrentPage = 1;
    /** Afficher toutes les catégories en une seule page. */
    private boolean categoriesViewAll = false;
    private static final int CATEGORIES_PAGE_SIZE = 6;

    /** Filtre de recherche pour les groupes de la catégorie. */
    private String groupesSearchQuery = "";
    /** Page courante pour la pagination des groupes (1-based). */
    private int groupesCurrentPage = 1;
    /** Afficher tous les groupes en une seule page. */
    private boolean groupesViewAll = false;
    private static final int GROUPES_PAGE_SIZE = 6;

    /** Filtre de recherche pour les séries du groupe. */
    private String seriesSearchQuery = "";
    /** Page courante pour la pagination des séries (1-based). */
    private int seriesCurrentPage = 1;
    /** Afficher toutes les séries en une seule page (sans pagination). */
    private boolean seriesViewAll = false;
    private static final int SERIES_PAGE_SIZE = 6;

    /** Filtre de recherche pour les types de la série. */
    private String typesSearchQuery = "";
    /** Page courante pour la pagination des types (1-based). */
    private int typesCurrentPage = 1;
    /** Afficher tous les types en une seule page. */
    private boolean typesViewAll = false;
    private static final int TYPES_PAGE_SIZE = 6;

    /** Tri alphabétique français (casse ignorée, accents pris en compte). */
    private static final Collator FRENCH_ALPHA_COLLATOR;
    static {
        FRENCH_ALPHA_COLLATOR = Collator.getInstance(Locale.FRENCH);
        FRENCH_ALPHA_COLLATOR.setStrength(Collator.SECONDARY);
    }

    /** Mode de tri unifié pour collections, référentiels, catégories, groupes, séries et types. */
    public enum ListSortMode {
        MANUAL("Ordre personnalisé"),
        ALPHA_ASC("A → Z"),
        ALPHA_DESC("Z → A");

        private final String label;

        ListSortMode(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    private ListSortMode collectionsSortMode = ListSortMode.MANUAL;
    private ListSortMode referencesSortMode = ListSortMode.MANUAL;
    private ListSortMode categoriesSortMode = ListSortMode.MANUAL;
    private ListSortMode groupesSortMode = ListSortMode.MANUAL;
    private ListSortMode seriesSortMode = ListSortMode.MANUAL;
    private ListSortMode typesSortMode = ListSortMode.MANUAL;

    /** Type de liste en cours de réorganisation (un seul dialog générique). */
    public enum OrderingType {
        COLLECTIONS("Réorganiser l'ordre des typologies"),
        TYPES("Réorganiser l'ordre des types"),
        SERIES("Réorganiser l'ordre des séries"),
        GROUPES("Réorganiser l'ordre des groupes"),
        CATEGORIES("Réorganiser l'ordre des catégories"),
        REFERENCES("Réorganiser l'ordre des référentiels");

        private final String title;

        OrderingType(String title) {
            this.title = title;
        }

        public String getTitle() {
            return title;
        }
    }

    /** Liste des IDs pour le dialog de réorganisation (ordre modifiable). */
    private List<Long> orderingIds = new ArrayList<>();
    /** Map label par ID pour l'affichage dans le dialog. */
    private java.util.Map<Long, String> orderingLabelsById = new java.util.HashMap<>();
    /** Type de liste actuellement en cours de réorganisation. */
    private OrderingType currentOrderingType;

    // Titre de l'écran
    private String selectedEntityLabel;

    /** Statut de visibilité demandé avant confirmation (pour le dialog) */
    private Boolean requestedVisibilityStatus;

    /** Action proposition demandée : true = publier (PUBLIQUE), false = refuser (REFUSE) */
    private Boolean requestedPropositionAction;


    @PostConstruct
    public void initialization() {
        loadLanguages();
        loadAllCollections();
    }

    /**
     * Retourne le TreeBean (résolution paresseuse via Provider pour éviter la dépendance circulaire).
     */
    public TreeBean getTreeBean() {
        return treeBeanProvider != null ? treeBeanProvider.get() : null;
    }

    /**
     * Appelé en preRenderView en premier. Si l'URL contient un code d'entité (/DECOCER),
     * charge la collection, initialise l'arbre et affiche l'élément correspondant.
     */
    public void handleEntityCodeFromUrlIfPresent() {
        jakarta.faces.context.FacesContext fc = jakarta.faces.context.FacesContext.getCurrentInstance();
        if (fc == null || fc.isPostback()) return;
        Object codeAttr = fc.getExternalContext().getRequestMap().get("entityCodeFromUrl");
        String code = codeAttr instanceof String s ? s : null;
        if (code == null || code.isBlank()) return;

        Entity entity = entityRepository.findByCode(code).orElse(null);
        if (entity == null) return;
        if (!isEntityVisibleForCurrentUser(entity)) {
            log.debug("Entité {} non visible pour l'utilisateur actuel, redirection vers la racine", code);
            try {
                String ctx = fc.getExternalContext().getRequestContextPath();
                fc.getExternalContext().redirect(ctx + "/");
                fc.responseComplete();
            } catch (java.io.IOException e) {
                log.warn("Redirection impossible vers / : {}", e.getMessage());
            }
            return;
        }

        Entity collection = findAncestorOfType(entity, EntityConstants.ENTITY_TYPE_COLLECTION);
        if (collection == null || collection.getId() == null) {
            log.warn("Aucune collection trouvée pour l'entité {}, redirection vers la racine", code);
            try {
                String ctx = fc.getExternalContext().getRequestContextPath();
                fc.getExternalContext().redirect(ctx + "/");
                fc.responseComplete();
            } catch (java.io.IOException e) {
                log.warn("Redirection impossible vers / : {}", e.getMessage());
            }
            return;
        }

        navigateToCatalogEntity(entity);
        Entity col = getSelectedCollection();
        if (col != null && col.getCode() != null) {
            searchBean.setCollectionSelected("COL:" + col.getCode());
        }
        TreeBean treeBean = getTreeBean();
        if (treeBean != null) {
            treeBean.initializeTreeWithCollection();
            if (selectedEntity != null) {
                treeBean.expandPathAndSelectEntity(selectedEntity, breadCrumbElements);
            }
        }
        /* Garantir que l'arbre est visible lorsqu'on accède via URL (nouveau navigateur, etc.) */
        panelState.setShowTreePanel(true);
        fc.getExternalContext().getRequestMap().put("showTreeOnUrlLoad", Boolean.TRUE);
        fc.getExternalContext().getRequestMap().remove("entityCodeFromUrl");
    }

    /**
     * Appelé en preRenderView (requête GET / rafraîchissement). Resynchronise l'arbre avec selectedEntity
     * pour préserver le mode édition et la sélection après un rafraîchissement manuel.
     */
    public void ensureStateConsistencyOnRefresh() {
        jakarta.faces.context.FacesContext fc = jakarta.faces.context.FacesContext.getCurrentInstance();
        if (fc == null || fc.isPostback() || selectedEntity == null) return;
        TreeBean tb = getTreeBean();
        if (tb != null) {
            tb.expandPathAndSelectEntity(selectedEntity, breadCrumbElements);
        }
    }

    /**
     * Retourne le CandidatBean (résolution paresseuse via Provider pour éviter la dépendance circulaire).
     */
    public CandidatBean getCandidatBean() {
        return candidatBeanProvider != null ? candidatBeanProvider.get() : null;
    }

    /**
     * Retourne l'ensemble des IDs de collections que l'utilisateur connecté est autorisé à consulter
     * (via la table user_permission). Pour un utilisateur non connecté, l'ensemble est vide.
     */
    private Set<Long> getAllowedCollectionIdsForCurrentUser() {
        if (loginBean == null || !loginBean.isAuthenticated() || loginBean.getCurrentUser() == null) {
            return new HashSet<>();
        }
        Utilisateur current = loginBean.getCurrentUser();
        List<UserPermission> permissions = userPermissionRepository.findByUtilisateur(current);
        Set<Long> ids = new HashSet<>();
        if (permissions == null) {
            return ids;
        }
        for (UserPermission permission : permissions) {
            if (permission == null || permission.getEntity() == null) {
                continue;
            }
            Entity e = permission.getEntity();
            if (e.getEntityType() != null
                    && EntityConstants.ENTITY_TYPE_COLLECTION.equals(e.getEntityType().getCode())
                    && e.getId() != null) {
                ids.add(e.getId());
            }
        }
        return ids;
    }

    /**
     * Contexte de visibilité pour {@code fn_entity_search} (1 requête SQL, sans filtrage Java).
     */
    public EntitySearchSecurityContext getEntitySearchSecurityContext() {
        boolean authenticated = loginBean != null && loginBean.isAuthenticated();
        boolean admin = loginBean != null && loginBean.isAdminTechniqueOrFonctionnel();
        long[] allowedIds = getAllowedCollectionIdsForCurrentUser().stream()
                .mapToLong(Long::longValue)
                .toArray();
        return new EntitySearchSecurityContext(authenticated, admin, allowedIds);
    }

    /** Cible AJAX recherche : panneau résultats uniquement. */
    public String getSearchNavigationAjaxUpdate() {
        return ":panelRight :searchForm";
    }

    /**
     * Cible AJAX au clic d'un résultat de recherche.
     * {@code rightTreePanel}/{@code leftTreePanel} sont toujours dans le DOM
     * (contrairement à catalogActiveDetailPanel, souvent non rendu hors fiche).
     */
    public String getSearchResultNavigationAjaxUpdate() {
        return ":leftTreePanel :rightTreePanel";
    }

    /**
     * Indique si une entité est visible pour l'utilisateur actuel, selon les règles métier :
     * - Jamais d'entités avec statut REFUSED.
     * - Utilisateur non connecté : uniquement les entités avec le champ publique = true.
     * - Utilisateur connecté : entités avec publique = true ou false selon les règles ci-dessous :
     *   - Collections publiques : toutes les entités rattachées sont visibles.
     *   - Administrateur technique : toutes les entités sauf REFUSED.
     *   - Autres groupes : collections autorisées via user_permission et entités rattachées.
     */
    public boolean isEntityVisibleForCurrentUser(Entity entity) {
        if (entity == null) {
            return false;
        }

        // 0) Administrateur technique : voit tous les éléments (y compris REFUSED)
        if (loginBean.isAdminTechniqueOrFonctionnel()) {
            return true;
        }

        // 1) Ne jamais afficher les entités au statut REFUSED (pour les non-admin)
        if (EntityStatusEnum.REFUSE.name().equals(entity.getStatut())) {
            return false;
        }

        // 2) Utilisateur non connecté (offline) : uniquement les entités statut = PUBLIQUE
        //    et statut différent de REFUSED et PROPOSITION
        if (!loginBean.isAuthenticated()) {
            return entity.getStatut() != null && EntityStatusEnum.PUBLIQUE.name().equals(entity.getStatut());
        }

        // 2b) Utilisateur connecté : pour les collections, afficher toutes
        if (entity.getEntityType() != null
                && EntityConstants.ENTITY_TYPE_COLLECTION.equals(entity.getEntityType().getCode())) {
            return true;
        }

        // 3) Utilisateur connecté : règle des collections publiques — toutes les collections
        //    avec statut PUBLIQUE et tous leurs éléments sont visibles.
        Entity collectionAncestorForPublicRule = null;
        if (entity.getEntityType() != null
                && EntityConstants.ENTITY_TYPE_COLLECTION.equals(entity.getEntityType().getCode())) {
            collectionAncestorForPublicRule = entity;
        } else {
            collectionAncestorForPublicRule = findAncestorOfType(entity, EntityConstants.ENTITY_TYPE_COLLECTION);
        }
        if (collectionAncestorForPublicRule != null
                && EntityStatusEnum.PUBLIQUE.name().equals(collectionAncestorForPublicRule.getStatut())) {
            return true;
        }

        // 4) Autres groupes connectés : filtrer par collections autorisées
        Set<Long> allowedCollectionIds = getAllowedCollectionIdsForCurrentUser();
        if (allowedCollectionIds == null || allowedCollectionIds.isEmpty()) {
            return false;
        }

        Entity collectionAncestor = null;
        if (entity.getEntityType() != null
                && EntityConstants.ENTITY_TYPE_COLLECTION.equals(entity.getEntityType().getCode())) {
            collectionAncestor = entity;
        } else {
            collectionAncestor = findAncestorOfType(entity, EntityConstants.ENTITY_TYPE_COLLECTION);
        }

        return collectionAncestor != null
                && collectionAncestor.getId() != null
                && allowedCollectionIds.contains(collectionAncestor.getId());
    }

    /**
     * Vérifie si l'utilisateur connecté est Gestionnaire de référentiel pour l'entité référence donnée.
     */
    private boolean isCurrentUserGestionnaireReferentielFor(Entity reference) {
        if (loginBean == null || !loginBean.isAuthenticated() || loginBean.getCurrentUser() == null
                || reference == null || reference.getId() == null) {
            return false;
        }
        return userPermissionRepository.existsByUserIdAndEntityIdAndRole(
                loginBean.getCurrentUser().getId(),
                reference.getId(),
                PermissionRoleEnum.GESTIONNAIRE_REFERENTIEL.getLabel());
    }

    /**
     * Vérifie si l'utilisateur connecté a une permission (n'importe quel rôle) sur le groupe.
     */
    private boolean isCurrentUserHasAnyRoleOnGroup(Entity group) {
        if (loginBean == null || !loginBean.isAuthenticated() || loginBean.getCurrentUser() == null
                || group == null || group.getId() == null) {
            return false;
        }
        return userPermissionRepository.existsByUserIdAndEntityId(
                loginBean.getCurrentUser().getId(),
                group.getId());
    }

    /**
     * Vérifie si l'utilisateur connecté est l'auteur (createBy ou liste auteurs) de l'entité.
     */
    private boolean isCurrentUserAuteurOf(Entity entity) {
        if (loginBean == null || !loginBean.isAuthenticated() || loginBean.getCurrentUser() == null
                || entity == null) {
            return false;
        }
        Utilisateur current = loginBean.getCurrentUser();
        String email = current.getEmail();
        if (email != null && email.equalsIgnoreCase(entity.getCreateBy())) {
            return true;
        }
        if (entity.getAuteurs() == null || entity.getAuteurs().isEmpty()) {
            return false;
        }
        return entity.getAuteurs().stream()
                .anyMatch(a -> a != null && a.getId() != null && a.getId().equals(current.getId()));
    }

    /**
     * Indique si une entité est visible dans une liste de catalogue (références, catégories, groupes, séries, types).
     * Règles :
     * - Mode offline (non connecté) : publique = true ET statut différent de REFUSED et PROPOSITION
     * - Mode connecté :
     *   - Références : statut != REFUSED, PROPOSITION ; OU (statut = PROPOSITION et user est Gestionnaire de référentiel)
     *   - Groupes : statut != REFUSED, PROPOSITION ; OU (statut = PROPOSITION et (user est admin réf de la référence OU user a un rôle sur le groupe))
     *   - Catégories, séries, types : statut != REFUSED, PROPOSITION ; OU (statut = PROPOSITION et accès via référence/group)
     */
    public boolean isEntityVisibleInCatalogList(Entity entity, String entityTypeCode) {
        if (entity == null) {
            return false;
        }

        // 0) Administrateur technique : voit tous les éléments (y compris REFUSED, PROPOSITION)
        boolean isAdminTechnique = loginBean != null && loginBean.isAdminTechniqueOrFonctionnel();
        if (isAdminTechnique) {
            return true;
        }

        String statut = entity.getStatut();
        boolean isRefused = EntityStatusEnum.REFUSE.name().equals(statut);
        boolean isProposition = EntityStatusEnum.PROPOSITION.name().equals(statut);
        boolean authenticated = loginBean != null && loginBean.isAuthenticated();

        // 1) Jamais afficher REFUSED (pour les non-admin)
        if (isRefused) {
            return false;
        }

        // 2) Mode offline : statut = PUBLIQUE ET différent de PROPOSITION
        if (!authenticated) {
            return EntityStatusEnum.PUBLIQUE.name().equals(statut) && !isProposition;
        }

        // 3) Connecté : statut != PROPOSITION -> visible si isEntityVisibleForCurrentUser
        if (!isProposition) {
            return isEntityVisibleForCurrentUser(entity);
        }

        // 4) Statut = PROPOSITION : règles spécifiques par type
        Entity referenceAncestor = findAncestorOfType(entity, EntityConstants.ENTITY_TYPE_REFERENCE);
        Entity groupAncestor = findAncestorOfType(entity, EntityConstants.ENTITY_TYPE_GROUP);

        if (EntityConstants.ENTITY_TYPE_REFERENCE.equals(entityTypeCode)) {
            return isCurrentUserGestionnaireReferentielFor(entity);
        }
        if (EntityConstants.ENTITY_TYPE_GROUP.equals(entityTypeCode)) {
            boolean isAdminRefOfReference = referenceAncestor != null
                    && isCurrentUserGestionnaireReferentielFor(referenceAncestor);
            boolean hasRoleOnGroup = isCurrentUserHasAnyRoleOnGroup(entity);
            return isAdminRefOfReference || hasRoleOnGroup || isCurrentUserAuteurOf(entity);
        }
        if (EntityConstants.ENTITY_TYPE_CATEGORY.equals(entityTypeCode)) {
            return (referenceAncestor != null && isCurrentUserGestionnaireReferentielFor(referenceAncestor))
                    || isCurrentUserAuteurOf(entity);
        }
        if (EntityConstants.ENTITY_TYPE_SERIES.equals(entityTypeCode) || "SERIE".equals(entityTypeCode)) {
            boolean isAdminRefOfReference = referenceAncestor != null
                    && isCurrentUserGestionnaireReferentielFor(referenceAncestor);
            boolean hasRoleOnGroup = groupAncestor != null && isCurrentUserHasAnyRoleOnGroup(groupAncestor);
            return isAdminRefOfReference || hasRoleOnGroup || isCurrentUserAuteurOf(entity);
        }
        if (EntityConstants.ENTITY_TYPE_TYPE.equals(entityTypeCode)) {
            boolean isAdminRefOfReference = referenceAncestor != null
                    && isCurrentUserGestionnaireReferentielFor(referenceAncestor);
            boolean hasRoleOnGroup = groupAncestor != null && isCurrentUserHasAnyRoleOnGroup(groupAncestor);
            return isAdminRefOfReference || hasRoleOnGroup || isCurrentUserAuteurOf(entity);
        }

        return isEntityVisibleForCurrentUser(entity);
    }

    /**
     * Retourne l'ancêtre de type donné en remontant l'arbre des relations parent-enfant.
     */
    private Entity findAncestorOfType(Entity entity, String typeCode) {
        if (entity == null || typeCode == null) {
            return null;
        }
        if (entity.getEntityType() != null && typeCode.equals(entity.getEntityType().getCode())) {
            return entity;
        }
        if (selectedEntity != null && entity.getId() != null && entity.getId().equals(selectedEntity.getId())
                && breadCrumbElements != null) {
            for (Entity ancestor : breadCrumbElements) {
                if (ancestor.getEntityType() != null && typeCode.equals(ancestor.getEntityType().getCode())) {
                    return ancestor;
                }
            }
        }
        Entity current = entity;
        while (current != null) {
            if (current.getEntityType() != null && typeCode.equals(current.getEntityType().getCode())) {
                return current;
            }
            List<Entity> parents = entityRelationRepository.findParentsByChild(current);
            if (parents == null || parents.isEmpty()) {
                break;
            }
            current = parents.get(0);
        }
        return null;
    }

    /**
     * Construit le fil d'Ariane (collection → ... → selectedEntity) à partir de selectedEntity.
     */
    public List<Entity> buildBreadcrumbFromSelectedEntity() {
        if (selectedEntity == null) return new ArrayList<>();
        List<Entity> pathToRoot = new ArrayList<>();
        Entity current = selectedEntity;
        while (current != null) {
            pathToRoot.add(0, current);
            List<Entity> parents = entityRelationRepository.findParentsByChild(current);
            if (parents == null || parents.isEmpty()) break;
            current = parents.get(0);
        }
        return pathToRoot;
    }

    /**
     * Recharge la liste des enfants directs de selectedEntity (SQL catalogue, repli JPA si échec).
     */
    public void refreshChilds() {
        childParentIds = new HashMap<>();

        if (selectedEntity == null) {
            childs = new ArrayList<>();
            catalogChildrenOrderKnown = false;
            return;
        }

        Long parentId = selectedEntity.getId();
        if (parentId != null && reloadCatalogChildrenFromSql(parentId)) {
            cacheChildrenForParent(parentId, childs);
            return;
        }

        catalogChildrenOrderKnown = false;
        refreshChildsViaJpa();
    }

    /**
     * Recharge les enfants via {@code fn_entity_children_for_catalog}.
     *
     * @return {@code true} si le JSON SQL a été hydraté
     */
    private boolean reloadCatalogChildrenFromSql(Long parentId) {
        if (parentId == null) {
            return false;
        }
        Optional<EntityCatalogChildren> loaded = entityCatalogContextService.loadChildren(parentId);
        if (loaded.isEmpty()) {
            return false;
        }
        applyLoadedChildren(parentId, loaded.get());
        return true;
    }

    /** Repli JPA lorsque les fonctions catalogue SQL ne sont pas disponibles. */
    private void refreshChildsViaJpa() {
        if (selectedEntity == null) {
            childs = new ArrayList<>();
            return;
        }

        switch (selectedEntity.getEntityType().getCode()) {
            case EntityConstants.ENTITY_TYPE_COLLECTION:
                childs = referenceService.loadReferencesByCollection(selectedEntity);
                referencesCurrentPage = 1;
                referencesSearchQuery = "";
                referencesViewAll = false;
                referencesSortMode = hasCustomReferencesOrder() ? ListSortMode.MANUAL : ListSortMode.ALPHA_ASC;
                break;
            case EntityConstants.ENTITY_TYPE_REFERENCE:
                childs = categoryService.loadCategoriesByReference(selectedEntity);
                categoriesCurrentPage = 1;
                categoriesSearchQuery = "";
                categoriesViewAll = false;
                categoriesSortMode = hasCustomCategoriesOrder() ? ListSortMode.MANUAL : ListSortMode.ALPHA_ASC;
                break;
            case EntityConstants.ENTITY_TYPE_CATEGORY:
                childs = groupService.loadCategoryGroups(selectedEntity);
                groupesCurrentPage = 1;
                groupesSearchQuery = "";
                groupesViewAll = false;
                groupesSortMode = hasCustomGroupesOrder() ? ListSortMode.MANUAL : ListSortMode.ALPHA_ASC;
                break;
            case EntityConstants.ENTITY_TYPE_GROUP:
                List<Entity> series = serieService.loadGroupSeries(selectedEntity);
                List<Entity> types = typeService.loadGroupTypes(selectedEntity);
                childs = new ArrayList<>();
                if (series != null) {
                    childs.addAll(series);
                }
                if (types != null) {
                    childs.addAll(types);
                }
                seriesCurrentPage = 1;
                seriesSearchQuery = "";
                seriesViewAll = false;
                typesCurrentPage = 1;
                typesSearchQuery = "";
                seriesSortMode = hasCustomSeriesOrder() ? ListSortMode.MANUAL : ListSortMode.ALPHA_ASC;
                typesSortMode = hasCustomTypesOrder() ? ListSortMode.MANUAL : ListSortMode.ALPHA_ASC;
                break;
            case EntityConstants.ENTITY_TYPE_SERIES:
                childs = typeService.loadSerieTypes(selectedEntity);
                typesCurrentPage = 1;
                typesSearchQuery = "";
                typesViewAll = false;
                typesSortMode = hasCustomTypesOrder() ? ListSortMode.MANUAL : ListSortMode.ALPHA_ASC;
                break;
            default:
                childs = new ArrayList<>();
        }
    }

    public Entity getSelectedCollection() { return findAncestorOfType(selectedEntity, EntityConstants.ENTITY_TYPE_COLLECTION); }
    public Entity getSelectedReference() { return findAncestorOfType(selectedEntity, EntityConstants.ENTITY_TYPE_REFERENCE); }
    public Entity getSelectedCategory() { return findAncestorOfType(selectedEntity, EntityConstants.ENTITY_TYPE_CATEGORY); }
    public Entity getSelectedGroup() { return findAncestorOfType(selectedEntity, EntityConstants.ENTITY_TYPE_GROUP); }
    public Entity getSelectedSerie() { return findAncestorOfType(selectedEntity, EntityConstants.ENTITY_TYPE_SERIES); }
    public Entity getSelectedType() { return findAncestorOfType(selectedEntity, EntityConstants.ENTITY_TYPE_TYPE); }

    /** Affichage date de création (entité courante), mis en cache par requête. */
    public String getFormattedSelectedEntityCreateDate() {
        if (selectedEntity == null || selectedEntity.getCreateDate() == null) {
            return "";
        }
        Long id = selectedEntity.getId();
        String cacheKey = "opentypo_fmtCreate_" + id;
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc != null) {
            Map<String, Object> rm = fc.getExternalContext().getRequestMap();
            if (rm.containsKey(cacheKey)) {
                return (String) rm.get(cacheKey);
            }
        }
        String v = selectedEntity.getCreateDate().format(ENTITY_AUDIT_DATETIME_FORMAT);
        if (fc != null) {
            fc.getExternalContext().getRequestMap().put(cacheKey, v);
        }
        return v;
    }

    /** Dernière modification (Envers / revinfo), mis en cache par requête. */
    public String getFormattedSelectedEntityLastModificationDate() {
        if (selectedEntity == null || selectedEntity.getId() == null) {
            return "";
        }
        Long id = selectedEntity.getId();
        String cacheKey = "opentypo_fmtLastMod_" + id;
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc != null) {
            Map<String, Object> rm = fc.getExternalContext().getRequestMap();
            if (rm.containsKey(cacheKey)) {
                return (String) rm.get(cacheKey);
            }
        }
        String v = auditService.findLastModificationDate(id)
                .map(dt -> dt.format(ENTITY_AUDIT_DATETIME_FORMAT))
                .orElse("—");
        if (fc != null) {
            fc.getExternalContext().getRequestMap().put(cacheKey, v);
        }
        return v;
    }

    /**
     * URL pour ouvrir l'ARK dans le résolveur (ex. N2T), si le référentiel a {@code ark_resolver_base}
     * et que l'entité courante a un {@code idArk}.
     */
    public String getSelectedEntityArkResolverUrl() {
        if (selectedEntity == null || !org.springframework.util.StringUtils.hasText(selectedEntity.getIdArk())) {
            return null;
        }
        Entity ref = typeService.findReferenceAncestor(selectedEntity);
        if (ref == null || ref.getId() == null) {
            return null;
        }
        String base = parametrageRepository.findByEntityId(ref.getId())
                .map(Parametrage::getArkResolverBase)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .orElse(null);
        if (base == null) {
            return null;
        }
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/" + selectedEntity.getIdArk().trim();
    }

    /** Enfants de type Référentiel (filtre sur childs + visibilité catalogue). */
    public List<Entity> getChildsReferences() {
        return filterChildsByTypeWithVisibility(EntityConstants.ENTITY_TYPE_REFERENCE);
    }
    /** Enfants de type Catégorie (filtre sur childs + visibilité catalogue). */
    public List<Entity> getChildsCategories() {
        return filterChildsByTypeWithVisibility(EntityConstants.ENTITY_TYPE_CATEGORY);
    }
    /** Enfants de type Groupe (filtre sur childs + visibilité catalogue). */
    public List<Entity> getChildsGroupes() {
        return filterChildsByTypeWithVisibility(EntityConstants.ENTITY_TYPE_GROUP);
    }
    /** Enfants de type Série (filtre sur childs + visibilité catalogue). */
    public List<Entity> getChildsSeries() {
        return filterChildsByTypeWithVisibility(EntityConstants.ENTITY_TYPE_SERIES);
    }
    /** Enfants de type Type (filtre sur childs + visibilité catalogue). */
    public List<Entity> getChildsTypes() {
        return filterChildsByTypeWithVisibility(EntityConstants.ENTITY_TYPE_TYPE);
    }

    private List<Entity> filterChildsByTypeWithVisibility(String entityTypeCode) {
        if (childs == null) return new ArrayList<>();
        var filtered = childs.stream()
                .filter(e -> e != null && e.getEntityType() != null
                        && entityTypeCode.equals(e.getEntityType().getCode())
                        && isEntityVisibleInCatalogList(e, entityTypeCode))
                .collect(Collectors.toList());
        // Ordre personnalisé (display_order) ou alphabétique — déjà appliqué par les services
        if (EntityConstants.ENTITY_TYPE_TYPE.equals(entityTypeCode)
                || EntityConstants.ENTITY_TYPE_SERIES.equals(entityTypeCode)
                || EntityConstants.ENTITY_TYPE_GROUP.equals(entityTypeCode)
                || EntityConstants.ENTITY_TYPE_CATEGORY.equals(entityTypeCode)
                || EntityConstants.ENTITY_TYPE_REFERENCE.equals(entityTypeCode)) {
            return filtered;
        }
        return filtered.stream()
                .sorted(Comparator.comparing(e -> e.getCode() != null ? e.getCode() : "", String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /** Taille des listes filtrées (évite fn:length en EL). */
    public int getFilteredReferencesSize() { return getFilteredReferences().size(); }
    public int getFilteredCategoriesSize() { return getFilteredCategories().size(); }
    public int getFilteredGroupesSize() { return getFilteredGroupes().size(); }
    public int getFilteredSeriesSize() { return getFilteredSeries().size(); }
    public int getFilteredTypesSize() { return getFilteredTypes().size(); }
    /** Nombre total d'éléments (sans filtre de recherche). */
    public int getChildsReferencesSize() { return getChildsReferences().size(); }
    public int getChildsCategoriesSize() { return getChildsCategories().size(); }
    public int getChildsGroupesSize() { return getChildsGroupes().size(); }
    public int getChildsSeriesSize() { return getChildsSeries().size(); }
    public int getChildsTypesSize() { return getChildsTypes().size(); }

    /** Référentiels filtrés par la recherche. */
    public List<Entity> getFilteredReferences() {
        List<Entity> list = getChildsReferences();
        if (list == null) return new ArrayList<>();
        String q = referencesSearchQuery != null ? referencesSearchQuery.trim().toLowerCase() : "";
        if (q.isEmpty()) return new ArrayList<>(list);
        return list.stream()
                .filter(e -> {
                    String code = e.getCode() != null ? e.getCode().toLowerCase() : "";
                    String label = getEntityLabel(e) != null ? getEntityLabel(e).toLowerCase() : "";
                    String desc = getEntityDescriptionPlainText(e) != null ? getEntityDescriptionPlainText(e).toLowerCase() : "";
                    return code.contains(q) || label.contains(q) || desc.contains(q);
                })
                .collect(Collectors.toList());
    }

    /** Vrai si la collection sélectionnée a des référentiels avec un ordre personnalisé (display_order dans entity_relation). */
    public boolean hasCustomReferencesOrder() {
        Entity collection = getSelectedCollection();
        if (collection == null) {
            return false;
        }
        if (catalogChildrenOrderKnown) {
            return hasCustomOrderAmongChildren(getChildsReferences());
        }
        return referenceService.hasCustomReferencesOrder(collection);
    }

    private static boolean hasCustomOrderAmongChildren(List<Entity> children) {
        if (children == null || children.isEmpty()) {
            return false;
        }
        for (Entity child : children) {
            if (child != null && child.getRelationOrder() != null) {
                return true;
            }
        }
        return false;
    }

    /** Référentiels filtrés puis triés selon le mode (manuel, A-Z, Z-A). */
    public List<Entity> getSortedFilteredReferences() {
        List<Entity> filtered = getFilteredReferences();
        if (filtered.isEmpty()) return new ArrayList<>();
        if (referencesSortMode == ListSortMode.MANUAL) {
            /* L'ordre manuel vient de entity_relation.display_order ; childs est déjà ordonné par loadReferencesByCollection. */
            List<Entity> childsRefs = getChildsReferences();
            java.util.Map<Long, Integer> orderMap = new java.util.HashMap<>();
            for (int i = 0; i < childsRefs.size(); i++) {
                Entity e = childsRefs.get(i);
                if (e != null && e.getId() != null) orderMap.put(e.getId(), i);
            }
            return filtered.stream()
                    .sorted(Comparator.comparingInt(r -> orderMap.getOrDefault(r.getId(), Integer.MAX_VALUE)))
                    .collect(Collectors.toList());
        }
        return filtered.stream()
                .sorted((r1, r2) -> {
                    String n1 = getEntityLabel(r1) != null ? getEntityLabel(r1) : "";
                    String n2 = getEntityLabel(r2) != null ? getEntityLabel(r2) : "";
                    return referencesSortMode == ListSortMode.ALPHA_ASC
                            ? n1.compareToIgnoreCase(n2)
                            : n2.compareToIgnoreCase(n1);
                })
                .collect(Collectors.toList());
    }

    /** Référentiels pour la page courante ou tous si referencesViewAll. */
    public List<Entity> getPaginatedReferences() {
        List<Entity> filtered = getSortedFilteredReferences();
        if (filtered.isEmpty()) return new ArrayList<>();
        if (referencesViewAll) return new ArrayList<>(filtered);
        int from = (referencesCurrentPage - 1) * REFERENCES_PAGE_SIZE;
        if (from >= filtered.size()) {
            referencesCurrentPage = 1;
            from = 0;
        }
        int to = Math.min(from + REFERENCES_PAGE_SIZE, filtered.size());
        return filtered.subList(from, to);
    }

    public int getReferencesTotalPages() {
        int size = getSortedFilteredReferences().size();
        return size == 0 ? 0 : (int) Math.ceil((double) size / REFERENCES_PAGE_SIZE);
    }

    public void referencesGoToPage(int page) {
        int total = getReferencesTotalPages();
        if (page >= 1 && page <= total) referencesCurrentPage = page;
    }

    public void referencesNextPage() { referencesGoToPage(referencesCurrentPage + 1); }
    public void referencesPreviousPage() { referencesGoToPage(referencesCurrentPage - 1); }
    public boolean isReferencesFirstPage() { return referencesCurrentPage <= 1; }
    public boolean isReferencesLastPage() { return referencesCurrentPage >= getReferencesTotalPages(); }
    public int getReferencesCurrentPage() { return referencesCurrentPage; }
    public String getReferencesSearchQuery() { return referencesSearchQuery; }
    public void setReferencesSearchQuery(String referencesSearchQuery) {
        this.referencesSearchQuery = referencesSearchQuery != null ? referencesSearchQuery : "";
        this.referencesCurrentPage = 1;
    }

    public boolean isReferencesViewAll() { return referencesViewAll; }
    public void setReferencesViewAll(boolean referencesViewAll) { this.referencesViewAll = referencesViewAll; }
    public String getReferencesViewAllToggleTitle() {
        return referencesViewAll ? "Revenir à la pagination" : "Afficher tous les référentiels en une seule page";
    }
    public void toggleReferencesViewAll() {
        referencesViewAll = !referencesViewAll;
        if (!referencesViewAll) referencesCurrentPage = 1;
    }

    public ListSortMode getReferencesSortMode() { return referencesSortMode; }
    public void setReferencesSortMode(ListSortMode mode) {
        if (mode != null) this.referencesSortMode = mode;
    }
    public boolean isReferencesSortModeManual() { return referencesSortMode == ListSortMode.MANUAL; }
    public boolean isReferencesSortModeAlphaAsc() { return referencesSortMode == ListSortMode.ALPHA_ASC; }
    public boolean isReferencesSortModeAlphaDesc() { return referencesSortMode == ListSortMode.ALPHA_DESC; }
    public void setReferencesSortModeManual() { setReferencesSortMode(ListSortMode.MANUAL); }
    public void setReferencesSortModeAlphaAsc() { setReferencesSortMode(ListSortMode.ALPHA_ASC); }
    public void setReferencesSortModeAlphaDesc() { setReferencesSortMode(ListSortMode.ALPHA_DESC); }

    /**
     * API générique pour le composant sort-selector.
     * listType: collections, references, categories, groupes, series, types
     * mode: MANUAL, ALPHA_ASC, ALPHA_DESC
     */
    public void setSortMode(String listType, String mode) {
        if (listType == null || mode == null) return;
        try {
            ListSortMode m = ListSortMode.valueOf(mode);
            switch (listType) {
                case "collections" -> setCollectionsSortMode(m);
                case "references" -> setReferencesSortMode(m);
                case "categories" -> categoriesSortMode = m;
                case "groupes" -> groupesSortMode = m;
                case "series" -> seriesSortMode = m;
                case "types" -> typesSortMode = m;
                default -> { }
            }
        } catch (IllegalArgumentException ignored) { }
    }

    public boolean hasCustomOrder(String listType) {
        if (listType == null) return false;
        return switch (listType) {
            case "collections" -> hasCustomCollectionsOrder();
            case "references" -> hasCustomReferencesOrder();
            case "categories" -> hasCustomCategoriesOrder();
            case "groupes" -> hasCustomGroupesOrder();
            case "series" -> hasCustomSeriesOrder();
            case "types" -> hasCustomTypesOrder();
            default -> false;
        };
    }

    public boolean isSortMode(String listType, String mode) {
        if (listType == null || mode == null) return false;
        try {
            return switch (listType) {
                case "collections" -> collectionsSortMode.name().equals(mode);
                case "references" -> referencesSortMode.name().equals(mode);
                case "categories" -> categoriesSortMode.name().equals(mode);
                case "groupes" -> groupesSortMode.name().equals(mode);
                case "series" -> seriesSortMode.name().equals(mode);
                case "types" -> typesSortMode.name().equals(mode);
                default -> false;
            };
        } catch (Exception e) {
            return false;
        }
    }

    /** Tri une liste filtrée selon le mode (manuel = ordre des childs, alpha asc/desc). */
    private List<Entity> sortFilteredList(List<Entity> filtered, List<Entity> orderedChilds, ListSortMode mode) {
        return sortFilteredListByKey(filtered, orderedChilds, mode, this::getEntityLabelPlainText);
    }

    private List<Entity> sortFilteredListByKey(List<Entity> filtered, List<Entity> orderedChilds,
                                               ListSortMode mode, Function<Entity, String> sortKey) {
        if (filtered == null || filtered.isEmpty()) return new ArrayList<>();
        if (mode == ListSortMode.MANUAL && orderedChilds != null && !orderedChilds.isEmpty()) {
            java.util.Map<Long, Integer> orderMap = new java.util.HashMap<>();
            for (int i = 0; i < orderedChilds.size(); i++) {
                Entity e = orderedChilds.get(i);
                if (e != null && e.getId() != null) orderMap.put(e.getId(), i);
            }
            return filtered.stream()
                    .sorted(Comparator.comparingInt(r -> orderMap.getOrDefault(r.getId(), Integer.MAX_VALUE)))
                    .collect(Collectors.toList());
        }
        return filtered.stream()
                .sorted((r1, r2) -> compareAlphaSortKeys(
                        sortKey.apply(r1),
                        sortKey.apply(r2),
                        mode))
                .collect(Collectors.toList());
    }

    /** Clé de tri alphabétique pour les types (code affiché dans le catalogue). */
    private String getTypeAlphaSortKey(Entity entity) {
        if (entity == null) {
            return "";
        }
        String code = getEntityCodePlainText(entity);
        if (code != null && !code.isBlank()) {
            return code;
        }
        String label = getEntityLabelPlainText(entity);
        return label != null ? label : "";
    }

    private int compareAlphaSortKeys(String left, String right, ListSortMode mode) {
        String n1 = left != null ? left.trim() : "";
        String n2 = right != null ? right.trim() : "";
        int cmp = FRENCH_ALPHA_COLLATOR.compare(n1, n2);
        return mode == ListSortMode.ALPHA_ASC ? cmp : -cmp;
    }

    /** Catégories filtrées par la recherche. */
    public List<Entity> getFilteredCategories() {
        List<Entity> list = getChildsCategories();
        if (list == null) return new ArrayList<>();
        String q = categoriesSearchQuery != null ? categoriesSearchQuery.trim().toLowerCase() : "";
        if (q.isEmpty()) return new ArrayList<>(list);
        return list.stream()
                .filter(e -> {
                    String code = e.getCode() != null ? e.getCode().toLowerCase() : "";
                    String label = getEntityLabel(e) != null ? getEntityLabel(e).toLowerCase() : "";
                    return code.contains(q) || label.contains(q);
                })
                .collect(Collectors.toList());
    }

    public boolean hasCustomCategoriesOrder() {
        Entity ref = getSelectedReference();
        if (ref == null) {
            return false;
        }
        if (catalogChildrenOrderKnown) {
            return hasCustomOrderAmongChildren(getChildsCategories());
        }
        return categoryService.hasCustomCategoriesOrder(ref);
    }

    public List<Entity> getSortedFilteredCategories() {
        return sortFilteredList(getFilteredCategories(), getChildsCategories(), categoriesSortMode);
    }

    /** Catégories pour la page courante ou toutes si categoriesViewAll. */
    public List<Entity> getPaginatedCategories() {
        List<Entity> filtered = getSortedFilteredCategories();
        if (filtered.isEmpty()) return new ArrayList<>();
        if (categoriesViewAll) return new ArrayList<>(filtered);
        int from = (categoriesCurrentPage - 1) * CATEGORIES_PAGE_SIZE;
        if (from >= filtered.size()) {
            categoriesCurrentPage = 1;
            from = 0;
        }
        int to = Math.min(from + CATEGORIES_PAGE_SIZE, filtered.size());
        return filtered.subList(from, to);
    }

    public boolean isCategoriesViewAll() { return categoriesViewAll; }
    public void setCategoriesViewAll(boolean categoriesViewAll) { this.categoriesViewAll = categoriesViewAll; }
    public void toggleCategoriesViewAll() {
        categoriesViewAll = !categoriesViewAll;
        if (!categoriesViewAll) categoriesCurrentPage = 1;
    }

    public int getCategoriesTotalPages() {
        int size = getSortedFilteredCategories().size();
        return size == 0 ? 0 : (int) Math.ceil((double) size / CATEGORIES_PAGE_SIZE);
    }

    public void categoriesGoToPage(int page) {
        int total = getCategoriesTotalPages();
        if (page >= 1 && page <= total) categoriesCurrentPage = page;
    }

    public void categoriesNextPage() { categoriesGoToPage(categoriesCurrentPage + 1); }
    public void categoriesPreviousPage() { categoriesGoToPage(categoriesCurrentPage - 1); }
    public boolean isCategoriesFirstPage() { return categoriesCurrentPage <= 1; }
    public boolean isCategoriesLastPage() { return categoriesCurrentPage >= getCategoriesTotalPages(); }
    public int getCategoriesCurrentPage() { return categoriesCurrentPage; }
    public String getCategoriesSearchQuery() { return categoriesSearchQuery; }
    public void setCategoriesSearchQuery(String categoriesSearchQuery) {
        this.categoriesSearchQuery = categoriesSearchQuery != null ? categoriesSearchQuery : "";
        this.categoriesCurrentPage = 1;
    }

    public boolean isCategoriesSortModeManual() { return categoriesSortMode == ListSortMode.MANUAL; }
    public boolean isCategoriesSortModeAlphaAsc() { return categoriesSortMode == ListSortMode.ALPHA_ASC; }
    public boolean isCategoriesSortModeAlphaDesc() { return categoriesSortMode == ListSortMode.ALPHA_DESC; }
    public void setCategoriesSortModeManual() { categoriesSortMode = ListSortMode.MANUAL; }
    public void setCategoriesSortModeAlphaAsc() { categoriesSortMode = ListSortMode.ALPHA_ASC; }
    public void setCategoriesSortModeAlphaDesc() { categoriesSortMode = ListSortMode.ALPHA_DESC; }

    /** Groupes filtrés par la recherche. */
    public List<Entity> getFilteredGroupes() {
        List<Entity> list = getChildsGroupes();
        if (list == null) return new ArrayList<>();
        String q = groupesSearchQuery != null ? groupesSearchQuery.trim().toLowerCase() : "";
        if (q.isEmpty()) return new ArrayList<>(list);
        return list.stream()
                .filter(e -> {
                    String code = e.getCode() != null ? e.getCode().toLowerCase() : "";
                    String nom = e.getNom() != null ? e.getNom().toLowerCase() : "";
                    String label = getEntityLabel(e) != null ? getEntityLabel(e).toLowerCase() : "";
                    return code.contains(q) || nom.contains(q) || label.contains(q);
                })
                .collect(Collectors.toList());
    }

    public boolean hasCustomGroupesOrder() {
        Entity cat = getSelectedCategory();
        if (cat == null) {
            return false;
        }
        if (catalogChildrenOrderKnown) {
            return hasCustomOrderAmongChildren(getChildsGroupes());
        }
        return groupService.hasCustomGroupesOrder(cat);
    }

    public List<Entity> getSortedFilteredGroupes() {
        return sortFilteredList(getFilteredGroupes(), getChildsGroupes(), groupesSortMode);
    }

    /** Groupes pour la page courante ou tous si groupesViewAll. */
    public List<Entity> getPaginatedGroupes() {
        List<Entity> filtered = getSortedFilteredGroupes();
        if (filtered.isEmpty()) return new ArrayList<>();
        if (groupesViewAll) return new ArrayList<>(filtered);
        int from = (groupesCurrentPage - 1) * GROUPES_PAGE_SIZE;
        if (from >= filtered.size()) {
            groupesCurrentPage = 1;
            from = 0;
        }
        int to = Math.min(from + GROUPES_PAGE_SIZE, filtered.size());
        return filtered.subList(from, to);
    }

    public boolean isGroupesViewAll() { return groupesViewAll; }
    public void setGroupesViewAll(boolean groupesViewAll) { this.groupesViewAll = groupesViewAll; }
    public String getGroupesViewAllToggleTitle() {
        return groupesViewAll ? "Revenir à la pagination" : "Afficher tous les groupes en une seule page";
    }
    public void toggleGroupesViewAll() {
        groupesViewAll = !groupesViewAll;
        if (!groupesViewAll) groupesCurrentPage = 1;
    }

    public int getGroupesTotalPages() {
        int size = getSortedFilteredGroupes().size();
        return size == 0 ? 0 : (int) Math.ceil((double) size / GROUPES_PAGE_SIZE);
    }

    public void groupesGoToPage(int page) {
        int total = getGroupesTotalPages();
        if (page >= 1 && page <= total) groupesCurrentPage = page;
    }

    public void groupesNextPage() { groupesGoToPage(groupesCurrentPage + 1); }
    public void groupesPreviousPage() { groupesGoToPage(groupesCurrentPage - 1); }
    public boolean isGroupesFirstPage() { return groupesCurrentPage <= 1; }
    public boolean isGroupesLastPage() { return groupesCurrentPage >= getGroupesTotalPages(); }
    public int getGroupesCurrentPage() { return groupesCurrentPage; }
    public String getGroupesSearchQuery() { return groupesSearchQuery; }
    public void setGroupesSearchQuery(String groupesSearchQuery) {
        this.groupesSearchQuery = groupesSearchQuery != null ? groupesSearchQuery : "";
        this.groupesCurrentPage = 1;
    }

    public boolean isGroupesSortModeManual() { return groupesSortMode == ListSortMode.MANUAL; }
    public boolean isGroupesSortModeAlphaAsc() { return groupesSortMode == ListSortMode.ALPHA_ASC; }
    public boolean isGroupesSortModeAlphaDesc() { return groupesSortMode == ListSortMode.ALPHA_DESC; }
    public void setGroupesSortModeManual() { groupesSortMode = ListSortMode.MANUAL; }
    public void setGroupesSortModeAlphaAsc() { groupesSortMode = ListSortMode.ALPHA_ASC; }
    public void setGroupesSortModeAlphaDesc() { groupesSortMode = ListSortMode.ALPHA_DESC; }

    /** Séries filtrées par la recherche. */
    public List<Entity> getFilteredSeries() {
        List<Entity> list = getChildsSeries();
        if (list == null) return new ArrayList<>();
        String q = seriesSearchQuery != null ? seriesSearchQuery.trim().toLowerCase() : "";
        if (q.isEmpty()) return new ArrayList<>(list);
        return list.stream()
                .filter(e -> {
                    String code = e.getCode() != null ? e.getCode().toLowerCase() : "";
                    String nom = e.getNom() != null ? e.getNom().toLowerCase() : "";
                    String label = getEntityLabel(e) != null ? getEntityLabel(e).toLowerCase() : "";
                    return code.contains(q) || nom.contains(q) || label.contains(q);
                })
                .collect(Collectors.toList());
    }

    public boolean hasCustomSeriesOrder() {
        Entity group = getSelectedGroup();
        if (group == null) {
            return false;
        }
        if (catalogChildrenOrderKnown) {
            return hasCustomOrderAmongChildren(getChildsSeries());
        }
        return serieService.hasCustomSeriesOrder(group);
    }

    public List<Entity> getSortedFilteredSeries() {
        return sortFilteredList(getFilteredSeries(), getChildsSeries(), seriesSortMode);
    }

    /** Séries pour la page courante (6 par page). */
    public List<Entity> getPaginatedSeries() {
        List<Entity> filtered = getSortedFilteredSeries();
        if (filtered.isEmpty()) return new ArrayList<>();
        int from = (seriesCurrentPage - 1) * SERIES_PAGE_SIZE;
        if (from >= filtered.size()) {
            seriesCurrentPage = 1;
            from = 0;
        }
        int to = Math.min(from + SERIES_PAGE_SIZE, filtered.size());
        return filtered.subList(from, to);
    }

    public int getSeriesTotalPages() {
        int size = getSortedFilteredSeries().size();
        return size == 0 ? 0 : (int) Math.ceil((double) size / SERIES_PAGE_SIZE);
    }

    public void seriesGoToPage(int page) {
        int total = getSeriesTotalPages();
        if (page >= 1 && page <= total) seriesCurrentPage = page;
    }

    public void seriesNextPage() { seriesGoToPage(seriesCurrentPage + 1); }
    public void seriesPreviousPage() { seriesGoToPage(seriesCurrentPage - 1); }
    public boolean isSeriesFirstPage() { return seriesCurrentPage <= 1; }
    public boolean isSeriesLastPage() { return seriesCurrentPage >= getSeriesTotalPages(); }
    public int getSeriesCurrentPage() { return seriesCurrentPage; }
    public String getSeriesSearchQuery() { return seriesSearchQuery; }
    public void setSeriesSearchQuery(String seriesSearchQuery) {
        this.seriesSearchQuery = seriesSearchQuery != null ? seriesSearchQuery : "";
        this.seriesCurrentPage = 1;
    }

    public boolean isSeriesSortModeManual() { return seriesSortMode == ListSortMode.MANUAL; }
    public boolean isSeriesSortModeAlphaAsc() { return seriesSortMode == ListSortMode.ALPHA_ASC; }
    public boolean isSeriesSortModeAlphaDesc() { return seriesSortMode == ListSortMode.ALPHA_DESC; }
    public void setSeriesSortModeManual() { seriesSortMode = ListSortMode.MANUAL; }
    public void setSeriesSortModeAlphaAsc() { seriesSortMode = ListSortMode.ALPHA_ASC; }
    public void setSeriesSortModeAlphaDesc() { seriesSortMode = ListSortMode.ALPHA_DESC; }

    /**
     * Séries avec leurs types, filtrées par recherche (pour le panneau Groupe).
     * Les types d'une série ne sont pas dans {@code childs} du groupe : chargement
     * explicite via {@link TypeService#loadSerieTypes(Entity)} (comme avant l'optimisation batch).
     */
    public List<SerieWithTypes> getSeriesWithTypesFiltered() {
        return buildSeriesWithTypes(getSortedFilteredSeries());
    }

    /** Tri des types selon typesSortMode (pour séries et liste directe). */
    private List<Entity> sortTypesByMode(List<Entity> types, Entity parent) {
        if (types == null || types.isEmpty()) {
            return new ArrayList<>();
        }
        if (typesSortMode == ListSortMode.MANUAL && parent != null && hasCustomTypesOrderForParent(parent)) {
            return new ArrayList<>(types);
        }
        return types.stream()
                .sorted((t1, t2) -> compareAlphaSortKeys(
                        getTypeAlphaSortKey(t1),
                        getTypeAlphaSortKey(t2),
                        typesSortMode))
                .collect(Collectors.toList());
    }

    /** Ordre manuel des types pour un parent série/groupe précis. */
    private boolean hasCustomTypesOrderForParent(Entity parent) {
        if (parent == null || parent.getId() == null || typeService == null) {
            return false;
        }
        return typeService.hasCustomTypesOrder(parent);
    }

    /** Séries avec types pour la page courante (pagination) ou toutes si seriesViewAll. */
    public List<SerieWithTypes> getPaginatedSeriesWithTypes() {
        List<Entity> seriesPage = seriesViewAll ? getSortedFilteredSeries() : getPaginatedSeries();
        return buildSeriesWithTypes(seriesPage);
    }

    /**
     * Charge les types de chaque série via JPA (fiable). Cache requête pour éviter N×EL.
     */
    @SuppressWarnings("unchecked")
    private List<SerieWithTypes> buildSeriesWithTypes(List<Entity> series) {
        if (series == null || series.isEmpty()) {
            return new ArrayList<>();
        }

        FacesContext fc = FacesContext.getCurrentInstance();
        String cacheKey = null;
        if (fc != null) {
            StringBuilder key = new StringBuilder("opentypo_seriesWithTypes_")
                    .append(typesSortMode).append('_')
                    .append(selectedEntity != null ? selectedEntity.getId() : "none");
            for (Entity serie : series) {
                key.append('_').append(serie != null ? serie.getId() : "x");
            }
            cacheKey = key.toString();
            Object cached = fc.getExternalContext().getRequestMap().get(cacheKey);
            if (cached instanceof List<?> list) {
                return (List<SerieWithTypes>) list;
            }
        }

        List<SerieWithTypes> result = new ArrayList<>(series.size());
        for (Entity serie : series) {
            if (serie == null || serie.getId() == null) {
                result.add(new SerieWithTypes(serie, List.of()));
                continue;
            }
            List<Entity> types = List.of();
            if (typeService != null) {
                try {
                    types = typeService.loadSerieTypes(serie);
                } catch (Exception ex) {
                    log.warn("Chargement types série id={} impossible : {}", serie.getId(), ex.getMessage());
                    types = List.of();
                }
            }
            if (types == null) {
                types = List.of();
            }
            types = filterTypesVisible(types);
            result.add(new SerieWithTypes(serie, sortTypesByMode(types, serie)));
        }

        if (fc != null && cacheKey != null) {
            fc.getExternalContext().getRequestMap().put(cacheKey, result);
        }
        return result;
    }

    private List<Entity> filterTypesVisible(List<Entity> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return new ArrayList<>();
        }
        return candidates.stream()
                .filter(e -> e != null && e.getEntityType() != null
                        && EntityConstants.ENTITY_TYPE_TYPE.equals(e.getEntityType().getCode())
                        && isEntityVisibleInCatalogList(e, EntityConstants.ENTITY_TYPE_TYPE))
                .collect(Collectors.toList());
    }

    public boolean isSeriesViewAll() { return seriesViewAll; }
    public void setSeriesViewAll(boolean seriesViewAll) { this.seriesViewAll = seriesViewAll; }
    /** Bascule l'affichage tout / paginé et réinitialise la page. */
    public void toggleSeriesViewAll() {
        seriesViewAll = !seriesViewAll;
        if (!seriesViewAll) seriesCurrentPage = 1;
    }

    /** Types filtrés par la recherche. */
    public boolean hasCustomTypesOrder() {
        Entity parent = getSelectedGroup();
        if (parent == null) {
            parent = getSelectedSerie();
        }
        if (parent == null) {
            return false;
        }
        if (catalogChildrenOrderKnown) {
            List<Entity> types = getChildsTypes();
            Entity selectedSerie = getSelectedSerie();
            if (selectedSerie != null && selectedSerie.getId().equals(parent.getId())) {
                Long serieId = selectedSerie.getId();
                types = types.stream()
                        .filter(t -> t != null && serieId.equals(childParentIds.get(t.getId())))
                        .collect(Collectors.toList());
            }
            return hasCustomOrderAmongChildren(types);
        }
        return typeService.hasCustomTypesOrder(parent);
    }

    public List<Entity> getFilteredTypes() {
        List<Entity> list = getChildsTypes();
        if (list == null) return new ArrayList<>();
        String q = typesSearchQuery != null ? typesSearchQuery.trim().toLowerCase() : "";
        if (q.isEmpty()) return new ArrayList<>(list);
        return list.stream()
                .filter(e -> {
                    String code = e.getCode() != null ? e.getCode().toLowerCase() : "";
                    String nom = e.getNom() != null ? e.getNom().toLowerCase() : "";
                    String label = getEntityLabel(e) != null ? getEntityLabel(e).toLowerCase() : "";
                    return code.contains(q) || nom.contains(q) || label.contains(q);
                })
                .collect(Collectors.toList());
    }

    /**
     * Types directs du groupe filtrés par la recherche série (vue unifiée Séries & Types).
     * Permet d'afficher et filtrer les types rattachés directement au groupe dans la même grille.
     */
    public List<Entity> getFilteredDirectTypesForUnifiedView() {
        List<Entity> list = getChildsTypes();
        if (list == null || list.isEmpty()) return new ArrayList<>();
        String q = seriesSearchQuery != null ? seriesSearchQuery.trim().toLowerCase() : "";
        if (q.isEmpty()) return new ArrayList<>(list);
        return list.stream()
                .filter(e -> {
                    String code = e.getCode() != null ? e.getCode().toLowerCase() : "";
                    String nom = e.getNom() != null ? e.getNom().toLowerCase() : "";
                    String label = getEntityLabel(e) != null ? getEntityLabel(e).toLowerCase() : "";
                    return code.contains(q) || nom.contains(q) || label.contains(q);
                })
                .collect(Collectors.toList());
    }

    public List<Entity> getSortedFilteredTypes() {
        return sortFilteredListByKey(getFilteredTypes(), getChildsTypes(), typesSortMode, this::getTypeAlphaSortKey);
    }

    /** Types pour la page courante ou tous si typesViewAll. */
    public List<Entity> getPaginatedTypes() {
        List<Entity> filtered = getSortedFilteredTypes();
        if (filtered.isEmpty()) return new ArrayList<>();
        if (typesViewAll) return new ArrayList<>(filtered);
        int from = (typesCurrentPage - 1) * TYPES_PAGE_SIZE;
        if (from >= filtered.size()) {
            typesCurrentPage = 1;
            from = 0;
        }
        int to = Math.min(from + TYPES_PAGE_SIZE, filtered.size());
        return filtered.subList(from, to);
    }

    public boolean isTypesViewAll() { return typesViewAll; }
    public void setTypesViewAll(boolean typesViewAll) { this.typesViewAll = typesViewAll; }
    public void toggleTypesViewAll() {
        typesViewAll = !typesViewAll;
        if (!typesViewAll) typesCurrentPage = 1;
    }

    public int getTypesTotalPages() {
        int size = getSortedFilteredTypes().size();
        return size == 0 ? 0 : (int) Math.ceil((double) size / TYPES_PAGE_SIZE);
    }

    public boolean isTypesSortModeManual() { return typesSortMode == ListSortMode.MANUAL; }
    public boolean isTypesSortModeAlphaAsc() { return typesSortMode == ListSortMode.ALPHA_ASC; }
    public boolean isTypesSortModeAlphaDesc() { return typesSortMode == ListSortMode.ALPHA_DESC; }
    public void setTypesSortModeManual() { typesSortMode = ListSortMode.MANUAL; }
    public void setTypesSortModeAlphaAsc() { typesSortMode = ListSortMode.ALPHA_ASC; }
    public void setTypesSortModeAlphaDesc() { typesSortMode = ListSortMode.ALPHA_DESC; }

    public void typesGoToPage(int page) {
        int total = getTypesTotalPages();
        if (page >= 1 && page <= total) typesCurrentPage = page;
    }

    public void typesNextPage() { typesGoToPage(typesCurrentPage + 1); }
    public void typesPreviousPage() { typesGoToPage(typesCurrentPage - 1); }
    public boolean isTypesFirstPage() { return typesCurrentPage <= 1; }
    public boolean isTypesLastPage() { return typesCurrentPage >= getTypesTotalPages(); }
    public int getTypesCurrentPage() { return typesCurrentPage; }
    public String getTypesSearchQuery() { return typesSearchQuery; }
    public void setTypesSearchQuery(String typesSearchQuery) {
        this.typesSearchQuery = typesSearchQuery != null ? typesSearchQuery : "";
        this.typesCurrentPage = 1;
    }

    /**
     * Retourne la liste des photos pour la galerie, construite à partir des images de l'entité sélectionnée.
     * Les images proviennent de la table image (entity_id = selectedEntity.id).
     */
    public List<Photo> getGalleriaPhotos() {
        List<Photo> photos = new ArrayList<>();
        if (selectedEntity == null || selectedEntity.getImages() == null) {
            return photos;
        }
        String entityLabel = selectedEntity.getNom() != null ? selectedEntity.getNom() : selectedEntity.getCode();
        int index = 1;
        for (Image img : selectedEntity.getImages()) {
            if (img != null && img.getUrl() != null && !img.getUrl().trim().isEmpty()) {
                String fallbackTitle = entityLabel != null ? entityLabel + " - " + index : "Image " + index;
                String legende = (img.getLegende() != null && !img.getLegende().trim().isEmpty())
                        ? img.getLegende().trim() : fallbackTitle;
                String legendePlain = legende.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
                photos.add(new Photo(img.getUrl(), img.getUrl(), legendePlain, legende));
                index++;
            }
        }
        return photos;
    }

    /**
     * Retourne le TYPE qui précède l'entité sélectionnée (même parent, ordre alphabétique croissant).
     * Retourne null si l'entité sélectionnée n'est pas un TYPE ou s'il n'y a pas de prédécesseur.
     */
    public Entity getPreviousType() {
        if (selectedEntity == null || selectedEntity.getEntityType() == null
                || !EntityConstants.ENTITY_TYPE_TYPE.equals(selectedEntity.getEntityType().getCode())) {
            return null;
        }
        Entity selectedSerie = getSelectedSerie();
        if (selectedSerie == null) return null;
        List<Entity> siblings = typeService.loadSerieTypes(selectedSerie);
        if (siblings == null || siblings.isEmpty()) return null;
        List<Entity> sorted = siblings.stream()
                .sorted((t1, t2) -> compareAlphaSortKeys(
                        getTypeAlphaSortKey(t1),
                        getTypeAlphaSortKey(t2),
                        ListSortMode.ALPHA_ASC))
                .collect(Collectors.toList());
        int idx = -1;
        for (int i = 0; i < sorted.size(); i++) {
            if (selectedEntity.getId() != null && selectedEntity.getId().equals(sorted.get(i).getId())) {
                idx = i;
                break;
            }
        }
        return (idx > 0) ? sorted.get(idx - 1) : null;
    }

    /**
     * Retourne le TYPE qui suit l'entité sélectionnée (même parent, ordre alphabétique croissant).
     * Retourne null si l'entité sélectionnée n'est pas un TYPE ou s'il n'y a pas de successeur.
     */
    public Entity getNextType() {
        if (selectedEntity == null || selectedEntity.getEntityType() == null
                || !EntityConstants.ENTITY_TYPE_TYPE.equals(selectedEntity.getEntityType().getCode())) {
            return null;
        }
        Entity selectedSerie = getSelectedSerie();
        if (selectedSerie == null) return null;
        List<Entity> siblings = typeService.loadSerieTypes(selectedSerie);
        if (siblings == null || siblings.isEmpty()) return null;
        List<Entity> sorted = siblings.stream()
                .sorted((t1, t2) -> compareAlphaSortKeys(
                        getTypeAlphaSortKey(t1),
                        getTypeAlphaSortKey(t2),
                        ListSortMode.ALPHA_ASC))
                .collect(Collectors.toList());
        int idx = -1;
        for (int i = 0; i < sorted.size(); i++) {
            if (selectedEntity.getId() != null && selectedEntity.getId().equals(sorted.get(i).getId())) {
                idx = i;
                break;
            }
        }
        return (idx >= 0 && idx < sorted.size() - 1) ? sorted.get(idx + 1) : null;
    }

    // Getters pour compatibilité avec XHTML
    public boolean isShowCollectionsPanel() { return panelState.isShowCollections(); }
    public boolean isShowReferencesPanel() { return panelState.isShowReferencesPanel(); }
    public boolean isShowReferencePanel() { return panelState.isShowReferencePanel(); }
    public boolean isShowCategoryPanel() { return panelState.isShowCategoryPanel(); }
    public boolean isShowGroupePanel() { return panelState.isShowGroupePanel(); }
    public boolean isShowSeriePanel() { return panelState.isShowSeriePanel(); }
    public boolean isShowTypePanel() { return panelState.isShowTypePanel(); }
    public boolean isShowTreePanel() { return panelState.isShowTreePanel(); }

    /** Chemin Facelets du panneau détail actif (un seul include rendu par navigation). */
    public String getActiveCatalogDetailInclude() {
        if (panelState.isShowReferencesPanel()) {
            return "details/collections/collection.xhtml";
        }
        if (panelState.isShowReferencePanel()) {
            return "details/references/reference.xhtml";
        }
        if (panelState.isShowCategoryPanel()) {
            return "details/categories/category.xhtml";
        }
        if (panelState.isShowGroupePanel()) {
            return "details/groups/groupe.xhtml";
        }
        if (panelState.isShowSeriePanel()) {
            return "details/series/serie.xhtml";
        }
        if (panelState.isShowTypePanel()) {
            return "details/type/type.xhtml";
        }
        return null;
    }

    /**
     * Charge les langues depuis la base de données
     */
    private void loadLanguages() {
        languages = new ArrayList<>();
        try {
            List<Langue> languesFromDb = langueRepository.findAllByOrderByNomAsc();
            int id = 1;
            for (Langue langue : languesFromDb) {
                languages.add(new Language(
                    id++,
                    langue.getCode(),
                    langue.getNom(),
                    langue.getCode()
                ));
            }
        } catch (Exception e) {
            log.error("Erreur lors du chargement des langues depuis la base de données", e);
            // Valeurs par défaut en cas d'erreur
            languages.add(new Language(1, "fr", "Français", "fr"));
            languages.add(new Language(2, "en", "Anglais", "en"));
        }
    }

    /**
     * Retourne le libellé de la langue pour un code donné (ex. "fr" → "Français").
     */
    public String getLanguageLabel(String code) {
        if (code == null || code.isEmpty() || languages == null) return "Français";
        return languages.stream()
                .filter(l -> code.equalsIgnoreCase(l.getCode()))
                .findFirst()
                .map(Language::getValue)
                .orElse("Français");
    }

    /**
     * Chemin ressource JSF du drapeau pour la langue des typologies (ex. flags/fr.svg, flags/gb.svg).
     */
    public String getTypologyLanguageFlagResourceName(String langCode) {
        return "flags/" + Language.resolveFlagResourceCode(langCode) + ".svg";
    }

    /**
     * Charge les référentiels depuis la base de données
     */
    public void loadReferences() {
        references = new ArrayList<>();
        try {
            references = entityRepository.findByEntityTypeCode(EntityConstants.ENTITY_TYPE_REFERENCE);
            // Filtrer selon les droits de l'utilisateur (publique / groupe / user_permission / statut REFUSED)
            references = references.stream()
                    .filter(this::isEntityVisibleForCurrentUser)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Erreur lors du chargement des référentiels depuis la base de données", e);
            references = new ArrayList<>();
        }
    }

    /**
     * Charge les collections depuis la base de données et les filtre
     * selon les droits de l'utilisateur. Le tri est appliqué par getSortedCollections() selon le mode.
     */
    public void loadAllCollections() {
        collections = entityRepository.findByEntityTypeCodeWithLabels(EntityConstants.ENTITY_TYPE_COLLECTION);
        if (!CollectionUtils.isEmpty(collections)) {
            collections = collections.stream()
                    .filter(this::isEntityVisibleForCurrentUser)
                    .collect(Collectors.toList());
            if (!hasCustomCollectionsOrder()) {
                collectionsSortMode = ListSortMode.ALPHA_ASC;
            }
        }
    }

    /** Vrai si au moins une collection a un ordre personnalisé (display_order défini). */
    public boolean hasCustomCollectionsOrder() {
        if (collections == null || collections.isEmpty()) return false;
        return collections.stream().anyMatch(c -> c.getDisplayOrder() != null);
    }

    /** Collections triées selon le mode (manuel, A-Z, Z-A). */
    public List<Entity> getSortedCollections() {
        if (collections == null) return new ArrayList<>();
        return collections.stream()
                .sorted((c1, c2) -> switch (collectionsSortMode) {
                    case MANUAL -> {
                        Integer o1 = c1.getDisplayOrder();
                        Integer o2 = c2.getDisplayOrder();
                        int cmp = Integer.compare(
                                o1 != null ? o1 : Integer.MAX_VALUE,
                                o2 != null ? o2 : Integer.MAX_VALUE);
                        if (cmp != 0) yield cmp;
                        String n1 = getEntityLabel(c1);
                        String n2 = getEntityLabel(c2);
                        yield n1.compareToIgnoreCase(n2);
                    }
                    case ALPHA_ASC -> getEntityLabel(c1).compareToIgnoreCase(getEntityLabel(c2));
                    case ALPHA_DESC -> getEntityLabel(c2).compareToIgnoreCase(getEntityLabel(c1));
                })
                .collect(Collectors.toList());
    }

    public ListSortMode getCollectionsSortMode() { return collectionsSortMode; }
    public void setCollectionsSortMode(ListSortMode mode) {
        if (mode != null) this.collectionsSortMode = mode;
    }
    public boolean isCollectionsSortModeManual() { return collectionsSortMode == ListSortMode.MANUAL; }
    public boolean isCollectionsSortModeAlphaAsc() { return collectionsSortMode == ListSortMode.ALPHA_ASC; }
    public boolean isCollectionsSortModeAlphaDesc() { return collectionsSortMode == ListSortMode.ALPHA_DESC; }

    /** Change le mode de tri des collections (appelé depuis la vue). */
    public void setCollectionsSortModeManual() { setCollectionsSortMode(ListSortMode.MANUAL); }
    public void setCollectionsSortModeAlphaAsc() { setCollectionsSortMode(ListSortMode.ALPHA_ASC); }
    public void setCollectionsSortModeAlphaDesc() { setCollectionsSortMode(ListSortMode.ALPHA_DESC); }

    /** Ordre manuel pour le dialog de réorganisation (toujours display_order puis alpha). */
    private List<Entity> getCollectionsForOrdering() {
        if (collections == null) return new ArrayList<>();
        return collections.stream()
                .sorted((c1, c2) -> {
                    Integer o1 = c1.getDisplayOrder();
                    Integer o2 = c2.getDisplayOrder();
                    int cmp = Integer.compare(o1 != null ? o1 : Integer.MAX_VALUE, o2 != null ? o2 : Integer.MAX_VALUE);
                    if (cmp != 0) return cmp;
                    return getEntityLabel(c1).compareToIgnoreCase(getEntityLabel(c2));
                })
                .collect(Collectors.toList());
    }
    
    /**
     * Méthode appelée lorsque la langue change dans la barre de recherche
     * Recharge les collections avec le nouveau tri selon la langue sélectionnée
     */
    public void onLanguageChange() {
        // Recharger les collections pour appliquer le nouveau tri selon la langue
        loadAllCollections();
        
        // Mettre à jour le label et la description de la collection sélectionnée si elle existe
        if (getSelectedCollection() != null) {
            collectionBean.updateCollectionLanguage(this);
        }
    }

    public void showSelectedPanel(Entity entity) {
        switch (entity.getEntityType().getCode()) {
            case EntityConstants.ENTITY_TYPE_COLLECTION:
                collectionBean.showCollectionDetail(this, entity);
                break;
            case EntityConstants.ENTITY_TYPE_REFERENCE:
                showReferenceDetail(entity);
                break;
        }
    }

    /**
     * Navigation depuis le fil d'Ariane : affiche le détail correspondant au type d'entité.
     */
    public void navigateToBreadcrumbElement(Entity entity, EntityUpdateBean entityUpdateBean) {
        if (entity == null || entity.getEntityType() == null) {
            return;
        }

        if (entityUpdateBean.isEditingEntity()) {
            warnLeaveEditFirst();
            return;
        }

        entityUpdateBean.setEditingEntity(false);
        String code = entity.getEntityType().getCode();
        if (EntityConstants.ENTITY_TYPE_COLLECTION.equals(code)) {
            collectionBean.showCollectionDetail(this, entity);
        } else {
            navigateToCatalogEntity(entity);
        }
    }

    public boolean isShowDetail() {
        return panelState.isShowDetail();
    }

    public void showCollections(EntityUpdateBean entityUpdateBean) {

        if (entityUpdateBean.isEditingEntity()) {
            warnLeaveEditFirst();
            return;
        }

        this.selectedEntityLabel = "";
        this.selectedEntity = null;
        this.breadCrumbElements = new ArrayList<>();
        this.childs = new ArrayList<>();
        this.childParentIds = new HashMap<>();
        this.childrenByParentId = new HashMap<>();
        this.entityDetailHeavyPendingLoad = false;
        this.catalogChildrenOrderKnown = false;
        searchBean.setCollectionSelected(null);
        panelState.showCollections();
    }

    /**
     * Appelé au clic sur le menu Accueil. Réinitialise l'interface (panelState.showCollections) puis redirige vers l'Accueil.
     */
    public String goToAccueil(EntityUpdateBean entityUpdateBean) throws Exception {
        if (entityUpdateBean.isEditingEntity()) {
            warnLeaveEditFirst();
            return "";
        }
        showCollections(entityUpdateBean);
        return "/index.xhtml?faces-redirect=true";
    }

    public String goToBrouillons(EntityUpdateBean entityUpdateBean) {
        if (entityUpdateBean.isEditingEntity()) {
            warnLeaveEditFirst();
            return "";
        }
        return "/candidats/candidats.xhtml?faces-redirect=true";
    }

    public String goToUtilisateurs(EntityUpdateBean entityUpdateBean) {
        if (entityUpdateBean.isEditingEntity()) {
            warnLeaveEditFirst();
            return "";
        }
        return "/users/users.xhtml?faces-redirect=true";
    }

    public String goToScientificAuthors(EntityUpdateBean entityUpdateBean) {
        if (entityUpdateBean.isEditingEntity()) {
            warnLeaveEditFirst();
            return "";
        }
        return "/authors/scientific-authors.xhtml?faces-redirect=true";
    }
    
    public void showCollectionDetail() {
        panelState.showCollectionDetail();
    }

    public void showCategory() {
        panelState.showCategory();
    }

    public void showGroupe() {
        panelState.showGroupe();
    }
    
    /**
     * Affiche les détails d'un groupe spécifique
     */
    public void showGroupeById(Long groupId) {
        if (groupId == null) {
            return;
        }
        navigateToCatalogEntity(groupId);
    }

    public void showGroupe(Entity group) {
        navigateToCatalogEntity(group);
    }

    /**
     * Affiche les détails d'un référentiel spécifique
     */
    public void showReferenceDetailById(Long referenceId) {
        if (referenceId == null) {
            return;
        }
        navigateToCatalogEntity(referenceId);
    }

    public void showReferenceDetail(Entity reference) {
        navigateToCatalogEntity(reference);
    }

    /**
     * Charge les rubriques typologiques FULL après le shell (2e requête AJAX).
     */
    public void loadEntityDetailHeavyLazy() {
        if (selectedEntity == null || !entityDetailHeavyPendingLoad || !isHeavyDetailPanelActive()) {
            return;
        }
        Long entityId = selectedEntity.getId();
        if (entityId == null) {
            entityDetailHeavyPendingLoad = false;
            return;
        }
        Optional<Entity> fullDetail = entityFullDetailService.loadFullDetail(entityId);
        if (fullDetail.isPresent()) {
            this.selectedEntity = fullDetail.get();
            prepareZoteroLazyLoad(selectedEntity);
        }
        entityDetailHeavyPendingLoad = false;
    }

    public boolean isEntityDetailHeavyPendingLoad() {
        return entityDetailHeavyPendingLoad;
    }

    private boolean isHeavyDetailPanelActive() {
        return panelState.isShowGroupePanel()
                || panelState.isShowSeriePanel()
                || panelState.isShowTypePanel();
    }

    /**
     * Charge les listes enfants après affichage de la fiche (2e requête AJAX).
     */
    public void loadEntityChildrenLazy() {
        if (selectedEntity == null || !entityChildrenPendingLoad || !isLazyChildrenPanelActive()) {
            return;
        }
        Long entityId = selectedEntity.getId();
        if (entityId != null && reloadCatalogChildrenFromSql(entityId)) {
            entityChildrenPendingLoad = false;
            TreeBean treeBean = getTreeBean();
            if (treeBean != null) {
                treeBean.loadChildForEntity(selectedEntity);
            }
            return;
        }
        refreshChildsViaJpa();
        cacheChildrenForParent(selectedEntity.getId(), childs);
        entityChildrenPendingLoad = false;
        TreeBean treeBean = getTreeBean();
        if (treeBean != null) {
            treeBean.loadChildForEntity(selectedEntity);
        }
    }

    private boolean isLazyChildrenPanelActive() {
        return panelState.isShowReferencesPanel()
                || panelState.isShowReferencePanel()
                || panelState.isShowCategoryPanel()
                || panelState.isShowGroupePanel()
                || panelState.isShowSeriePanel();
    }

    private Entity loadEntityForCatalogDetail(Entity entity) {
        if (entity == null) {
            return null;
        }
        if (entity.getId() == null) {
            return entity;
        }
        return loadEntityForCatalogDetail(entity.getId(), entity);
    }

    /**
     * Charge une fiche catalogue via {@code fn_entity_full_detail}, repli minimal JPA si échec.
     */
    private Entity loadEntityForCatalogDetail(Long entityId, Entity fallback) {
        if (entityId == null) {
            return fallback;
        }
        Optional<Entity> fullDetail = entityFullDetailService.loadFullDetail(entityId);
        if (fullDetail.isPresent()) {
            return fullDetail.get();
        }
        log.debug("Repli chargement fiche entité id={} (findByIdForApi)", entityId);
        return entityRepository.findByIdForApi(entityId).orElse(fallback);
    }

    private static Entity entityIdStub(Long entityId) {
        Entity stub = new Entity();
        stub.setId(entityId);
        return stub;
    }

    /**
     * Point d'entrée unique : shell SQL + lazy (enfants / rubriques FULL).
     */
    public void navigateToCatalogEntity(Long entityId) {
        navigateToCatalogEntity(entityId, entityIdStub(entityId));
    }

    public void navigateToCatalogEntity(Entity entity) {
        if (entity == null) {
            return;
        }
        if (entity.getId() == null) {
            applyCatalogEntityFallback(entity);
            return;
        }
        navigateToCatalogEntity(entity.getId(), entity);
    }

    private void navigateToCatalogEntity(Long entityId, Entity fallback) {
        if (entityId == null) {
            return;
        }
        String typeCode = resolveEntityTypeCodeWithLookup(entityId, fallback);
        // Rubriques typologiques (FULL) : 2e requête AJAX pour GROUPE/SERIE/TYPE — jamais au 1er paint.
        boolean heavyPending = needsHeavyDetailLazyLoad(typeCode);
        entityDetailHeavyPendingLoad = false;

        if (shouldUseCatalogShell(typeCode)) {
            // Shell léger uniquement (sans enfants, sans full) ; enfants + heavy via autoRun lazy.
            boolean includeChildrenInShell = false;
            boolean includeFullEntity = false;
            if (isCatalogNavigationCacheEnabled()) {
                Optional<EntityCatalogContext> cached =
                        catalogNavigationCache().get(entityId, includeChildrenInShell, includeFullEntity);
                if (cached.isPresent()) {
                    if (log.isDebugEnabled()) {
                        log.debug("Navigation catalogue cache hit id={} type={} enfants={} full={}",
                                entityId, typeCode, includeChildrenInShell, includeFullEntity);
                    }
                    // Shell = jamais d'enfants dans le 1er paint pour les types à liste.
                    applyCatalogContext(cached.get(), isLazyChildrenListType(typeCode));
                    entityDetailHeavyPendingLoad = heavyPending;
                    return;
                }
            }
            long loadStartNs = System.nanoTime();
            Optional<EntityCatalogContext> shell =
                    entityCatalogContextService.loadShell(entityId, includeChildrenInShell, includeFullEntity);
            if (shell.isPresent()) {
                if (isCatalogNavigationCacheEnabled()) {
                    catalogNavigationCache().put(entityId, includeChildrenInShell, includeFullEntity, shell.get());
                }
                if (log.isDebugEnabled()) {
                    log.debug("Navigation catalogue shell id={} type={} enfants={} full={} en {} ms",
                            entityId, typeCode, includeChildrenInShell, includeFullEntity,
                            (System.nanoTime() - loadStartNs) / 1_000_000);
                }
                applyCatalogContext(shell.get(), isLazyChildrenListType(typeCode));
                entityDetailHeavyPendingLoad = heavyPending;
                return;
            }
        }

        log.debug("Repli navigation catalogue id={} (fn_entity_catalog_context puis JPA)", entityId);
        boolean deferListLoad = isLazyChildrenListType(typeCode);
        Optional<EntityCatalogContext> context = entityCatalogContextService.load(entityId, false);
        if (context.isPresent()) {
            applyCatalogContext(context.get(), deferListLoad);
            // Contexte legacy déjà dense : pas de 2e full.
            entityDetailHeavyPendingLoad = false;
            return;
        }
        Entity loaded = loadEntityForCatalogDetail(entityId, fallback);
        applyCatalogEntityFallback(loaded);
        entityDetailHeavyPendingLoad = false;
    }

    private static boolean shouldUseCatalogShell(String typeCode) {
        if (typeCode == null) {
            return false;
        }
        return EntityConstants.ENTITY_TYPE_COLLECTION.equals(typeCode)
                || EntityConstants.ENTITY_TYPE_REFERENCE.equals(typeCode)
                || EntityConstants.ENTITY_TYPE_CATEGORY.equals(typeCode)
                || EntityConstants.ENTITY_TYPE_GROUP.equals(typeCode)
                || EntityConstants.ENTITY_TYPE_SERIES.equals(typeCode)
                || EntityConstants.ENTITY_TYPE_TYPE.equals(typeCode);
    }

    private static boolean needsHeavyDetailLazyLoad(String typeCode) {
        if (typeCode == null) {
            return false;
        }
        return EntityConstants.ENTITY_TYPE_GROUP.equals(typeCode)
                || EntityConstants.ENTITY_TYPE_SERIES.equals(typeCode)
                || EntityConstants.ENTITY_TYPE_TYPE.equals(typeCode);
    }

    private static String resolveEntityTypeCode(Long entityId, Entity fallback) {
        if (fallback != null && fallback.getEntityType() != null && fallback.getEntityType().getCode() != null) {
            return fallback.getEntityType().getCode();
        }
        return null;
    }

    private String resolveEntityTypeCodeWithLookup(Long entityId, Entity fallback) {
        String code = resolveEntityTypeCode(entityId, fallback);
        if (code != null || entityId == null) {
            return code;
        }
        return entityRepository.findEntityTypeCodeById(entityId).orElse(null);
    }

    /** Cible AJAX minimale au clic arbre (fil d'Ariane + panneau actif, sans dialogs). */
    /**
     * 1er paint navigation arbre : fil d'Ariane + fiche (identité + placeholders lazy) + fragment arbre.
     * Listes enfants / rubriques FULL / Zotero partent en remoteCommand autoRun.
     */
    public String getCatalogTreeNavigationAjaxUpdate() {
        // Identité + placeholders lazy dans le panneau actif ; listes/FULL/Zotero en remoteCommand.
        return ":catalogBreadCrumb :catalogActiveDetailPanel :catalogDetailMeta :treeLoadChildrenFragment";
    }

    /** Cible AJAX minimale depuis les listes / cartes catalogue (même cible légère que l'arbre). */
    public String getCatalogListNavigationAjaxUpdate() {
        // Fragment arbre au lieu de leftTreePanel entier → 1er paint typologie nettement plus rapide.
        return ":catalogBreadCrumb :catalogActiveDetailPanel :catalogDetailMeta :treeLoadChildrenFragment";
    }

    /** Cible AJAX au clic sur une carte collection (accueil). */
    public String getCollectionNavigationAjaxUpdate() {
        // rightTreePanel : parent requis (le clic part de cardsContainer ; rendered seul est fragile).
        return ":leftTreePanel :rightTreePanel :selectedEntityLabel :searchForm:collectionSelect";
    }

    /** Cible AJAX retour accueil / « toutes les collections ». */
    public String getCollectionsHomeNavigationAjaxUpdate() {
        return ":leftTreePanel :rightTreePanel :selectedEntityLabel :searchForm:collectionSelect";
    }

    /**
     * Précharge le shell catalogue en session (survol carte typologie) pour un clic instantané.
     */
    public void preloadCatalogNavigationShell() {
        jakarta.faces.context.FacesContext fc = jakarta.faces.context.FacesContext.getCurrentInstance();
        if (fc == null || !isCatalogNavigationCacheEnabled()) {
            return;
        }
        String idParam = fc.getExternalContext().getRequestParameterMap().get("preloadEntityId");
        if (idParam == null || idParam.isBlank()) {
            return;
        }
        try {
            warmCatalogNavigationCache(Long.parseLong(idParam.trim()));
        } catch (NumberFormatException ignored) {
            // ignore invalid hover preload
        }
    }

    private void warmCatalogNavigationCache(long entityId) {
        if (entityCatalogContextService == null) {
            return;
        }
        boolean includeFullEntity = false;
        if (catalogNavigationCache().get(entityId, false, includeFullEntity).isPresent()) {
            return;
        }
        entityCatalogContextService.loadShell(entityId, false, includeFullEntity)
                .ifPresent(ctx -> catalogNavigationCache().put(entityId, false, includeFullEntity, ctx));
    }

    /** Cible AJAX sélecteur collection (barre recherche). */
    public String getSearchCollectionChangeAjaxUpdate() {
        if (searchBean != null && (searchBean.getCollectionSelected() == null
                || searchBean.getCollectionSelected().isBlank())) {
            return getCollectionsHomeNavigationAjaxUpdate();
        }
        return getCollectionNavigationAjaxUpdate();
    }

    /** Invalide le cache navigation pour l'entité modifiée et ses parents directs. */
    public void invalidateCatalogNavigationCache(Long entityId) {
        if (entityId == null) {
            return;
        }
        catalogNavigationCache().invalidate(entityId);
        List<Long> parentIds = entityRelationRepository.findParentIdsByChildId(entityId);
        if (parentIds != null) {
            for (Long parentId : parentIds) {
                if (parentId != null) {
                    catalogNavigationCache().invalidate(parentId);
                }
            }
        }
    }

    private boolean isCatalogNavigationCacheEnabled() {
        return catalogProperties == null || catalogProperties.isNavigationCacheEnabled();
    }

    private CatalogNavigationCache catalogNavigationCache() {
        if (catalogNavigationCache == null) {
            int maxEntries = catalogProperties != null ? catalogProperties.getNavigationCacheMaxEntries() : 32;
            catalogNavigationCache = new CatalogNavigationCache(maxEntries);
        }
        return catalogNavigationCache;
    }

    private static boolean isLazyChildrenListType(String typeCode) {
        if (typeCode == null) {
            return false;
        }
        return EntityConstants.ENTITY_TYPE_COLLECTION.equals(typeCode)
                || EntityConstants.ENTITY_TYPE_REFERENCE.equals(typeCode)
                || EntityConstants.ENTITY_TYPE_CATEGORY.equals(typeCode)
                || EntityConstants.ENTITY_TYPE_GROUP.equals(typeCode)
                || EntityConstants.ENTITY_TYPE_SERIES.equals(typeCode);
    }

    private static boolean isLazyChildrenListEntity(Entity entity) {
        if (entity == null || entity.getEntityType() == null) {
            return false;
        }
        String code = entity.getEntityType().getCode();
        return EntityConstants.ENTITY_TYPE_COLLECTION.equals(code)
                || EntityConstants.ENTITY_TYPE_REFERENCE.equals(code)
                || EntityConstants.ENTITY_TYPE_CATEGORY.equals(code)
                || EntityConstants.ENTITY_TYPE_GROUP.equals(code)
                || EntityConstants.ENTITY_TYPE_SERIES.equals(code);
    }

    private void applyCatalogContext(EntityCatalogContext context, boolean deferChildren) {
        Entity entity = context.entity();
        this.selectedEntity = entity;
        this.breadCrumbElements = context.ancestors() != null
                ? new ArrayList<>(context.ancestors())
                : new ArrayList<>();
        this.childs = context.children() != null
                ? new ArrayList<>(context.children())
                : new ArrayList<>();
        this.childParentIds = context.childParentIds() != null
                ? new HashMap<>(context.childParentIds())
                : new HashMap<>();
        if (childrenByParentId == null) {
            childrenByParentId = new HashMap<>();
        }
        if (entity.getId() != null) {
            childrenByParentId.put(entity.getId(), new ArrayList<>(childs));
        }
        // Ne pas précharger le batch enfants arbre ici : ça allonge le 1er paint.
        // L'arbre se complète via treeLoadChildrenFragment / expand lazy.
        this.entityChildrenPendingLoad = deferChildren && isLazyChildrenPanelForEntity(entity);
        this.catalogChildrenOrderKnown = !deferChildren && !childs.isEmpty();
        if (!deferChildren) {
            resetCatalogListPagination(entity);
        } else {
            // Pagination sera reset au retour de loadEntityChildrenLazy.
            childs = new ArrayList<>();
            childParentIds = new HashMap<>();
        }
        prepareZoteroLazyLoad(entity);
        routePanelForEntityType(entity);
        finalizeCatalogNavigation(entity);
    }

    private void applyCatalogContext(EntityCatalogContext context) {
        applyCatalogContext(context, false);
    }

    private boolean isLazyChildrenPanelForEntity(Entity entity) {
        return isLazyChildrenListEntity(entity);
    }

    private void applyLoadedChildren(Long parentId, EntityCatalogChildren loaded) {
        this.childs = loaded.children() != null ? new ArrayList<>(loaded.children()) : new ArrayList<>();
        this.childParentIds = loaded.childParentIds() != null
                ? new HashMap<>(loaded.childParentIds())
                : new HashMap<>();
        this.catalogChildrenOrderKnown = !childs.isEmpty();
        cacheChildrenForParent(parentId, childs);
        if (selectedEntity != null) {
            resetCatalogListPagination(selectedEntity);
        }
    }

    /** Enfants en cache pour l'arbre (évite loadChildOfEntity lors du expandPath). */
    public List<Entity> getChildrenForParent(Long parentId) {
        if (parentId == null || childrenByParentId == null) {
            return null;
        }
        List<Entity> cached = childrenByParentId.get(parentId);
        return cached != null ? new ArrayList<>(cached) : null;
    }

    private void cacheChildrenForParent(Long parentId, List<Entity> children) {
        if (parentId == null || children == null || children.isEmpty()) {
            return;
        }
        if (childrenByParentId == null) {
            childrenByParentId = new HashMap<>();
        }
        childrenByParentId.put(parentId, new ArrayList<>(children));
    }

    private void preloadTreeChildrenCache(List<Entity> ancestors) {
        if (ancestors == null || ancestors.size() < 2 || entityCatalogContextService == null) {
            return;
        }
        List<Long> parentIds = new ArrayList<>();
        for (int i = 0; i < ancestors.size() - 1; i++) {
            Long parentId = ancestors.get(i).getId();
            if (parentId != null && !childrenByParentId.containsKey(parentId)) {
                parentIds.add(parentId);
            }
        }
        if (parentIds.isEmpty()) {
            return;
        }
        Map<Long, EntityCatalogChildren> loaded = entityCatalogContextService.loadChildrenBatch(parentIds);
        if (loaded.isEmpty()) {
            return;
        }
        for (Map.Entry<Long, EntityCatalogChildren> entry : loaded.entrySet()) {
            Long parentId = entry.getKey();
            EntityCatalogChildren children = entry.getValue();
            if (parentId == null || children == null || children.children() == null || children.children().isEmpty()) {
                continue;
            }
            childrenByParentId.put(parentId, new ArrayList<>(children.children()));
        }
    }

    private void applyCatalogEntityFallback(Entity entity) {
        if (entity == null) {
            return;
        }
        this.selectedEntity = entity;
        Long entityId = entity.getId();
        List<Entity> sqlAncestors = entityId != null
                ? entityCatalogContextService.loadAncestors(entityId).orElse(null)
                : null;
        this.breadCrumbElements = sqlAncestors != null && !sqlAncestors.isEmpty()
                ? new ArrayList<>(sqlAncestors)
                : buildBreadcrumbFromSelectedEntity();
        this.childs = new ArrayList<>();
        this.childParentIds = new HashMap<>();
        this.childrenByParentId = new HashMap<>();
        String typeCode = entity.getEntityType() != null ? entity.getEntityType().getCode() : null;
        this.entityChildrenPendingLoad = isLazyChildrenListType(typeCode)
                && isLazyChildrenPanelForEntity(entity);
        this.entityDetailHeavyPendingLoad = false;
        this.catalogChildrenOrderKnown = false;
        if (entityChildrenPendingLoad) {
            childs = new ArrayList<>();
            childParentIds = new HashMap<>();
        }
        prepareZoteroLazyLoad(entity);
        routePanelForEntityType(entity);
        finalizeCatalogNavigation(entity);
    }

    private void routePanelForEntityType(Entity entity) {
        if (entity == null || entity.getEntityType() == null) {
            return;
        }
        switch (entity.getEntityType().getCode()) {
            case EntityConstants.ENTITY_TYPE_COLLECTION -> panelState.showCollectionDetail();
            case EntityConstants.ENTITY_TYPE_REFERENCE -> panelState.showReference();
            case EntityConstants.ENTITY_TYPE_CATEGORY -> panelState.showCategory();
            case EntityConstants.ENTITY_TYPE_GROUP -> panelState.showGroupe();
            case EntityConstants.ENTITY_TYPE_SERIES -> panelState.showSerie();
            case EntityConstants.ENTITY_TYPE_TYPE -> panelState.showType();
            default -> { }
        }
    }

    private void resetCatalogListPagination(Entity entity) {
        if (entity == null || entity.getEntityType() == null) {
            return;
        }
        switch (entity.getEntityType().getCode()) {
            case EntityConstants.ENTITY_TYPE_COLLECTION -> {
                referencesCurrentPage = 1;
                referencesSearchQuery = "";
                referencesViewAll = false;
                referencesSortMode = hasCustomReferencesOrder() ? ListSortMode.MANUAL : ListSortMode.ALPHA_ASC;
            }
            case EntityConstants.ENTITY_TYPE_REFERENCE -> {
                categoriesCurrentPage = 1;
                categoriesSearchQuery = "";
                categoriesViewAll = false;
                categoriesSortMode = hasCustomCategoriesOrder() ? ListSortMode.MANUAL : ListSortMode.ALPHA_ASC;
            }
            case EntityConstants.ENTITY_TYPE_CATEGORY -> {
                groupesCurrentPage = 1;
                groupesSearchQuery = "";
                groupesViewAll = false;
                groupesSortMode = hasCustomGroupesOrder() ? ListSortMode.MANUAL : ListSortMode.ALPHA_ASC;
            }
            case EntityConstants.ENTITY_TYPE_GROUP -> {
                seriesCurrentPage = 1;
                seriesSearchQuery = "";
                seriesViewAll = false;
                typesCurrentPage = 1;
                typesSearchQuery = "";
                seriesSortMode = hasCustomSeriesOrder() ? ListSortMode.MANUAL : ListSortMode.ALPHA_ASC;
                typesSortMode = hasCustomTypesOrder() ? ListSortMode.MANUAL : ListSortMode.ALPHA_ASC;
            }
            case EntityConstants.ENTITY_TYPE_SERIES -> {
                typesCurrentPage = 1;
                typesSearchQuery = "";
                typesViewAll = false;
                typesSortMode = hasCustomTypesOrder() ? ListSortMode.MANUAL : ListSortMode.ALPHA_ASC;
            }
            default -> { }
        }
    }

    private void finalizeCatalogNavigation(Entity entity) {
        if (entity == null || entity.getEntityType() == null) {
            return;
        }
        if (EntityConstants.ENTITY_TYPE_COLLECTION.equals(entity.getEntityType().getCode())) {
            return;
        }
        TreeBean treeBean = getTreeBean();
        if (treeBean != null) {
            if (treeBean.isEntityAlreadySelected(entity.getId())) {
                return;
            }
            treeBean.expandPathAndSelectEntity(selectedEntity, breadCrumbElements);
        }
    }

    private void clearZoteroPresentationCache() {
        cachedZoteroEntityId = null;
        cachedZoteroBibliographyHtml = null;
        cachedZoteroBibliographyDisplayHits = null;
        cachedZoteroScope = null;
        cachedZoteroScopeEntityId = null;
        zoteroBibliographyPendingLoad = false;
    }

    private void prepareZoteroLazyLoad(Entity entity) {
        clearZoteroPresentationCache();
        if (entity == null || zoteroApiService == null) {
            return;
        }
        List<String> keys = zoteroApiService.parseItemKeysJson(entity.getZoteroItemKeys());
        zoteroBibliographyPendingLoad = !keys.isEmpty();
    }

    /**
     * Invalide le cache Zotero puis recharge le HTML bibliographique
     * (après sauvegarde / sortie du mode édition), pour éviter l'affichage
     * transitoire en puces / clés brutes avant un F5.
     */
    public void refreshZoteroBibliographyPresentation() {
        prepareZoteroLazyLoad(selectedEntity);
        if (zoteroBibliographyPendingLoad) {
            loadZoteroBibliographyLazy();
        }
    }

    /**
     * Charge la bibliographie Zotero en AJAX (évite les appels HTTP bloquants au rendu JSF).
     */
    public void loadZoteroBibliographyLazy() {
        if (!zoteroBibliographyPendingLoad || selectedEntity == null || zoteroApiService == null) {
            return;
        }
        List<String> keys = zoteroApiService.parseItemKeysJson(selectedEntity.getZoteroItemKeys());
        if (keys.isEmpty()) {
            zoteroBibliographyPendingLoad = false;
            return;
        }
        Long entityId = selectedEntity.getId();
        ZoteroApiService.ZoteroScope scope = resolveZoteroScopeFromParametrage()
                .orElse(new ZoteroApiService.ZoteroScope(zoteroApiService.getConfiguredGroupId(), null));
        cachedZoteroBibliographyHtml = zoteroApiService.fetchBibliographyHtml(keys, scope);
        cachedZoteroBibliographyDisplayHits = zoteroApiService.resolveLabels(keys, scope);
        cachedZoteroEntityId = entityId;
        zoteroBibliographyPendingLoad = false;
    }

    public boolean isZoteroBibliographyPendingLoad() {
        return zoteroBibliographyPendingLoad;
    }

    public void refreshCollectionReferencesList() {
        Entity collection = getSelectedCollection();
        if (collection == null || collection.getId() == null) {
            childParentIds = new HashMap<>();
            childs = new ArrayList<>();
            catalogChildrenOrderKnown = false;
            entityChildrenPendingLoad = false;
            return;
        }
        Long collectionId = collection.getId();
        Optional<EntityCatalogChildren> loaded = entityCatalogContextService.loadChildren(collectionId);
        if (loaded.isPresent()) {
            cacheChildrenForParent(collectionId, loaded.get().children());
            if (selectedEntity != null && collectionId.equals(selectedEntity.getId())) {
                applyLoadedChildren(collectionId, loaded.get());
            }
            entityChildrenPendingLoad = false;
            return;
        }
        List<Entity> references = referenceService.loadReferencesByCollection(collection);
        cacheChildrenForParent(collectionId, references);
        if (selectedEntity != null && collectionId.equals(selectedEntity.getId())) {
            childs = new ArrayList<>(references);
            childParentIds = new HashMap<>();
            catalogChildrenOrderKnown = false;
            referencesCurrentPage = 1;
            referencesSearchQuery = "";
            referencesViewAll = false;
            referencesSortMode = hasCustomReferencesOrder() ? ListSortMode.MANUAL : ListSortMode.ALPHA_ASC;
        }
        entityChildrenPendingLoad = false;
    }

    public void refreshReferenceCategoriesList() {
        refreshChilds();
        entityChildrenPendingLoad = false;
    }

    public void showSerie() {
        panelState.showSerie();
    }
    
    /**
     * Affiche les détails d'une série spécifique
     */
    public void showSerieById(Long serieId) {
        if (serieId == null) {
            return;
        }
        navigateToCatalogEntity(serieId);
    }

    public void showSerie(Entity serie) {
        navigateToCatalogEntity(serie);
    }

    public void showType() {
        panelState.showType();
    }

    /**
     * Affiche les détails d'un type spécifique (charge les images pour la galerie).
     */
    public void showTypeById(Long typeId) {
        if (typeId == null) {
            return;
        }
        navigateToCatalogEntity(typeId);
    }

    public void showType(Entity type) {
        navigateToCatalogEntity(type);
    }

    /**
     * Affiche les détails d'une catégorie spécifique
     */
    public void showCategoryDetailById(Long categoryId) {
        if (categoryId == null) {
            return;
        }
        navigateToCatalogEntity(categoryId);
    }

    public void showCategoryDetail(Entity category) {
        if (category == null) {
            return;
        }
        Long categoryId = category.getId();
        if (categoryId != null && selectedEntity != null && categoryId.equals(selectedEntity.getId())
                && panelState.isShowCategoryPanel()) {
            return;
        }
        navigateToCatalogEntity(category);
    }

    public void refreshCategoryGroupsList() {
        refreshChilds();
        entityChildrenPendingLoad = false;
    }

    /**
     * Supprime récursivement une entité et toutes ses entités enfants.
     * Délègue à {@link fr.cnrs.opentypo.application.service.EntityDeletionService}.
     *
     * @param entity L'entité à supprimer
     */
    public void deleteEntityRecursively(Entity entity) {
        entityDeletionService.deleteEntityRecursively(entity);
    }


    /**
     * Recharge la liste des séries du groupe sélectionné depuis la table entity_relation
     */
    public void refreshGroupSeriesList() {
        refreshChilds();
        entityChildrenPendingLoad = false;
    }

    /**
     * Recharge la liste des types du groupe sélectionné depuis la table entity_relation
     */
    public void refreshGroupTypesList() {
        refreshChilds();
        entityChildrenPendingLoad = false;
    }

    /**
     * Enregistre l'ordre d'affichage des types pour l'entité sélectionnée (série ou groupe).
     * @param orderedTypeIds Liste des IDs des types dans l'ordre souhaité
     */
    public void saveTypesOrder(List<Long> orderedTypeIds) {
        if (selectedEntity == null || selectedEntity.getId() == null || orderedTypeIds == null) return;
        typeService.updateTypesDisplayOrder(selectedEntity.getId(), orderedTypeIds);
        refreshChilds();
    }

    /* === Réorganisation unifiée (un seul dialog pour types, séries, groupes, catégories, référentiels) === */

    /** Prépare le dialog de réorganisation pour le type donné. */
    public void prepareOrderDialog(OrderingType type) {
        currentOrderingType = type;
        List<Entity> list = getChildsForOrdering(type);
        if (list == null || list.isEmpty()) {
            orderingIds = new ArrayList<>();
            orderingLabelsById = new java.util.HashMap<>();
            return;
        }
        orderingIds = list.stream()
                .filter(e -> e != null && e.getId() != null)
                .map(Entity::getId)
                .filter(id -> id != null)
                .collect(Collectors.toList());
        orderingLabelsById = list.stream()
                .filter(e -> e != null && e.getId() != null)
                .collect(Collectors.toMap(Entity::getId, e -> buildOrderingLabel(e, type), (a, b) -> a));
    }

    private List<Entity> getChildsForOrdering(OrderingType type) {
        return switch (type) {
            case COLLECTIONS -> getCollectionsForOrdering();
            case TYPES -> getChildsTypes();
            case SERIES -> getChildsSeries();
            case GROUPES -> getChildsGroupes();
            case CATEGORIES -> getChildsCategories();
            case REFERENCES -> getChildsReferences();
        };
    }

    private String buildOrderingLabel(Entity e, OrderingType type) {
        if (type == OrderingType.COLLECTIONS) {
            return getEntityLabel(e);
        }
        String code = e.getCode() != null ? e.getCode() : "";
        if (type == OrderingType.GROUPES && e.getNom() != null) {
            return code + " - " + e.getNom();
        }
        return code;
    }

    /** Enregistre l'ordre depuis le dialog et ferme. */
    public void saveOrderFromDialog() {
        if (orderingIds == null || orderingIds.isEmpty() || currentOrderingType == null) {
            return;
        }
        List<Long> validIds = orderingIds.stream()
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toList());
        if (validIds.isEmpty()) return;

        switch (currentOrderingType) {
            case COLLECTIONS -> {
                collectionService.updateDisplayOrderForCollections(validIds);
                loadAllCollections();
                collectionsSortMode = ListSortMode.MANUAL;
            }
            case TYPES -> {
                if (selectedEntity != null && selectedEntity.getId() != null) {
                    saveTypesOrder(validIds);
                    typesSortMode = ListSortMode.MANUAL;
                }
            }
            case SERIES -> {
                if (selectedEntity != null && selectedEntity.getId() != null) {
                    serieService.updateDisplayOrder(selectedEntity.getId(), validIds);
                    refreshChilds();
                    seriesSortMode = ListSortMode.MANUAL;
                }
            }
            case GROUPES -> {
                if (selectedEntity != null && selectedEntity.getId() != null) {
                    groupService.updateDisplayOrder(selectedEntity.getId(), validIds);
                    refreshChilds();
                    groupesSortMode = ListSortMode.MANUAL;
                }
            }
            case CATEGORIES -> {
                if (selectedEntity != null && selectedEntity.getId() != null) {
                    categoryService.updateDisplayOrder(selectedEntity.getId(), validIds);
                    refreshChilds();
                    categoriesSortMode = ListSortMode.MANUAL;
                }
            }
            case REFERENCES -> {
                if (selectedEntity != null && selectedEntity.getId() != null) {
                    referenceService.updateDisplayOrder(selectedEntity.getId(), validIds);
                    refreshChilds();
                    referencesSortMode = ListSortMode.MANUAL;
                }
            }
        }
        // Rafraîchir l'arbre pour refléter le nouvel ordre
        TreeBean tb = getTreeBean();
        if (tb != null) {
            tb.reloadChildrenForEntity(selectedEntity);
        }
    }

    public List<Long> getOrderingIds() {
        return orderingIds;
    }

    public void setOrderingIds(List<Long> ids) {
        this.orderingIds = ids != null
                ? ids.stream().filter(id -> id != null).collect(Collectors.toList())
                : new ArrayList<>();
    }

    /** Retourne le label d'un élément par son ID (pour l'affichage dans le OrderList). */
    public String getOrderingLabel(Long id) {
        return id != null && orderingLabelsById != null ? orderingLabelsById.getOrDefault(id, "") : "";
    }

    /** Titre du dialog (affiché dynamiquement selon le type). */
    public String getOrderingDialogTitle() {
        return currentOrderingType != null ? currentOrderingType.getTitle() : "";
    }

    /* === Méthodes de convenance (conservées pour compatibilité des vues) === */
    public void prepareCollectionsOrderDialog() { prepareOrderDialog(OrderingType.COLLECTIONS); }
    public void prepareTypesOrderDialog() { prepareOrderDialog(OrderingType.TYPES); }
    public void prepareSeriesOrderDialog() { prepareOrderDialog(OrderingType.SERIES); }
    public void prepareGroupesOrderDialog() { prepareOrderDialog(OrderingType.GROUPES); }
    public void prepareCategoriesOrderDialog() { prepareOrderDialog(OrderingType.CATEGORIES); }
    public void prepareReferencesOrderDialog() { prepareOrderDialog(OrderingType.REFERENCES); }

    public String getEntityLabel(Entity entitySelected) {
        if (entitySelected == null || entitySelected.getLabels() == null) {
            return "Non renseigné";
        }
        String codeLang = searchBean.getLangSelected();
        return entitySelected.getLabels().stream()
                .filter(label -> label.getLangue() != null && codeLang.equalsIgnoreCase(label.getLangue().getCode()))
                .findFirst()
                .map(Label::getNom)
                .orElse("Non renseigné");
    }

    /**
     * Libellé pour affichage en page (HTML issu de l'éditeur riche des noms / traductions).
     * À utiliser avec {@code escape="false"} sur {@code h:outputText}.
     */
    public String getEntityLabelHtml(Entity entitySelected) {
        return getEntityLabel(entitySelected);
    }

    /**
     * Code d'entité en texte brut (sans balises), pour attributs title, alt, URL, etc.
     */
    public String getEntityCodePlainText(Entity entitySelected) {
        if (entitySelected == null || entitySelected.getCode() == null) {
            return "";
        }
        String html = entitySelected.getCode();
        if (html.isBlank()) {
            return "";
        }
        String withoutTags = html.replaceAll("<[^>]+>", " ");
        return withoutTags.replaceAll("\\s+", " ").trim();
    }

    /**
     * Libellé en texte brut (sans balises), pour attributs title, tooltips, tris, etc.
     */
    public String getEntityLabelPlainText(Entity entitySelected) {
        String html = getEntityLabel(entitySelected);
        if (html == null || html.isBlank() || "Non renseigné".equals(html)) {
            return html != null ? html : "";
        }
        String withoutTags = html.replaceAll("<[^>]+>", " ");
        return withoutTags.replaceAll("\\s+", " ").trim();
    }

    private static final int DESCRIPTION_MAX_CHARS = 400;

    public int getDescriptionMaxChars() {
        return DESCRIPTION_MAX_CHARS;
    }

    public String getEntityDescription(Entity entitySelected) {

        String codeLang = searchBean.getLangSelected();
        return entitySelected.getDescriptions().stream()
                .filter(description -> codeLang.equalsIgnoreCase(description.getLangue().getCode()))
                .findFirst()
                .map(Description::getValeur)
                .orElse(null);
    }

    /**
     * Texte brut de la description (sans balises HTML) pour le comptage des caractères.
     */
    public String getEntityDescriptionPlainText(Entity entitySelected) {
        String html = getEntityDescription(entitySelected);
        if (html == null || html.isEmpty()) return "";
        String withoutTags = html.replaceAll("<[^>]+>", " ");
        return withoutTags.replaceAll("\\s+", " ").trim();
    }

    /**
     * Indique si la description dépasse la limite de caractères.
     */
    public boolean isEntityDescriptionLong(Entity entitySelected, int maxChars) {
        return getEntityDescriptionPlainText(entitySelected).length() > maxChars;
    }

    /**
     * Description tronquée à maxChars caractères (texte brut).
     */
    public String getEntityDescriptionTruncated(Entity entitySelected, int maxChars) {
        String plain = getEntityDescriptionPlainText(entitySelected);
        if (plain.length() <= maxChars) return plain;
        return plain.substring(0, maxChars) + "...";
    }

    public boolean showCommentaireBloc() {

        if (EntityStatusEnum.PUBLIQUE.name().equals(selectedEntity.getStatut())) {
            return false;
        }

        return loginBean.getCurrentUser() != null
            && (selectedEntity.getEntityType().getId() == 3 || selectedEntity.getEntityType().getId() == 4 || selectedEntity.getEntityType().getId() == 5);
    }

    /**
     * Indique si le bloc commentaires/discussion doit être visible sur la page groupe.
     * Visible si : entité privée, utilisateur connecté, et l'un des rôles : administrateur technique,
     * gestionnaire de collection, gestionnaire de référentiel, rédacteur, relecteur ou valideur du groupe.
     */
    public boolean showCommentaireBlocGroup() {
        if (selectedEntity == null || EntityStatusEnum.PUBLIQUE.name().equals(selectedEntity.getStatut())) {
            return false;
        }
        if (!loginBean.isAuthenticated() || loginBean.getCurrentUser() == null) {
            return false;
        }
        if (selectedEntity.getEntityType() == null
                || !EntityConstants.ENTITY_TYPE_GROUP.equals(selectedEntity.getEntityType().getCode())) {
            return false;
        }
        if (loginBean.isAdminTechniqueOrFonctionnel()) {
            return true;
        }
        Long userId = loginBean.getCurrentUser().getId();
        Entity collection = getSelectedCollection();
        if (collection != null && collection.getId() != null
                && userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, collection.getId(),
                PermissionRoleEnum.GESTIONNAIRE_COLLECTION.getLabel())) {
            return true;
        }
        Entity reference = getSelectedReference();
        if (reference != null && reference.getId() != null
                && userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, reference.getId(),
                PermissionRoleEnum.GESTIONNAIRE_REFERENTIEL.getLabel())) {
            return true;
        }
        if (userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, selectedEntity.getId(),
                PermissionRoleEnum.REDACTEUR.getLabel())) {
            return true;
        }
        if (userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, selectedEntity.getId(),
                PermissionRoleEnum.RELECTEUR.getLabel())) {
            return true;
        }
        if (userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, selectedEntity.getId(),
                PermissionRoleEnum.VALIDEUR.getLabel())) {
            return true;
        }
        return false;
    }

    /**
     * Indique si le bloc commentaires/discussion doit être visible sur la page série.
     * Visible si : entité privée, utilisateur connecté, et l'un des rôles : administrateur technique,
     * gestionnaire de collection, gestionnaire de référentiel, rédacteur, relecteur ou valideur du groupe contenant la série.
     */
    public boolean showCommentaireBlocSerie() {
        if (selectedEntity == null || EntityStatusEnum.PUBLIQUE.name().equals(selectedEntity.getStatut())) {
            return false;
        }
        if (!loginBean.isAuthenticated() || loginBean.getCurrentUser() == null) {
            return false;
        }
        if (selectedEntity.getEntityType() == null
                || !EntityConstants.ENTITY_TYPE_SERIES.equals(selectedEntity.getEntityType().getCode())) {
            return false;
        }
        if (loginBean.isAdminTechniqueOrFonctionnel()) {
            return true;
        }
        Long userId = loginBean.getCurrentUser().getId();
        Entity collection = getSelectedCollection();
        if (collection != null && collection.getId() != null
                && userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, collection.getId(),
                PermissionRoleEnum.GESTIONNAIRE_COLLECTION.getLabel())) {
            return true;
        }
        Entity reference = getSelectedReference();
        if (reference != null && reference.getId() != null
                && userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, reference.getId(),
                PermissionRoleEnum.GESTIONNAIRE_REFERENTIEL.getLabel())) {
            return true;
        }
        Entity group = getSelectedGroup();
        if (group != null && group.getId() != null) {
            if (userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, group.getId(), PermissionRoleEnum.REDACTEUR.getLabel())) {
                return true;
            }
            if (userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, group.getId(), PermissionRoleEnum.RELECTEUR.getLabel())) {
                return true;
            }
            if (userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, group.getId(), PermissionRoleEnum.VALIDEUR.getLabel())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Indique si le bloc commentaires/discussion doit être visible sur la page type.
     * Visible si : entité privée, utilisateur connecté, et l'un des rôles : administrateur technique,
     * gestionnaire de collection, gestionnaire de référentiel, rédacteur, relecteur ou valideur du groupe contenant le type.
     */
    public boolean showCommentaireBlocType() {
        if (selectedEntity == null || EntityStatusEnum.PUBLIQUE.name().equals(selectedEntity.getStatut())) {
            return false;
        }
        if (!loginBean.isAuthenticated() || loginBean.getCurrentUser() == null) {
            return false;
        }
        if (selectedEntity.getEntityType() == null
                || !EntityConstants.ENTITY_TYPE_TYPE.equals(selectedEntity.getEntityType().getCode())) {
            return false;
        }
        if (loginBean.isAdminTechniqueOrFonctionnel()) {
            return true;
        }
        Long userId = loginBean.getCurrentUser().getId();
        Entity collection = getSelectedCollection();
        if (collection != null && collection.getId() != null
                && userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, collection.getId(),
                PermissionRoleEnum.GESTIONNAIRE_COLLECTION.getLabel())) {
            return true;
        }
        Entity reference = getSelectedReference();
        if (reference != null && reference.getId() != null
                && userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, reference.getId(),
                PermissionRoleEnum.GESTIONNAIRE_REFERENTIEL.getLabel())) {
            return true;
        }
        Entity group = getSelectedGroup();
        if (group != null && group.getId() != null) {
            if (userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, group.getId(), PermissionRoleEnum.REDACTEUR.getLabel())) {
                return true;
            }
            if (userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, group.getId(), PermissionRoleEnum.RELECTEUR.getLabel())) {
                return true;
            }
            if (userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, group.getId(), PermissionRoleEnum.VALIDEUR.getLabel())) {
                return true;
            }
        }
        return false;
    }

    public boolean isCashTypo() {

        Entity entity = collectionService.findCollectionIdByEntityId(selectedEntity.getId());
        String label = candidatReferenceTreeService.getCollectionLabel(entity, searchBean.getLangSelected());
        return "MONNAIE".equals(label) || "CASH".equals(label);
    }

    /** Retourne le label (ou code) de la collection de l'entité sélectionnée. */
    public String getSelectedCollectionLabel() {
        if (selectedEntity == null || selectedEntity.getId() == null) return "";
        Entity collection = collectionService.findCollectionIdByEntityId(selectedEntity.getId());
        if (collection == null) return "";
        String label = candidatReferenceTreeService.getCollectionLabel(collection, searchBean.getLangSelected());
        return label != null ? label : (collection.getCode() != null ? collection.getCode() : "");
    }

    /** Indique si l'entité sélectionnée appartient à une collection Céramique. */
    public boolean isCeramiqueTypo() {
        String label = getSelectedCollectionLabel();
        if (label == null || label.isBlank()) return false;
        String upper = label.toUpperCase();
        return upper.contains("CERAMIQUE") || upper.contains("CERAMIC");
    }

    /** Indique si l'entité sélectionnée appartient à une collection Instrumentum. */
    public boolean isInstrumentumTypo() {
        String label = getSelectedCollectionLabel();
        if (label == null || label.isBlank()) return false;
        return label.toUpperCase().contains("INSTRUMENTUM");
    }

    /**
     * Annule l'édition du référentiel
     */
    /**
     * Prépare l'affichage du dialog de confirmation avant changement de visibilité.
     * @param makePublic true pour rendre public, false pour rendre privé
     */
    public void prepareConfirmVisibilityChange(boolean makePublic) {
        if (EntityStatusEnum.PROPOSITION.name().equals(selectedEntity.getStatut())) {
            String msg = JsfMessages.format("entity.visibility.propositionMustApprove", getEntityLabel(selectedEntity));
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    JsfMessages.get("common.growl.error"), msg));
            return;
        }
        requestedVisibilityStatus = makePublic;
        PrimeFaces.current().executeScript("PF('confirmReferenceVisibilityChangeDialog').show();");
    }

    /**
     * Applique le changement de visibilité après confirmation et persiste en base.
     */
    @Transactional
    public void applyVisibilityChange(ApplicationBean applicationBean) {
        if (applicationBean == null || requestedVisibilityStatus == null) {
            return;
        }

        selectedEntity.setStatut(requestedVisibilityStatus ? EntityStatusEnum.PUBLIQUE.name() : EntityStatusEnum.PRIVEE.name());
        if (Boolean.TRUE.equals(requestedVisibilityStatus)) {
            arkIdentifierService.ensureArkIfAbsentForPublishedTypologyEntity(selectedEntity);
        }
        selectedEntity = entityRepository.save(applicationBean.getSelectedEntity());
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, JsfMessages.get("common.growl.success"),
                        requestedVisibilityStatus
                                ? JsfMessages.get("entity.visibility.nowPublic")
                                : JsfMessages.get("entity.visibility.nowPrivate")));
        log.info("La visibilité du {} modifiée: {}", applicationBean.getSelectedEntity().getCode(), requestedVisibilityStatus ? "public" : "privé");
        requestedVisibilityStatus = null;
    }

    /** Message pour le dialog de confirmation de changement de visibilité */
    public String getVisibilityConfirmMessage() {
        if (requestedVisibilityStatus == null) return "";
        return requestedVisibilityStatus
                ? JsfMessages.get("entity.visibility.confirm.makePublic")
                : JsfMessages.get("entity.visibility.confirm.makePrivate");
    }

    /** Titre du dialog selon le changement demandé */
    public String getVisibilityConfirmTitle() {
        if (requestedVisibilityStatus == null) return JsfMessages.get("entity.visibility.confirm.title.default");
        return requestedVisibilityStatus
                ? JsfMessages.get("entity.visibility.confirm.title.makePublic")
                : JsfMessages.get("entity.visibility.confirm.title.makePrivate");
    }

    // ==================== Publier / Refuser (entité PROPOSITION) ====================

    /**
     * Prépare l'affichage du dialog de confirmation pour Publier ou Refuser une proposition.
     * @param publish true pour publier (PUBLIQUE), false pour refuser (REFUSE)
     */
    public void prepareConfirmPropositionAction(boolean publish) {
        if (selectedEntity == null || !EntityStatusEnum.PROPOSITION.name().equals(selectedEntity.getStatut())) {
            return;
        }
        requestedPropositionAction = publish;
        PrimeFaces.current().executeScript("PF('confirmPropositionActionDialog').show();");
    }

    /**
     * Applique Publier ou Refuser après confirmation et persiste en base.
     * Met à jour le statut de l'élément et de tous ses fils (directs et indirects).
     */
    @Transactional
    public void applyPropositionAction(ApplicationBean applicationBean) {
        if (applicationBean == null || requestedPropositionAction == null || selectedEntity == null) {
            return;
        }
        if (!EntityStatusEnum.PROPOSITION.name().equals(selectedEntity.getStatut())) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, JsfMessages.get("common.growl.warn"),
                            JsfMessages.get("entity.visibility.proposition.noLonger")));
            requestedPropositionAction = null;
            return;
        }
        String newStatut = requestedPropositionAction ? EntityStatusEnum.PUBLIQUE.name() : EntityStatusEnum.REFUSE.name();
        Set<Long> entityIdsToUpdate = entityStatusCascadeService.collectSelfAndDescendantIds(selectedEntity.getId());
        for (Long entityId : entityIdsToUpdate) {
            entityRepository.findById(entityId).ifPresent(entity -> {
                entity.setStatut(newStatut);
                if (requestedPropositionAction) {
                    arkIdentifierService.ensureArkIfAbsentForPublishedTypologyEntity(entity);
                }
                entityRepository.save(entity);
            });
        }
        selectedEntity = entityRepository.findById(selectedEntity.getId()).orElse(selectedEntity);
        selectedEntity.setStatut(newStatut);
        int count = entityIdsToUpdate.size();
        String msg = requestedPropositionAction
                ? (count > 1
                        ? JsfMessages.format("entity.proposition.published.multiple", count - 1)
                        : JsfMessages.get("entity.proposition.published.single"))
                : (count > 1
                        ? JsfMessages.format("entity.proposition.refused.multiple", count - 1)
                        : JsfMessages.get("entity.proposition.refused.single"));
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, JsfMessages.get("common.growl.success"), msg));
        log.info("Statut modifié ({} éléments): {} -> {}", count, selectedEntity.getCode(),
                requestedPropositionAction ? "PUBLIQUE" : "REFUSE");
        requestedPropositionAction = null;
    }

    /** Message pour le dialog de confirmation Publier/Refuser */
    public String getPropositionConfirmMessage() {
        if (requestedPropositionAction == null) return "";
        return requestedPropositionAction
                ? JsfMessages.get("entity.proposition.confirm.publish")
                : JsfMessages.get("entity.proposition.confirm.refuse");
    }

    /** Titre du dialog Publier/Refuser */
    public String getPropositionConfirmTitle() {
        if (requestedPropositionAction == null) return "";
        return requestedPropositionAction
                ? JsfMessages.get("entity.proposition.confirm.title.publish")
                : JsfMessages.get("entity.proposition.confirm.title.refuse");
    }

    private void warnLeaveEditFirst() {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_WARN,
                        JsfMessages.get("common.growl.warnStrong"),
                        JsfMessages.get("common.navigation.leaveEditFirst")));
    }

    /** Indique si l'entité sélectionnée est en statut PROPOSITION */
    public boolean isSelectedEntityProposition() {
        return selectedEntity != null && EntityStatusEnum.PROPOSITION.name().equals(selectedEntity.getStatut());
    }

    /** Fiche publiée ({@code PUBLIQUE}) : masquer les champs vides en consultation. */
    public boolean isPublishedDetailView() {
        return selectedEntity != null && EntityStatusEnum.PUBLIQUE.name().equals(selectedEntity.getStatut());
    }

    /**
     * Brouillon ({@code PROPOSITION}) : afficher les blocs/champs même vides en consultation.
     * Tous les autres statuts : masquer les sections sans données.
     */
    public boolean showEmptyBlocksInDetailView() {
        return isSelectedEntityProposition();
    }

    /**
     * Indique si un champ doit être affiché.
     * Brouillon : toujours afficher (même vide).
     * Autres statuts : uniquement si le champ a une valeur.
     */
    public boolean showFieldWithValue(Object value) {
        if (selectedEntity == null) {
            return false;
        }
        if (showEmptyBlocksInDetailView()) {
            return true;
        }
        return hasAnyValue(value);
    }

    /** Statut {@code PUBLIQUE} ou {@code PRIVEE}. */
    public boolean isPrivateOrPublicEntityStatus() {
        if (selectedEntity == null || selectedEntity.getStatut() == null) {
            return false;
        }
        String statut = selectedEntity.getStatut();
        return EntityStatusEnum.PUBLIQUE.name().equals(statut)
                || EntityStatusEnum.PRIVEE.name().equals(statut);
    }

    /** Description réellement renseignée (texte brut, hors balises HTML vides). */
    public boolean hasEntityDescriptionContent(Entity entity) {
        if (entity == null) {
            return false;
        }
        return hasAnyValue(getEntityDescriptionPlainText(entity));
    }

    /**
     * Champ « Description » en consultation :
     * brouillon ({@code PROPOSITION}) toujours affiché ;
     * publié/privé uniquement si la description contient du texte ;
     * autres statuts masqués.
     */
    public boolean showEntityDescriptionField() {
        if (selectedEntity == null) {
            return false;
        }
        if (showEmptyBlocksInDetailView()) {
            return true;
        }
        if (!isPrivateOrPublicEntityStatus()) {
            return false;
        }
        return hasEntityDescriptionContent(selectedEntity);
    }

    /** Galerie images du type. */
    public boolean showGalleryBlock() {
        if (selectedEntity == null) {
            return false;
        }
        if (showEmptyBlocksInDetailView()) {
            return true;
        }
        return hasAnyValue(getGalleriaPhotos());
    }

    /** Section Présentation (description, appellations, auteurs scientifiques). */
    public boolean showPresentationBlock() {
        if (selectedEntity == null) {
            return false;
        }
        if (showEmptyBlocksInDetailView()) {
            return true;
        }
        if (hasEntityDescriptionContent(selectedEntity)) {
            return true;
        }
        if (hasAnyValue(selectedEntity.getAuteursScientifiques())) {
            return true;
        }
        return !isInstrumentumTypo() && hasAnyValue(selectedEntity.getAppellationsUsuelles());
    }

    /** Bibliographie : notes libres et/ou références Zotero liées à la fiche. */
    public boolean showBibliographieSection() {
        if (selectedEntity == null) {
            return false;
        }
        if (showEmptyBlocksInDetailView()) {
            return true;
        }
        return hasRegisteredBibliographyContent();
    }

    /** Notes bibliographiques libres et/ou clés Zotero liées à la fiche. */
    public boolean hasRegisteredBibliographyContent() {
        if (selectedEntity == null) {
            return false;
        }
        return hasAnyValue(selectedEntity.getBibliographie()) || hasZoteroBibliographyKeys();
    }

    public boolean hasZoteroBibliographyKeys() {
        if (selectedEntity == null || zoteroApiService == null) {
            return false;
        }
        return !zoteroApiService.parseItemKeysJson(selectedEntity.getZoteroItemKeys()).isEmpty();
    }

    /**
     * Fragment HTML (XHTML) renvoyé par l'API Zotero ({@code format=bib}) pour les items liés.
     */
    /**
     * HTML bibliographie Zotero — lecture cache uniquement (jamais d'HTTP depuis un getter JSF).
     */
    public String getZoteroBibliographyHtml() {
        if (zoteroBibliographyPendingLoad || selectedEntity == null) {
            return "";
        }
        Long entityId = selectedEntity.getId();
        if (entityId != null && entityId.equals(cachedZoteroEntityId) && cachedZoteroBibliographyHtml != null) {
            return cachedZoteroBibliographyHtml;
        }
        return cachedZoteroBibliographyHtml != null ? cachedZoteroBibliographyHtml : "";
    }

    public String getZoteroGroupLibraryUrl() {
        if (zoteroBibliographyPendingLoad) {
            return "";
        }
        if (zoteroApiService == null) {
            return "https://www.zotero.org/groups/6519271";
        }
        Optional<String> configuredCollectionUrl = findParametrageForZotero()
                .map(Parametrage::getBibliographieUrl)
                .filter(org.springframework.util.StringUtils::hasText);
        if (configuredCollectionUrl.isPresent()) {
            return configuredCollectionUrl.get().trim();
        }
        long gid = zoteroApiService.getConfiguredGroupId();
        return "https://www.zotero.org/groups/" + gid;
    }

    /** Clés Zotero (parse local JSON metadata — pas d'appel API). */
    public List<String> getZoteroBibliographyKeyList() {
        if (selectedEntity == null || zoteroApiService == null) {
            return List.of();
        }
        return zoteroApiService.parseItemKeysJson(selectedEntity.getZoteroItemKeys());
    }

    /**
     * Libellés Zotero — cache uniquement (rempli par {@link #loadZoteroBibliographyLazy()}).
     */
    public List<ZoteroSearchHit> getZoteroBibliographyDisplayHits() {
        if (zoteroBibliographyPendingLoad || selectedEntity == null) {
            return List.of();
        }
        Long entityId = selectedEntity.getId();
        if (entityId != null && entityId.equals(cachedZoteroEntityId) && cachedZoteroBibliographyDisplayHits != null) {
            return cachedZoteroBibliographyDisplayHits;
        }
        return cachedZoteroBibliographyDisplayHits != null ? cachedZoteroBibliographyDisplayHits : List.of();
    }

    public String zoteroItemWebUrl(String itemKey) {
        if (itemKey == null || itemKey.isBlank()) {
            return "";
        }
        long gid = resolveZoteroScopeFromParametrage()
                .map(ZoteroApiService.ZoteroScope::groupId)
                .orElseGet(() -> zoteroApiService != null ? zoteroApiService.getConfiguredGroupId() : 6519271L);
        return "https://www.zotero.org/groups/" + gid + "/items/" + itemKey.trim();
    }

    private Optional<Parametrage> findParametrageForZotero() {
        if (selectedEntity == null || parametrageRepository == null) {
            return Optional.empty();
        }
        if (selectedEntity.getEntityType() != null
                && EntityConstants.ENTITY_TYPE_REFERENCE.equals(selectedEntity.getEntityType().getCode())) {
            return parametrageRepository.findByEntityId(selectedEntity.getId());
        }
        Entity grp = getSelectedGroup();
        if (grp != null && grp.getId() != null) {
            return parametrageRepository.findByEntityId(grp.getId());
        }
        Entity ref = getSelectedReference();
        if (ref != null && ref.getId() != null) {
            return parametrageRepository.findByEntityId(ref.getId());
        }
        return Optional.empty();
    }

    private Optional<ZoteroApiService.ZoteroScope> resolveZoteroScopeFromParametrage() {
        if (zoteroApiService == null || selectedEntity == null || selectedEntity.getId() == null) {
            return Optional.empty();
        }
        Long entityId = selectedEntity.getId();
        if (entityId.equals(cachedZoteroScopeEntityId) && cachedZoteroScope != null) {
            return Optional.of(cachedZoteroScope);
        }
        Optional<ZoteroApiService.ZoteroScope> scope = findParametrageForZotero()
                .map(Parametrage::getBibliographieUrl)
                .filter(org.springframework.util.StringUtils::hasText)
                .flatMap(zoteroApiService::parseScopeFromCollectionUrl);
        scope.ifPresent(resolved -> {
            cachedZoteroScopeEntityId = entityId;
            cachedZoteroScope = resolved;
        });
        return scope;
    }

    public List<Utilisateur> uniqueAuteurs(java.util.Collection<Utilisateur> auteurs) {
        if (auteurs == null || auteurs.isEmpty()) {
            return List.of();
        }
        List<Utilisateur> unique = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Utilisateur auteur : auteurs) {
            if (auteur == null) {
                continue;
            }
            String key;
            if (auteur.getId() != null) {
                key = "id:" + auteur.getId();
            } else {
                String prenom = auteur.getPrenom() != null ? auteur.getPrenom().trim().toLowerCase() : "";
                String nom = auteur.getNom() != null ? auteur.getNom().trim().toLowerCase() : "";
                key = "name:" + prenom + "|" + nom;
            }
            if (!seen.contains(key)) {
                seen.add(key);
                unique.add(auteur);
            }
        }
        return unique;
    }

    /** Indique si un bloc doit être affiché (au moins un champ avec valeur, ou fiche non publiée). */
    private boolean hasAnyValue(Object v) {
        if (v == null) return false;
        if (v instanceof String s) return !s.trim().isEmpty();
        if (v instanceof java.util.Collection<?> c) return !c.isEmpty();
        return true;
    }

    /** Bloc Gestion : identifiant pérenne, ancienne version. */
    public boolean showGestionBlock() {
        if (selectedEntity == null) return false;
        if (showEmptyBlocksInDetailView()) return true;
        return hasAnyValue(selectedEntity.getIdentifiantPerenne())
                || hasAnyValue(selectedEntity.getAncienneVersion());
    }

    /** Section Références et alignements (typologie, référentiels, alignements internes/externes). */
    public boolean showReferencesSectionBlock() {
        if (selectedEntity == null) return false;
        if (showEmptyBlocksInDetailView()) return true;
        var m = selectedEntity.getMetadata();
        return hasAnyValue(selectedEntity.getTypologieScientifique())
                || hasAnyValue(m != null ? m.getReference() : null)
                || hasAnyValue(getSelectedTypeInternalAlignments())
                || hasAnyValue(getSelectedTypeExternalAlignments());
    }

    /** Bloc Caractéristiques physiques (céramique) */
    public boolean showCaracteristiquesPhysiqueBlock() {
        if (selectedEntity == null) return false;
        if (showEmptyBlocksInDetailView()) return true;
        var cp = selectedEntity.getCaracteristiquePhysique();
        var dp = selectedEntity.getDescriptionPate();
        return hasAnyValue(cp != null ? cp.getMetrologie() : null) || hasAnyValue(selectedEntity.getFabricationsFaconnage())
                || hasAnyValue(dp != null ? dp.getDescription() : null) || hasAnyValue(selectedEntity.getCouleursPate())
                || hasAnyValue(selectedEntity.getNaturesPate()) || hasAnyValue(selectedEntity.getInclusionsPate())
                || hasAnyValue(selectedEntity.getCuissonsPostCuisson());
    }

    /** Bloc Caractéristiques physiques monnaie */
    public boolean showCaracteristiquesPhysiqueMonnaieBlock() {
        if (selectedEntity == null) return false;
        if (showEmptyBlocksInDetailView()) return true;
        var cpm = selectedEntity.getCaracteristiquePhysiqueMonnaie();
        if (cpm == null) return false;
        return hasAnyValue(cpm.getMateriaux()) || hasAnyValue(cpm.getDenomination()) || hasAnyValue(cpm.getMetrologie())
                || hasAnyValue(cpm.getValeur()) || hasAnyValue(cpm.getTechnique());
    }

    /** Bloc Caractéristiques physiques instrumentum */
    public boolean showCaracteristiquesPhysiqueInstrumentumBlock() {
        if (selectedEntity == null) return false;
        if (showEmptyBlocksInDetailView()) return true;
        var cp = selectedEntity.getCaracteristiquePhysique();
        if (cp == null) return false;
        return hasAnyValue(cp.getMateriaux()) || hasAnyValue(cp.getForme()) || hasAnyValue(cp.getDimensions())
                || hasAnyValue(cp.getTechnique()) || hasAnyValue(selectedEntity.getFabricationsFaconnage());
    }

    /** Bloc Description (décors, marques, fonction, catégorie fonctionnelle). Forme : céramique uniquement. */
    public boolean showDescriptionBlock() {
        if (selectedEntity == null) return false;
        if (showEmptyBlocksInDetailView()) return true;
        var dd = selectedEntity.getDescriptionDetail();
        var m = selectedEntity.getMetadata();
        boolean hasFormeCeramique = isCeramiqueTypo()
                && hasAnyValue(selectedEntity.getCaracteristiquePhysique() != null
                        ? selectedEntity.getCaracteristiquePhysique().getForme() : null);
        return hasAnyValue(dd != null ? dd.getDecors() : null) || hasAnyValue(dd != null ? dd.getMarques() : null)
                || hasAnyValue(selectedEntity.getFonctionsUsage()) || hasAnyValue(selectedEntity.getCategoriesFonctionnelles())
                || hasAnyValue(m != null ? m.getDenominationInstrumentum() : null)
                || hasFormeCeramique;
    }

    /** Bloc Production */
    public boolean showProductionBlock() {
        if (selectedEntity == null) return false;
        if (showEmptyBlocksInDetailView()) return true;
        var m = selectedEntity.getMetadata();
        return hasAnyValue(selectedEntity.getProductions()) || hasAnyValue(m != null ? m.getAteliers() : null)
                || hasAnyValue(selectedEntity.getAiresCirculation());
    }

    /** Bloc Attestations et contextes (attestations, corpus liés, sites archéologiques) */
    public boolean showAttestationsSectionBlock() {
        if (selectedEntity == null) {
            return false;
        }
        if (showEmptyBlocksInDetailView()) {
            return true;
        }
        var m = selectedEntity.getMetadata();
        return hasAnyValue(m != null ? m.getAttestations() : null)
                || hasAnyValue(m != null ? m.getCorpusLies() : null)
                || hasAnyValue(m != null ? m.getSitesArcheologiques() : null);
    }

    /** Bloc Description monnaie */
    public boolean showDescriptionMonnaieBlock() {
        if (selectedEntity == null) return false;
        if (showEmptyBlocksInDetailView()) return true;
        var dm = selectedEntity.getDescriptionMonnaie();
        if (dm == null) return false;
        return hasAnyValue(dm.getDroit()) || hasAnyValue(dm.getLegendeDroit())
                || hasAnyValue(dm.getRevers()) || hasAnyValue(dm.getLegendeRevers());
    }

    /** Bloc Datation (période, TPQ, TAQ, commentaire datation) */
    public boolean showDatationBlock() {
        if (selectedEntity == null) return false;
        if (showEmptyBlocksInDetailView()) return true;
        return hasAnyValue(selectedEntity.getPeriodes()) || hasAnyValue(selectedEntity.getTpq())
                || hasAnyValue(selectedEntity.getTaq()) || hasAnyValue(selectedEntity.getCommentaireDatation())
                || hasAnyValue(selectedEntity.getMetadata() != null ? selectedEntity.getMetadata().getCorpusLies() : null);
    }

    @Getter
    @AllArgsConstructor
    public static class CorpusLinkViewItem implements Serializable {
        private String label;
        private String url;

        public boolean isLinked() {
            return url != null && !url.isBlank();
        }
    }

    /** Corpus liés de l'entité sélectionnée (format stocké : {@code libellé|url;libellé|url}). */
    public List<CorpusLinkViewItem> getSelectedEntityCorpusLinks() {
        if (selectedEntity == null || selectedEntity.getMetadata() == null) {
            return List.of();
        }
        return parseCorpusLinksForDisplay(selectedEntity.getMetadata().getCorpusLies());
    }

    private static List<CorpusLinkViewItem> parseCorpusLinksForDisplay(String raw) {
        if (!org.springframework.util.StringUtils.hasText(raw)) {
            return List.of();
        }
        List<CorpusLinkViewItem> out = new ArrayList<>();
        for (String entry : raw.split("[;；]")) {
            if (!org.springframework.util.StringUtils.hasText(entry)) {
                continue;
            }
            String trimmed = entry.trim();
            String[] pair = trimmed.split("\\|", 2);
            if (pair.length >= 2) {
                String label = pair[0] != null ? pair[0].trim() : "";
                String url = pair[1] != null ? pair[1].trim() : "";
                if (org.springframework.util.StringUtils.hasText(label) && org.springframework.util.StringUtils.hasText(url)) {
                    out.add(new CorpusLinkViewItem(label, url));
                } else if (org.springframework.util.StringUtils.hasText(label)) {
                    out.add(new CorpusLinkViewItem(label, null));
                }
            } else if (org.springframework.util.StringUtils.hasText(trimmed)) {
                out.add(new CorpusLinkViewItem(trimmed, null));
            }
        }
        return out;
    }

    @Getter
    @AllArgsConstructor
    public static class InternalAlignmentViewItem implements Serializable {
        private Long targetTypeId;
        private String targetTypeCode;
        private String targetTypeLabel;
        private String matchType;
    }

    @Getter
    @AllArgsConstructor
    public static class ExternalAlignmentViewItem implements Serializable {
        private String label;
        private String url;
        private String matchType;
    }

    public List<InternalAlignmentViewItem> getSelectedTypeInternalAlignments() {
        if (selectedEntity == null || selectedEntity.getId() == null || selectedEntity.getEntityType() == null
                || !"TYPE".equals(selectedEntity.getEntityType().getCode()) || internalAlignmentRepository == null) {
            return List.of();
        }
        return internalAlignmentRepository.findBySourceTypeIdWithTarget(selectedEntity.getId()).stream()
                .filter(alignment -> alignment.getTargetType() != null)
                .map(alignment -> new InternalAlignmentViewItem(
                        alignment.getTargetType().getId(),
                        alignment.getTargetType().getCode(),
                        getEntityLabel(alignment.getTargetType()),
                        alignment.getMatchType()))
                .collect(Collectors.toList());
    }

    public List<ExternalAlignmentViewItem> getSelectedTypeExternalAlignments() {
        if (selectedEntity == null || selectedEntity.getId() == null || selectedEntity.getEntityType() == null
                || !"TYPE".equals(selectedEntity.getEntityType().getCode()) || externalAlignmentRepository == null) {
            return List.of();
        }
        return externalAlignmentRepository.findBySourceType_IdOrderByIdAsc(selectedEntity.getId()).stream()
                .map(alignment -> new ExternalAlignmentViewItem(
                        alignment.getLabel(),
                        alignment.getUrl(),
                        alignment.getMatchType()))
                .collect(Collectors.toList());
    }

    /** Bloc Alignements (internes + externes) */
    public boolean showAlignementsBlock() {
        if (selectedEntity == null) return false;
        if (showEmptyBlocksInDetailView()) return true;
        return hasAnyValue(getSelectedTypeInternalAlignments())
                || hasAnyValue(getSelectedTypeExternalAlignments());
    }

    /**
     * Indique si l'utilisateur connecté peut publier ou refuser une proposition (groupe).
     * Visible si : administrateur technique, gestionnaire de la collection, validateur du groupe,
     * ou gestionnaire de la référence contenant le groupe.
     */
    public boolean canPublishOrRefuseProposition() {
        if (!loginBean.isAuthenticated() || selectedEntity == null
                || !EntityStatusEnum.PROPOSITION.name().equals(selectedEntity.getStatut())) {
            return false;
        }
        if (loginBean.isAdminTechniqueOrFonctionnel()) {
            return true;
        }
        Long userId = loginBean.getCurrentUser() != null ? loginBean.getCurrentUser().getId() : null;
        if (userId == null) return false;

        Entity collection = getSelectedCollection();
        if (collection != null && collection.getId() != null
                && userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, collection.getId(),
                PermissionRoleEnum.GESTIONNAIRE_COLLECTION.getLabel())) {
            return true;
        }
        if (userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, selectedEntity.getId(),
                PermissionRoleEnum.VALIDEUR.getLabel())) {
            return true;
        }
        Entity reference = getSelectedReference();
        if (reference != null && reference.getId() != null
                && userPermissionRepository.existsByUserIdAndEntityIdAndRole(userId, reference.getId(),
                PermissionRoleEnum.GESTIONNAIRE_REFERENTIEL.getLabel())) {
            return true;
        }
        return false;
    }
}

