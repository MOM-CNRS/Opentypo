package fr.cnrs.opentypo.application.import_typology;

import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TypologyImportLookupHydratorTest {

    @Mock
    private EntityRepository entityRepository;

    @Test
    void hydrate_populatesCategoryGroupSerieAndTypeMaps() {
        String json = """
                [
                  {"kind":"CATEGORIE","entityId":10,"code":"C1","catCode":"C1","parentId":1},
                  {"kind":"GROUPE","entityId":20,"code":"G1","catCode":"C1","groupCode":"G1","groupId":20,"parentId":10},
                  {"kind":"SERIE","entityId":30,"code":"S1","catCode":"C1","groupCode":"G1","groupId":20,"parentId":20},
                  {"kind":"TYPE","entityId":40,"code":"T1","catCode":"C1","groupCode":"G1","groupId":20,"parentId":30}
                ]
                """;
        TypologyImportLookupCache cache = new TypologyImportLookupCache(entityRepository);
        TypologyImportLookupHydrator.hydrate(cache, json);

        assertEquals(10L, cache.findEntityIdByCategoryCode("C1").orElseThrow());
        assertEquals(20L, cache.findEntityIdByGroupKey("C1", "G1").orElseThrow());
        assertEquals(20L, cache.findEntityIdByGroupInReference("G1").orElseThrow());
        assertEquals(30L, cache.findEntityIdBySerieKey("C1", "G1", "S1").orElseThrow());
        assertEquals(40L, cache.findEntityIdByTypeInGroup("C1", "G1", "T1").orElseThrow());
        assertEquals(10L, cache.getKnownParentId(20L).orElseThrow());
        assertEquals(30L, cache.getKnownParentId(40L).orElseThrow());
    }

    @Test
    void warm_usesSqlLookupWhenEnabled() {
        when(entityRepository.loadTypologyImportLookupJsonByReferenceId(1L))
                .thenReturn(Optional.of("""
                        [{"kind":"CATEGORIE","entityId":10,"code":"C1","catCode":"C1","parentId":1}]
                        """));

        var properties = new fr.cnrs.opentypo.infrastructure.config.OpentypoTypologyImportProperties();
        properties.setSqlLookupEnabled(true);

        var reference = new fr.cnrs.opentypo.domain.entity.Entity();
        reference.setId(1L);

        TypologyImportLookupCache cache = TypologyImportLookupCache.warm(
                reference, entityRepository, properties,
                null, null, null, null);

        assertTrue(cache.findEntityIdByCategoryCode("C1").isPresent());
    }
}
