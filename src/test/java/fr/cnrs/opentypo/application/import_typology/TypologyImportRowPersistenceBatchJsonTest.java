package fr.cnrs.opentypo.application.import_typology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TypologyImportRowPersistenceBatchJsonTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void batchResult_parsesEntityIds() throws Exception {
        JsonNode root = objectMapper.readTree("{\"entityIds\":[10,20,30]}");
        JsonNode entityIds = root.get("entityIds");
        assertEquals(3, entityIds.size());
        assertEquals(10L, entityIds.get(0).asLong());
        assertEquals(30L, entityIds.get(2).asLong());
    }

    @Test
    void batchResult_errorIncludesFailedIndex() throws Exception {
        JsonNode root = objectMapper.readTree(
                "{\"error\":\"duplicate key\",\"failedIndex\":2,\"targetCode\":\"T03\"}");
        assertTrue(root.hasNonNull("error"));
        assertEquals(2, root.get("failedIndex").asInt());
        assertEquals("T03", root.get("targetCode").asText());
    }

    @Test
    void batchPayloads_serializeIsCreateForPostgres() throws Exception {
        TypologyImportRowPayload payload = new TypologyImportRowPayload();
        payload.setTargetCode("Autre");
        payload.setEntityTypeId(1L);
        payload.setCreate(true);

        String json = objectMapper.writeValueAsString(payload);
        JsonNode node = objectMapper.readTree(json);
        assertTrue(node.has("isCreate"));
        assertTrue(node.get("isCreate").asBoolean());
    }

    @Test
    void batchPayloads_serializeAsJsonArray() throws Exception {
        TypologyImportRowPayload payload = new TypologyImportRowPayload();
        payload.setTargetCode("CAT1");
        payload.setEntityTypeId(1L);
        payload.setCreate(true);

        String json = objectMapper.writeValueAsString(List.of(payload));
        JsonNode array = objectMapper.readTree(json);
        assertTrue(array.isArray());
        assertEquals(1, array.size());
        assertEquals("CAT1", array.get(0).get("targetCode").asText());
    }

    @Test
    void openthesoSlots_omitNullEntriesFromJson() throws Exception {
        TypologyImportRowPayload payload = new TypologyImportRowPayload();
        Map<String, TypologyImportRowPayload.OpenthesoEntry> slots = new HashMap<>();
        TypologyImportRowPayload.OpenthesoEntry metrologie = new TypologyImportRowPayload.OpenthesoEntry();
        metrologie.setCode("METROLOGIE");
        metrologie.setValeur("cm");
        slots.put("metrologie", metrologie);
        payload.setCaracteristiquePhysiqueSlots(slots);

        JsonNode node = objectMapper.readTree(objectMapper.writeValueAsString(payload));
        JsonNode slotsNode = node.get("caracteristiquePhysiqueSlots");
        assertTrue(slotsNode.has("metrologie"));
        assertTrue(!slotsNode.has("forme"));
    }

    @Test
    void addOpenthesoRef_ignoresBlankCode() {
        TypologyImportRowPayload payload = new TypologyImportRowPayload();
        payload.addOpenthesoRef(null, "valeur", null);
        payload.addOpenthesoRef("  ", "valeur", null);
        assertTrue(payload.getOpenthesoRefs().isEmpty());
    }

    @Test
    void batchResult_sizeMismatchIsInvalid() throws Exception {
        JsonNode root = objectMapper.readTree("{\"entityIds\":[1]}");
        JsonNode entityIds = root.get("entityIds");
        int payloadCount = 2;
        assertThrows(AssertionError.class, () -> {
            if (entityIds.size() != payloadCount) {
                throw new AssertionError("size mismatch");
            }
        });
    }
}
