package fr.cnrs.opentypo.application.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.cnrs.opentypo.application.dto.EntityCatalogChildren;
import fr.cnrs.opentypo.application.dto.EntityCatalogContext;
import fr.cnrs.opentypo.domain.entity.Entity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityCatalogContextHydratorTest {

    private EntityCatalogContextHydrator hydrator;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        hydrator = new EntityCatalogContextHydrator(new EntityFullDetailHydrator());
        objectMapper = new ObjectMapper();
    }

    @Test
    void hydrate_catalogShellContext() throws Exception {
        String json = """
                {
                  "entity": {
                    "detailLevel": "SHELL",
                    "id": 100,
                    "statut": "PUBLIQUE",
                    "entityType": { "id": 2, "code": "REFERENTIEL" },
                    "metadata": { "id": 50, "code": "REF-01" },
                    "labels": [
                      { "id": 1, "nom": "Réf test", "langue": { "code": "fr", "nom": "Français" } }
                    ],
                    "descriptions": [],
                    "images": [],
                    "referencesOpentheso": [],
                    "auteursScientifiques": [],
                    "commentaires": []
                  },
                  "ancestors": [
                    {
                      "id": 1,
                      "statut": "PUBLIQUE",
                      "entityType": { "id": 1, "code": "COLLECTION" },
                      "metadata": { "id": 10, "code": "COL" },
                      "labels": [],
                      "descriptions": [],
                      "images": []
                    }
                  ],
                  "children": []
                }
                """;

        EntityCatalogContext context = hydrator.hydrate(objectMapper.readTree(json));

        assertNotNull(context);
        assertNotNull(context.entity());
        assertEquals(100L, context.entity().getId());
        assertEquals("REF-01", context.entity().getCode());
        assertEquals("Réf test", context.entity().getNom("fr"));
        assertEquals(1, context.ancestors().size());
        assertEquals(1L, context.ancestors().getFirst().getId());
        assertTrue(context.children().isEmpty());
    }

    @Test
    void hydrateChildren_extractsParentIdsAndRelationOrder() throws Exception {
        String json = """
                [
                  {
                    "id": 201,
                    "statut": "PUBLIQUE",
                    "displayOrder": null,
                    "entityType": { "id": 4, "code": "GROUPE" },
                    "metadata": { "id": 301, "code": "G-01" },
                    "labels": [],
                    "descriptions": [],
                    "images": [],
                    "parentId": 200,
                    "relationOrder": 2
                  },
                  {
                    "id": 202,
                    "statut": "PUBLIQUE",
                    "entityType": { "id": 4, "code": "GROUPE" },
                    "metadata": { "id": 302, "code": "G-02" },
                    "labels": [],
                    "descriptions": [],
                    "images": [],
                    "parentId": 200,
                    "relationOrder": null
                  }
                ]
                """;

        EntityCatalogChildren children = hydrator.hydrateChildren(objectMapper.readTree(json));

        assertEquals(2, children.children().size());
        assertEquals(201L, children.children().get(0).getId());
        assertEquals(2, children.children().get(0).getRelationOrder());
        assertNull(children.children().get(1).getRelationOrder());
        assertEquals(200L, children.childParentIds().get(201L));
        assertEquals(200L, children.childParentIds().get(202L));
    }

    @Test
    void hydrate_nullRoot_returnsNull() {
        assertNull(hydrator.hydrate(null));
    }
}
