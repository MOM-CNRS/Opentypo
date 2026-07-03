package fr.cnrs.opentypo.application.dto;

import fr.cnrs.opentypo.domain.entity.Entity;

import java.util.List;
import java.util.Map;

/**
 * Enfants directs d'une entité (résultat de {@code fn_entity_children_for_catalog}).
 */
public record EntityCatalogChildren(
        List<Entity> children,
        Map<Long, Long> childParentIds
) {
}
