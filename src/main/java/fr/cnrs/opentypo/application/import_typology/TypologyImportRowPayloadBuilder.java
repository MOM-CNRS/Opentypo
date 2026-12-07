package fr.cnrs.opentypo.application.import_typology;

import fr.cnrs.opentypo.application.dto.EntityStatusEnum;
import fr.cnrs.opentypo.application.dto.ReferenceOpenthesoEnum;
import fr.cnrs.opentypo.domain.entity.EntityType;
import fr.cnrs.opentypo.domain.entity.Langue;
import fr.cnrs.opentypo.domain.entity.Utilisateur;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Construit le JSON {@link TypologyImportRowPayload} à partir d'une ligne CSV normalisée.
 */
@Component
public class TypologyImportRowPayloadBuilder {

    private static final Pattern LIST_SPLIT = Pattern.compile(TypologyImportConstants.LIST_SEPARATOR);

    public interface FieldOps {
        boolean columnInCsv(Set<String> csvHeaders, String columnConstant);
        boolean shouldWriteField(Set<String> csvHeaders, String columnConstant, Map<String, String> row, boolean isCreate);
        String getCell(Map<String, String> row, String... keys);
        String trimToNull(String s);
        String listToSemicolon(String raw, boolean referencesFormat);
        String corpusLinksToStorage(String raw);
        Integer parseIntegerCell(String raw);
        String[] parseLabelUrl(String raw);
        String[] splitPair(String raw);
        String firstNonBlank(String first, String second);
        String limitVarcharColumn(String v);
        Optional<TypologyImportRowFieldHelper.ParsedScientificAuthor> parseScientificAuthorToken(String token);
        String getAuthorImportRaw(Map<String, String> row);
        boolean columnInCsvScientificAuthors(Set<String> csvHeaders);
    }

    public TypologyImportRowPayload build(
            FieldOps ops,
            long parentId,
            EntityType entityType,
            String targetCode,
            Long existingEntityId,
            boolean isCreate,
            boolean reparent,
            String statutStr,
            Utilisateur user,
            Map<String, String> row,
            Set<String> csvHeaders,
            TypologyImportCollectionProfile collectionProfile,
            TypologyImportAuthorCache authorCache,
            TypologyImportImageUrlCache imageUrlCache,
            Langue langLabel,
            Langue langDesc) {

        TypologyImportRowPayload payload = new TypologyImportRowPayload();
        payload.setParentId(parentId);
        payload.setEntityTypeId(entityType.getId());
        payload.setTargetCode(targetCode);
        payload.setExistingEntityId(existingEntityId);
        payload.setCreate(isCreate);
        payload.setReparent(reparent);
        if (isCreate) {
            payload.setStatut(statutStr != null ? statutStr : EntityStatusEnum.PROPOSITION.name());
        } else if (statutStr != null) {
            payload.setStatut(statutStr);
        }
        payload.setCollectionProfile(collectionProfile.name());
        if (isCreate && user != null) {
            payload.setCreateBy(user.getEmail());
            payload.setUserId(user.getId());
        }
        payload.patchMetadata("code", targetCode);

        collectFrenchLabels(ops, payload, targetCode, row, csvHeaders, isCreate, langLabel, langDesc);
        collectLocalizedTexts(ops, payload, row, csvHeaders, isCreate);
        collectMetadata(ops, payload, row, csvHeaders, isCreate);
        collectImages(ops, payload, row, csvHeaders, isCreate, imageUrlCache);
        collectOpenTheso(ops, payload, row, csvHeaders, isCreate);
        collectTypologyDetails(ops, payload, row, csvHeaders, isCreate, collectionProfile);
        collectScientificAuthors(ops, payload, row, csvHeaders, authorCache);
        return payload;
    }

    private void collectFrenchLabels(FieldOps ops, TypologyImportRowPayload payload, String code,
                                     Map<String, String> row, Set<String> csvHeaders, boolean isCreate,
                                     Langue langLabel, Langue langDesc) {
        if (isCreate) {
            String labelFr = ops.trimToNull(ops.getCell(row, TypologyImportConstants.COL_NOM_COMPLET_FR));
            if (!ops.columnInCsv(csvHeaders, TypologyImportConstants.COL_NOM_COMPLET_FR) || !StringUtils.hasText(labelFr)) {
                labelFr = code;
            }
            addLabel(payload, langLabel.getCode(), labelFr);
            if (ops.columnInCsv(csvHeaders, TypologyImportConstants.COL_DESCRIPTION_FR)) {
                addDescription(payload, langDesc.getCode(), ops.trimToNull(ops.getCell(row, TypologyImportConstants.COL_DESCRIPTION_FR)));
            }
        } else {
            if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_NOM_COMPLET_FR, row, false)) {
                addLabel(payload, langLabel.getCode(), ops.trimToNull(ops.getCell(row, TypologyImportConstants.COL_NOM_COMPLET_FR)));
            }
            if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_DESCRIPTION_FR, row, false)) {
                addDescription(payload, langDesc.getCode(), ops.trimToNull(ops.getCell(row, TypologyImportConstants.COL_DESCRIPTION_FR)));
            }
        }
    }

    private void collectLocalizedTexts(FieldOps ops, TypologyImportRowPayload payload, Map<String, String> row,
                                       Set<String> csvHeaders, boolean isCreate) {
        if (isCreate || ops.columnInCsv(csvHeaders, TypologyImportConstants.COL_NOM_COMPLET_EN)) {
            String labelEn = ops.trimToNull(ops.getCell(row, TypologyImportConstants.COL_NOM_COMPLET_EN));
            if (isCreate || StringUtils.hasText(labelEn)) {
                if (StringUtils.hasText(labelEn)) {
                    addLabel(payload, "en", labelEn);
                }
            }
        }
        if (isCreate || ops.columnInCsv(csvHeaders, TypologyImportConstants.COL_DESCRIPTION_EN)) {
            String descEn = ops.trimToNull(ops.getCell(row, TypologyImportConstants.COL_DESCRIPTION_EN));
            if (isCreate || StringUtils.hasText(descEn)) {
                if (StringUtils.hasText(descEn)) {
                    addDescription(payload, "en", descEn);
                }
            }
        }
    }

    private void collectMetadata(FieldOps ops, TypologyImportRowPayload payload, Map<String, String> row,
                                 Set<String> csvHeaders, boolean isCreate) {
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_COMMENTAIRE, row, isCreate)) {
            payload.patchMetadata("commentaire", ops.trimToNull(ops.getCell(row, TypologyImportConstants.COL_COMMENTAIRE)));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_DATATION_COMMENTAIRE, row, isCreate)) {
            payload.patchMetadata("commentaireDatation", ops.trimToNull(ops.getCell(row, TypologyImportConstants.COL_DATATION_COMMENTAIRE)));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_DATATION_TPQ, row, isCreate)) {
            payload.patchMetadata("tpq", ops.parseIntegerCell(ops.getCell(row, TypologyImportConstants.COL_DATATION_TPQ)));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_DATATION_TAQ, row, isCreate)) {
            payload.patchMetadata("taq", ops.parseIntegerCell(ops.getCell(row, TypologyImportConstants.COL_DATATION_TAQ)));
        }
        collectAppellationsUsuelles(ops, payload, row, csvHeaders, isCreate);
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_REFERENCES_TYPOLOGIE_SCIENTIFIQUE, row, isCreate)) {
            payload.patchMetadata("typologieScientifique", ops.trimToNull(ops.getCell(row, TypologyImportConstants.COL_REFERENCES_TYPOLOGIE_SCIENTIFIQUE)));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_REFERENCES_REFERENTIEL, row, isCreate)) {
            payload.patchMetadata("reference", ops.listToSemicolon(ops.getCell(row, TypologyImportConstants.COL_REFERENCES_REFERENTIEL), true));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_REFERENCES_AUTRESREFERENTIEL, row, isCreate)) {
            payload.patchMetadata("rereferenceBibliographique",
                    ops.listToSemicolon(ops.getCell(row, TypologyImportConstants.COL_REFERENCES_AUTRESREFERENTIEL), true));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_RELATIONS_ALIGNEMENTS_EXTERNE, row, isCreate)) {
            payload.patchMetadata("alignementExterne", ops.trimToNull(ops.getCell(row, TypologyImportConstants.COL_RELATIONS_ALIGNEMENTS_EXTERNE)));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_RELATIONS_ALIGNEMENTS_INTERNE, row, isCreate)) {
            payload.patchMetadata("interne", ops.trimToNull(ops.getCell(row, TypologyImportConstants.COL_RELATIONS_ALIGNEMENTS_INTERNE)));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_ATTESTATIONS_VALEUR, row, isCreate)) {
            payload.patchMetadata("attestations", ops.listToSemicolon(ops.getCell(row, TypologyImportConstants.COL_ATTESTATIONS_VALEUR), false));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_ATTESTATIONS_SITES_ARCHEOLOGIQUES, row, isCreate)) {
            payload.patchMetadata("sitesArcheologiques", ops.listToSemicolon(ops.getCell(row, TypologyImportConstants.COL_ATTESTATIONS_SITES_ARCHEOLOGIQUES), false));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_PRODUCTION_ATELIERS, row, isCreate)) {
            payload.patchMetadata("ateliers", ops.listToSemicolon(ops.getCell(row, TypologyImportConstants.COL_PRODUCTION_ATELIERS), false));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_ATTESTATIONS_CORPUS_LIE, row, isCreate)) {
            payload.patchMetadata("corpusLies", ops.corpusLinksToStorage(ops.getCell(row, TypologyImportConstants.COL_ATTESTATIONS_CORPUS_LIE)));
        }
    }

    private void collectImages(FieldOps ops, TypologyImportRowPayload payload, Map<String, String> row,
                               Set<String> csvHeaders, boolean isCreate, TypologyImportImageUrlCache imageUrlCache) {
        if (!ops.columnInCsv(csvHeaders, TypologyImportConstants.COL_ILLUSTRATIONS)) {
            return;
        }
        String raw = ops.getCell(row, TypologyImportConstants.COL_ILLUSTRATIONS);
        if (!isCreate && !StringUtils.hasText(raw)) {
            return;
        }
        payload.setReplaceImages(true);
        if (!StringUtils.hasText(raw)) {
            return;
        }
        String normalized = raw.replace("##", "||");
        for (String part : LIST_SPLIT.split(normalized)) {
            String token = part.trim();
            String legende = "";
            String url = token;
            if (token.contains(":")) {
                String[] pair = ops.splitPair(token);
                legende = pair[0];
                url = pair[1];
            }
            if (!StringUtils.hasText(url) || !imageUrlCache.isValidForImport(url)) {
                continue;
            }
            TypologyImportRowPayload.ImageEntry img = new TypologyImportRowPayload.ImageEntry();
            img.setUrl(url);
            img.setLegende(legende != null ? legende : "");
            payload.getImages().add(img);
        }
    }

    private void collectOpenTheso(FieldOps ops, TypologyImportRowPayload payload, Map<String, String> row,
                                  Set<String> csvHeaders, boolean isCreate) {
        if (ops.columnInCsv(csvHeaders, TypologyImportConstants.COL_DATATION_PERIODE)) {
            if (isCreate || StringUtils.hasText(ops.getCell(row, TypologyImportConstants.COL_DATATION_PERIODE))) {
                collectSingleOpenthesoSlot(ops, payload, row, TypologyImportConstants.COL_DATATION_PERIODE,
                        ReferenceOpenthesoEnum.PERIODE.name());
            }
        }
        collectOpenthesoList(ops, payload, row, csvHeaders, isCreate,
                TypologyImportConstants.COL_PRODUCTION_VALUE, ReferenceOpenthesoEnum.PRODUCTION.name());
    }

    private void collectTypologyDetails(FieldOps ops, TypologyImportRowPayload payload, Map<String, String> row,
                                        Set<String> csvHeaders, boolean isCreate,
                                        TypologyImportCollectionProfile collectionProfile) {
        if (collectionProfile == TypologyImportCollectionProfile.MONNAIE) {
            collectMonnaieDetails(ops, payload, row, csvHeaders, isCreate);
        } else if (collectionProfile == TypologyImportCollectionProfile.INSTRUMENTUM) {
            collectInstrumentumDetails(ops, payload, row, csvHeaders, isCreate);
        } else {
            collectCeramiqueDetails(ops, payload, row, csvHeaders, isCreate);
        }
    }

    private void collectCeramiqueDetails(FieldOps ops, TypologyImportRowPayload payload, Map<String, String> row,
                                         Set<String> csvHeaders, boolean isCreate) {
        boolean touchDecors = ops.shouldWriteField(csvHeaders, TypologyImportCeramiqueConstants.COL_DESCRIPTION_DECORS, row, isCreate);
        boolean touchMarques = ops.shouldWriteField(csvHeaders, TypologyImportCeramiqueConstants.COL_DESCRIPTION_MARQUES, row, isCreate);
        if (touchDecors || touchMarques) {
            Map<String, Object> patch = new HashMap<>();
            if (touchDecors) {
                patch.put("decors", ops.trimToNull(ops.getCell(row, TypologyImportCeramiqueConstants.COL_DESCRIPTION_DECORS)));
            }
            if (touchMarques) {
                patch.put("marques", ops.listToSemicolon(ops.getCell(row, TypologyImportCeramiqueConstants.COL_DESCRIPTION_MARQUES), false));
            }
            payload.setDescriptionDetailPatch(patch);
        }
        Map<String, TypologyImportRowPayload.OpenthesoEntry> cpSlots = new HashMap<>();
        if (ops.shouldWriteField(csvHeaders, TypologyImportCeramiqueConstants.COL_DESCRIPTION_FORM, row, isCreate)) {
            putOpenthesoSlotIfPresent(cpSlots, "forme",
                    openthesoFromCell(ops, row, TypologyImportCeramiqueConstants.COL_DESCRIPTION_FORM, "FORME"));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_CARACT_PHYS_METROLOGIE, row, isCreate)) {
            putOpenthesoSlotIfPresent(cpSlots, "metrologie",
                    openthesoFromCell(ops, row, TypologyImportConstants.COL_CARACT_PHYS_METROLOGIE, ReferenceOpenthesoEnum.METROLOGIE.name()));
        }
        if (!cpSlots.isEmpty()) {
            payload.setCaracteristiquePhysiqueSlots(cpSlots);
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_CARACT_PHYS_FABRICATION, row, isCreate)) {
            collectSingleOpenthesoSlot(ops, payload, row, TypologyImportConstants.COL_CARACT_PHYS_FABRICATION,
                    ReferenceOpenthesoEnum.FABRICATION_FACONNAGE.name());
        }
        boolean touchDesc = ops.shouldWriteField(csvHeaders, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_DESCRIPTION_PATE, row, isCreate);
        if (touchDesc) {
            Map<String, Object> patch = new HashMap<>();
            patch.put("description", ops.trimToNull(ops.getCell(row, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_DESCRIPTION_PATE)));
            payload.setDescriptionPatePatch(patch);
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_COULEUR_PATE, row, isCreate)) {
            collectSingleOpenthesoSlot(ops, payload, row, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_COULEUR_PATE,
                    ReferenceOpenthesoEnum.COULEUR_PATE.name());
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_NATURE_PATE, row, isCreate)) {
            collectSingleOpenthesoSlot(ops, payload, row, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_NATURE_PATE,
                    ReferenceOpenthesoEnum.NATURE_PATE.name());
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_INCLUSION, row, isCreate)) {
            collectSingleOpenthesoSlot(ops, payload, row, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_INCLUSION,
                    ReferenceOpenthesoEnum.INCLUSIONS.name());
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_CUISSON, row, isCreate)) {
            collectSingleOpenthesoSlot(ops, payload, row, TypologyImportCeramiqueConstants.COL_CARACT_PHYS_CUISSON,
                    ReferenceOpenthesoEnum.CUISSON_POST_CUISSON.name());
        }
        collectOpenthesoList(ops, payload, row, csvHeaders, isCreate,
                TypologyImportConstants.COL_PRODUCTION_AIRE_CIRCULATION, ReferenceOpenthesoEnum.AIRE_CIRCULATION.name());
        collectOpenthesoList(ops, payload, row, csvHeaders, isCreate,
                TypologyImportCeramiqueConstants.COL_DESCRIPTION_FONCTION, ReferenceOpenthesoEnum.FONCTION_USAGE.name());
    }

    private void collectInstrumentumDetails(FieldOps ops, TypologyImportRowPayload payload, Map<String, String> row,
                                            Set<String> csvHeaders, boolean isCreate) {
        boolean touchDecors = ops.shouldWriteField(csvHeaders, TypologyImportCeramiqueConstants.COL_DESCRIPTION_DECORS, row, isCreate);
        boolean touchMarques = ops.shouldWriteField(csvHeaders, TypologyImportCeramiqueConstants.COL_DESCRIPTION_MARQUES, row, isCreate);
        if (touchDecors || touchMarques) {
            Map<String, Object> patch = new HashMap<>();
            if (touchDecors) {
                patch.put("decors", ops.trimToNull(ops.getCell(row, TypologyImportCeramiqueConstants.COL_DESCRIPTION_DECORS)));
            }
            if (touchMarques) {
                patch.put("marques", ops.listToSemicolon(ops.getCell(row, TypologyImportCeramiqueConstants.COL_DESCRIPTION_MARQUES), false));
            }
            payload.setDescriptionDetailPatch(patch);
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportInstrumentumConstants.COL_DESCRIPTION_CATEGORIE_FONCTIONNELLE, row, isCreate)) {
            TypologyImportRowPayload.OpenthesoEntry categorieRef = openthesoFromCell(ops, row,
                    TypologyImportInstrumentumConstants.COL_DESCRIPTION_CATEGORIE_FONCTIONNELLE,
                    ReferenceOpenthesoEnum.CATEGORIE_FONCTIONNELLE.name());
            if (categorieRef != null) {
                payload.setCategorieFonctionnelleRef(categorieRef);
            }
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportInstrumentumConstants.COL_DESCRIPTION_RELATION_IMITATION, row, isCreate)) {
            TypologyImportRowPayload.OpenthesoEntry ref = openthesoFromCell(ops, row,
                    TypologyImportInstrumentumConstants.COL_DESCRIPTION_RELATION_IMITATION,
                    TypologyImportInstrumentumConstants.OPENTHESO_CODE_RELATION_IMITATION);
            payload.patchMetadata("relationImitation", ref != null ? ref.getValeur() : null);
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportInstrumentumConstants.COL_DESCRIPTION_DENOMINATION, row, isCreate)) {
            TypologyImportRowPayload.OpenthesoEntry ref = openthesoFromCell(ops, row,
                    TypologyImportInstrumentumConstants.COL_DESCRIPTION_DENOMINATION,
                    ReferenceOpenthesoEnum.DENOMINATION.name());
            payload.patchMetadata("denominationInstrumentum", ref != null ? ref.getValeur() : null);
        }
        Map<String, TypologyImportRowPayload.OpenthesoEntry> cpSlots = new HashMap<>();
        if (ops.shouldWriteField(csvHeaders, TypologyImportInstrumentumConstants.COL_CARACT_PHYS_MATERIAUX, row, isCreate)) {
            putOpenthesoSlotIfPresent(cpSlots, "materiaux",
                    openthesoFromCell(ops, row, TypologyImportInstrumentumConstants.COL_CARACT_PHYS_MATERIAUX, ReferenceOpenthesoEnum.MATERIAUX.name()));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportInstrumentumConstants.COL_CARACT_PHYS_FORME, row, isCreate)) {
            putOpenthesoSlotIfPresent(cpSlots, "forme",
                    openthesoFromCell(ops, row, TypologyImportInstrumentumConstants.COL_CARACT_PHYS_FORME, ReferenceOpenthesoEnum.FORME.name()));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportInstrumentumConstants.COL_CARACT_PHYS_DIMENSIONS, row, isCreate)) {
            putOpenthesoSlotIfPresent(cpSlots, "dimensions",
                    openthesoFromCell(ops, row, TypologyImportInstrumentumConstants.COL_CARACT_PHYS_DIMENSIONS, ReferenceOpenthesoEnum.DIMENSIONS.name()));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportInstrumentumConstants.COL_CARACT_PHYS_TECHNIQUE, row, isCreate)) {
            putOpenthesoSlotIfPresent(cpSlots, "technique",
                    openthesoFromCell(ops, row, TypologyImportInstrumentumConstants.COL_CARACT_PHYS_TECHNIQUE, ReferenceOpenthesoEnum.TECHNIQUE.name()));
        }
        if (!cpSlots.isEmpty()) {
            payload.setCaracteristiquePhysiqueSlots(cpSlots);
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_CARACT_PHYS_FABRICATION, row, isCreate)) {
            collectSingleOpenthesoSlot(ops, payload, row, TypologyImportConstants.COL_CARACT_PHYS_FABRICATION,
                    ReferenceOpenthesoEnum.FABRICATION_FACONNAGE.name());
        }
        collectOpenthesoList(ops, payload, row, csvHeaders, isCreate,
                TypologyImportConstants.COL_PRODUCTION_AIRE_CIRCULATION, ReferenceOpenthesoEnum.AIRE_CIRCULATION.name());
    }

    private void collectMonnaieDetails(FieldOps ops, TypologyImportRowPayload payload, Map<String, String> row,
                                       Set<String> csvHeaders, boolean isCreate) {
        boolean tDroit = ops.shouldWriteField(csvHeaders, TypologyImportMonnaieConstants.COL_DESCRIPTION_DROIT, row, isCreate);
        boolean tLegD = ops.shouldWriteField(csvHeaders, TypologyImportMonnaieConstants.COL_DESCRIPTION_LEGENDE_DROIT, row, isCreate);
        boolean tRev = ops.shouldWriteField(csvHeaders, TypologyImportMonnaieConstants.COL_DESCRIPTION_REVERS, row, isCreate);
        boolean tLegR = ops.shouldWriteField(csvHeaders, TypologyImportMonnaieConstants.COL_DESCRIPTION_LEGENDE_REVERS, row, isCreate);
        if (tDroit || tLegD || tRev || tLegR) {
            Map<String, Object> patch = new HashMap<>();
            if (tDroit) patch.put("droit", ops.trimToNull(ops.getCell(row, TypologyImportMonnaieConstants.COL_DESCRIPTION_DROIT)));
            if (tLegD) patch.put("legendeDroit", ops.trimToNull(ops.getCell(row, TypologyImportMonnaieConstants.COL_DESCRIPTION_LEGENDE_DROIT)));
            if (tRev) patch.put("revers", ops.trimToNull(ops.getCell(row, TypologyImportMonnaieConstants.COL_DESCRIPTION_REVERS)));
            if (tLegR) patch.put("legendeRevers", ops.trimToNull(ops.getCell(row, TypologyImportMonnaieConstants.COL_DESCRIPTION_LEGENDE_REVERS)));
            payload.setDescriptionMonnaiePatch(patch);
        }
        Map<String, TypologyImportRowPayload.OpenthesoEntry> cpmSlots = new HashMap<>();
        Map<String, Object> cpmPatch = new HashMap<>();
        if (ops.shouldWriteField(csvHeaders, TypologyImportMonnaieConstants.COL_CARACT_PHYS_MATERIAU, row, isCreate)) {
            putOpenthesoSlotIfPresent(cpmSlots, "materiaux",
                    openthesoFromCell(ops, row, TypologyImportMonnaieConstants.COL_CARACT_PHYS_MATERIAU, ReferenceOpenthesoEnum.MATERIAUX.name()));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportMonnaieConstants.COL_CARACT_PHYS_DENOMINATION, row, isCreate)) {
            putOpenthesoSlotIfPresent(cpmSlots, "denomination",
                    openthesoFromCell(ops, row, TypologyImportMonnaieConstants.COL_CARACT_PHYS_DENOMINATION, ReferenceOpenthesoEnum.DENOMINATION.name()));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportConstants.COL_CARACT_PHYS_METROLOGIE, row, isCreate)) {
            TypologyImportRowPayload.OpenthesoEntry ref = openthesoFromCell(ops, row, TypologyImportConstants.COL_CARACT_PHYS_METROLOGIE, ReferenceOpenthesoEnum.METROLOGIE.name());
            cpmPatch.put("metrologie", ref != null ? ref.getValeur() : null);
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportMonnaieConstants.COL_CARACT_PHYS_VALEUR, row, isCreate)) {
            putOpenthesoSlotIfPresent(cpmSlots, "valeur",
                    openthesoFromCell(ops, row, TypologyImportMonnaieConstants.COL_CARACT_PHYS_VALEUR, ReferenceOpenthesoEnum.VALEUR.name()));
        }
        if (ops.shouldWriteField(csvHeaders, TypologyImportMonnaieConstants.COL_CARACT_PHYS_TECHNIQUE, row, isCreate)) {
            putOpenthesoSlotIfPresent(cpmSlots, "technique",
                    openthesoFromCell(ops, row, TypologyImportMonnaieConstants.COL_CARACT_PHYS_TECHNIQUE, ReferenceOpenthesoEnum.TECHNIQUE.name()));
        }
        if (!cpmSlots.isEmpty()) {
            payload.setCaracteristiquePhysiqueMonnaieSlots(cpmSlots);
        }
        if (!cpmPatch.isEmpty()) {
            payload.setCaracteristiquePhysiqueMonnaiePatch(cpmPatch);
        }
        collectOpenthesoList(ops, payload, row, csvHeaders, isCreate,
                TypologyImportConstants.COL_PRODUCTION_AIRE_CIRCULATION, ReferenceOpenthesoEnum.AIRE_CIRCULATION.name());
    }

    private void collectScientificAuthors(FieldOps ops, TypologyImportRowPayload payload, Map<String, String> row,
                                          Set<String> csvHeaders, TypologyImportAuthorCache authorCache) {
        if (!ops.columnInCsvScientificAuthors(csvHeaders)) {
            return;
        }
        String raw = ops.trimToNull(ops.getAuthorImportRaw(row));
        if (raw == null) {
            return;
        }
        payload.setReplaceScientificAuthors(true);
        String normalized = raw.replace("##", "||");
        for (String token : LIST_SPLIT.split(normalized)) {
            ops.parseScientificAuthorToken(token).ifPresent(pn ->
                    payload.getScientificAuthorIds().add(
                            authorCache.resolve(pn.nom(), pn.prenom()).getId()));
        }
    }

    private void collectAppellationsUsuelles(FieldOps ops, TypologyImportRowPayload payload, Map<String, String> row,
                                               Set<String> csvHeaders, boolean isCreate) {
        collectOpenthesoList(ops, payload, row, csvHeaders, isCreate,
                TypologyImportConstants.COL_APPELLATION_USUELLE, ReferenceOpenthesoEnum.APPELLATION_USUELLE.name());
    }

    private void collectOpenthesoList(FieldOps ops, TypologyImportRowPayload payload, Map<String, String> row,
                                      Set<String> csvHeaders, boolean isCreate, String column, String code) {
        if (!ops.columnInCsv(csvHeaders, column)) {
            return;
        }
        String raw = ops.trimToNull(ops.getCell(row, column));
        if (!isCreate && raw == null) {
            return;
        }
        payload.replaceOpenthesoForCode(code);
        if (raw == null) {
            return;
        }
        String normalized = raw.replace("##", "||");
        for (String token : LIST_SPLIT.split(normalized)) {
            String t = token.trim();
            if (!StringUtils.hasText(t)) {
                continue;
            }
            String[] pair = ops.splitPair(t);
            String valeur = ops.limitVarcharColumn(ops.firstNonBlank(pair[0], pair[1]));
            if (!StringUtils.hasText(valeur)) {
                continue;
            }
            payload.addOpenthesoRef(code, valeur, StringUtils.hasText(pair[1]) ? ops.limitVarcharColumn(pair[1]) : null);
        }
    }

    private void collectSingleOpenthesoSlot(FieldOps ops, TypologyImportRowPayload payload, Map<String, String> row,
                                            String column, String code) {
        payload.replaceOpenthesoForCode(code);
        TypologyImportRowPayload.OpenthesoEntry entry = openthesoFromCell(ops, row, column, code);
        if (entry != null) {
            payload.addOpenthesoRef(entry.getCode(), entry.getValeur(), entry.getUrl());
        }
    }

    private static void putOpenthesoSlotIfPresent(Map<String, TypologyImportRowPayload.OpenthesoEntry> slots,
                                                  String slotKey,
                                                  TypologyImportRowPayload.OpenthesoEntry entry) {
        if (entry != null) {
            slots.put(slotKey, entry);
        }
    }

    private TypologyImportRowPayload.OpenthesoEntry openthesoFromCell(FieldOps ops, Map<String, String> row,
                                                                      String column, String code) {
        String raw = ops.trimToNull(ops.getCell(row, column));
        if (raw == null) {
            return null;
        }
        String[] pair = ops.parseLabelUrl(raw);
        String valeur = ops.limitVarcharColumn(ops.firstNonBlank(pair[0], pair[1]));
        if (!StringUtils.hasText(valeur)) {
            return null;
        }
        TypologyImportRowPayload.OpenthesoEntry entry = new TypologyImportRowPayload.OpenthesoEntry();
        entry.setCode(code);
        entry.setValeur(valeur);
        entry.setUrl(StringUtils.hasText(pair[1]) ? ops.limitVarcharColumn(pair[1]) : null);
        return entry;
    }

    private static void addLabel(TypologyImportRowPayload payload, String lang, String nom) {
        if (!StringUtils.hasText(nom)) {
            return;
        }
        TypologyImportRowPayload.LabelEntry label = new TypologyImportRowPayload.LabelEntry();
        label.setLang(lang);
        label.setNom(nom.trim());
        payload.getLabels().add(label);
    }

    private static void addDescription(TypologyImportRowPayload payload, String lang, String text) {
        if (!StringUtils.hasText(text)) {
            return;
        }
        TypologyImportRowPayload.DescriptionEntry desc = new TypologyImportRowPayload.DescriptionEntry();
        desc.setLang(lang);
        desc.setValeur(text.trim());
        payload.getDescriptions().add(desc);
    }
}
