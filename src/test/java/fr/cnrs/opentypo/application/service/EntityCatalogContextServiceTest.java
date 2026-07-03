package fr.cnrs.opentypo.application.service;

import fr.cnrs.opentypo.application.dto.EntityCatalogChildren;
import fr.cnrs.opentypo.application.mapper.EntityCatalogContextHydrator;
import fr.cnrs.opentypo.application.mapper.EntityFullDetailHydrator;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EntityCatalogContextServiceTest {

    @Mock
    private EntityRepository entityRepository;

    private EntityCatalogContextService service;

    @BeforeEach
    void setUp() {
        EntityCatalogContextHydrator hydrator =
                new EntityCatalogContextHydrator(new EntityFullDetailHydrator());
        service = new EntityCatalogContextService(entityRepository, hydrator);
    }

    @Test
    void loadChildrenBatch_parsesMultipleParents() {
        String batchJson = """
                {
                  "10": [
                    {
                      "id": 101,
                      "statut": "PUBLIQUE",
                      "entityType": { "id": 2, "code": "REFERENTIEL" },
                      "metadata": { "id": 501, "code": "R1" },
                      "labels": [],
                      "descriptions": [],
                      "images": [],
                      "parentId": 10,
                      "relationOrder": 1
                    }
                  ],
                  "20": []
                }
                """;
        when(entityRepository.loadCatalogChildrenBatchJson(eq("10,20")))
                .thenReturn(Optional.of(batchJson));

        Map<Long, EntityCatalogChildren> result = service.loadChildrenBatch(List.of(10L, 20L, 10L));

        assertEquals(2, result.size());
        assertEquals(1, result.get(10L).children().size());
        assertEquals("R1", result.get(10L).children().getFirst().getCode());
        assertEquals(1, result.get(10L).children().getFirst().getRelationOrder());
        assertTrue(result.get(20L).children().isEmpty());
        verify(entityRepository).loadCatalogChildrenBatchJson("10,20");
    }

    @Test
    void loadShell_withChildren_parsesEntityAndChildren() {
        String json = """
                {
                  "entity": {
                    "detailLevel": "SHELL",
                    "id": 42,
                    "statut": "PUBLIQUE",
                    "entityType": { "id": 3, "code": "CATEGORIE" },
                    "metadata": { "id": 99, "code": "CAT1" },
                    "labels": [],
                    "descriptions": [],
                    "images": []
                  },
                  "ancestors": [],
                  "children": [
                    {
                      "id": 101,
                      "statut": "PUBLIQUE",
                      "entityType": { "id": 4, "code": "GROUPE" },
                      "metadata": { "id": 501, "code": "G1" },
                      "labels": [],
                      "descriptions": [],
                      "images": [],
                      "parentId": 42,
                      "relationOrder": 1
                    }
                  ]
                }
                """;
        when(entityRepository.loadCatalogShellJsonById(42L, true, false)).thenReturn(Optional.of(json));

        var context = service.loadShell(42L, true);

        assertTrue(context.isPresent());
        assertEquals("CAT1", context.get().entity().getCode());
        assertEquals(1, context.get().children().size());
        assertEquals("G1", context.get().children().getFirst().getCode());
        verify(entityRepository).loadCatalogShellJsonById(42L, true, false);
    }

    @Test
    void loadChildrenBatch_emptyInput_returnsEmptyMap() {
        assertTrue(service.loadChildrenBatch(List.of()).isEmpty());
    }

    @Test
    void loadAncestors_parsesBreadcrumbCards() {
        String json = """
                [
                  {
                    "id": 1,
                    "statut": "PUBLIQUE",
                    "entityType": { "id": 1, "code": "COLLECTION" },
                    "metadata": { "id": 10, "code": "COL" },
                    "labels": [],
                    "descriptions": [],
                    "images": []
                  },
                  {
                    "id": 100,
                    "statut": "PUBLIQUE",
                    "entityType": { "id": 2, "code": "REFERENTIEL" },
                    "metadata": { "id": 50, "code": "REF" },
                    "labels": [],
                    "descriptions": [],
                    "images": []
                  }
                ]
                """;
        when(entityRepository.loadCatalogAncestorsJsonById(100L)).thenReturn(Optional.of(json));

        var ancestors = service.loadAncestors(100L);

        assertEquals(2, ancestors.orElseThrow().size());
        assertEquals("COL", ancestors.get().getFirst().getCode());
        assertEquals("REF", ancestors.get().get(1).getCode());
    }
}
