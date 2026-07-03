package fr.cnrs.opentypo.application.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.cnrs.opentypo.domain.entity.Entity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityFullDetailHydratorTest {

  private final EntityFullDetailHydrator hydrator = new EntityFullDetailHydrator();
  private final ObjectMapper objectMapper = new ObjectMapper();

  @Test
  void hydrate_minimalTypePayload() throws Exception {
    String json = """
        {
          "id": 42,
          "statut": "PUBLIQUE",
          "entityType": { "id": 5, "code": "TYPE" },
          "metadata": { "id": 10, "code": "T-01" },
          "labels": [
            { "id": 1, "nom": "Amphore", "langue": { "code": "fr", "nom": "Français" } }
          ],
          "referencesOpentheso": [
            { "id": 7, "code": "PERIODE", "valeur": "Bronze", "url": null }
          ]
        }
        """;

    Entity entity = hydrator.hydrate(objectMapper.readTree(json));

    assertNotNull(entity);
    assertEquals(42L, entity.getId());
    assertEquals("T-01", entity.getCode());
    assertEquals("Amphore", entity.getNom("fr"));
    assertEquals(1, entity.getPeriodes().size());
    assertEquals("Bronze", entity.getPeriodes().getFirst().getValeur());
  }

  @Test
  void hydrateCatalogCard_withRelationOrderAndLabels() throws Exception {
    String json = """
        {
          "id": 55,
          "statut": "PUBLIQUE",
          "displayOrder": 3,
          "entityType": { "id": 3, "code": "CATEGORIE" },
          "metadata": { "id": 88, "code": "CAT-01", "commentaire": "note" },
          "labels": [
            { "id": 2, "nom": "Catégorie A", "langue": { "code": "fr", "nom": "Français" } }
          ],
          "descriptions": [
            { "id": 9, "valeur": "<p>Desc</p>", "langue": { "code": "fr", "nom": "Français" } }
          ],
          "images": [
            { "id": 4, "url": "https://example.org/img.png", "legende": "Vue" }
          ],
          "parentId": 10,
          "relationOrder": 5
        }
        """;

    Entity card = hydrator.hydrateCatalogCard(objectMapper.readTree(json));

    assertNotNull(card);
    assertEquals(55L, card.getId());
    assertEquals("CAT-01", card.getCode());
    assertEquals("Catégorie A", card.getNom("fr"));
    assertEquals(5, card.getRelationOrder());
    assertEquals(3, card.getDisplayOrder());
    assertEquals(1, card.getImages().size());
    assertEquals("https://example.org/img.png", card.getImages().getFirst().getUrl());
    assertEquals("note", card.getMetadata().getCommentaire());
  }

  @Test
  void hydrateCatalogCard_nullNode_returnsNull() {
    assertNull(hydrator.hydrateCatalogCard(null));
  }

  @Test
  void hydrate_shellPayload_withoutTypologySections() throws Exception {
    String json = """
        {
          "detailLevel": "SHELL",
          "id": 77,
          "statut": "PUBLIQUE",
          "idArk": "ark:/123",
          "entityType": { "id": 4, "code": "GROUPE" },
          "metadata": { "id": 90, "code": "GRP-1", "bibliographie": "[]" },
          "labels": [],
          "descriptions": [],
          "images": [],
          "referencesOpentheso": [],
          "descriptionDetail": null,
          "auteursScientifiques": [],
          "commentaires": []
        }
        """;

    Entity entity = hydrator.hydrate(objectMapper.readTree(json));

    assertNotNull(entity);
    assertEquals(77L, entity.getId());
    assertEquals("GRP-1", entity.getCode());
    assertEquals("ark:/123", entity.getIdArk());
    assertTrue(entity.getAuteursScientifiques().isEmpty());
    assertTrue(entity.getPeriodes().isEmpty());
    assertNull(entity.getDescriptionDetail());
  }
}
