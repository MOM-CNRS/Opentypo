package fr.cnrs.opentypo.application.import_typology;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Données normalisées d'une ligne CSV, sérialisées en JSON pour {@code fn_typology_import_row}.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TypologyImportRowPayload {

    private Long parentId;
    private Long entityTypeId;
    private String targetCode;
    private Long existingEntityId;
    @JsonProperty("isCreate")
    private boolean isCreate;
    private boolean reparent;
    private String createBy;
    private Long userId;
    private String statut;
    private String collectionProfile;
    private Map<String, Object> metadataPatch = new HashMap<>();
    private List<LabelEntry> labels = new ArrayList<>();
    private List<DescriptionEntry> descriptions = new ArrayList<>();
    private Boolean replaceImages;
    private List<ImageEntry> images = new ArrayList<>();
    private Boolean replaceScientificAuthors;
    private List<Long> scientificAuthorIds = new ArrayList<>();
    private Set<String> replaceOpenthesoCodes = new HashSet<>();
    private List<OpenthesoEntry> openthesoRefs = new ArrayList<>();
    private OpenthesoEntry categorieFonctionnelleRef;
    private Map<String, Object> descriptionDetailPatch;
    private Map<String, Object> descriptionPatePatch;
    private Map<String, Object> descriptionMonnaiePatch;
    private Map<String, OpenthesoEntry> caracteristiquePhysiqueSlots;
    private Map<String, Object> caracteristiquePhysiqueMonnaiePatch;
    private Map<String, OpenthesoEntry> caracteristiquePhysiqueMonnaieSlots;

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
    public Long getEntityTypeId() { return entityTypeId; }
    public void setEntityTypeId(Long entityTypeId) { this.entityTypeId = entityTypeId; }
    public String getTargetCode() { return targetCode; }
    public void setTargetCode(String targetCode) { this.targetCode = targetCode; }
    public Long getExistingEntityId() { return existingEntityId; }
    public void setExistingEntityId(Long existingEntityId) { this.existingEntityId = existingEntityId; }
    public boolean isCreate() { return isCreate; }
    public void setCreate(boolean create) { isCreate = create; }
    public boolean isReparent() { return reparent; }
    public void setReparent(boolean reparent) { this.reparent = reparent; }
    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public String getCollectionProfile() { return collectionProfile; }
    public void setCollectionProfile(String collectionProfile) { this.collectionProfile = collectionProfile; }
    public Map<String, Object> getMetadataPatch() { return metadataPatch; }
    public List<LabelEntry> getLabels() { return labels; }
    public List<DescriptionEntry> getDescriptions() { return descriptions; }
    public Boolean getReplaceImages() { return replaceImages; }
    public void setReplaceImages(Boolean replaceImages) { this.replaceImages = replaceImages; }
    public List<ImageEntry> getImages() { return images; }
    public Boolean getReplaceScientificAuthors() { return replaceScientificAuthors; }
    public void setReplaceScientificAuthors(Boolean replaceScientificAuthors) { this.replaceScientificAuthors = replaceScientificAuthors; }
    public List<Long> getScientificAuthorIds() { return scientificAuthorIds; }
    public Set<String> getReplaceOpenthesoCodes() { return replaceOpenthesoCodes; }
    public List<OpenthesoEntry> getOpenthesoRefs() { return openthesoRefs; }
    public OpenthesoEntry getCategorieFonctionnelleRef() { return categorieFonctionnelleRef; }
    public void setCategorieFonctionnelleRef(OpenthesoEntry categorieFonctionnelleRef) { this.categorieFonctionnelleRef = categorieFonctionnelleRef; }
    public Map<String, Object> getDescriptionDetailPatch() { return descriptionDetailPatch; }
    public void setDescriptionDetailPatch(Map<String, Object> descriptionDetailPatch) { this.descriptionDetailPatch = descriptionDetailPatch; }
    public Map<String, Object> getDescriptionPatePatch() { return descriptionPatePatch; }
    public void setDescriptionPatePatch(Map<String, Object> descriptionPatePatch) { this.descriptionPatePatch = descriptionPatePatch; }
    public Map<String, Object> getDescriptionMonnaiePatch() { return descriptionMonnaiePatch; }
    public void setDescriptionMonnaiePatch(Map<String, Object> descriptionMonnaiePatch) { this.descriptionMonnaiePatch = descriptionMonnaiePatch; }
    public Map<String, OpenthesoEntry> getCaracteristiquePhysiqueSlots() { return caracteristiquePhysiqueSlots; }
    public void setCaracteristiquePhysiqueSlots(Map<String, OpenthesoEntry> caracteristiquePhysiqueSlots) { this.caracteristiquePhysiqueSlots = caracteristiquePhysiqueSlots; }
    public Map<String, Object> getCaracteristiquePhysiqueMonnaiePatch() { return caracteristiquePhysiqueMonnaiePatch; }
    public void setCaracteristiquePhysiqueMonnaiePatch(Map<String, Object> caracteristiquePhysiqueMonnaiePatch) { this.caracteristiquePhysiqueMonnaiePatch = caracteristiquePhysiqueMonnaiePatch; }
    public Map<String, OpenthesoEntry> getCaracteristiquePhysiqueMonnaieSlots() { return caracteristiquePhysiqueMonnaieSlots; }
    public void setCaracteristiquePhysiqueMonnaieSlots(Map<String, OpenthesoEntry> caracteristiquePhysiqueMonnaieSlots) { this.caracteristiquePhysiqueMonnaieSlots = caracteristiquePhysiqueMonnaieSlots; }

    public void patchMetadata(String key, Object value) {
        if (value != null) {
            metadataPatch.put(key, value);
        }
    }

    public void replaceOpenthesoForCode(String code) {
        replaceOpenthesoCodes.add(code);
    }

    public void addOpenthesoRef(String code, String valeur, String url) {
        if (!org.springframework.util.StringUtils.hasText(code)) {
            return;
        }
        if (valeur == null && url == null) {
            return;
        }
        OpenthesoEntry entry = new OpenthesoEntry();
        entry.setCode(code);
        entry.setValeur(valeur);
        entry.setUrl(url);
        openthesoRefs.add(entry);
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class LabelEntry {
        private String lang;
        private String nom;

        public String getLang() { return lang; }
        public void setLang(String lang) { this.lang = lang; }
        public String getNom() { return nom; }
        public void setNom(String nom) { this.nom = nom; }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DescriptionEntry {
        private String lang;
        private String valeur;

        public String getLang() { return lang; }
        public void setLang(String lang) { this.lang = lang; }
        public String getValeur() { return valeur; }
        public void setValeur(String valeur) { this.valeur = valeur; }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ImageEntry {
        private String url;
        private String legende;

        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
        public String getLegende() { return legende; }
        public void setLegende(String legende) { this.legende = legende; }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class OpenthesoEntry {
        private String code;
        private String valeur;
        private String url;

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getValeur() { return valeur; }
        public void setValeur(String valeur) { this.valeur = valeur; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
    }
}
