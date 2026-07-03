package fr.cnrs.opentypo.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.cnrs.opentypo.application.dto.EntitySearchSecurityContext;
import fr.cnrs.opentypo.application.mapper.EntityFullDetailHydrator;
import fr.cnrs.opentypo.domain.entity.Entity;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Recherche catalogue via {@code fn_entity_search} (PostgreSQL).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EntitySearchService {

    private static final int DEFAULT_LIMIT = 500;

    private final EntityRepository entityRepository;
    private final EntityFullDetailHydrator entityFullDetailHydrator;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional(readOnly = true)
    public List<Entity> search(
            String searchTerm,
            String langCode,
            String matchMode,
            String typeCode,
            String statutFilter,
            Long collectionId,
            EntitySearchSecurityContext security,
            int resultLimit) {
        if (searchTerm == null || searchTerm.trim().length() < 2) {
            return List.of();
        }
        EntitySearchSecurityContext ctx = security != null
                ? security
                : new EntitySearchSecurityContext(false, false, new long[0]);
        String allowedArrayLiteral = toPgBigintArrayLiteral(ctx.allowedCollectionIds());
        int limit = resultLimit > 0 ? Math.min(resultLimit, 1000) : DEFAULT_LIMIT;

        Optional<String> json = entityRepository.searchEntitiesJson(
                searchTerm.trim(),
                langCode != null ? langCode : "fr",
                matchMode != null ? matchMode : "CONTAINS",
                emptyToNull(typeCode),
                emptyToNull(statutFilter),
                collectionId,
                ctx.authenticated(),
                ctx.admin(),
                allowedArrayLiteral,
                limit);

        return json.map(this::hydrateCards).orElseGet(List::of);
    }

    private List<Entity> hydrateCards(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            if (root == null || !root.isArray()) {
                return List.of();
            }
            List<Entity> results = new ArrayList<>(root.size());
            for (JsonNode node : root) {
                Entity card = entityFullDetailHydrator.hydrateCatalogCard(node);
                if (card != null) {
                    results.add(card);
                }
            }
            return results;
        } catch (Exception ex) {
            log.warn("fn_entity_search JSON invalide : {}", ex.getMessage());
            return List.of();
        }
    }

    private static String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    /** Format littéral PostgreSQL {@code bigint[]} : {@code {1,2,3}} ou {@code {}}. */
    static String toPgBigintArrayLiteral(long[] ids) {
        if (ids == null || ids.length == 0) {
            return "{}";
        }
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < ids.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(ids[i]);
        }
        sb.append('}');
        return sb.toString();
    }
}
