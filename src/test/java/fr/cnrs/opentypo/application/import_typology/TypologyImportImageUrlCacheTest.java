package fr.cnrs.opentypo.application.import_typology;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TypologyImportImageUrlCacheTest {

    @Test
    void collectUniqueImageUrls_deduplicatesAcrossRows() {
        Map<String, String> row1 = Map.of("illustrations", "http://example.com/a.jpg||http://example.com/b.png");
        Map<String, String> row2 = Map.of("illustrations", "legende:http://example.com/a.jpg");

        Set<String> urls = TypologyImportImageUrlCache.collectUniqueImageUrls(List.of(row1, row2));

        assertEquals(2, urls.size());
        assertTrue(urls.contains("http://example.com/a.jpg"));
        assertTrue(urls.contains("http://example.com/b.png"));
    }

    @Test
    void warm_syntaxOnly_populatesCacheWithoutNetwork() {
        TypologyImportImageUrlCache cache = new TypologyImportImageUrlCache();

        cache.warm(List.of("http://example.com/photo.jpg", "not-a-url"), false, 4);

        assertTrue(cache.isValidForImport("http://example.com/photo.jpg"));
        assertFalse(cache.isValidForImport("not-a-url"));
    }

    @Test
    void addInvalidUrlWarnings_reportsCachedInvalidUrls() {
        TypologyImportImageUrlCache cache = new TypologyImportImageUrlCache();
        cache.warm(List.of("not-a-url"), false, 1);

        List<String> warnings = new java.util.ArrayList<>();
        cache.addInvalidUrlWarnings(Map.of("illustrations", "not-a-url"), warnings);

        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("not-a-url"));
    }
}
