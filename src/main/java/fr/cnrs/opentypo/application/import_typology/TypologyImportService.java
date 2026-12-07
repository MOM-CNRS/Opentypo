package fr.cnrs.opentypo.application.import_typology;

import fr.cnrs.opentypo.application.service.ArkIdentifierService;
import fr.cnrs.opentypo.application.service.CategoryService;
import fr.cnrs.opentypo.application.service.EntityCodeUniquenessService;
import fr.cnrs.opentypo.application.service.GroupService;
import fr.cnrs.opentypo.application.service.SerieService;
import fr.cnrs.opentypo.application.service.TypeService;
import fr.cnrs.opentypo.common.constant.EntityConstants;
import fr.cnrs.opentypo.domain.entity.Entity;
import fr.cnrs.opentypo.domain.entity.EntityType;
import fr.cnrs.opentypo.domain.entity.Langue;
import fr.cnrs.opentypo.domain.entity.Utilisateur;
import fr.cnrs.opentypo.infrastructure.config.OpentypoTypologyImportProperties;
import fr.cnrs.opentypo.infrastructure.persistence.AuteurScientifiqueRepository;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRelationRepository;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import fr.cnrs.opentypo.infrastructure.persistence.EntityTypeRepository;
import fr.cnrs.opentypo.infrastructure.persistence.LangueRepository;
import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Import CSV des catégories, groupes, séries et types pour un référentiel donné.
 * Analyse sans écriture ; exécution par lots (commit partiel possible après analyse).
 */
@Slf4j
@Service
public class TypologyImportService {

    private static final String KEY_SEP = "\u001F";
    private static final Pattern LIST_SPLIT = Pattern.compile(TypologyImportConstants.LIST_SEPARATOR);

    private static boolean columnInCsv(Set<String> csvHeaders, String columnConstant) {
        return csvHeaders.contains(columnConstant.toLowerCase(Locale.ROOT));
    }

    /**
     * En mise à jour : une colonne du fichier n'est écrite que si elle est présente dans l'en-tête CSV
     * et que la cellule est non vide (évite d'effacer une valeur existante avec une cellule vide).
     * En création : toute colonne présente dans le fichier est prise en compte ; les colonnes absentes ne sont pas initialisées.
     */
    private boolean shouldWriteField(Set<String> csvHeaders, String columnConstant, Map<String, String> row, boolean isCreate) {
        if (!columnInCsv(csvHeaders, columnConstant)) {
            return false;
        }
        if (isCreate) {
            return true;
        }
        return StringUtils.hasText(getCell(row, columnConstant));
    }

    @Autowired
    private EntityRepository entityRepository;
    @Autowired
    private EntityRelationRepository entityRelationRepository;
    @Autowired
    private EntityTypeRepository entityTypeRepository;
    @Autowired
    private LangueRepository langueRepository;
    @Autowired
    private CategoryService categoryService;
    @Autowired
    private GroupService groupService;
    @Autowired
    private SerieService serieService;
    @Autowired
    private TypeService typeService;
    @Autowired
    private EntityCodeUniquenessService entityCodeUniquenessService;
    @Autowired
    private ArkIdentifierService arkIdentifierService;
    @Autowired
    private OpentypoTypologyImportProperties typologyImportProperties;
    @Autowired
    private AuteurScientifiqueRepository auteurScientifiqueRepository;
    @Autowired
    private PlatformTransactionManager platformTransactionManager;
    @Autowired
    private TypologyImportRowPayloadBuilder typologyImportRowPayloadBuilder;
    @Autowired
    private TypologyImportRowPersistence typologyImportRowPersistence;
    @PersistenceContext
    private EntityManager entityManager;

    private TransactionTemplate importTransactionTemplate;

    private final TypologyImportRowPayloadBuilder.FieldOps rowFieldOps = new TypologyImportRowPayloadBuilder.FieldOps() {
        @Override
        public boolean columnInCsv(Set<String> csvHeaders, String columnConstant) {
            return TypologyImportService.columnInCsv(csvHeaders, columnConstant);
        }

        @Override
        public boolean shouldWriteField(Set<String> csvHeaders, String columnConstant, Map<String, String> row, boolean isCreate) {
            return TypologyImportService.this.shouldWriteField(csvHeaders, columnConstant, row, isCreate);
        }

        @Override
        public String getCell(Map<String, String> row, String... keys) {
            return TypologyImportService.getCell(row, keys);
        }

        @Override
        public String trimToNull(String s) {
            return TypologyImportService.trimToNull(s);
        }

        @Override
        public String listToSemicolon(String raw, boolean referencesFormat) {
            return TypologyImportRowFieldHelper.listToSemicolon(raw, referencesFormat);
        }

        @Override
        public String corpusLinksToStorage(String raw) {
            return TypologyImportRowFieldHelper.corpusLinksToStorage(raw);
        }

        @Override
        public Integer parseIntegerCell(String raw) {
            return TypologyImportRowFieldHelper.parseIntegerCell(raw);
        }

        @Override
        public String[] parseLabelUrl(String raw) {
            return TypologyImportService.parseLabelUrl(raw);
        }

        @Override
        public String[] splitPair(String raw) {
            return TypologyImportService.splitPair(raw);
        }

        @Override
        public String firstNonBlank(String first, String second) {
            return TypologyImportService.firstNonBlank(first, second);
        }

        @Override
        public String limitVarcharColumn(String v) {
            return TypologyImportService.limitVarcharColumn(v);
        }

        @Override
        public Optional<TypologyImportRowFieldHelper.ParsedScientificAuthor> parseScientificAuthorToken(String token) {
            return TypologyImportRowFieldHelper.parseScientificAuthorToken(token);
        }

        @Override
        public String getAuthorImportRaw(Map<String, String> row) {
            return TypologyImportRowFieldHelper.getAuthorImportRaw(row);
        }

        @Override
        public boolean columnInCsvScientificAuthors(Set<String> csvHeaders) {
            return TypologyImportRowFieldHelper.columnInCsvScientificAuthors(csvHeaders);
        }
    };

    @PostConstruct
    void initImportTransactionTemplate() {
        importTransactionTemplate = new TransactionTemplate(platformTransactionManager);
        importTransactionTemplate.setTimeout(3_600);
    }

    /**
     * Analyse le fichier : classification, détection d'erreurs, aperçu création/mise à jour.
     */
    public TypologyImportAnalyzeResult analyze(Entity reference, TypologyCsvParser.ParsedCsv parsed,
                                               TypologyImportCollectionProfile collectionProfile) {
        return analyze(reference, parsed, collectionProfile, null);
    }

    /**
     * Analyse avec remontée de progression (optionnelle).
     * Exécutée sur le thread de la requête JSF (contexte JPA / sécurité).
     */
    @Transactional(readOnly = true)
    public TypologyImportAnalyzeResult analyze(Entity reference, TypologyCsvParser.ParsedCsv parsed,
                                               TypologyImportCollectionProfile collectionProfile,
                                               TypologyImportProgress progress) {
        List<String> blocking = new ArrayList<>();
        if (reference == null || reference.getId() == null) {
            blocking.add("Aucun référentiel sélectionné.");
            return new TypologyImportAnalyzeResult(false, blocking, List.of(), parsed);
        }
        if (reference.getEntityType() == null
                || !EntityConstants.ENTITY_TYPE_REFERENCE.equals(reference.getEntityType().getCode())) {
            blocking.add("L'entité sélectionnée n'est pas un référentiel.");
            return new TypologyImportAnalyzeResult(false, blocking, List.of(), parsed);
        }
        if (collectionProfile == TypologyImportCollectionProfile.UNSUPPORTED) {
            blocking.add("Typologie de collection non prise en charge pour l'import CSV (référentiels Céramique, Monnaie ou Instrumentum uniquement).");
            return new TypologyImportAnalyzeResult(false, blocking, List.of(), parsed);
        }

        TypologyImportImageUrlCache imageUrlCache = new TypologyImportImageUrlCache();
        TypologyImportLookupCache lookupCache = TypologyImportLookupCache.warm(
                reference, entityRepository, typologyImportProperties,
                categoryService, groupService, serieService, typeService);

        List<Map<String, String>> rows = parsed.rows();
        int n = rows.size();
        if (progress != null) {
            progress.beginAnalyzing(n);
        }

        Set<String> uniqueImageUrls = TypologyImportImageUrlCache.collectUniqueImageUrls(rows);
        if (!uniqueImageUrls.isEmpty()) {
            long imageWarmStart = System.nanoTime();
            imageUrlCache.warm(uniqueImageUrls,
                    typologyImportProperties.isImageNetworkValidation(),
                    typologyImportProperties.getImageValidationParallelism());
            long imageWarmMs = (System.nanoTime() - imageWarmStart) / 1_000_000L;
            log.info("Analyse : {} URL(s) d'image uniques validées en {} ms (réseau={})",
                    uniqueImageUrls.size(), imageWarmMs, typologyImportProperties.isImageNetworkValidation());
        }

        List<List<String>> err = new ArrayList<>();
        List<List<String>> warn = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            err.add(new ArrayList<>());
            warn.add(new ArrayList<>());
        }

        TypologyImportKind[] kinds = new TypologyImportKind[n];
        String[] targets = new String[n];
        String[] ccArr = new String[n];
        String[] cgArr = new String[n];
        String[] csArr = new String[n];

        Map<String, Integer> firstOccurrenceIdx = new HashMap<>();

        for (int i = 0; i < n; i++) {
            final int rowIndex = i;
            int csvRowNumber = rowIndex + 2;
            Map<String, String> row = rows.get(rowIndex);
            HierarchyCodes codes = hierarchyCodesFromRow(row);
            ccArr[rowIndex] = codes.categorie() != null ? codes.categorie() : "";
            cgArr[rowIndex] = codes.groupe() != null ? codes.groupe() : "";
            csArr[rowIndex] = codes.serie() != null ? codes.serie() : "";

            Optional<ClassifyResult> clf = classify(codes, err.get(rowIndex));
            if (clf.isEmpty()) {
                kinds[rowIndex] = TypologyImportKind.NON_CLASSIFIE;
                continue;
            }
            kinds[rowIndex] = clf.get().kind();
            targets[rowIndex] = clf.get().targetCode();

            validateCodeFormat(targets[rowIndex], err.get(rowIndex));

            String dupKey = importDuplicateKey(kinds[rowIndex], ccArr[rowIndex], cgArr[rowIndex], csArr[rowIndex], targets[rowIndex]);
            Integer first = firstOccurrenceIdx.putIfAbsent(dupKey, rowIndex);
            if (first != null) {
                err.get(rowIndex).add("Code « " + targets[rowIndex] + " » dupliqué dans le fichier (ligne " + (first + 2) + ").");
                err.get(first).add("Code « " + targets[rowIndex] + " » dupliqué dans le fichier (ligne " + csvRowNumber + ").");
            }

            validateImportScopedCode(lookupCache, kinds[rowIndex], targets[rowIndex], ccArr[rowIndex], cgArr[rowIndex],
                    csArr[rowIndex], err.get(rowIndex));

            imageUrlCache.addInvalidUrlWarnings(row, warn.get(rowIndex));
            if (collectionProfile == TypologyImportCollectionProfile.MONNAIE) {
                previewOpenThesoMonnaie(row, err.get(rowIndex));
            } else if (collectionProfile == TypologyImportCollectionProfile.INSTRUMENTUM) {
                previewOpenThesoInstrumentum(row, err.get(rowIndex));
            } else {
                previewOpenThesoCeramique(row, err.get(rowIndex));
            }
            previewDatation(row, err.get(rowIndex));
            previewScientificAuthors(row, warn.get(rowIndex));
            if (progress != null) {
                progress.tickAnalyzing(rowIndex, n, csvRowNumber);
            }
        }

        List<Integer> order = sortedRowIndices(n, kinds);
        Set<String> virtualCats = new HashSet<>();
        Set<String> virtualGroups = new HashSet<>();
        Set<String> virtualSeries = new HashSet<>();

        for (int idx : order) {
            if (kinds[idx] == null || targets[idx] == null) {
                continue;
            }
            List<String> e = err.get(idx);
            String cc = ccArr[idx];
            String cg = cgArr[idx];
            String cs = csArr[idx];

            switch (kinds[idx]) {
                case NON_CLASSIFIE -> {
                }
                case CATEGORIE -> virtualCats.add(cc);
                case GROUPE -> {
                    boolean catOk = virtualCats.contains(cc)
                            || lookupCache.findCategory(cc).isPresent();
                    if (!catOk) {
                        e.add("Catégorie « " + cc + " » introuvable sous ce référentiel et non créée dans les lignes précédentes.");
                    }
                    virtualGroups.add(gKey(cc, cg));
                }
                case SERIE -> {
                    boolean gOk = virtualGroups.contains(gKey(cc, cg))
                            || lookupCache.findGroup(cc, cg).isPresent();
                    if (!gOk) {
                        e.add("Groupe « " + cg + " » (catégorie « " + cc + " ») introuvable.");
                    }
                    virtualSeries.add(sKey(cc, cg, cs));
                }
                case TYPE_SOUS_SERIE -> {
                    boolean sOk = virtualSeries.contains(sKey(cc, cg, cs))
                            || lookupCache.findSerie(cc, cg, cs).isPresent();
                    if (!sOk) {
                        e.add("Série « " + cs + " » introuvable pour ce groupe / catégorie.");
                    }
                }
                case TYPE_SOUS_GROUPE -> {
                    boolean gOk = virtualGroups.contains(gKey(cc, cg))
                            || lookupCache.findGroup(cc, cg).isPresent();
                    if (!gOk) {
                        e.add("Groupe « " + cg + " » introuvable pour cette catégorie.");
                    }
                }
                default -> {
                }
            }
        }

        List<TypologyImportPreviewLine> previews = new ArrayList<>(n);
        boolean allOk = blocking.isEmpty();
        for (int i = 0; i < n; i++) {
            int csvRowNumber = i + 2;
            TypologyImportKind k = kinds[i];
            String tgt = targets[i];
            boolean hasErr = !err.get(i).isEmpty();
            boolean create = k != null && k != TypologyImportKind.NON_CLASSIFIE && tgt != null && !hasErr
                    && !importEntityExistsInScope(lookupCache, k, tgt, ccArr[i], cgArr[i], csArr[i]);
            boolean okLine = k != null && k != TypologyImportKind.NON_CLASSIFIE && tgt != null && !hasErr;
            if (!okLine) {
                allOk = false;
            }
            previews.add(new TypologyImportPreviewLine(
                    csvRowNumber,
                    kinds[i] != null ? kinds[i] : TypologyImportKind.NON_CLASSIFIE,
                    tgt != null ? tgt : "",
                    create,
                    okLine,
                    err.get(i),
                    warn.get(i)));
        }

        return new TypologyImportAnalyzeResult(allOk && blocking.isEmpty(), blocking, previews, parsed, imageUrlCache, lookupCache);
    }

    /**
     * Applique l'import (lots transactionnels ; échec possible avec lignes déjà enregistrées).
     */
    public void execute(Entity reference, TypologyCsvParser.ParsedCsv parsed, Utilisateur user,
                        TypologyImportCollectionProfile collectionProfile) {
        failIfNotSuccessful(executeImport(reference, parsed, user, collectionProfile, null, false, null, null, null));
    }

    /**
     * Applique l'import avec remontée de progression (optionnelle).
     */
    public void execute(Entity reference, TypologyCsvParser.ParsedCsv parsed, Utilisateur user,
                        TypologyImportCollectionProfile collectionProfile, TypologyImportProgress progress) {
        failIfNotSuccessful(executeImport(reference, parsed, user, collectionProfile, progress, false, null, null, null));
    }

    /**
     * Applique l'import avec progression. Si {@code skipPriorAnalysis}, ne relance pas l'analyse (déjà validée à l'étape 2).
     */
    public void execute(Entity reference, TypologyCsvParser.ParsedCsv parsed, Utilisateur user,
                        TypologyImportCollectionProfile collectionProfile, TypologyImportProgress progress,
                        boolean skipPriorAnalysis) {
        failIfNotSuccessful(executeImport(reference, parsed, user, collectionProfile, progress, skipPriorAnalysis, null, null, null));
    }

    private static final int IMPORT_BATCH_SIZE = 250;
    private static final int IMPORT_PROGRESS_LOG_EVERY = 250;
    private static final int IMPORT_PROGRESS_PUBLISH_EVERY = 1;

    /**
     * Applique l'import par lots avec progression et publication session HTTP pour le poll UI.
     */
    public TypologyImportExecutionResult executeImport(Entity reference, TypologyCsvParser.ParsedCsv parsed, Utilisateur user,
                        TypologyImportCollectionProfile collectionProfile, TypologyImportProgress progress,
                        boolean skipPriorAnalysis, TypologyImportAnalyzeResult priorAnalysis,
                        String progressJobKey, String httpSessionId) {
        Entity ref = entityRepository.findById(Objects.requireNonNull(reference.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Référentiel introuvable."));
        if (ref.getEntityType() == null
                || !EntityConstants.ENTITY_TYPE_REFERENCE.equals(ref.getEntityType().getCode())) {
            throw new IllegalArgumentException("L'entité n'est pas un référentiel.");
        }
        if (collectionProfile == TypologyImportCollectionProfile.UNSUPPORTED) {
            throw new IllegalArgumentException("Typologie de collection non prise en charge pour l'import CSV.");
        }

        TypologyImportImageUrlCache imageUrlCache = resolveImageUrlCache(skipPriorAnalysis, priorAnalysis);
        TypologyImportAnalyzeResult inlineAnalysis = null;

        if (!skipPriorAnalysis) {
            inlineAnalysis = analyze(ref, parsed, collectionProfile);
            if (!inlineAnalysis.successful()) {
                throw new IllegalStateException("L'analyse signale des erreurs bloquantes ; import annulé.");
            }
            imageUrlCache = inlineAnalysis.imageUrlCache() != null ? inlineAnalysis.imageUrlCache() : imageUrlCache;
        } else if (progress != null) {
            progress.setPreparingImport("Préparation de l'import…");
            publishProgress(progressJobKey, httpSessionId, progress);
        }

        List<Map<String, String>> rows = parsed.rows();
        int n = rows.size();
        TypologyImportKind[] kinds = new TypologyImportKind[n];
        String[] targets = new String[n];

        boolean reusedAnalysis = skipPriorAnalysis
                && fillKindsFromPriorAnalysis(n, kinds, targets, priorAnalysis);
        if (!reusedAnalysis) {
            for (int i = 0; i < n; i++) {
                Map<String, String> row = rows.get(i);
                HierarchyCodes codes = hierarchyCodesFromRow(row);
                Optional<ClassifyResult> clf = classify(codes, new ArrayList<>());
                if (clf.isPresent()) {
                    kinds[i] = clf.get().kind();
                    targets[i] = clf.get().targetCode();
                }
                if (progress != null && (i % 200 == 0 || i == n - 1)) {
                    progress.setPreparingImport("Classification des lignes…");
                    progress.tickImporting(0, n, i + 2);
                    publishProgress(progressJobKey, httpSessionId, progress);
                }
            }
        } else {
            log.info("Import : réutilisation de la classification de l'étape analyse ({} lignes)", n);
        }

        List<Integer> order = sortedRowIndices(n, kinds);
        EntityType catType = entityTypeRepository.findByCode(EntityConstants.ENTITY_TYPE_CATEGORY)
                .orElseThrow(() -> new IllegalStateException("Type CATEGORIE manquant."));
        EntityType grpType = entityTypeRepository.findByCode(EntityConstants.ENTITY_TYPE_GROUP)
                .orElseThrow(() -> new IllegalStateException("Type GROUPE manquant."));
        EntityType serType = entityTypeRepository.findByCode(EntityConstants.ENTITY_TYPE_SERIES)
                .orElseGet(() -> entityTypeRepository.findByCode("SERIE")
                        .orElseThrow(() -> new IllegalStateException("Type SERIE manquant.")));
        EntityType typType = entityTypeRepository.findByCode(EntityConstants.ENTITY_TYPE_TYPE)
                .orElseThrow(() -> new IllegalStateException("Type TYPE manquant."));

        Set<String> csvHeaders = parsed.headerKeySet();

        int importTotal = 0;
        for (int idx : order) {
            if (kinds[idx] != null) {
                importTotal++;
            }
        }
        if (progress != null) {
            if (progress.getPhase() == TypologyImportProgress.Phase.IMPORTING && progress.getTotal() > 0) {
                progress.syncImportTotal(importTotal);
            } else {
                progress.beginImporting(importTotal);
            }
        }

        log.info("Import : enregistrement de {} lignes en lots de {} (référentiel id={})",
                importTotal, IMPORT_BATCH_SIZE, ref.getId());
        if (progress != null) {
            progress.setPreparingImport("Enregistrement en base…");
            publishProgress(progressJobKey, httpSessionId, progress);
        }

        TypologyImportLookupCache lookupCache = resolveLookupCache(
                ref, skipPriorAnalysis, priorAnalysis, inlineAnalysis);
        TypologyImportAuthorCache authorCache = new TypologyImportAuthorCache(auteurScientifiqueRepository);
        Langue langLabel = resolveLangCode("fr", "fr");
        Langue langDesc = langLabel;
        ImportExecutionContext ctx = new ImportExecutionContext(
                ref.getId(), rows, kinds, targets, order, catType, grpType, serType, typType,
                csvHeaders, collectionProfile, importTotal);

        List<List<Integer>> batches = buildImportBatches(order, kinds);
        int importDone = 0;
        for (List<Integer> batch : batches) {
            final int batchSize = batch.size();
            final TypologyImportImageUrlCache batchImageCache = imageUrlCache;
            final int doneBeforeBatch = importDone;
            try {
                importTransactionTemplate.executeWithoutResult(status ->
                        processImportBatch(ctx, batch, lookupCache, authorCache, batchImageCache,
                                user, langLabel, langDesc, progress, progressJobKey, httpSessionId, doneBeforeBatch));
            } catch (Exception ex) {
                String rootMessage = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                if (importDone > 0) {
                    String partialMsg = importDone + " / " + importTotal
                            + " lignes enregistrées avant l'arrêt : " + rootMessage;
                    log.warn("Import partiel (référentiel id={}) : {}", ref.getId(), partialMsg, ex);
                    if (progress != null) {
                        progress.tickImporting(importDone, importTotal,
                                importDone + " / " + importTotal + " enregistrées");
                        publishProgress(progressJobKey, httpSessionId, progress);
                    }
                    return TypologyImportExecutionResult.partial(
                            importDone, importTotal, batch.get(0) + 2, partialMsg);
                }
                log.error("Import échoué avant toute ligne (référentiel id={})", ref.getId(), ex);
                return TypologyImportExecutionResult.failure(rootMessage);
            }
            entityManager.clear();
            lookupCache.clearEntityInstances();
            importDone += batchSize;
            if (importDone % IMPORT_PROGRESS_LOG_EVERY == 0 || importDone == importTotal) {
                log.info("Import progression : {}/{} (référentiel id={})", importDone, importTotal, ref.getId());
            }
            log.debug("Import : lot validé (+{} lignes, total {}/{})", batchSize, importDone, importTotal);
        }
        return TypologyImportExecutionResult.ok(importTotal);
    }

    private static void failIfNotSuccessful(TypologyImportExecutionResult result) {
        if (result == null || result.success()) {
            return;
        }
        throw new IllegalStateException(result.message() != null ? result.message() : "Import échoué.");
    }

    private record ImportExecutionContext(
            Long referenceId,
            List<Map<String, String>> rows,
            TypologyImportKind[] kinds,
            String[] targets,
            List<Integer> order,
            EntityType catType,
            EntityType grpType,
            EntityType serType,
            EntityType typType,
            Set<String> csvHeaders,
            TypologyImportCollectionProfile collectionProfile,
            int importTotal) {
    }

    private static List<List<Integer>> buildImportBatches(List<Integer> order, TypologyImportKind[] kinds) {
        List<List<Integer>> batches = new ArrayList<>();
        List<Integer> current = new ArrayList<>(IMPORT_BATCH_SIZE);
        for (int idx : order) {
            if (kinds[idx] == null) {
                continue;
            }
            current.add(idx);
            if (current.size() >= IMPORT_BATCH_SIZE) {
                batches.add(current);
                current = new ArrayList<>(IMPORT_BATCH_SIZE);
            }
        }
        if (!current.isEmpty()) {
            batches.add(current);
        }
        return batches;
    }

    private static TypologyImportImageUrlCache resolveImageUrlCache(
            boolean skipPriorAnalysis, TypologyImportAnalyzeResult priorAnalysis) {
        if (skipPriorAnalysis && priorAnalysis != null && priorAnalysis.imageUrlCache() != null) {
            return priorAnalysis.imageUrlCache();
        }
        return new TypologyImportImageUrlCache();
    }

    private TypologyImportLookupCache resolveLookupCache(
            Entity reference,
            boolean skipPriorAnalysis,
            TypologyImportAnalyzeResult priorAnalysis,
            TypologyImportAnalyzeResult inlineAnalysis) {
        if (skipPriorAnalysis && priorAnalysis != null && priorAnalysis.lookupCache() != null) {
            log.info("Import : réutilisation du cache hiérarchie de l'analyse (référentiel id={})",
                    reference.getId());
            return priorAnalysis.lookupCache();
        }
        if (inlineAnalysis != null && inlineAnalysis.lookupCache() != null) {
            return inlineAnalysis.lookupCache();
        }
        return TypologyImportLookupCache.warm(
                reference, entityRepository, typologyImportProperties,
                categoryService, groupService, serieService, typeService);
    }

    private void processImportBatch(
            ImportExecutionContext ctx,
            List<Integer> batchIndices,
            TypologyImportLookupCache lookupCache,
            TypologyImportAuthorCache authorCache,
            TypologyImportImageUrlCache imageUrlCache,
            Utilisateur user,
            Langue langLabel,
            Langue langDesc,
            TypologyImportProgress progress,
            String progressJobKey,
            String httpSessionId,
            int doneBeforeBatch) {
        Entity ref = entityRepository.findById(Objects.requireNonNull(ctx.referenceId()))
                .orElseThrow(() -> new IllegalArgumentException("Référentiel introuvable."));
        lookupCache.registerLoadedEntity(ref);

        List<Long> importedEntityIds = new ArrayList<>(batchIndices.size());
        int segmentRank = -1;
        List<PreparedImportRow> segment = new ArrayList<>();
        int batchDone = 0;

        for (int idx : batchIndices) {
            TypologyImportKind rowKind = ctx.kinds()[idx];
            int rowRank = importKindBatchRank(rowKind);
            if (segmentRank >= 0 && rowRank != segmentRank) {
                flushImportSegment(segment, lookupCache, importedEntityIds);
                segment.clear();
            }
            segmentRank = rowRank;

            Map<String, String> row = ctx.rows().get(idx);
            HierarchyCodes codes = hierarchyCodesFromRow(row);
            PreparedImportRow prepared = buildPreparedRow(
                    ref, row, rowKind, ctx.targets()[idx],
                    codes.categorie(), codes.groupe(), codes.serie(),
                    ctx.catType(), ctx.grpType(), ctx.serType(), ctx.typType(),
                    user, ctx.csvHeaders(), ctx.collectionProfile(),
                    lookupCache, authorCache, imageUrlCache, langLabel, langDesc);
            segment.add(prepared);

            batchDone++;
            int globalDone = doneBeforeBatch + batchDone;
            if (progress != null && (globalDone % IMPORT_PROGRESS_PUBLISH_EVERY == 0
                    || globalDone == ctx.importTotal())) {
                progress.tickImportingElement(globalDone, ctx.importTotal(), rowKind, ctx.targets()[idx]);
                publishProgress(progressJobKey, httpSessionId, progress);
            }
        }
        flushImportSegment(segment, lookupCache, importedEntityIds);

        arkIdentifierService.ensureArksAfterTypologyImport(importedEntityIds, ctx.referenceId());
    }

    private void flushImportSegment(
            List<PreparedImportRow> segment,
            TypologyImportLookupCache lookupCache,
            List<Long> importedEntityIds) {
        if (segment.isEmpty()) {
            return;
        }
        int batchSize = Math.max(1, typologyImportProperties.getSqlBatchSize());
        for (int from = 0; from < segment.size(); from += batchSize) {
            int to = Math.min(from + batchSize, segment.size());
            List<PreparedImportRow> chunk = segment.subList(from, to);
            List<TypologyImportRowPayload> payloads = chunk.stream()
                    .map(PreparedImportRow::payload)
                    .toList();
            List<Long> entityIds = typologyImportRowPersistence.importRows(payloads);
            for (int i = 0; i < chunk.size(); i++) {
                long entityId = entityIds.get(i);
                registerAfterImport(chunk.get(i), entityId, lookupCache);
                importedEntityIds.add(entityId);
            }
        }
    }

    private record PreparedImportRow(
            TypologyImportRowPayload payload,
            TypologyImportKind kind,
            String targetCode,
            String catCode,
            String groupCode,
            String serieCode,
            long parentEntityId) {
    }

    private static int importKindBatchRank(TypologyImportKind kind) {
        if (kind == null) {
            return 99;
        }
        return switch (kind) {
            case CATEGORIE -> 0;
            case GROUPE -> 1;
            case SERIE -> 2;
            case TYPE_SOUS_SERIE, TYPE_SOUS_GROUPE -> 3;
            case NON_CLASSIFIE -> 99;
        };
    }

    private PreparedImportRow buildPreparedRow(
            Entity reference, Map<String, String> row, TypologyImportKind kind, String targetCode,
            String cc, String cg, String cs,
            EntityType catType, EntityType grpType, EntityType serType, EntityType typType,
            Utilisateur user, Set<String> csvHeaders,
            TypologyImportCollectionProfile collectionProfile,
            TypologyImportLookupCache lookupCache,
            TypologyImportAuthorCache authorCache,
            TypologyImportImageUrlCache imageUrlCache,
            Langue langLabel, Langue langDesc) {

        String statutStr = null;

        return switch (kind) {
            case CATEGORIE -> buildCategoryPreparedRow(
                    reference, targetCode, langLabel, langDesc, statutStr, row, catType, user,
                    csvHeaders, collectionProfile, authorCache, imageUrlCache, lookupCache);
            case GROUPE -> {
                Entity cat = lookupCache.findCategory(cc).orElseThrow(() -> missingParent(
                        "catégorie", cc, null, null));
                yield buildChildPreparedRow(
                        cat, cc, null, null, targetCode, EntityConstants.ENTITY_TYPE_GROUP, grpType,
                        langLabel, langDesc, statutStr, row, user, csvHeaders, collectionProfile,
                        lookupCache, authorCache, imageUrlCache, kind);
            }
            case SERIE -> {
                Entity grp = lookupCache.findGroup(cc, cg).orElseThrow(() -> missingParent(
                        "groupe", cg, cc, null));
                yield buildChildPreparedRow(
                        grp, cc, cg, null, targetCode, EntityConstants.ENTITY_TYPE_SERIES, serType,
                        langLabel, langDesc, statutStr, row, user, csvHeaders, collectionProfile,
                        lookupCache, authorCache, imageUrlCache, kind);
            }
            case TYPE_SOUS_SERIE -> {
                Entity serie = lookupCache.findSerie(cc, cg, cs).orElseThrow(() -> missingParent(
                        "série", cs, cc, cg));
                yield buildChildPreparedRow(
                        serie, cc, cg, cs, targetCode, EntityConstants.ENTITY_TYPE_TYPE, typType,
                        langLabel, langDesc, statutStr, row, user, csvHeaders, collectionProfile,
                        lookupCache, authorCache, imageUrlCache, kind);
            }
            case TYPE_SOUS_GROUPE -> {
                Entity grp = lookupCache.findGroup(cc, cg).orElseThrow(() -> missingParent(
                        "groupe", cg, cc, null));
                yield buildChildPreparedRow(
                        grp, cc, cg, null, targetCode, EntityConstants.ENTITY_TYPE_TYPE, typType,
                        langLabel, langDesc, statutStr, row, user, csvHeaders, collectionProfile,
                        lookupCache, authorCache, imageUrlCache, kind);
            }
            case NON_CLASSIFIE ->
                    throw new IllegalStateException("Ligne non classifiable : ne doit pas être importée.");
        };
    }

    private static IllegalStateException missingParent(
            String level, String code, String catCode, String groupCode) {
        String path = StringUtils.hasText(catCode)
                ? " (catégorie « " + catCode + "»"
                + (StringUtils.hasText(groupCode) ? ", groupe « " + groupCode + "»" : "")
                + ")"
                : "";
        return new IllegalStateException(
                "Parent introuvable pour l'import : " + level + " « " + code + " »" + path
                        + " — vérifiez la hiérarchie ou l'ordre des lignes dans le fichier.");
    }

    private PreparedImportRow buildCategoryPreparedRow(
            Entity reference, String code,
            Langue langLabel, Langue langDesc, String statutStr,
            Map<String, String> row, EntityType catType, Utilisateur user,
            Set<String> csvHeaders, TypologyImportCollectionProfile collectionProfile,
            TypologyImportAuthorCache authorCache,
            TypologyImportImageUrlCache imageUrlCache,
            TypologyImportLookupCache lookupCache) {
        Optional<Long> existingId = lookupCache.findEntityIdByCategoryCode(code);
        boolean isCreate = existingId.isEmpty();
        TypologyImportRowPayload payload = typologyImportRowPayloadBuilder.build(
                rowFieldOps, reference.getId(), catType, code, existingId.orElse(null), isCreate, false,
                statutStr, user, row, csvHeaders, collectionProfile, authorCache, imageUrlCache, langLabel, langDesc);
        return new PreparedImportRow(
                payload, TypologyImportKind.CATEGORIE, code, null, null, null, reference.getId());
    }

    private PreparedImportRow buildChildPreparedRow(
            Entity parent, String cc, String cg, String cs,
            String code, String expectedTypeCode, EntityType concreteType,
            Langue langLabel, Langue langDesc, String statutStr,
            Map<String, String> row, Utilisateur user, Set<String> csvHeaders,
            TypologyImportCollectionProfile collectionProfile,
            TypologyImportLookupCache lookupCache,
            TypologyImportAuthorCache authorCache,
            TypologyImportImageUrlCache imageUrlCache,
            TypologyImportKind kind) {
        Entity lookupParent = resolveLookupParent(parent, expectedTypeCode);
        Optional<Long> existingId = lookupCache.findExistingChildEntityId(lookupParent, expectedTypeCode, code);
        boolean isCreate = existingId.isEmpty();
        if (isCreate) {
            assertImportCodeAvailableOnCreate(lookupParent, expectedTypeCode, code, lookupCache);
        }
        boolean reparent = false;
        if (!isCreate) {
            Long childId = existingId.get();
            Optional<Long> knownParentId = lookupCache.getKnownParentId(childId);
            if (knownParentId.isPresent()) {
                reparent = !Objects.equals(knownParentId.get(), parent.getId());
            } else {
                Entity childRef = new Entity();
                childRef.setId(childId);
                Entity currentParent = entityRelationRepository.findParentsByChild(childRef).stream()
                        .findFirst().orElse(null);
                reparent = currentParent == null || !Objects.equals(currentParent.getId(), parent.getId());
            }
        }
        TypologyImportRowPayload payload = typologyImportRowPayloadBuilder.build(
                rowFieldOps, parent.getId(), concreteType, code, existingId.orElse(null), isCreate, reparent,
                statutStr, user, row, csvHeaders, collectionProfile, authorCache, imageUrlCache, langLabel, langDesc);
        return new PreparedImportRow(payload, kind, code, cc, cg, cs, parent.getId());
    }

    private void registerAfterImport(
            PreparedImportRow row, long entityId, TypologyImportLookupCache lookupCache) {
        lookupCache.registerParentChild(row.parentEntityId(), entityId);
        switch (row.kind()) {
            case CATEGORIE -> lookupCache.registerCategory(entityId, row.targetCode());
            case GROUPE -> lookupCache.registerGroup(row.catCode(), entityId, row.targetCode());
            case SERIE -> lookupCache.registerSerie(row.catCode(), row.groupCode(), entityId, row.targetCode());
            case TYPE_SOUS_SERIE, TYPE_SOUS_GROUPE ->
                    lookupCache.registerType(row.catCode(), row.groupCode(), entityId, row.targetCode());
            case NON_CLASSIFIE ->
                    throw new IllegalStateException("Ligne non classifiable : ne doit pas être importée.");
        }
    }

    private static void publishProgress(String progressJobKey, String httpSessionId, TypologyImportProgress progress) {
        if (progressJobKey != null && progress != null) {
            TypologyImportProgressSession.publishJob(progressJobKey, progress, httpSessionId);
        } else if (httpSessionId != null && progress != null) {
            TypologyImportProgressSession.publishJob(null, progress, httpSessionId);
        }
    }

    private static boolean fillKindsFromPriorAnalysis(
            int rowCount,
            TypologyImportKind[] kinds,
            String[] targets,
            TypologyImportAnalyzeResult priorAnalysis) {
        if (priorAnalysis == null || priorAnalysis.previewLines() == null) {
            return false;
        }
        List<TypologyImportPreviewLine> lines = priorAnalysis.previewLines();
        if (lines.size() != rowCount) {
            return false;
        }
        for (int i = 0; i < rowCount; i++) {
            TypologyImportPreviewLine line = lines.get(i);
            if (line != null && line.lineOk() && line.kind() != null
                    && line.kind() != TypologyImportKind.NON_CLASSIFIE
                    && line.targetCode() != null && !line.targetCode().isBlank()) {
                kinds[i] = line.kind();
                targets[i] = line.targetCode();
            }
        }
        return true;
    }

    private Entity resolveLookupParent(Entity parent, String expectedTypeCode) {
        if (EntityConstants.ENTITY_TYPE_TYPE.equals(expectedTypeCode)) {
            return entityCodeUniquenessService.resolveGroup(parent).orElse(parent);
        }
        return parent;
    }

    private static void previewScientificAuthors(Map<String, String> row, List<String> warnings) {
        String raw = trimToNull(TypologyImportRowFieldHelper.getAuthorImportRaw(row));
        if (!StringUtils.hasText(raw)) {
            return;
        }
        String normalized = raw.replace("##", "||");
        for (String part : LIST_SPLIT.split(normalized)) {
            String token = part.trim();
            if (!StringUtils.hasText(token)) {
                continue;
            }
            if (TypologyImportRowFieldHelper.parseScientificAuthorToken(token).isEmpty()) {
                String shortTok = token.length() > 100 ? token.substring(0, 100) + "…" : token;
                warnings.add("auteur_scientifique : segment non reconnu (attendu {Prénom, Nom}, Prénom, Nom ou ancien Nom:Prénom) : "
                        + shortTok);
            }
        }
    }

    private Langue resolveLangCode(String code, String fallbackCode) {
        Langue l = langueRepository.findByCode(code);
        if (l == null) {
            l = langueRepository.findByCode(fallbackCode);
        }
        if (l == null) {
            throw new IllegalStateException("Aucune langue « " + fallbackCode + " » en base ; impossible de poursuivre l'import.");
        }
        return l;
    }

    private static void previewOpenThesoCeramique(Map<String, String> row, List<String> errors) {
        checkLabelUrlOptional(getCell(row, TypologyImportConstants.COL_DATATION_PERIODE), TypologyImportConstants.COL_DATATION_PERIODE, errors);
        checkLabelUrlListOptional(getCell(row, TypologyImportConstants.COL_PRODUCTION_VALUE), TypologyImportConstants.COL_PRODUCTION_VALUE, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportCeramiqueConstants.COL_DESCRIPTION_FORM), TypologyImportCeramiqueConstants.COL_DESCRIPTION_FORM, errors);
        checkLabelUrlListOptional(getCell(row, TypologyImportCeramiqueConstants.COL_DESCRIPTION_FONCTION), TypologyImportCeramiqueConstants.COL_DESCRIPTION_FONCTION, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportConstants.COL_CARACT_PHYS_METROLOGIE), TypologyImportConstants.COL_CARACT_PHYS_METROLOGIE, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportConstants.COL_CARACT_PHYS_FABRICATION), TypologyImportConstants.COL_CARACT_PHYS_FABRICATION, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_COULEUR_PATE), TypologyImportCeramiqueConstants.COL_CARACT_PHYS_COULEUR_PATE, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_NATURE_PATE), TypologyImportCeramiqueConstants.COL_CARACT_PHYS_NATURE_PATE, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_INCLUSION), TypologyImportCeramiqueConstants.COL_CARACT_PHYS_INCLUSION, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_CUISSON), TypologyImportCeramiqueConstants.COL_CARACT_PHYS_CUISSON, errors);
    }

    private static void previewOpenThesoMonnaie(Map<String, String> row, List<String> errors) {
        checkLabelUrlOptional(getCell(row, TypologyImportConstants.COL_DATATION_PERIODE), TypologyImportConstants.COL_DATATION_PERIODE, errors);
        checkLabelUrlListOptional(getCell(row, TypologyImportConstants.COL_PRODUCTION_VALUE), TypologyImportConstants.COL_PRODUCTION_VALUE, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportMonnaieConstants.COL_CARACT_PHYS_MATERIAU), TypologyImportMonnaieConstants.COL_CARACT_PHYS_MATERIAU, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportMonnaieConstants.COL_CARACT_PHYS_DENOMINATION), TypologyImportMonnaieConstants.COL_CARACT_PHYS_DENOMINATION, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportConstants.COL_CARACT_PHYS_METROLOGIE), TypologyImportConstants.COL_CARACT_PHYS_METROLOGIE, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportMonnaieConstants.COL_CARACT_PHYS_VALEUR), TypologyImportMonnaieConstants.COL_CARACT_PHYS_VALEUR, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportMonnaieConstants.COL_CARACT_PHYS_TECHNIQUE), TypologyImportMonnaieConstants.COL_CARACT_PHYS_TECHNIQUE, errors);
    }

    private static void previewOpenThesoInstrumentum(Map<String, String> row, List<String> errors) {
        checkLabelUrlOptional(getCell(row, TypologyImportConstants.COL_DATATION_PERIODE), TypologyImportConstants.COL_DATATION_PERIODE, errors);
        checkLabelUrlListOptional(getCell(row, TypologyImportConstants.COL_PRODUCTION_VALUE), TypologyImportConstants.COL_PRODUCTION_VALUE, errors);
        checkLabelUrlListOptional(getCell(row, TypologyImportInstrumentumConstants.COL_DESCRIPTION_CATEGORIE_FONCTIONNELLE),
                TypologyImportInstrumentumConstants.COL_DESCRIPTION_CATEGORIE_FONCTIONNELLE, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportInstrumentumConstants.COL_DESCRIPTION_RELATION_IMITATION),
                TypologyImportInstrumentumConstants.COL_DESCRIPTION_RELATION_IMITATION, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportInstrumentumConstants.COL_DESCRIPTION_DENOMINATION),
                TypologyImportInstrumentumConstants.COL_DESCRIPTION_DENOMINATION, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportInstrumentumConstants.COL_CARACT_PHYS_MATERIAUX),
                TypologyImportInstrumentumConstants.COL_CARACT_PHYS_MATERIAUX, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportInstrumentumConstants.COL_CARACT_PHYS_FORME),
                TypologyImportInstrumentumConstants.COL_CARACT_PHYS_FORME, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportInstrumentumConstants.COL_CARACT_PHYS_DIMENSIONS),
                TypologyImportInstrumentumConstants.COL_CARACT_PHYS_DIMENSIONS, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportInstrumentumConstants.COL_CARACT_PHYS_TECHNIQUE),
                TypologyImportInstrumentumConstants.COL_CARACT_PHYS_TECHNIQUE, errors);
        checkLabelUrlOptional(getCell(row, TypologyImportConstants.COL_CARACT_PHYS_FABRICATION), TypologyImportConstants.COL_CARACT_PHYS_FABRICATION, errors);
    }

    private static void previewDatation(Map<String, String> row, List<String> errors) {
        checkIntegerOptional(getCell(row, TypologyImportConstants.COL_DATATION_TPQ), "tpq", errors);
        checkIntegerOptional(getCell(row, TypologyImportConstants.COL_DATATION_TAQ), "taq", errors);
    }

    private static void checkLabelUrlListOptional(String raw, String col, List<String> errors) {
        if (!StringUtils.hasText(raw)) {
            return;
        }
        String normalized = raw.replace("##", "||");
        for (String token : LIST_SPLIT.split(normalized)) {
            String t = token.trim();
            if (!StringUtils.hasText(t)) {
                continue;
            }
            checkLabelUrlOptional(t, col, errors);
        }
    }

    private static void checkLabelUrlOptional(String raw, String col, List<String> errors) {
        if (!StringUtils.hasText(raw)) {
            return;
        }
        String[] pair = parseLabelUrl(raw);
        if (!StringUtils.hasText(pair[0]) && !StringUtils.hasText(pair[1])) {
            errors.add(col + " doit être au format label:url ou label.");
            return;
        }
        checkUrlOptional(pair[1], col, errors);
    }

    private static void checkIntegerOptional(String raw, String col, List<String> errors) {
        if (!StringUtils.hasText(raw)) {
            return;
        }
        try {
            Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            errors.add(col + " doit être un entier.");
        }
    }

    private static void checkUrlOptional(String url, String col, List<String> errors) {
        if (!StringUtils.hasText(url)) {
            return;
        }
        try {
            URI u = URI.create(url.trim());
            String s = u.getScheme();
            if (s == null || (!"http".equalsIgnoreCase(s) && !"https".equalsIgnoreCase(s))) {
                errors.add(col + " doit être une URL http(s) valide.");
            }
        } catch (IllegalArgumentException e) {
            errors.add(col + " : URL illisible.");
        }
    }

    private static void validateCodeFormat(String code, List<String> errors) {
        if (!StringUtils.hasText(code)) {
            errors.add("Code manquant.");
            return;
        }
        if (code.length() > EntityConstants.MAX_CODE_LENGTH) {
            errors.add(EntityConstants.ERROR_CODE_TOO_LONG);
        }
    }

    private static String importDuplicateKey(
            TypologyImportKind kind, String catCode, String groupCode, String serieCode, String targetCode) {
        if (kind == null || targetCode == null) {
            return "";
        }
        return switch (kind) {
            case CATEGORIE -> "CAT:" + targetCode;
            case GROUPE -> "GRP:" + targetCode;
            case SERIE -> "SER:" + catCode + KEY_SEP + groupCode + KEY_SEP + targetCode;
            case TYPE_SOUS_SERIE, TYPE_SOUS_GROUPE -> "TYP:" + catCode + KEY_SEP + groupCode + KEY_SEP + targetCode;
            default -> "UNK:" + targetCode;
        };
    }

    private void validateImportScopedCode(
            TypologyImportLookupCache lookupCache,
            TypologyImportKind kind,
            String targetCode,
            String catCode,
            String groupCode,
            String serieCode,
            List<String> errors) {
        if (kind == null || targetCode == null || kind == TypologyImportKind.NON_CLASSIFIE) {
            return;
        }
        if (importEntityExistsInScope(lookupCache, kind, targetCode, catCode, groupCode, serieCode)) {
            return;
        }
        String message = switch (kind) {
            case CATEGORIE -> EntityConstants.ERROR_CATEGORY_CODE_EXISTS_IN_REFERENCE;
            case GROUPE -> EntityConstants.ERROR_GROUP_CODE_EXISTS_IN_REFERENCE;
            case SERIE -> EntityConstants.ERROR_SERIE_CODE_EXISTS_IN_GROUP;
            case TYPE_SOUS_SERIE, TYPE_SOUS_GROUPE -> EntityConstants.ERROR_TYPE_CODE_EXISTS_IN_GROUP;
            default -> EntityConstants.ERROR_CODE_ALREADY_EXISTS;
        };
        if (isImportCodeTakenOnCreate(lookupCache, kind, targetCode, catCode, groupCode, serieCode)) {
            errors.add("Le code « " + targetCode + " » : " + message);
        }
    }

    private boolean isImportCodeTakenOnCreate(
            TypologyImportLookupCache lookupCache,
            TypologyImportKind kind,
            String targetCode,
            String catCode,
            String groupCode,
            String serieCode) {
        return switch (kind) {
            case CATEGORIE -> lookupCache.findEntityIdByCategoryCode(targetCode).isPresent();
            case GROUPE -> lookupCache.findEntityIdByGroupInReference(targetCode).isPresent();
            case SERIE -> lookupCache.findEntityIdByGroupKey(catCode, groupCode)
                    .flatMap(groupId -> lookupCache.findExistingChildEntityId(
                            entityStub(groupId), EntityConstants.ENTITY_TYPE_SERIES, targetCode))
                    .isPresent();
            case TYPE_SOUS_SERIE, TYPE_SOUS_GROUPE -> lookupCache.findEntityIdByGroupKey(catCode, groupCode)
                    .flatMap(groupId -> lookupCache.findExistingChildEntityId(
                            entityStub(groupId), EntityConstants.ENTITY_TYPE_TYPE, targetCode))
                    .isPresent();
            default -> false;
        };
    }

    private static Entity entityStub(Long id) {
        Entity entity = new Entity();
        entity.setId(id);
        return entity;
    }

    private boolean importEntityExistsInScope(
            TypologyImportLookupCache lookupCache,
            TypologyImportKind kind,
            String targetCode,
            String catCode,
            String groupCode,
            String serieCode) {
        return lookupCache.findExistingEntityId(kind, targetCode, catCode, groupCode).isPresent();
    }

    private void assertImportCodeAvailableOnCreate(
            Entity parent, String expectedTypeCode, String code, TypologyImportLookupCache lookupCache) {
        if (lookupCache.isCodeRegisteredInScope(parent, expectedTypeCode, code)) {
            String message = switch (expectedTypeCode) {
                case EntityConstants.ENTITY_TYPE_GROUP -> EntityConstants.ERROR_GROUP_CODE_EXISTS_IN_REFERENCE;
                case EntityConstants.ENTITY_TYPE_SERIES -> EntityConstants.ERROR_SERIE_CODE_EXISTS_IN_GROUP;
                case EntityConstants.ENTITY_TYPE_TYPE -> EntityConstants.ERROR_TYPE_CODE_EXISTS_IN_GROUP;
                default -> EntityConstants.ERROR_CODE_ALREADY_EXISTS;
            };
            throw new IllegalStateException(message);
        }
        if (entityCodeUniquenessService.isCodeTakenForCreate(expectedTypeCode, parent, code, null)) {
            String message = switch (expectedTypeCode) {
                case EntityConstants.ENTITY_TYPE_GROUP -> EntityConstants.ERROR_GROUP_CODE_EXISTS_IN_REFERENCE;
                case EntityConstants.ENTITY_TYPE_SERIES -> EntityConstants.ERROR_SERIE_CODE_EXISTS_IN_GROUP;
                case EntityConstants.ENTITY_TYPE_TYPE -> EntityConstants.ERROR_TYPE_CODE_EXISTS_IN_GROUP;
                default -> EntityConstants.ERROR_CODE_ALREADY_EXISTS;
            };
            throw new IllegalStateException(message);
        }
    }

    private static List<Integer> sortedRowIndices(int n, TypologyImportKind[] kinds) {
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            idx.add(i);
        }
        Map<TypologyImportKind, Integer> orderRank = new EnumMap<>(TypologyImportKind.class);
        orderRank.put(TypologyImportKind.CATEGORIE, 0);
        orderRank.put(TypologyImportKind.GROUPE, 1);
        orderRank.put(TypologyImportKind.SERIE, 2);
        orderRank.put(TypologyImportKind.TYPE_SOUS_SERIE, 3);
        orderRank.put(TypologyImportKind.TYPE_SOUS_GROUPE, 3);
        orderRank.put(TypologyImportKind.NON_CLASSIFIE, 99);
        idx.sort(Comparator.comparingInt(i -> kinds[i] == null ? 99 : orderRank.getOrDefault(kinds[i], 99)));
        return idx;
    }

    /**
     * Détermine le niveau hiérarchique créé/mis à jour selon les codes renseignés :
     * <ul>
     *   <li>{@code code_categorie} seul → catégorie</li>
     *   <li>+ {@code code_groupe} (sans série ni type) → groupe</li>
     *   <li>+ {@code code_serie} (sans type) → série</li>
     *   <li>+ {@code code_type} → type (sous série si série renseignée, sinon sous groupe)</li>
     * </ul>
     */
    private static Optional<ClassifyResult> classify(HierarchyCodes codes, List<String> errors) {
        String cc = codes.categorie();
        if (!StringUtils.hasText(cc)) {
            errors.add("code_categorie est obligatoire.");
            return Optional.empty();
        }
        String cg = codes.groupe();
        String cs = codes.serie();
        String ct = codes.type();
        if (StringUtils.hasText(ct)) {
            if (!StringUtils.hasText(cg)) {
                errors.add("code_groupe est requis lorsque code_type est renseigné.");
                return Optional.empty();
            }
            if (StringUtils.hasText(cs)) {
                return Optional.of(new ClassifyResult(TypologyImportKind.TYPE_SOUS_SERIE, ct));
            }
            return Optional.of(new ClassifyResult(TypologyImportKind.TYPE_SOUS_GROUPE, ct));
        }
        if (StringUtils.hasText(cs)) {
            if (!StringUtils.hasText(cg)) {
                errors.add("code_groupe est requis lorsque code_serie est renseigné.");
                return Optional.empty();
            }
            return Optional.of(new ClassifyResult(TypologyImportKind.SERIE, cs));
        }
        if (StringUtils.hasText(cg)) {
            return Optional.of(new ClassifyResult(TypologyImportKind.GROUPE, cg));
        }
        return Optional.of(new ClassifyResult(TypologyImportKind.CATEGORIE, cc));
    }

    private static HierarchyCodes hierarchyCodesFromRow(Map<String, String> row) {
        return new HierarchyCodes(
                trimToNull(getCell(row, TypologyImportConstants.COL_CODE_CATEGORIE)),
                trimToNull(getCell(row, TypologyImportConstants.COL_CODE_GROUPE)),
                trimToNull(getCell(row, TypologyImportConstants.COL_CODE_SERIE)),
                trimToNull(getCell(row, TypologyImportConstants.COL_CODE_TYPE)));
    }

    private record HierarchyCodes(String categorie, String groupe, String serie, String type) {
    }

    private record ClassifyResult(TypologyImportKind kind, String targetCode) {
    }

    private static String gKey(String cc, String cg) {
        return cc.trim() + KEY_SEP + cg.trim();
    }

    private static String sKey(String cc, String cg, String cs) {
        return cc.trim() + KEY_SEP + cg.trim() + KEY_SEP + cs.trim();
    }

    private static String get(Map<String, String> row, String key) {
        if (row == null) {
            return "";
        }
        String v = row.get(key.toLowerCase(Locale.ROOT));
        return v != null ? v : "";
    }

    private static String getCell(Map<String, String> row, String... keys) {
        if (row == null || keys == null) {
            return "";
        }
        for (String key : keys) {
            if (!StringUtils.hasText(key)) {
                continue;
            }
            String v = row.get(key.toLowerCase(Locale.ROOT));
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return "";
    }

    private static String[] parseLabelUrl(String raw) {
        String t = trimToNull(raw);
        if (t == null) {
            return new String[]{"", ""};
        }
        return splitPair(t);
    }

    private static String[] splitPair(String raw) {
        if (!StringUtils.hasText(raw)) {
            return new String[]{"", ""};
        }
        String v = raw.trim();
        if (v.startsWith("http://") || v.startsWith("https://")) {
            return new String[]{"", v};
        }
        int schemeIdx = v.indexOf("http://");
        if (schemeIdx < 0) {
            schemeIdx = v.indexOf("https://");
        }
        if (schemeIdx > 0) {
            int sep = schemeIdx - 1;
            if (v.charAt(sep) == ':') {
                String left = v.substring(0, sep).trim();
                String right = v.substring(schemeIdx).trim();
                return new String[]{left, right};
            }
        }
        int idx = v.indexOf(':');
        if (idx < 0) {
            return new String[]{v, ""};
        }
        String left = v.substring(0, idx).trim();
        String right = v.substring(idx + 1).trim();
        return new String[]{left, right};
    }

    private static String firstNonBlank(String first, String second) {
        return StringUtils.hasText(first) ? first : second;
    }

    private static String limitVarcharColumn(String v) {
        if (!StringUtils.hasText(v)) {
            return v;
        }
        int max = EntityConstants.VARCHAR_COLUMN_MAX_LENGTH;
        return v.length() > max ? v.substring(0, max) : v;
    }

    private static String trimToNull(String s) {
        if (!StringUtils.hasText(s)) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
