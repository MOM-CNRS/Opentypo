package fr.cnrs.opentypo.application.service;

import fr.cnrs.opentypo.application.dto.EntityStatusEnum;
import fr.cnrs.opentypo.common.constant.EntityConstants;
import fr.cnrs.opentypo.domain.entity.Entity;
import fr.cnrs.opentypo.domain.entity.Parametrage;
import fr.cnrs.opentypo.infrastructure.config.OpentypoArkProperties;
import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import fr.cnrs.opentypo.infrastructure.persistence.ParametrageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Construit et assigne des identifiants ARK pour les entités de typologie publiées (groupe, série, type).
 * Le NAAN et l'épaule peuvent être surchargés par le paramétrage du référentiel ({@link Parametrage}).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ArkIdentifierService {

    private static final Pattern NAAN_PATTERN = Pattern.compile("\\d{5,}");
    /** Ancienne valeur par défaut ; traitée comme « non configuré » pour ne pas fabriquer de faux ARK. */
    private static final String LEGACY_PLACEHOLDER_NAAN = "00000";

    private final OpentypoArkProperties properties;
    private final TypeService typeService;
    private final ParametrageRepository parametrageRepository;
    private final EntityRepository entityRepository;

    /**
     * Si l'entité est un groupe / série / type, statut publique, sans idArk existant,
     * attribue un ARK du type {@code ark:/NAAN/shoulder-lowercaseType-id}.
     * Sans NAAN et épaule valides (référentiel et/ou configuration application), aucune attribution.
     */
    public void ensureArkIfAbsentForPublishedTypologyEntity(Entity entity) {
        if (!properties.isEnabled() || entity == null) {
            return;
        }
        assignArkIfAbsent(entity, resolveEffectiveNaan(entity), resolveEffectiveShoulder(entity));
    }

    /**
     * Attribution ARK en fin de lot d'import : une requête de chargement et un saveAll,
     * avec NAAN/épaule résolus une seule fois pour le référentiel.
     */
    public void ensureArksAfterTypologyImport(Collection<Long> entityIds, Long referenceId) {
        if (!properties.isEnabled() || entityIds == null || entityIds.isEmpty()) {
            return;
        }
        List<Long> ids = entityIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        String naan = resolveNaanForReference(referenceId);
        if (!isAssignableNaan(naan)) {
            return;
        }
        String shoulder = resolveShoulderForReference(referenceId);
        if (!StringUtils.hasText(shoulder)) {
            log.debug("ARK batch skipped (épaule non configurée), reference id={}", referenceId);
            return;
        }
        List<Entity> entities = entityRepository.findByIdInWithEntityType(ids);
        List<Entity> toSave = new ArrayList<>();
        for (Entity entity : entities) {
            if (assignArkIfAbsent(entity, naan, shoulder)) {
                toSave.add(entity);
            }
        }
        if (!toSave.isEmpty()) {
            entityRepository.saveAll(toSave);
            log.info("Assigned ARK to {} entities after typology import (reference id={})", toSave.size(), referenceId);
        }
    }

    private boolean assignArkIfAbsent(Entity entity, String naan, String shoulder) {
        if (entity == null) {
            return false;
        }
        if (!EntityStatusEnum.PUBLIQUE.name().equals(entity.getStatut())) {
            return false;
        }
        if (StringUtils.hasText(entity.getIdArk())) {
            return false;
        }
        if (entity.getId() == null || !isTypologyEntity(entity)) {
            return false;
        }
        if (!isAssignableNaan(naan)) {
            log.debug("ARK skipped (NAAN non configuré ou invalide), entity id={}", entity.getId());
            return false;
        }
        if (!StringUtils.hasText(shoulder)) {
            log.debug("ARK skipped (épaule non configurée), entity id={}", entity.getId());
            return false;
        }
        String typeToken = typeToken(entity);
        String ark = "ark:/" + naan + "/" + shoulder + "-" + typeToken + "-" + entity.getId();
        entity.setIdArk(ark);
        log.info("Assigned ARK {} to entity id={} code={}", ark, entity.getId(), entity.getCode());
        return true;
    }

    private boolean isAssignableNaan(String naan) {
        if (!StringUtils.hasText(naan)) {
            return false;
        }
        if (LEGACY_PLACEHOLDER_NAAN.equals(naan)) {
            return false;
        }
        return NAAN_PATTERN.matcher(naan).matches();
    }

    private String resolveNaanForReference(Long referenceId) {
        if (referenceId != null) {
            Optional<String> fromRef = parametrageRepository.findByEntityId(referenceId)
                    .map(Parametrage::getArkNaan)
                    .filter(v -> StringUtils.hasText(v.trim()))
                    .map(String::trim);
            if (fromRef.isPresent()) {
                return fromRef.get();
            }
        }
        return properties.getNaan() != null ? properties.getNaan().trim() : "";
    }

    private String resolveShoulderForReference(Long referenceId) {
        if (referenceId != null) {
            Optional<String> fromRef = parametrageRepository.findByEntityId(referenceId)
                    .map(Parametrage::getArkShoulder)
                    .filter(v -> StringUtils.hasText(v.trim()))
                    .map(String::trim);
            if (fromRef.isPresent()) {
                return sanitizeShoulder(fromRef.get());
            }
        }
        String fromApp = properties.getShoulder() != null ? properties.getShoulder().trim() : "";
        return sanitizeShoulder(fromApp);
    }

    private String resolveEffectiveNaan(Entity typologyEntity) {
        Optional<String> fromRef = referentielParametrage(typologyEntity).map(Parametrage::getArkNaan);
        if (fromRef.isPresent() && StringUtils.hasText(fromRef.get().trim())) {
            return fromRef.get().trim();
        }
        return properties.getNaan() != null ? properties.getNaan().trim() : "";
    }

    private String resolveEffectiveShoulder(Entity typologyEntity) {
        Optional<String> fromRef = referentielParametrage(typologyEntity).map(Parametrage::getArkShoulder);
        if (fromRef.isPresent() && StringUtils.hasText(fromRef.get().trim())) {
            return sanitizeShoulder(fromRef.get().trim());
        }
        String fromApp = properties.getShoulder() != null ? properties.getShoulder().trim() : "";
        return sanitizeShoulder(fromApp);
    }

    private Optional<Parametrage> referentielParametrage(Entity typologyEntity) {
        Entity ref = typeService.findReferenceAncestor(typologyEntity);
        if (ref == null || ref.getId() == null) {
            return Optional.empty();
        }
        return parametrageRepository.findByEntityId(ref.getId());
    }

    private boolean isTypologyEntity(Entity entity) {
        if (entity.getEntityType() == null || entity.getEntityType().getCode() == null) {
            return false;
        }
        String code = entity.getEntityType().getCode();
        return EntityConstants.ENTITY_TYPE_GROUP.equals(code)
                || EntityConstants.ENTITY_TYPE_SERIES.equals(code)
                || EntityConstants.ENTITY_TYPE_TYPE.equals(code);
    }

    private static String typeToken(Entity entity) {
        String code = entity.getEntityType().getCode().trim().toLowerCase(Locale.ROOT);
        return code.replaceAll("[^a-z0-9]+", "");
    }

    private static String sanitizeShoulder(String shoulder) {
        if (shoulder == null) {
            return "";
        }
        return shoulder.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9-]+", "").replaceAll("-{2,}", "-");
    }
}
