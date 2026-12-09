package fr.cnrs.opentypo.presentation.bean;

import fr.cnrs.opentypo.application.dto.EntitySearchSecurityContext;
import fr.cnrs.opentypo.application.service.EntitySearchService;
import fr.cnrs.opentypo.common.constant.EntityConstants;
import fr.cnrs.opentypo.domain.entity.Entity;
import fr.cnrs.opentypo.domain.entity.Label;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRelationRepository;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import fr.cnrs.opentypo.presentation.i18n.JsfMessages;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.inject.Provider;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import jakarta.faces.model.SelectItem;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


@Slf4j
@Getter
@Setter
@SessionScoped
@Named("searchBean")
public class SearchBean implements Serializable {

    @Inject
    private EntitySearchService entitySearchService;

    @Inject
    private EntityRepository entityRepository;

    @Inject
    private EntityRelationRepository entityRelationRepository;

    @Inject
    private Provider<ApplicationBean> applicationBeanProvider;

    @Inject
    private LoginBean loginBean;

    @Inject
    private Provider<CollectionBean> collectionBeanProvider;

    @Inject
    private Provider<TreeBean> treeBeanProvider;

    private String searchSelected;
    private String collectionSelected;
    private String langSelected = "fr"; // Français sélectionné par défaut
    private String searchTerm; // Terme de recherche
    
    // Nouveaux filtres de recherche
    private String typeFilter = ""; // Type d'entité (code EntityConstants ou "" = tous)
    private String statutFilter = ""; // Statut : "", "public" (publié), "prive", "brouillon"
    private String searchTypeFilter = "CONTAINS"; // Type de recherche : "STARTS_WITH", "CONTAINS", "EXACT"
    
    private List<Entity> references;
    private List<Entity> collections;
    private List<Entity> searchResults = new ArrayList<>(); // Résultats de la recherche

    /** Page courante des résultats (1-based). */
    private int searchResultsCurrentPage = 1;
    /** Taille de page sélectionnable : 20, 50 ou 100. */
    private int searchResultsPageSize = 20;
    private static final List<Integer> SEARCH_RESULTS_PAGE_SIZE_OPTIONS = List.of(20, 50, 100);


    @PostConstruct
    public void init() {
        loadReferences();
        loadCollections();
        syncStatutFilterForAuthentication();
    }

    /** Indique si l'utilisateur peut choisir parmi tous les statuts dans les filtres de recherche. */
    public boolean isStatutFilterChoiceAvailable() {
        return loginBean != null && loginBean.isAuthenticated();
    }
    
    /**
     * Gère le changement de sélection de collection
     */
    public void onCollectionChange(EntityUpdateBean entityUpdateBean) {
        ApplicationBean appBean = applicationBeanProvider.get();
        TreeBean treeBean = treeBeanProvider.get();
        if (appBean == null || treeBean == null) {
            return;
        }
        
        if (collectionSelected == null || collectionSelected.isEmpty()) {
            // "Toutes les collections" est sélectionné - recharger les collections selon l'état de connexion
            appBean.loadAllCollections();
            appBean.showCollections(entityUpdateBean);
        } else {
            Entity selectedEntity = null;
            
            // Parser la valeur sélectionnée pour déterminer si c'est une collection ou une référence
            if (collectionSelected.startsWith("COL:")) {
                // C'est une collection
                String collectionCode = collectionSelected.substring(4);
                selectedEntity = collections.stream()
                        .filter(c -> c != null && c.getCode() != null && c.getCode().equals(collectionCode))
                        .findFirst()
                        .orElse(null);

                if (selectedEntity != null) {
                    Optional<Label> label = selectedEntity.getLabels().stream()
                            .filter(element -> element.getLangue().getCode().equalsIgnoreCase(langSelected))
                            .findFirst();
                    label.ifPresent(value -> appBean.setSelectedEntityLabel(value.getNom().toUpperCase()));

                    collectionBeanProvider.get().showCollectionDetail(appBean, selectedEntity);
                }
            } else if (collectionSelected.startsWith("REF:")) {
                // C'est une référence : format "REF:collectionCode:referenceCode"
                String[] parts = collectionSelected.split(":", 3);
                if (parts.length == 3) {
                    String collectionCode = parts[1];
                    String referenceCode = parts[2];
                    
                    // Trouver la collection parente
                    Entity parentCollection = collections.stream()
                            .filter(c -> c != null && c.getCode() != null && c.getCode().equals(collectionCode))
                            .findFirst()
                            .orElse(null);
                    
                    // S'assurer que les références sont chargées
                    if (references == null || references.isEmpty()) {
                        loadReferences();
                    }
                    // Trouver la référence et afficher ses détails
                    selectedEntity = references.stream()
                            .filter(r -> r != null && r.getCode() != null && r.getCode().equals(referenceCode))
                            .findFirst()
                            .orElse(null);
                    
                    if (selectedEntity != null) {
                        appBean.showReferenceDetail(selectedEntity);
                        appBean.setSelectedEntityLabel(getTitle(parentCollection, selectedEntity));
                        
                        // Toujours construire l'arbre en partant de la collection parente
                        if (parentCollection != null) {
                            // Initialiser l'arbre avec la collection comme racine
                            treeBean.initializeTreeWithEntity(parentCollection);
                        } else {
                            // Si on ne trouve pas la collection, essayer de la trouver via les relations
                            try {
                                List<Entity> parents = entityRelationRepository.findParentsByChild(selectedEntity);
                                if (parents != null && !parents.isEmpty()) {
                                    for (Entity parent : parents) {
                                        if (parent != null && parent.getEntityType() != null &&
                                            EntityConstants.ENTITY_TYPE_COLLECTION.equals(parent.getEntityType().getCode())) {
                                            treeBean.initializeTreeWithEntity(parent);
                                            break;
                                        }
                                    }
                                }
                            } catch (Exception e) {
                                log.error("Erreur lors de la recherche de la collection parente", e);
                            }
                        }
                    }
                }
            } else {
                // Format ancien (compatibilité) - traiter comme un code de collection
                selectedEntity = collections.stream()
                        .filter(c -> c != null && c.getCode() != null && c.getCode().equals(collectionSelected))
                        .findFirst()
                        .orElse(null);
                
                if (selectedEntity != null) {
                    collectionBeanProvider.get().showCollectionDetail(appBean, selectedEntity);
                }
            }
        }
    }

    private String getTitle(Entity parentCollection, Entity selectedEntity) {
        Optional<Label> labelReferent = selectedEntity.getLabels().stream()
                .filter(element -> element.getLangue().getCode().equalsIgnoreCase(langSelected))
                .findFirst();

        Optional<Label> labelCollection = parentCollection.getLabels().stream()
                .filter(element -> element.getLangue().getCode().equalsIgnoreCase(langSelected))
                .findFirst();

        String title = "";
        if (labelCollection.isPresent()) {
            title = labelCollection.get().getNom().toUpperCase();
        }
        if (labelReferent.isPresent()) {
            title = title + " - " + labelReferent.get().getNom();
        }
        return title;
    }
    
    /**
     * Charge les référentiels depuis la base de données
     */
    public void loadReferences() {
        // Chargement brut depuis la base ; le filtrage par droits est appliqué plus tard
        // (dans applySearch et dans les méthodes qui exposent les données à la vue).
        references = entityRepository.findByEntityTypeCode(EntityConstants.ENTITY_TYPE_REFERENCE);
    }

    /**
     * Charge les collections depuis la base de données
     */
    public void loadCollections() {
        // Chargement brut depuis la base ; le filtrage par droits est appliqué plus tard
        // (dans applySearch et dans les méthodes qui exposent les données à la vue).
        collections = entityRepository.findByEntityTypeCode(EntityConstants.ENTITY_TYPE_COLLECTION);
    }

    /**
     * Retourne une liste plate de SelectItem permettant de sélectionner les collections (par nom) et leurs références
     * Les collections sont sélectionnables directement
     * Les références sont listées avec un préfixe visuel pour indiquer leur collection parente
     */
    public List<SelectItem> getHierarchicalCollectionItems() {
        List<SelectItem> items = new ArrayList<>();
        
        // Ajouter l'option "Toutes les collections"
        items.add(new SelectItem("", JsfMessages.get("search.collection.allTypologies")));

        ApplicationBean appBean = applicationBeanProvider != null ? applicationBeanProvider.get() : null;
        
        try {
            // S'assurer que les collections sont chargées
            if (collections == null || collections.isEmpty()) {
                loadCollections();
            }
            
            // Pour chaque collection
            for (Entity collection : collections) {
                if (collection == null || collection.getCode() == null) {
                    continue;
                }

                // Ne proposer que les collections visibles pour l'utilisateur
                if (appBean != null && !appBean.isEntityVisibleForCurrentUser(collection)) {
                    continue;
                }
                
                // Ajouter la collection comme item sélectionnable (avec son code)
                String collectionValue = "COL:" + collection.getCode();

                // Libellé en texte brut : les noms issus de l'éditeur riche contiennent du HTML (<p>, <strong>…).
                String collectionDisplayCode = appBean != null
                        ? appBean.getEntityLabelPlainText(collection)
                        : toPlainText(resolveLabelNom(collection));
                if (collectionDisplayCode == null || collectionDisplayCode.isBlank()
                        || "Non renseigné".equals(collectionDisplayCode)) {
                    collectionDisplayCode = toPlainText(collection.getCode());
                }
                collectionDisplayCode = truncateForSelect(collectionDisplayCode, 40);
                items.add(new SelectItem(collectionValue, "📁 " + collectionDisplayCode));
                
                // Récupérer les références rattachées à cette collection
                List<Entity> collectionReferences = entityRelationRepository.findChildrenByParentAndType(
                    collection, EntityConstants.ENTITY_TYPE_REFERENCE);
                
                // Filtrer selon les droits de l'utilisateur (publique / groupe / user_permission / REFUSED)
                if (appBean != null) {
                    collectionReferences = collectionReferences.stream()
                            .filter(r -> r != null && appBean.isEntityVisibleForCurrentUser(r))
                            .toList();
                }
                
                // Ajouter les références comme items sélectionnables avec indentation visuelle importante
                for (Entity reference : collectionReferences) {
                    if (reference != null && reference.getCode() != null) {
                        String value = "REF:" + collection.getCode() + ":" + reference.getCode();
                        String displayCode = appBean != null
                                ? appBean.getEntityCodePlainText(reference)
                                : toPlainText(reference.getCode());
                        displayCode = truncateForSelect(displayCode, 40);
                        items.add(new SelectItem(value, "\u00A0\u00A0\u00A0\u00A0📖 " + displayCode));
                    }
                }
            }
        } catch (Exception e) {
            log.error("Erreur lors de la création de la liste hiérarchique", e);
        }
        
        return items;
    }

    private String resolveLabelNom(Entity entity) {
        if (entity == null || entity.getLabels() == null) {
            return entity != null ? entity.getCode() : "";
        }
        return entity.getLabels().stream()
                .filter(element -> element.getLangue() != null
                        && element.getLangue().getCode() != null
                        && element.getLangue().getCode().equalsIgnoreCase(langSelected))
                .findFirst()
                .map(Label::getNom)
                .orElse(entity.getCode());
    }

    private static String toPlainText(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        return html.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
    }

    private static String truncateForSelect(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, Math.max(0, maxLength - 3)) + "...";
    }

    /**
     * Effectue la recherche via {@code fn_entity_search} (PostgreSQL).
     */
    public void applySearch() {
        try {
            syncStatutFilterForAuthentication();
            searchResults = new ArrayList<>();
            searchResultsCurrentPage = 1;

            if (searchTerm == null || searchTerm.trim().isEmpty()) {
                log.warn("Terme de recherche vide");
                return;
            }

            String trimmedSearchTerm = searchTerm.trim();
            if (trimmedSearchTerm.length() < 2) {
                log.warn("Terme de recherche trop court (minimum 2 caractères requis)");
                return;
            }

            ApplicationBean appBean = applicationBeanProvider.get();
            EntitySearchSecurityContext security = appBean != null
                    ? appBean.getEntitySearchSecurityContext()
                    : new EntitySearchSecurityContext(false, false, new long[0]);

            Long collectionId = resolveCollectionFilterId();
            String matchMode = searchTypeFilter != null ? searchTypeFilter : "CONTAINS";
            String effectiveTypeFilter = typeFilter != null && !typeFilter.isBlank() ? typeFilter : null;
            String effectiveStatutFilter = getEffectiveStatutFilter();
            if (effectiveStatutFilter != null && effectiveStatutFilter.isBlank()) {
                effectiveStatutFilter = null;
            }

            log.debug("Recherche fn_entity_search term='{}' mode={} statut={} type={} collectionId={}",
                    trimmedSearchTerm, matchMode, effectiveStatutFilter, effectiveTypeFilter, collectionId);

            searchResults = entitySearchService.search(
                    trimmedSearchTerm,
                    langSelected,
                    matchMode,
                    effectiveTypeFilter,
                    effectiveStatutFilter,
                    collectionId,
                    security,
                    500);

            searchResultsCurrentPage = 1;
            log.info("Recherche effectuée : {} résultats trouvés", searchResults.size());

        } catch (Exception e) {
            log.error("Erreur lors de la recherche", e);
            searchResults = new ArrayList<>();
            searchResultsCurrentPage = 1;
        }
    }

    /** Page courante des résultats affichés dans le panneau droit. */
    public List<Entity> getPaginatedSearchResults() {
        if (searchResults == null || searchResults.isEmpty()) {
            return List.of();
        }
        int pageSize = getEffectiveSearchResultsPageSize();
        int totalPages = getSearchResultsTotalPages();
        if (searchResultsCurrentPage > totalPages) {
            searchResultsCurrentPage = Math.max(1, totalPages);
        }
        if (searchResultsCurrentPage < 1) {
            searchResultsCurrentPage = 1;
        }
        int from = (searchResultsCurrentPage - 1) * pageSize;
        if (from >= searchResults.size()) {
            searchResultsCurrentPage = 1;
            from = 0;
        }
        int to = Math.min(from + pageSize, searchResults.size());
        return searchResults.subList(from, to);
    }

    public int getSearchResultsTotalPages() {
        int size = getSearchResultsCount();
        int pageSize = getEffectiveSearchResultsPageSize();
        return size == 0 ? 0 : (int) Math.ceil((double) size / pageSize);
    }

    public int getSearchResultsPageFrom() {
        if (getSearchResultsCount() == 0) {
            return 0;
        }
        return (searchResultsCurrentPage - 1) * getEffectiveSearchResultsPageSize() + 1;
    }

    public int getSearchResultsPageTo() {
        if (searchResults == null || searchResults.isEmpty()) {
            return 0;
        }
        return Math.min(searchResultsCurrentPage * getEffectiveSearchResultsPageSize(), searchResults.size());
    }

    public void searchResultsGoToPage(int page) {
        int total = getSearchResultsTotalPages();
        if (page >= 1 && page <= total) {
            searchResultsCurrentPage = page;
        }
    }

    public void searchResultsNextPage() {
        searchResultsGoToPage(searchResultsCurrentPage + 1);
    }

    public void searchResultsPreviousPage() {
        searchResultsGoToPage(searchResultsCurrentPage - 1);
    }

    public boolean isSearchResultsFirstPage() {
        return searchResultsCurrentPage <= 1;
    }

    public boolean isSearchResultsLastPage() {
        return searchResultsCurrentPage >= getSearchResultsTotalPages();
    }

    public int getSearchResultsCurrentPage() {
        return searchResultsCurrentPage;
    }

    public int getSearchResultsPageSize() {
        return getEffectiveSearchResultsPageSize();
    }

    public void setSearchResultsPageSize(int searchResultsPageSize) {
        int normalized = normalizeSearchResultsPageSize(searchResultsPageSize);
        if (this.searchResultsPageSize != normalized) {
            this.searchResultsPageSize = normalized;
            this.searchResultsCurrentPage = 1;
        }
    }

    public List<Integer> getSearchResultsPageSizeOptions() {
        return SEARCH_RESULTS_PAGE_SIZE_OPTIONS;
    }

    public List<SelectItem> getSearchResultsPageSizeItems() {
        List<SelectItem> items = new ArrayList<>();
        for (Integer size : SEARCH_RESULTS_PAGE_SIZE_OPTIONS) {
            items.add(new SelectItem(size, String.valueOf(size)));
        }
        return items;
    }

    /** Changement de taille de page depuis le panneau résultats. */
    public void onSearchResultsPageSizeChange() {
        this.searchResultsPageSize = normalizeSearchResultsPageSize(this.searchResultsPageSize);
        this.searchResultsCurrentPage = 1;
    }

    /** Applique une taille de page via f:param {@code pageSize} (boutons segmentés). */
    public void applySearchResultsPageSizeFromParam() {
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc == null) {
            return;
        }
        String raw = fc.getExternalContext().getRequestParameterMap().get("pageSize");
        if (raw == null || raw.isBlank()) {
            return;
        }
        try {
            setSearchResultsPageSize(Integer.parseInt(raw.trim()));
        } catch (NumberFormatException ignored) {
            // ignore
        }
    }

    public boolean isSearchResultsPageSizeSelected(int size) {
        return getEffectiveSearchResultsPageSize() == size;
    }

    private int getEffectiveSearchResultsPageSize() {
        return normalizeSearchResultsPageSize(searchResultsPageSize);
    }

    private static int normalizeSearchResultsPageSize(int size) {
        if (SEARCH_RESULTS_PAGE_SIZE_OPTIONS.contains(size)) {
            return size;
        }
        return 20;
    }

    /**
     * Action au clic résultat : lit {@code entityId} (f:param), fiable avec ui:repeat.
     */
    public void showPendingSearchResult() {
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc == null) {
            return;
        }
        String idParam = fc.getExternalContext().getRequestParameterMap().get("entityId");
        if (idParam == null || idParam.isBlank()) {
            log.warn("Clic résultat recherche sans entityId");
            return;
        }
        try {
            showEntityDetailById(Long.parseLong(idParam.trim()));
        } catch (NumberFormatException ex) {
            log.warn("entityId résultat recherche invalide: {}", idParam);
        }
    }

    /** Résout l'identifiant collection pour le filtre SQL (sous-arbre en 1 CTE). */
    private Long resolveCollectionFilterId() {
        if (collectionSelected == null || collectionSelected.isBlank()) {
            return null;
        }
        try {
            if (collections == null) {
                loadCollections();
            }
            final String collectionCode;
            if (collectionSelected.startsWith("COL:")) {
                collectionCode = collectionSelected.substring(4);
            } else if (collectionSelected.startsWith("REF:")) {
                String[] parts = collectionSelected.split(":", 3);
                collectionCode = parts.length == 3 ? parts[1] : null;
            } else {
                collectionCode = collectionSelected;
            }
            if (collectionCode == null) {
                return null;
            }
            return collections.stream()
                    .filter(c -> c != null && collectionCode.equals(c.getCode()))
                    .map(Entity::getId)
                    .findFirst()
                    .orElse(null);
        } catch (Exception ex) {
            log.error("Erreur résolution collection pour recherche", ex);
            return null;
        }
    }
    
    /**
     * Vérifie s'il y a des résultats de recherche
     */
    public boolean hasSearchResults() {
        return searchResults != null && !searchResults.isEmpty();
    }
    
    /**
     * Retourne le nombre de résultats
     */
    public int getSearchResultsCount() {
        return searchResults != null ? searchResults.size() : 0;
    }
    
    /**
     * Affiche la fiche depuis un résultat de recherche (par id — navigation shell légère).
     */
    public void showEntityDetailById(Long entityId) {
        if (entityId == null) {
            return;
        }
        Entity stub = new Entity();
        stub.setId(entityId);
        // Type inconnu ici : navigateToCatalogEntity résout le type + shell.
        // Pour collection, on a besoin du type — fallback via repository si présent dans les résultats.
        Entity fromResults = findSearchResultById(entityId);
        showEntityDetail(fromResults != null ? fromResults : stub);
    }

    private Entity findSearchResultById(Long entityId) {
        if (entityId == null || searchResults == null) {
            return null;
        }
        return searchResults.stream()
                .filter(e -> e != null && entityId.equals(e.getId()))
                .findFirst()
                .orElse(null);
    }

    /**
     * Affiche les détails d'une entité depuis les résultats de recherche.
     * Navigation shell + lazy (pas de FULL / pas de parcours O(n) des collections).
     */
    public void showEntityDetail(Entity entity) {
        if (entity == null || entity.getId() == null) {
            return;
        }

        ApplicationBean appBean = applicationBeanProvider.get();
        TreeBean treeBean = treeBeanProvider.get();
        if (appBean == null) {
            return;
        }

        String entityTypeCode = entity.getEntityType() != null ? entity.getEntityType().getCode() : null;

        if (EntityConstants.ENTITY_TYPE_COLLECTION.equals(entityTypeCode)) {
            collectionBeanProvider.get().showCollectionDetail(appBean, entity);
            if (treeBean != null) {
                treeBean.initializeTreeWithEntity(entity);
            }
            return;
        }

        // Fiche via shell catalogue (enfants / FULL / Zotero en lazy).
        appBean.navigateToCatalogEntity(entity.getId());

        // Aligner la racine d'arbre sur la collection du fil d'Ariane (évite le fallback N collections).
        if (treeBean == null) {
            return;
        }
        List<Entity> path = appBean.getBreadCrumbElements();
        if (path == null || path.isEmpty()) {
            return;
        }
        Entity pathRoot = path.get(0);
        Long rootId = null;
        if (treeBean.getRoot() != null && treeBean.getRoot().getData() instanceof Entity rootEntity) {
            rootId = rootEntity.getId();
        }
        if (pathRoot != null && pathRoot.getId() != null && !pathRoot.getId().equals(rootId)) {
            treeBean.initializeTreeWithEntity(pathRoot);
        }
        Entity selected = appBean.getSelectedEntity();
        if (selected != null) {
            treeBean.expandPathAndSelectEntity(selected, path);
        }
    }
    
    /**
     * Retourne l'icône appropriée selon le type d'entité
     */
    public String getEntityIcon(Entity entity) {
        if (entity == null || entity.getEntityType() == null) {
            return "pi pi-circle";
        }
        
        String entityTypeCode = entity.getEntityType().getCode();
        
        if (EntityConstants.ENTITY_TYPE_COLLECTION.equals(entityTypeCode)) {
            return "pi pi-folder";
        } else if (EntityConstants.ENTITY_TYPE_REFERENCE.equals(entityTypeCode)) {
            return "pi pi-book";
        } else if (EntityConstants.ENTITY_TYPE_CATEGORY.equals(entityTypeCode)) {
            return "pi pi-tags";
        } else if (EntityConstants.ENTITY_TYPE_GROUP.equals(entityTypeCode)) {
            return "pi pi-users";
        } else if (EntityConstants.ENTITY_TYPE_SERIES.equals(entityTypeCode)) {
            return "pi pi-list";
        } else if (EntityConstants.ENTITY_TYPE_TYPE.equals(entityTypeCode)) {
            return "pi pi-tag";
        }
        
        return "pi pi-circle";
    }
    
    /**
     * Retourne le label du type d'entité
     */
    public String getEntityTypeLabel(Entity entity) {
        if (entity == null || entity.getEntityType() == null) {
            return JsfMessages.get("search.entity.generic");
        }
        
        String entityTypeCode = entity.getEntityType().getCode();
        
        if (EntityConstants.ENTITY_TYPE_COLLECTION.equals(entityTypeCode)) {
            return JsfMessages.get("search.entity.collection");
        } else if (EntityConstants.ENTITY_TYPE_REFERENCE.equals(entityTypeCode)) {
            return JsfMessages.get("search.entity.reference");
        } else if (EntityConstants.ENTITY_TYPE_CATEGORY.equals(entityTypeCode) || 
                   "CATEGORIE".equals(entityTypeCode)) {
            return JsfMessages.get("search.entity.category");
        } else if (EntityConstants.ENTITY_TYPE_GROUP.equals(entityTypeCode)) {
            return JsfMessages.get("search.entity.group");
        } else if (EntityConstants.ENTITY_TYPE_SERIES.equals(entityTypeCode)) {
            return JsfMessages.get("search.entity.series");
        } else if (EntityConstants.ENTITY_TYPE_TYPE.equals(entityTypeCode)) {
            return JsfMessages.get("search.entity.type");
        }
        
        return JsfMessages.get("search.entity.generic");
    }

    /**
     * Liste statique des types d'entités pour le filtre (ordre métier fixe).
     */
    public List<SelectItem> getEntityTypeFilterItems() {
        List<SelectItem> items = new ArrayList<>();
        items.add(new SelectItem("", JsfMessages.get("search.filter.allEntityTypes")));
        items.add(new SelectItem(EntityConstants.ENTITY_TYPE_COLLECTION, JsfMessages.get("search.filter.typology")));
        items.add(new SelectItem(EntityConstants.ENTITY_TYPE_REFERENCE, JsfMessages.get("search.entity.reference")));
        items.add(new SelectItem(EntityConstants.ENTITY_TYPE_CATEGORY, JsfMessages.get("search.entity.category")));
        items.add(new SelectItem(EntityConstants.ENTITY_TYPE_GROUP, JsfMessages.get("search.entity.group")));
        items.add(new SelectItem(EntityConstants.ENTITY_TYPE_SERIES, JsfMessages.get("search.entity.series")));
        items.add(new SelectItem(EntityConstants.ENTITY_TYPE_TYPE, JsfMessages.get("search.entity.type")));
        return items;
    }

    /**
     * Retourne le label d'affichage pour un code de type d'entité
     */
    private String getEntityTypeDisplayLabel(String code) {
        if (code == null) {
            return JsfMessages.get("search.entity.unknown");
        }
        
        // Utiliser if-else pour éviter les problèmes avec les constantes et les valeurs littérales
        if (EntityConstants.ENTITY_TYPE_COLLECTION.equals(code)) {
            return JsfMessages.get("search.entity.collection");
        } else if (EntityConstants.ENTITY_TYPE_REFERENCE.equals(code)) {
            return JsfMessages.get("search.entity.reference");
        } else if (EntityConstants.ENTITY_TYPE_CATEGORY.equals(code)) {
            return JsfMessages.get("search.entity.category");
        } else if (EntityConstants.ENTITY_TYPE_GROUP.equals(code)) {
            return JsfMessages.get("search.entity.group");
        } else if (EntityConstants.ENTITY_TYPE_SERIES.equals(code)) {
            return JsfMessages.get("search.entity.series");
        } else if (EntityConstants.ENTITY_TYPE_TYPE.equals(code)) {
            return JsfMessages.get("search.entity.type");
        } else {
            return code;
        }
    }

    /**
     * Retourne la liste des statuts pour le filtre
     */
    public List<SelectItem> getStatutFilterItems() {
        syncStatutFilterForAuthentication();
        List<SelectItem> items = new ArrayList<>();
        if (!isStatutFilterChoiceAvailable()) {
            items.add(new SelectItem("public", JsfMessages.get("search.filter.published")));
            return items;
        }
        items.add(new SelectItem("", JsfMessages.get("search.filter.all")));
        items.add(new SelectItem("public", JsfMessages.get("search.filter.published")));
        items.add(new SelectItem("prive", JsfMessages.get("search.filter.private")));
        items.add(new SelectItem("brouillon", JsfMessages.get("search.filter.draft")));
        return items;
    }

    private void syncStatutFilterForAuthentication() {
        if (!isStatutFilterChoiceAvailable()) {
            statutFilter = "public";
        }
    }

    private String getEffectiveStatutFilter() {
        if (!isStatutFilterChoiceAvailable()) {
            return "public";
        }
        return statutFilter != null ? statutFilter : "";
    }

    public boolean isValidSearchTerm() {
        return searchTerm != null && searchTerm.trim().length() >= 2;
    }

    /**
     * Retourne la liste des types de recherche pour le filtre
     */
    public List<SelectItem> getSearchTypeFilterItems() {
        List<SelectItem> items = new ArrayList<>();
        items.add(new SelectItem("CONTAINS", JsfMessages.get("search.match.contains")));
        items.add(new SelectItem("STARTS_WITH", JsfMessages.get("search.match.startsWith")));
        items.add(new SelectItem("EXACT", JsfMessages.get("search.match.exact")));
        return items;
    }
}

