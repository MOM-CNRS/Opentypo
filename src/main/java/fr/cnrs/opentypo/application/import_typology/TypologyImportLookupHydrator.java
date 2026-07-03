package fr.cnrs.opentypo.application.import_typology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.cnrs.opentypo.common.constant.EntityConstants;
import org.springframework.util.StringUtils;

/**
 * Hydrate {@link TypologyImportLookupCache} depuis le JSON de {@code fn_typology_import_lookup}.
 */
final class TypologyImportLookupHydrator {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private TypologyImportLookupHydrator() {
    }

    static void hydrate(TypologyImportLookupCache cache, String json) {
        if (cache == null || !StringUtils.hasText(json)) {
            return;
        }
        try {
            JsonNode root = OBJECT_MAPPER.readTree(json);
            if (!root.isArray()) {
                throw new IllegalStateException("fn_typology_import_lookup : JSON tableau attendu");
            }
            for (JsonNode entry : root) {
                absorbEntry(cache, entry);
            }
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("fn_typology_import_lookup : JSON invalide", ex);
        }
    }

    private static void absorbEntry(TypologyImportLookupCache cache, JsonNode entry) {
        if (entry == null || entry.isNull()) {
            return;
        }
        String kind = textOrNull(entry, "kind");
        Long entityId = longOrNull(entry, "entityId");
        String code = textOrNull(entry, "code");
        if (!StringUtils.hasText(kind) || entityId == null || !StringUtils.hasText(code)) {
            return;
        }
        String catCode = textOrNull(entry, "catCode");
        String groupCode = textOrNull(entry, "groupCode");
        Long groupId = longOrNull(entry, "groupId");
        Long parentId = longOrNull(entry, "parentId");

        switch (kind) {
            case EntityConstants.ENTITY_TYPE_CATEGORY -> cache.absorbCategory(entityId, code);
            case EntityConstants.ENTITY_TYPE_GROUP -> {
                if (!StringUtils.hasText(catCode)) {
                    return;
                }
                cache.absorbGroup(entityId, catCode, code);
            }
            case EntityConstants.ENTITY_TYPE_SERIES -> {
                if (!StringUtils.hasText(catCode) || !StringUtils.hasText(groupCode) || groupId == null) {
                    return;
                }
                cache.absorbSerie(entityId, catCode, groupCode, groupId, code);
            }
            case EntityConstants.ENTITY_TYPE_TYPE -> {
                if (!StringUtils.hasText(catCode) || !StringUtils.hasText(groupCode) || groupId == null) {
                    return;
                }
                cache.absorbType(entityId, catCode, groupCode, groupId, code);
            }
            default -> {
                return;
            }
        }
        if (parentId != null) {
            cache.absorbParentChild(parentId, entityId);
        }
    }

    private static String textOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        String text = value.asText();
        return StringUtils.hasText(text) ? text : null;
    }

    private static Long longOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        return value.asLong();
    }
}
