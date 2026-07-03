package fr.cnrs.opentypo.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.cnrs.opentypo.application.mapper.EntityFullDetailHydrator;
import fr.cnrs.opentypo.domain.entity.Entity;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Charge une entité complète via la fonction PostgreSQL {@code fn_entity_full_detail} (un seul aller-retour SQL).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EntityFullDetailService {

    private final EntityRepository entityRepository;
    private final EntityFullDetailHydrator entityFullDetailHydrator;

    /** Instance locale : pas de bean {@code ObjectMapper} enregistré par défaut dans ce projet. */
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional(readOnly = true)
    public Optional<Entity> loadFullDetail(Long entityId) {
        if (entityId == null) {
            return Optional.empty();
        }
        try {
            return entityRepository.loadFullDetailJsonById(entityId)
                    .filter(json -> json != null && !json.isBlank() && !"null".equalsIgnoreCase(json.trim()))
                    .map(this::parseAndHydrate);
        } catch (Exception ex) {
            log.warn("fn_entity_full_detail a échoué pour l'entité id={} : {}", entityId, ex.getMessage());
            return Optional.empty();
        }
    }

    private Entity parseAndHydrate(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            return entityFullDetailHydrator.hydrate(root);
        } catch (Exception ex) {
            throw new IllegalStateException("JSON fn_entity_full_detail invalide", ex);
        }
    }
}
