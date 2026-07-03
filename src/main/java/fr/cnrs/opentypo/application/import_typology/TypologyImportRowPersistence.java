package fr.cnrs.opentypo.application.import_typology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.cnrs.opentypo.infrastructure.config.OpentypoTypologyImportProperties;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Persiste les lignes d'import via PostgreSQL ({@code fn_typology_import_row} ou lot {@code fn_typology_import_rows}).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TypologyImportRowPersistence {

    @PersistenceContext
    private EntityManager entityManager;

    private final OpentypoTypologyImportProperties typologyImportProperties;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public long importRow(TypologyImportRowPayload payload) {
        return parseSingleRowResult(executeImportRow(payload), payload.getTargetCode());
    }

    /**
     * Importe plusieurs lignes en un seul aller-retour SQL (traitement séquentiel côté base).
     */
    public List<Long> importRows(List<TypologyImportRowPayload> payloads) {
        if (payloads == null || payloads.isEmpty()) {
            return List.of();
        }
        if (!typologyImportProperties.isSqlBatchEnabled() || payloads.size() == 1) {
            List<Long> ids = new ArrayList<>(payloads.size());
            for (TypologyImportRowPayload payload : payloads) {
                ids.add(importRow(payload));
            }
            return ids;
        }
        try {
            String jsonArray = objectMapper.writeValueAsString(payloads);
            Object raw = entityManager.createNativeQuery(
                            "SELECT fn_typology_import_rows(CAST(:payloads AS jsonb))::text")
                    .setParameter("payloads", jsonArray)
                    .getSingleResult();
            if (raw == null) {
                throw new IllegalStateException("fn_typology_import_rows a retourné NULL");
            }
            return parseBatchResult(raw.toString(), payloads);
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            String firstCode = payloads.getFirst().getTargetCode();
            log.warn("Échec fn_typology_import_rows ({} lignes, 1er code {}) : {}",
                    payloads.size(), firstCode, ex.getMessage());
            throw new IllegalStateException("Import SQL lot : " + ex.getMessage(), ex);
        }
    }

    private String executeImportRow(TypologyImportRowPayload payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            Object raw = entityManager.createNativeQuery(
                            "SELECT fn_typology_import_row(CAST(:payload AS jsonb))::text")
                    .setParameter("payload", json)
                    .getSingleResult();
            if (raw == null) {
                throw new IllegalStateException("fn_typology_import_row a retourné NULL");
            }
            return raw.toString();
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Échec fn_typology_import_row pour le code {} : {}", payload.getTargetCode(), ex.getMessage());
            throw new IllegalStateException("Import SQL : " + ex.getMessage(), ex);
        }
    }

    private long parseSingleRowResult(String rawJson, String targetCode) {
        try {
            JsonNode root = objectMapper.readTree(rawJson);
            if (root.hasNonNull("error")) {
                throw new IllegalStateException(root.get("error").asText());
            }
            return root.get("entityId").asLong();
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("Import SQL (code " + targetCode + ") : " + ex.getMessage(), ex);
        }
    }

    private List<Long> parseBatchResult(String rawJson, List<TypologyImportRowPayload> payloads) throws Exception {
        JsonNode root = objectMapper.readTree(rawJson);
        if (root.hasNonNull("error")) {
            int failedIndex = root.hasNonNull("failedIndex") ? root.get("failedIndex").asInt() : -1;
            String targetCode = root.hasNonNull("targetCode")
                    ? root.get("targetCode").asText()
                    : (failedIndex >= 0 && failedIndex < payloads.size()
                    ? payloads.get(failedIndex).getTargetCode()
                    : payloads.getFirst().getTargetCode());
            String message = root.get("error").asText();
            if (failedIndex >= 0) {
                throw new IllegalStateException(
                        "Import SQL lot (index " + failedIndex + ", code « " + targetCode + " ») : " + message);
            }
            throw new IllegalStateException("Import SQL lot : " + message);
        }
        JsonNode entityIds = root.get("entityIds");
        if (entityIds == null || !entityIds.isArray()) {
            throw new IllegalStateException("fn_typology_import_rows : réponse entityIds manquante");
        }
        if (entityIds.size() != payloads.size()) {
            throw new IllegalStateException(
                    "fn_typology_import_rows : " + entityIds.size() + " id(s) pour " + payloads.size() + " ligne(s)");
        }
        List<Long> ids = new ArrayList<>(entityIds.size());
        for (JsonNode idNode : entityIds) {
            ids.add(idNode.asLong());
        }
        return ids;
    }
}
