package fr.cnrs.opentypo.application.import_typology;

import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;

@ExtendWith(MockitoExtension.class)
class TypologyImportLookupCacheReuseTest {

    @Mock
    private EntityRepository entityRepository;

    @Test
    void analyzeResult_carriesLookupCacheForImportReuse() {
        TypologyImportLookupCache cache = new TypologyImportLookupCache(entityRepository);
        cache.absorbCategory(10L, "C1");

        var imageCache = new TypologyImportImageUrlCache();
        var result = new TypologyImportAnalyzeResult(
                true, java.util.List.of(), java.util.List.of(), null, imageCache, cache);

        assertSame(cache, result.lookupCache());
        assertSame(imageCache, result.imageUrlCache());
    }
}
