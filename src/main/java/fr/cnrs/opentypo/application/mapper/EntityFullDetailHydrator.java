package fr.cnrs.opentypo.application.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import fr.cnrs.opentypo.domain.entity.AuteurScientifique;
import fr.cnrs.opentypo.domain.entity.CaracteristiquePhysique;
import fr.cnrs.opentypo.domain.entity.CaracteristiquePhysiqueMonnaie;
import fr.cnrs.opentypo.domain.entity.Commentaire;
import fr.cnrs.opentypo.domain.entity.Description;
import fr.cnrs.opentypo.domain.entity.DescriptionDetail;
import fr.cnrs.opentypo.domain.entity.DescriptionMonnaie;
import fr.cnrs.opentypo.domain.entity.DescriptionPate;
import fr.cnrs.opentypo.domain.entity.Entity;
import fr.cnrs.opentypo.domain.entity.EntityMetadata;
import fr.cnrs.opentypo.domain.entity.EntityType;
import fr.cnrs.opentypo.domain.entity.Image;
import fr.cnrs.opentypo.domain.entity.Label;
import fr.cnrs.opentypo.domain.entity.Langue;
import fr.cnrs.opentypo.domain.entity.ReferenceOpentheso;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Reconstruit un graphe {@link Entity} détaché à partir du JSON renvoyé par {@code fn_entity_full_detail}.
 */
@Component
public class EntityFullDetailHydrator {

    public Entity hydrate(JsonNode root) {
        if (root == null || root.isNull() || root.isMissingNode()) {
            return null;
        }
        Entity entity = new Entity();
        entity.setId(longVal(root, "id"));
        entity.setStatut(text(root, "statut"));
        entity.setIdArk(text(root, "idArk"));
        entity.setDisplayOrder(intVal(root, "displayOrder"));
        entity.setCreateDate(dateTime(root, "createDate"));
        entity.setCreateBy(text(root, "createBy"));
        entity.setEntityType(mapEntityType(root.get("entityType")));
        entity.setMetadata(mapMetadata(root.get("metadata"), entity));
        entity.setLabels(mapLabels(root.get("labels"), entity));
        entity.setDescriptions(mapDescriptions(root.get("descriptions"), entity));
        entity.setImages(mapImages(root.get("images"), entity));
        distributeReferences(entity, root.get("referencesOpentheso"));
        if (entity.getCategoriesFonctionnelles() == null || entity.getCategoriesFonctionnelles().isEmpty()) {
            ReferenceOpentheso legacyCat = mapReference(root.get("categorieFonctionnelle"), entity);
            if (legacyCat != null) {
                if (entity.getCategoriesFonctionnelles() == null) {
                    entity.setCategoriesFonctionnelles(new ArrayList<>());
                }
                if (legacyCat.getCode() == null || legacyCat.getCode().isBlank()) {
                    legacyCat.setCode("CATEGORIE_FONCTIONNELLE");
                }
                entity.getCategoriesFonctionnelles().add(legacyCat);
            }
        }
        entity.setDescriptionDetail(mapDescriptionDetail(root.get("descriptionDetail"), entity));
        entity.setDescriptionPate(mapDescriptionPate(root.get("descriptionPate"), entity));
        entity.setDescriptionMonnaie(mapDescriptionMonnaie(root.get("descriptionMonnaie"), entity));
        entity.setCaracteristiquePhysique(mapCaracteristiquePhysique(root.get("caracteristiquePhysique"), entity));
        entity.setCaracteristiquePhysiqueMonnaie(
                mapCaracteristiquePhysiqueMonnaie(root.get("caracteristiquePhysiqueMonnaie"), entity));
        entity.setAuteursScientifiques(mapAuteursScientifiques(root.get("auteursScientifiques")));
        entity.setCommentaires(mapCommentaires(root.get("commentaires"), entity));
        return entity;
    }

    /**
     * Carte catalogue légère (liste, fil d'Ariane) : pas de rubriques typologiques lourdes.
     */
    public Entity hydrateCatalogCard(JsonNode root) {
        if (root == null || root.isNull() || root.isMissingNode()) {
            return null;
        }
        Entity entity = new Entity();
        entity.setId(longVal(root, "id"));
        entity.setStatut(text(root, "statut"));
        entity.setDisplayOrder(intVal(root, "displayOrder"));
        entity.setRelationOrder(intVal(root, "relationOrder"));
        entity.setEntityType(mapEntityType(root.get("entityType")));
        entity.setMetadata(mapMetadata(root.get("metadata"), entity));
        entity.setLabels(mapLabels(root.get("labels"), entity));
        entity.setDescriptions(mapDescriptions(root.get("descriptions"), entity));
        entity.setImages(mapImages(root.get("images"), entity));
        return entity;
    }

    private static EntityType mapEntityType(JsonNode node) {
        if (isEmpty(node)) {
            return null;
        }
        EntityType type = new EntityType();
        type.setId(longVal(node, "id"));
        type.setCode(text(node, "code"));
        return type;
    }

    private static EntityMetadata mapMetadata(JsonNode node, Entity entity) {
        if (isEmpty(node)) {
            return null;
        }
        EntityMetadata metadata = new EntityMetadata();
        metadata.setId(longVal(node, "id"));
        metadata.setEntity(entity);
        metadata.setCode(text(node, "code"));
        metadata.setCommentaireDatation(text(node, "commentaireDatation"));
        metadata.setBibliographie(text(node, "bibliographie"));
        metadata.setZoteroItemKeys(text(node, "zoteroItemKeys"));
        metadata.setRereferenceBibliographique(text(node, "rereferenceBibliographique"));
        metadata.setAlignementExterne(text(node, "alignementExterne"));
        metadata.setReference(text(node, "reference"));
        metadata.setTypologieScientifique(text(node, "typologieScientifique"));
        metadata.setIdentifiantPerenne(text(node, "identifiantPerenne"));
        metadata.setAncienneVersion(text(node, "ancienneVersion"));
        metadata.setTpq(intVal(node, "tpq"));
        metadata.setTaq(intVal(node, "taq"));
        metadata.setRelationExterne(text(node, "relationExterne"));
        metadata.setRelationImitation(text(node, "relationImitation"));
        metadata.setDenominationInstrumentum(text(node, "denominationInstrumentum"));
        metadata.setAteliers(text(node, "ateliers"));
        metadata.setAttestations(text(node, "attestations"));
        metadata.setSitesArcheologiques(text(node, "sitesArcheologiques"));
        metadata.setCorpusExterne(text(node, "corpusExterne"));
        metadata.setCorpusLies(text(node, "corpusLies"));
        metadata.setCommentaire(text(node, "commentaire"));
        metadata.setInterne(text(node, "interne"));
        return metadata;
    }

    private static List<Label> mapLabels(JsonNode array, Entity entity) {
        List<Label> labels = new ArrayList<>();
        if (array == null || !array.isArray()) {
            return labels;
        }
        for (JsonNode item : array) {
            Label label = new Label();
            label.setId(longVal(item, "id"));
            label.setNom(text(item, "nom"));
            label.setEntity(entity);
            label.setLangue(mapLangue(item.get("langue")));
            labels.add(label);
        }
        return labels;
    }

    private static List<Description> mapDescriptions(JsonNode array, Entity entity) {
        List<Description> descriptions = new ArrayList<>();
        if (array == null || !array.isArray()) {
            return descriptions;
        }
        for (JsonNode item : array) {
            Description description = new Description();
            description.setId(longVal(item, "id"));
            description.setValeur(text(item, "valeur"));
            description.setEntity(entity);
            description.setLangue(mapLangue(item.get("langue")));
            descriptions.add(description);
        }
        return descriptions;
    }

    private static List<Image> mapImages(JsonNode array, Entity entity) {
        List<Image> images = new ArrayList<>();
        if (array == null || !array.isArray()) {
            return images;
        }
        for (JsonNode item : array) {
            Image image = new Image();
            image.setId(longVal(item, "id"));
            image.setUrl(text(item, "url"));
            image.setLegende(text(item, "legende"));
            image.setEntity(entity);
            images.add(image);
        }
        return images;
    }

    private static void distributeReferences(Entity entity, JsonNode array) {
        entity.setPeriodes(new ArrayList<>());
        entity.setProductions(new ArrayList<>());
        entity.setAiresCirculation(new ArrayList<>());
        entity.setAppellationsUsuelles(new ArrayList<>());
        entity.setFonctionsUsage(new ArrayList<>());
        entity.setFabricationsFaconnage(new ArrayList<>());
        entity.setCouleursPate(new ArrayList<>());
        entity.setNaturesPate(new ArrayList<>());
        entity.setInclusionsPate(new ArrayList<>());
        entity.setCuissonsPostCuisson(new ArrayList<>());
        if (array == null || !array.isArray()) {
            return;
        }
        for (JsonNode item : array) {
            ReferenceOpentheso ref = mapReference(item, entity);
            if (ref == null || ref.getCode() == null) {
                continue;
            }
            switch (ref.getCode()) {
                case "PERIODE" -> entity.getPeriodes().add(ref);
                case "PRODUCTION" -> entity.getProductions().add(ref);
                case "AIRE_CIRCULATION" -> entity.getAiresCirculation().add(ref);
                case "APPELLATION_USUELLE" -> entity.getAppellationsUsuelles().add(ref);
                case "FONCTION_USAGE" -> entity.getFonctionsUsage().add(ref);
                case "CATEGORIE_FONCTIONNELLE" -> entity.getCategoriesFonctionnelles().add(ref);
                case "FABRICATION_FACONNAGE" -> entity.getFabricationsFaconnage().add(ref);
                case "COULEUR_PATE" -> entity.getCouleursPate().add(ref);
                case "NATURE_PATE" -> entity.getNaturesPate().add(ref);
                case "INCLUSIONS" -> entity.getInclusionsPate().add(ref);
                case "CUISSON_POST_CUISSON" -> entity.getCuissonsPostCuisson().add(ref);
                default -> { }
            }
        }
    }

    private static DescriptionDetail mapDescriptionDetail(JsonNode node, Entity entity) {
        if (isEmpty(node)) {
            return null;
        }
        DescriptionDetail detail = new DescriptionDetail();
        detail.setId(longVal(node, "id"));
        detail.setDecors(text(node, "decors"));
        detail.setMarques(text(node, "marques"));
        detail.setMetrologie(text(node, "metrologie"));
        detail.setEntity(entity);
        return detail;
    }

    private static DescriptionPate mapDescriptionPate(JsonNode node, Entity entity) {
        if (isEmpty(node)) {
            return null;
        }
        DescriptionPate pate = new DescriptionPate();
        pate.setId(longVal(node, "id"));
        pate.setDescription(text(node, "description"));
        pate.setEntity(entity);
        return pate;
    }

    private static DescriptionMonnaie mapDescriptionMonnaie(JsonNode node, Entity entity) {
        if (isEmpty(node)) {
            return null;
        }
        DescriptionMonnaie monnaie = new DescriptionMonnaie();
        monnaie.setId(longVal(node, "id"));
        monnaie.setDroit(text(node, "droit"));
        monnaie.setLegendeDroit(text(node, "legendeDroit"));
        monnaie.setRevers(text(node, "revers"));
        monnaie.setLegendeRevers(text(node, "legendeRevers"));
        monnaie.setEntity(entity);
        return monnaie;
    }

    private static CaracteristiquePhysique mapCaracteristiquePhysique(JsonNode node, Entity entity) {
        if (isEmpty(node)) {
            return null;
        }
        CaracteristiquePhysique cp = new CaracteristiquePhysique();
        cp.setId(longVal(node, "id"));
        cp.setEntity(entity);
        cp.setMetrologie(mapReference(node.get("metrologie"), entity));
        cp.setMateriaux(mapReference(node.get("materiaux"), entity));
        cp.setForme(mapReference(node.get("forme"), entity));
        cp.setDimensions(mapReference(node.get("dimensions"), entity));
        cp.setTechnique(mapReference(node.get("technique"), entity));
        return cp;
    }

    private static CaracteristiquePhysiqueMonnaie mapCaracteristiquePhysiqueMonnaie(JsonNode node, Entity entity) {
        if (isEmpty(node)) {
            return null;
        }
        CaracteristiquePhysiqueMonnaie cpm = new CaracteristiquePhysiqueMonnaie();
        cpm.setId(longVal(node, "id"));
        cpm.setEntity(entity);
        cpm.setMetrologie(text(node, "metrologie"));
        cpm.setMateriaux(mapReference(node.get("materiaux"), entity));
        cpm.setDenomination(mapReference(node.get("denomination"), entity));
        cpm.setValeur(mapReference(node.get("valeur"), entity));
        cpm.setTechnique(mapReference(node.get("technique"), entity));
        return cpm;
    }

    private static List<AuteurScientifique> mapAuteursScientifiques(JsonNode array) {
        List<AuteurScientifique> authors = new ArrayList<>();
        if (array == null || !array.isArray()) {
            return authors;
        }
        for (JsonNode item : array) {
            AuteurScientifique author = new AuteurScientifique();
            author.setId(longVal(item, "id"));
            author.setNom(text(item, "nom"));
            author.setPrenom(text(item, "prenom"));
            author.setActive(boolVal(item, "active"));
            authors.add(author);
        }
        return authors;
    }

    private static List<Commentaire> mapCommentaires(JsonNode array, Entity entity) {
        List<Commentaire> commentaires = new ArrayList<>();
        if (array == null || !array.isArray()) {
            return commentaires;
        }
        for (JsonNode item : array) {
            Commentaire commentaire = new Commentaire();
            commentaire.setId(longVal(item, "id"));
            commentaire.setContenu(text(item, "contenu"));
            commentaire.setDateCreation(dateTime(item, "dateCreation"));
            commentaire.setEntity(entity);
            commentaires.add(commentaire);
        }
        return commentaires;
    }

    private static ReferenceOpentheso mapReference(JsonNode node, Entity entity) {
        if (isEmpty(node)) {
            return null;
        }
        ReferenceOpentheso ref = new ReferenceOpentheso();
        ref.setId(longVal(node, "id"));
        ref.setCode(text(node, "code"));
        ref.setValeur(text(node, "valeur"));
        ref.setUrl(text(node, "url"));
        ref.setConceptId(text(node, "conceptId"));
        ref.setThesaurusId(text(node, "thesaurusId"));
        ref.setCollectionId(text(node, "collectionId"));
        ref.setEntity(entity);
        return ref;
    }

    private static Langue mapLangue(JsonNode node) {
        if (isEmpty(node)) {
            return null;
        }
        Langue langue = new Langue();
        langue.setCode(text(node, "code"));
        langue.setNom(text(node, "nom"));
        return langue;
    }

    private static boolean isEmpty(JsonNode node) {
        return node == null || node.isNull() || node.isMissingNode();
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node != null ? node.get(field) : null;
        if (value == null || value.isNull()) {
            return null;
        }
        String text = value.asText(null);
        return text != null && !text.isBlank() ? text : null;
    }

    private static Long longVal(JsonNode node, String field) {
        JsonNode value = node != null ? node.get(field) : null;
        if (value == null || value.isNull()) {
            return null;
        }
        return value.asLong();
    }

    private static Integer intVal(JsonNode node, String field) {
        JsonNode value = node != null ? node.get(field) : null;
        if (value == null || value.isNull()) {
            return null;
        }
        return value.asInt();
    }

    private static Boolean boolVal(JsonNode node, String field) {
        JsonNode value = node != null ? node.get(field) : null;
        if (value == null || value.isNull()) {
            return null;
        }
        return value.asBoolean();
    }

    private static LocalDateTime dateTime(JsonNode node, String field) {
        JsonNode value = node != null ? node.get(field) : null;
        if (value == null || value.isNull()) {
            return null;
        }
        String raw = value.isTextual() ? value.asText() : value.toString();
        if (raw == null || raw.isBlank() || Objects.equals(raw, "null")) {
            return null;
        }
        raw = raw.replace("\"", "");
        if (raw.contains(".")) {
            raw = raw.substring(0, raw.indexOf('.'));
        }
        return LocalDateTime.parse(raw);
    }
}
