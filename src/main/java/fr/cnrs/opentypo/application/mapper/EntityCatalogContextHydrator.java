package fr.cnrs.opentypo.application.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import fr.cnrs.opentypo.application.dto.EntityCatalogChildren;
import fr.cnrs.opentypo.application.dto.EntityCatalogContext;
import fr.cnrs.opentypo.domain.entity.Entity;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hydrate {@link EntityCatalogContext} depuis le JSON de {@code fn_entity_catalog_context}.
 */
@Component
public class EntityCatalogContextHydrator {

    private final EntityFullDetailHydrator entityFullDetailHydrator;

    public EntityCatalogContextHydrator(EntityFullDetailHydrator entityFullDetailHydrator) {
        this.entityFullDetailHydrator = entityFullDetailHydrator;
    }

    public EntityCatalogContext hydrate(JsonNode root) {
        if (root == null || root.isNull() || root.isMissingNode()) {
            return null;
        }
        Entity entity = entityFullDetailHydrator.hydrate(root.get("entity"));
        List<Entity> ancestors = hydrateCardList(root.get("ancestors"));
        List<Entity> children = hydrateCardList(root.get("children"));
        Map<Long, Long> childParentIds = extractChildParentIds(root.get("children"));
        return new EntityCatalogContext(entity, ancestors, children, childParentIds);
    }

    public EntityCatalogChildren hydrateChildren(JsonNode childrenArray) {
        return new EntityCatalogChildren(
                hydrateCardList(childrenArray),
                extractChildParentIds(childrenArray));
    }

    private List<Entity> hydrateCardList(JsonNode array) {
        List<Entity> list = new ArrayList<>();
        if (array == null || !array.isArray()) {
            return list;
        }
        for (JsonNode item : array) {
            Entity card = entityFullDetailHydrator.hydrateCatalogCard(item);
            if (card != null) {
                list.add(card);
            }
        }
        return list;
    }

    private static Map<Long, Long> extractChildParentIds(JsonNode children) {
        Map<Long, Long> map = new HashMap<>();
        if (children == null || !children.isArray()) {
            return map;
        }
        for (JsonNode child : children) {
            Long id = longVal(child, "id");
            Long parentId = longVal(child, "parentId");
            if (id != null && parentId != null) {
                map.put(id, parentId);
            }
        }
        return map;
    }

    private static Long longVal(JsonNode node, String field) {
        JsonNode value = node != null ? node.get(field) : null;
        if (value == null || value.isNull()) {
            return null;
        }
        return value.asLong();
    }
}
