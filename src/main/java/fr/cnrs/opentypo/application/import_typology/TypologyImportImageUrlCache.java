package fr.cnrs.opentypo.application.import_typology;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Pattern;

import org.springframework.util.StringUtils;

/**
 * Cache des résultats de validation d'URL d'image (analyse réseau) réutilisé à l'import
 * pour éviter les requêtes HTTP répétées.
 */
public final class TypologyImportImageUrlCache implements Serializable {

    private static final Pattern LIST_SPLIT = Pattern.compile(TypologyImportConstants.LIST_SEPARATOR);

    private final Map<String, Boolean> networkResults = new ConcurrentHashMap<>();

    /**
     * Extrait les URLs d'images uniques de toutes les lignes du fichier.
     */
    static Set<String> collectUniqueImageUrls(List<Map<String, String>> rows) {
        Set<String> urls = new HashSet<>();
        if (rows == null) {
            return urls;
        }
        for (Map<String, String> row : rows) {
            collectImageUrlsFromRow(row, urls);
        }
        return urls;
    }

    private static void collectImageUrlsFromRow(Map<String, String> row, Set<String> sink) {
        String raw = illustrationsCell(row);
        if (!StringUtils.hasText(raw)) {
            return;
        }
        String normalized = raw.replace("##", "||");
        for (String part : LIST_SPLIT.split(normalized)) {
            String url = extractImageUrl(part.trim());
            if (url != null) {
                sink.add(url);
            }
        }
    }

    private static String illustrationsCell(Map<String, String> row) {
        if (row == null) {
            return "";
        }
        String v = row.get(TypologyImportConstants.COL_ILLUSTRATIONS.toLowerCase(Locale.ROOT));
        return v != null ? v : "";
    }

    private static String extractImageUrl(String token) {
        if (!StringUtils.hasText(token)) {
            return null;
        }
        String url = token.contains(":") ? splitPair(token)[1] : token;
        if (!StringUtils.hasText(url)) {
            return null;
        }
        return url.trim();
    }

    private static String[] splitPair(String raw) {
        int idx = raw.indexOf(':');
        if (idx < 0) {
            return new String[]{"", raw};
        }
        return new String[]{raw.substring(0, idx).trim(), raw.substring(idx + 1).trim()};
    }

    /**
     * Valide en lot les URLs uniques (dédupliquées), en parallèle si la validation réseau est activée.
     */
    void warm(Collection<String> urls, boolean networkValidation, int parallelism) {
        if (urls == null || urls.isEmpty()) {
            return;
        }
        List<String> pending = new ArrayList<>();
        for (String rawUrl : urls) {
            if (!StringUtils.hasText(rawUrl)) {
                continue;
            }
            String key = rawUrl.trim();
            if (!networkResults.containsKey(key)) {
                pending.add(key);
            }
        }
        if (pending.isEmpty()) {
            return;
        }
        if (!networkValidation) {
            for (String url : pending) {
                networkResults.put(url, RemoteImageUrlValidator.isSyntaxValidUrl(url));
            }
            return;
        }
        int poolSize = Math.max(1, Math.min(Math.max(1, parallelism), pending.size()));
        ExecutorService executor = Executors.newFixedThreadPool(poolSize);
        try {
            List<Future<?>> futures = new ArrayList<>(pending.size());
            for (String url : pending) {
                futures.add(executor.submit(() ->
                        networkResults.put(url, RemoteImageUrlValidator.isValidRemoteImageUrl(url))));
            }
            for (Future<?> future : futures) {
                future.get();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Validation des URLs d'images interrompue.", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Validation des URLs d'images en échec.", e.getCause());
        } finally {
            executor.shutdown();
        }
    }

    boolean validateWithNetwork(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return false;
        }
        String key = rawUrl.trim();
        Boolean cached = networkResults.get(key);
        if (cached != null) {
            return cached;
        }
        return networkResults.computeIfAbsent(key, RemoteImageUrlValidator::isValidRemoteImageUrl);
    }

    /**
     * À l'import : réutilise le résultat réseau de l'analyse, sinon validation syntaxique uniquement.
     */
    boolean isValidForImport(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return false;
        }
        String key = rawUrl.trim();
        Boolean cached = networkResults.get(key);
        if (cached != null) {
            return cached;
        }
        return RemoteImageUrlValidator.isSyntaxValidUrl(key);
    }

    /**
     * Signale les URLs invalides pour une ligne à partir du cache (sans accès réseau).
     */
    void addInvalidUrlWarnings(Map<String, String> row, List<String> warnings) {
        String raw = illustrationsCell(row);
        if (!StringUtils.hasText(raw)) {
            return;
        }
        String normalized = raw.replace("##", "||");
        for (String part : LIST_SPLIT.split(normalized)) {
            String url = extractImageUrl(part.trim());
            if (url == null) {
                continue;
            }
            Boolean valid = networkResults.get(url);
            if (valid != null && !valid) {
                warnings.add("Image ignorée (URL invalide ou inaccessible) : " + url);
            }
        }
    }
}
