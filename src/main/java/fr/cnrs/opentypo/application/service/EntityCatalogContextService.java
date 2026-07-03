package fr.cnrs.opentypo.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.cnrs.opentypo.application.dto.EntityCatalogChildren;
import fr.cnrs.opentypo.application.dto.EntityCatalogContext;
import fr.cnrs.opentypo.application.mapper.EntityCatalogContextHydrator;
import fr.cnrs.opentypo.domain.entity.Entity;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Charge le contexte catalogue (shell, enfants, fil d'Ariane) via fonctions SQL PostgreSQL.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EntityCatalogContextService {

    private final EntityRepository entityRepository;
    private final EntityCatalogContextHydrator entityCatalogContextHydrator;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional(readOnly = true)
    public Optional<EntityCatalogContext> load(Long entityId) {
        return load(entityId, true);
    }

    @Transactional(readOnly = true)
    public Optional<EntityCatalogContext> load(Long entityId, boolean includeChildren) {
        if (entityId == null) {
            return Optional.empty();
        }
        try {
            return entityRepository.loadCatalogContextJsonById(entityId, includeChildren)
                    .filter(json -> json != null && !json.isBlank() && !"null".equalsIgnoreCase(json.trim()))
                    .map(this::parseAndHydrate);
        } catch (Exception ex) {
            log.warn("fn_entity_catalog_context a échoué pour l'entité id={} : {}", entityId, ex.getMessage());
            return Optional.empty();
        }
    }

    @Transactional(readOnly = true)
    public Optional<EntityCatalogContext> loadShell(Long entityId) {
        return loadShell(entityId, false);
    }

    @Transactional(readOnly = true)
    public Optional<EntityCatalogContext> loadShell(Long entityId, boolean includeChildren) {
        return loadShell(entityId, includeChildren, false);
    }

    @Transactional(readOnly = true)
    public Optional<EntityCatalogContext> loadShell(Long entityId, boolean includeChildren, boolean includeFullEntity) {
        if (entityId == null) {
            return Optional.empty();
        }
        try {
            return entityRepository.loadCatalogShellJsonById(entityId, includeChildren, includeFullEntity)
                    .filter(json -> json != null && !json.isBlank() && !"null".equalsIgnoreCase(json.trim()))
                    .map(this::parseAndHydrate);
        } catch (Exception ex) {
            log.warn("fn_entity_catalog_shell a échoué pour l'entité id={} : {}", entityId, ex.getMessage());
            return Optional.empty();
        }
    }

    @Transactional(readOnly = true)
    public Optional<EntityCatalogChildren> loadChildren(Long parentId) {
        if (parentId == null) {
            return Optional.empty();
        }
        try {
            return entityRepository.loadCatalogChildrenJsonByParentId(parentId)
                    .filter(json -> json != null && !json.isBlank() && !"null".equalsIgnoreCase(json.trim()))
                    .map(this::parseAndHydrateChildren);
        } catch (Exception ex) {
            log.warn("fn_entity_children_for_catalog a échoué pour parent id={} : {}", parentId, ex.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Fil d'Ariane catalogue via {@code fn_entity_ancestors_for_catalog}.
     */
    @Transactional(readOnly = true)
    public Optional<List<Entity>> loadAncestors(Long entityId) {
        if (entityId == null) {
            return Optional.empty();
        }
        try {
            return entityRepository.loadCatalogAncestorsJsonById(entityId)
                    .filter(json -> json != null && !json.isBlank() && !"null".equalsIgnoreCase(json.trim()))
                    .map(json -> parseAndHydrateChildren(json).children());
        } catch (Exception ex) {
            log.warn("fn_entity_ancestors_for_catalog a échoué pour entité id={} : {}", entityId, ex.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Enfants pour plusieurs parents (préchargement arbre) en un seul appel SQL.
     */
    @Transactional(readOnly = true)
    public Map<Long, EntityCatalogChildren> loadChildrenBatch(Collection<Long> parentIds) {
        if (parentIds == null || parentIds.isEmpty()) {
            return Map.of();
        }
        String parentIdsCsv = parentIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
        if (parentIdsCsv.isEmpty()) {
            return Map.of();
        }
        try {
            return entityRepository.loadCatalogChildrenBatchJson(parentIdsCsv)
                    .filter(json -> json != null && !json.isBlank() && !"null".equalsIgnoreCase(json.trim()))
                    .map(this::parseChildrenBatch)
                    .orElse(Map.of());
        } catch (Exception ex) {
            log.warn("fn_entity_children_for_catalog_batch a échoué : {}", ex.getMessage());
            return Map.of();
        }
    }

    private Map<Long, EntityCatalogChildren> parseChildrenBatch(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            Map<Long, EntityCatalogChildren> result = new HashMap<>();
            Iterator<Map.Entry<String, JsonNode>> fields = root.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                Long parentId = Long.parseLong(entry.getKey());
                result.put(parentId, entityCatalogContextHydrator.hydrateChildren(entry.getValue()));
            }
            return result;
        } catch (Exception ex) {
            throw new IllegalStateException("JSON fn_entity_children_for_catalog_batch invalide", ex);
        }
    }

    private EntityCatalogChildren parseAndHydrateChildren(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            return entityCatalogContextHydrator.hydrateChildren(root);
        } catch (Exception ex) {
            throw new IllegalStateException("JSON fn_entity_children_for_catalog invalide", ex);
        }
    }

    private EntityCatalogContext parseAndHydrate(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            EntityCatalogContext context = entityCatalogContextHydrator.hydrate(root);
            if (context == null || context.entity() == null) {
                throw new IllegalStateException("Contexte catalogue sans entité");
            }
            return context;
        } catch (Exception ex) {
            throw new IllegalStateException("JSON fn_entity_catalog_context invalide", ex);
        }
    }
}
