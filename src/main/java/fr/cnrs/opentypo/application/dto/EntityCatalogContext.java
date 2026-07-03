package fr.cnrs.opentypo.application.dto;

import fr.cnrs.opentypo.domain.entity.Entity;

import java.util.List;
import java.util.Map;

/**
 * Résultat de {@code fn_entity_catalog_context} : fiche, fil d'Ariane et enfants pour listes.
 */
public record EntityCatalogContext(
        Entity entity,
        List<Entity> ancestors,
        List<Entity> children,
        Map<Long, Long> childParentIds
) {
}
