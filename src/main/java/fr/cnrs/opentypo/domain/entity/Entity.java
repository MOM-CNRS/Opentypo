package fr.cnrs.opentypo.domain.entity;

import fr.cnrs.opentypo.common.constant.EntityConstants;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;
import org.hibernate.envers.RelationTargetAuditMode;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Entité centrale représentant tous les types d'entités (Référentiel, Catégorie, Groupe, Série, Type)
 */
@jakarta.persistence.Entity
@Table(name = "entity")
@Audited
@Getter
@Setter
@NoArgsConstructor
public class Entity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "statut", length = EntityConstants.VARCHAR_COLUMN_MAX_LENGTH)
    private String statut;

    @Column(name = "id_ark", length = EntityConstants.VARCHAR_COLUMN_MAX_LENGTH)
    private String idArk;

    /**
     * Ordre d'affichage personnalisé (ex. collections sur la page d'accueil).
     * NULL = tri par défaut (alphabétique).
     */
    @Column(name = "display_order")
    private Integer displayOrder;

    /**
     * Ordre parent-enfant ({@code entity_relation.display_order}), hydraté depuis les cartes catalogue SQL.
     */
    @jakarta.persistence.Transient
    private Integer relationOrder;

    // Relation OneToOne avec EntityMetadata (mappedBy côté EntityMetadata)
    // Exclure les getters/setters automatiques car on utilise des méthodes personnalisées
    @OneToOne(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private EntityMetadata metadata;

    // Relations avec EntityType
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entity_type_id", nullable = false)
    private EntityType entityType;

    // Relations avec Image (OneToMany : plusieurs images par entité)
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Image> images = new ArrayList<>();

    /**
     * Retourne la première image (image principale).
     */
    public Image getImage() {
        return (images != null && !images.isEmpty()) ? images.get(0) : null;
    }

    /**
     * Retourne l'URL de l'image principale (première image). Compatibilité avec les vues.
     */
    public String getImagePrincipaleUrl() {
        Image img = getImage();
        return img != null ? img.getUrl() : null;
    }

    // Relations auto-référencées
    @SQLRestriction("code = 'PERIODE'")
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReferenceOpentheso> periodes = new ArrayList<>();

    @SQLRestriction("code = 'PRODUCTION'")
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReferenceOpentheso> productions = new ArrayList<>();

    @SQLRestriction("code = 'AIRE_CIRCULATION'")
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReferenceOpentheso> airesCirculation = new ArrayList<>();

    @SQLRestriction("code = 'APPELLATION_USUELLE'")
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReferenceOpentheso> appellationsUsuelles = new ArrayList<>();

    @SQLRestriction("code = 'FONCTION_USAGE'")
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReferenceOpentheso> fonctionsUsage = new ArrayList<>();

    @SQLRestriction("code = 'FABRICATION_FACONNAGE'")
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReferenceOpentheso> fabricationsFaconnage = new ArrayList<>();

    @SQLRestriction("code = 'COULEUR_PATE'")
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReferenceOpentheso> couleursPate = new ArrayList<>();

    @SQLRestriction("code = 'NATURE_PATE'")
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReferenceOpentheso> naturesPate = new ArrayList<>();

    @SQLRestriction("code = 'INCLUSIONS'")
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReferenceOpentheso> inclusionsPate = new ArrayList<>();

    @SQLRestriction("code = 'CUISSON_POST_CUISSON'")
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReferenceOpentheso> cuissonsPostCuisson = new ArrayList<>();

    @SQLRestriction("code = 'CATEGORIE_FONCTIONNELLE'")
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReferenceOpentheso> categoriesFonctionnelles = new ArrayList<>();

    /**
     * Ancienne FK mono-valeur ({@code entity.categorie_fonctionnelle}), conservée pour la colonne en base.
     * Préférer {@link #categoriesFonctionnelles} ; {@link #getCategorieFonctionnelle()} renvoie le premier élément.
     */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categorie_fonctionnelle")
    private ReferenceOpentheso categorieFonctionnelle;

    // Relations avec DescriptionDetail
    @OneToOne(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private DescriptionDetail descriptionDetail;

    // Relations avec CaracteristiquePhysique
    @OneToOne(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private CaracteristiquePhysique caracteristiquePhysique;

    // Relations avec DescriptionPate
    @OneToOne(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private DescriptionPate descriptionPate;

    // Relations avec DescriptionMonnaie (collection MONNAIE)
    @OneToOne(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private DescriptionMonnaie descriptionMonnaie;

    // Relations avec CaracteristiquePhysiqueMonnaie (collection MONNAIE)
    @OneToOne(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private CaracteristiquePhysiqueMonnaie caracteristiquePhysiqueMonnaie;

    // Relations avec EntityRelation (parent)
    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EntityRelation> parentRelations = new ArrayList<>();

    // Relations avec EntityRelation (child)
    @OneToMany(mappedBy = "child", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EntityRelation> childRelations = new ArrayList<>();

    // Relations avec Description
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Description> descriptions = new ArrayList<>();

    // Relations avec Label (BatchSize évite N+1 lors du chargement en masse pour l'arbre)
    @BatchSize(size = 50)
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Label> labels = new ArrayList<>();

    // Relations avec UserPermission
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<UserPermission> userPermissions = new ArrayList<>();

    // Relations avec Commentaire (un ou plusieurs commentaires par entité)
    @NotAudited
    @OneToMany(mappedBy = "entity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Commentaire> commentaires = new ArrayList<>();

    // Relations avec Auteur (Many-to-Many avec Utilisateur)
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "auteur",
        joinColumns = @JoinColumn(name = "entity_id"),
        inverseJoinColumns = @JoinColumn(name = "user_id")
    )
    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    private List<Utilisateur> auteurs = new ArrayList<>();

    // Relations avec AuteurScientifique (rattachement de un ou plusieurs auteurs scientifiques)
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "entity_auteur_scientifique",
            joinColumns = @JoinColumn(name = "entity_id"),
            inverseJoinColumns = @JoinColumn(name = "auteur_scientifique_id")
    )
    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    private List<AuteurScientifique> auteursScientifiques = new ArrayList<>();

    // Audit fields
    @CreatedDate
    @Column(name = "create_date", nullable = false, updatable = false)
    private LocalDateTime createDate;

    @CreatedBy
    @Column(name = "create_by", length = EntityConstants.VARCHAR_COLUMN_MAX_LENGTH, updatable = false)
    private String createBy;

    // ============================================
    // Méthodes personnalisées pour les métadonnées
    // ============================================

    /**
     * Obtient les métadonnées de l'entité
     */
    public EntityMetadata getMetadata() {
        return metadata;
    }

    /**
     * Définit les métadonnées de l'entité
     */
    public void setMetadata(EntityMetadata metadata) {
        this.metadata = metadata;
        if (metadata != null && metadata.getEntity() != this) {
            metadata.setEntity(this);
        }
    }

    /**
     * Obtient le nom de l'entité depuis les labels selon la langue
     * @param langueCode Code de la langue (ex: "fr", "en"). Si null, retourne le premier label disponible
     * @return Le nom de l'entité dans la langue demandée, ou le premier label disponible, ou null
     */
    public String getNom(String langueCode) {
        if (labels == null || labels.isEmpty()) {
            return null;
        }
        
        if (langueCode != null) {
            return labels.stream()
                .filter(label -> label.getLangue() != null && langueCode.equals(label.getLangue().getCode()))
                .map(Label::getNom)
                .findFirst()
                .orElse(null);
        }
        
        // Si aucune langue spécifiée, retourner le premier label disponible
        return labels.stream()
            .map(Label::getNom)
            .findFirst()
            .orElse(null);
    }

    /**
     * Obtient le nom de l'entité (premier label disponible)
     * Méthode de compatibilité pour le code existant
     * @return Le nom de l'entité ou null
     */
    public String getNom() {
        return getNom(null);
    }

    /**
     * Obtient le code de l'entité depuis les métadonnées
     * @return Le code de l'entité ou null
     */
    public String getCode() {
        return metadata != null ? metadata.getCode() : null;
    }

    /**
     * Définit le code de l'entité dans les métadonnées
     * Crée les métadonnées si elles n'existent pas
     */
    public void setCode(String code) {
        ensureMetadata();
        metadata.setCode(code);
    }

    /**
     * Obtient le commentaire depuis les métadonnées (champ entity_metadata.commentaire).
     * Visible dans les formulaires groupe, catégorie, série, type.
     */
    public String getMetadataCommentaire() {
        return metadata != null ? metadata.getCommentaire() : null;
    }

    /**
     * Définit le commentaire dans les métadonnées.
     */
    public void setMetadataCommentaire(String commentaire) {
        ensureMetadata();
        metadata.setCommentaire(commentaire);
    }

    /**
     * Obtient le contenu du premier commentaire (compatibilité avec l'ancien champ unique).
     * Pour accéder à tous les commentaires, utiliser {@link #getCommentaires()}.
     */
    public String getCommentaire() {
        if (commentaires != null && !commentaires.isEmpty()) {
            return commentaires.get(0).getContenu();
        }
        return null;
    }

    /**
     * Définit le commentaire (compatibilité). Remplace tous les commentaires par un seul.
     * Pour ajouter un commentaire avec auteur, utiliser {@link #addCommentaire(String, Utilisateur)}.
     */
    public void setCommentaire(String commentaire) {
        if (commentaires == null) {
            commentaires = new ArrayList<>();
        }
        commentaires.clear();
        if (commentaire != null && !commentaire.isBlank()) {
            Commentaire c = new Commentaire();
            c.setEntity(this);
            c.setContenu(commentaire.trim());
            c.setDateCreation(LocalDateTime.now());
            commentaires.add(c);
        }
    }

    /**
     * Ajoute un commentaire créé par un utilisateur.
     */
    public void addCommentaire(String contenu, Utilisateur utilisateur) {
        if (contenu == null || contenu.isBlank()) {
            return;
        }
        if (commentaires == null) {
            commentaires = new ArrayList<>();
        }
        Commentaire c = new Commentaire();
        c.setEntity(this);
        c.setContenu(contenu.trim());
        c.setUtilisateur(utilisateur);
        c.setDateCreation(LocalDateTime.now());
        commentaires.add(c);
    }

    /**
     * Définit le commentaire dans les métadonnées
     */
    public void setCommentaireDatation(String commentaireDatation) {
        ensureMetadata();
        metadata.setCommentaireDatation(commentaireDatation);
    }

    /**
     * Définit le commentaire dans les métadonnées
     */
    public String getCommentaireDatation() {
        return metadata != null ? metadata.getCommentaireDatation() : null;
    }

    /**
     * Obtient la bibliographie depuis les métadonnées
     */
    public String getBibliographie() {
        return metadata != null ? metadata.getBibliographie() : null;
    }

    /**
     * Définit la bibliographie dans les métadonnées
     */
    public void setBibliographie(String bibliographie) {
        ensureMetadata();
        metadata.setBibliographie(bibliographie);
    }

    public String getZoteroItemKeys() {
        return metadata != null ? metadata.getZoteroItemKeys() : null;
    }

    public void setZoteroItemKeys(String zoteroItemKeysJson) {
        ensureMetadata();
        metadata.setZoteroItemKeys(zoteroItemKeysJson);
    }

    /**
     * Libellés d'appellation usuelle (références OpenTheso ou texte libre), concaténés pour API / export.
     */
    public String getAppellation() {
        if (appellationsUsuelles == null || appellationsUsuelles.isEmpty()) {
            return null;
        }
        return appellationsUsuelles.stream()
                .map(ReferenceOpentheso::getValeur)
                .filter(v -> v != null && !v.isBlank())
                .collect(Collectors.joining("; "));
    }

    /**
     * Définit une appellation unique (API / import simple) ; remplace toute la liste en mémoire.
     */
    public void setAppellation(String appellation) {
        if (appellationsUsuelles == null) {
            appellationsUsuelles = new ArrayList<>();
        }
        appellationsUsuelles.clear();
        if (appellation == null || appellation.isBlank()) {
            return;
        }
        appellationsUsuelles.add(ReferenceOpentheso.builder()
                .code("APPELLATION_USUELLE")
                .valeur(appellation.trim())
                .entity(this)
                .build());
    }

    /**
     * Obtient la référence bibliographique depuis les métadonnées
     */
    public String getReferenceBibliographique() {
        return metadata != null ? metadata.getRereferenceBibliographique() : null;
    }

    /**
     * Définit la référence bibliographique dans les métadonnées
     */
    public void setReferenceBibliographique(String rereferenceBibliographique) {
        ensureMetadata();
        metadata.setRereferenceBibliographique(rereferenceBibliographique);
    }

    /**
     * Obtient l'alignement externe depuis les métadonnées
     */
    public String getAlignementExterne() {
        return metadata != null ? metadata.getAlignementExterne() : null;
    }

    /**
     * Définit l'alignement externe dans les métadonnées
     */
    public void setAlignementExterne(String alignementExterne) {
        ensureMetadata();
        metadata.setAlignementExterne(alignementExterne);
    }

    /**
     * Obtient la référence depuis les métadonnées
     */
    public String getReference() {
        return metadata != null ? metadata.getReference() : null;
    }

    /**
     * Définit la référence dans les métadonnées
     */
    public void setReference(String reference) {
        ensureMetadata();
        metadata.setReference(reference);
    }

    /**
     * Obtient la typologie scientifique depuis les métadonnées
     */
    public String getTypologieScientifique() {
        return metadata != null ? metadata.getTypologieScientifique() : null;
    }

    /**
     * Définit la typologie scientifique dans les métadonnées
     */
    public void setTypologieScientifique(String typologieScientifique) {
        ensureMetadata();
        metadata.setTypologieScientifique(typologieScientifique);
    }

    /**
     * Obtient l'identifiant pérenne depuis les métadonnées
     */
    public String getIdentifiantPerenne() {
        return metadata != null ? metadata.getIdentifiantPerenne() : null;
    }

    /**
     * Définit l'identifiant pérenne dans les métadonnées
     */
    public void setIdentifiantPerenne(String identifiantPerenne) {
        ensureMetadata();
        metadata.setIdentifiantPerenne(identifiantPerenne);
    }

    /**
     * Obtient l'ancienne version depuis les métadonnées
     */
    public String getAncienneVersion() {
        return metadata != null ? metadata.getAncienneVersion() : null;
    }

    /**
     * Définit l'ancienne version dans les métadonnées
     */
    public void setAncienneVersion(String ancienneVersion) {
        ensureMetadata();
        metadata.setAncienneVersion(ancienneVersion);
    }

    /**
     * Obtient l'alignement interne depuis les métadonnées
     */
    public String getInterne() {
        return metadata != null ? metadata.getInterne() : null;
    }

    /**
     * Définit l'alignement interne dans les métadonnées
     */
    public void setInterne(String interne) {
        ensureMetadata();
        metadata.setInterne(interne);
    }

    /**
     * Obtient TPQ depuis les métadonnées
     */
    public Integer getTpq() {
        return metadata != null ? metadata.getTpq() : null;
    }

    /**
     * Définit TPQ dans les métadonnées
     */
    public void setTpq(Integer tpq) {
        ensureMetadata();
        metadata.setTpq(tpq);
    }

    /**
     * Obtient TAQ depuis les métadonnées
     */
    public Integer getTaq() {
        return metadata != null ? metadata.getTaq() : null;
    }

    /**
     * Définit TAQ dans les métadonnées
     */
    public void setTaq(Integer taq) {
        ensureMetadata();
        metadata.setTaq(taq);
    }

    /**
     * Obtient la relation externe depuis les métadonnées
     */
    public String getRelationExterne() {
        return metadata != null ? metadata.getRelationExterne() : null;
    }

    /**
     * Définit la relation externe dans les métadonnées
     */
    public void setRelationExterne(String relationExterne) {
        ensureMetadata();
        metadata.setRelationExterne(relationExterne);
    }

    /**
     * Obtient la relation d'imitation depuis les métadonnées
     */
    public String getRelationImitation() {
        return metadata != null ? metadata.getRelationImitation() : null;
    }

    /**
     * Définit la relation d'imitation dans les métadonnées
     */
    public void setRelationImitation(String relationImitation) {
        ensureMetadata();
        metadata.setRelationImitation(relationImitation);
    }

    public String getCorpusLies() {
        return metadata != null ? metadata.getCorpusLies() : null;
    }

    public void setCorpusLies(String corpusLies) {
        ensureMetadata();
        metadata.setCorpusLies(corpusLies);
    }

    public String getCorpusExterne() {
        return metadata != null ? metadata.getCorpusExterne() : null;
    }

    public void setCorpusExterne(String corpusExterne) {
        ensureMetadata();
        metadata.setCorpusExterne(corpusExterne);
    }

    /**
     * Obtient la dénomination (Instrumentum) depuis les métadonnées
     */
    public String getDenominationInstrumentum() {
        return metadata != null ? metadata.getDenominationInstrumentum() : null;
    }

    /**
     * Définit la dénomination (Instrumentum) dans les métadonnées
     */
    public void setDenominationInstrumentum(String denominationInstrumentum) {
        ensureMetadata();
        metadata.setDenominationInstrumentum(denominationInstrumentum);
    }

    /**
     * Obtient les ateliers depuis les métadonnées
     */
    public String getAteliers() {
        return metadata != null ? metadata.getAteliers() : null;
    }

    /**
     * Définit les ateliers dans les métadonnées
     */
    public void setAteliers(String ateliers) {
        ensureMetadata();
        metadata.setAteliers(ateliers);
    }

    /**
     * Obtient les attestations depuis les métadonnées
     */
    public String getAttestations() {
        return metadata != null ? metadata.getAttestations() : null;
    }

    /**
     * Définit les attestations dans les métadonnées
     */
    public void setAttestations(String attestations) {
        ensureMetadata();
        metadata.setAttestations(attestations);
    }

    /**
     * Obtient les attestations depuis les métadonnées
     */
    public String getReferences() {
        return metadata != null ? metadata.getReference() : null;
    }

    /**
     * Définit les attestations dans les métadonnées
     */
    public void setReferences(String references) {
        ensureMetadata();
        metadata.setReference(references);
    }

    /**
     * Obtient les sites archéologiques depuis les métadonnées
     */
    public String getSitesArcheologiques() {
        return metadata != null ? metadata.getSitesArcheologiques() : null;
    }

    /**
     * Définit les sites archéologiques dans les métadonnées
     */
    public void setSitesArcheologiques(String sitesArcheologiques) {
        ensureMetadata();
        metadata.setSitesArcheologiques(sitesArcheologiques);
    }

    /** Première période (compatibilité avec l’ancien champ unique). */
    public ReferenceOpentheso getPeriode() {
        return (periodes == null || periodes.isEmpty()) ? null : periodes.get(0);
    }

    /** Remplace toute la liste par une seule période (import, dialogues, compatibilité). */
    public void setPeriode(ReferenceOpentheso periode) {
        if (this.periodes == null) {
            this.periodes = new ArrayList<>();
        }
        this.periodes.clear();
        if (periode != null) {
            periode.setEntity(this);
            this.periodes.add(periode);
        }
    }

    /** Première catégorie fonctionnelle (compat mono-valeur / validation). */
    public ReferenceOpentheso getCategorieFonctionnelle() {
        if (categoriesFonctionnelles != null && !categoriesFonctionnelles.isEmpty()) {
            return categoriesFonctionnelles.get(0);
        }
        return categorieFonctionnelle;
    }

    public void setCategorieFonctionnelle(ReferenceOpentheso ref) {
        if (this.categoriesFonctionnelles == null) {
            this.categoriesFonctionnelles = new ArrayList<>();
        }
        this.categoriesFonctionnelles.clear();
        this.categorieFonctionnelle = null;
        if (ref != null) {
            ref.setEntity(this);
            if (ref.getCode() == null || ref.getCode().isBlank()) {
                ref.setCode("CATEGORIE_FONCTIONNELLE");
            }
            this.categoriesFonctionnelles.add(ref);
        }
    }

    /** Première fonction / usage (anciennement description_detail.fonction_id). */
    public ReferenceOpentheso getFonction() {
        return (fonctionsUsage == null || fonctionsUsage.isEmpty()) ? null : fonctionsUsage.get(0);
    }

    public void setFonction(ReferenceOpentheso fonction) {
        if (this.fonctionsUsage == null) {
            this.fonctionsUsage = new ArrayList<>();
        }
        this.fonctionsUsage.clear();
        if (fonction != null) {
            fonction.setEntity(this);
            this.fonctionsUsage.add(fonction);
        }
    }

    /** Première fabrication / façonnage (anciennement caracteristique_physique.fabrication_id). */
    public ReferenceOpentheso getFabricationFaconnage() {
        return (fabricationsFaconnage == null || fabricationsFaconnage.isEmpty()) ? null : fabricationsFaconnage.get(0);
    }

    public void setFabricationFaconnage(ReferenceOpentheso ref) {
        if (this.fabricationsFaconnage == null) {
            this.fabricationsFaconnage = new ArrayList<>();
        }
        this.fabricationsFaconnage.clear();
        if (ref != null) {
            ref.setEntity(this);
            this.fabricationsFaconnage.add(ref);
        }
    }

    public ReferenceOpentheso getCouleurPate() {
        return (couleursPate == null || couleursPate.isEmpty()) ? null : couleursPate.get(0);
    }

    public void setCouleurPate(ReferenceOpentheso ref) {
        if (this.couleursPate == null) {
            this.couleursPate = new ArrayList<>();
        }
        this.couleursPate.clear();
        if (ref != null) {
            ref.setEntity(this);
            this.couleursPate.add(ref);
        }
    }

    public ReferenceOpentheso getNaturePate() {
        return (naturesPate == null || naturesPate.isEmpty()) ? null : naturesPate.get(0);
    }

    public void setNaturePate(ReferenceOpentheso ref) {
        if (this.naturesPate == null) {
            this.naturesPate = new ArrayList<>();
        }
        this.naturesPate.clear();
        if (ref != null) {
            ref.setEntity(this);
            this.naturesPate.add(ref);
        }
    }

    public ReferenceOpentheso getInclusionPate() {
        return (inclusionsPate == null || inclusionsPate.isEmpty()) ? null : inclusionsPate.get(0);
    }

    public void setInclusionPate(ReferenceOpentheso ref) {
        if (this.inclusionsPate == null) {
            this.inclusionsPate = new ArrayList<>();
        }
        this.inclusionsPate.clear();
        if (ref != null) {
            ref.setEntity(this);
            this.inclusionsPate.add(ref);
        }
    }

    public ReferenceOpentheso getCuissonPostCuissonRef() {
        return (cuissonsPostCuisson == null || cuissonsPostCuisson.isEmpty()) ? null : cuissonsPostCuisson.get(0);
    }

    public void setCuissonPostCuissonRef(ReferenceOpentheso ref) {
        if (this.cuissonsPostCuisson == null) {
            this.cuissonsPostCuisson = new ArrayList<>();
        }
        this.cuissonsPostCuisson.clear();
        if (ref != null) {
            ref.setEntity(this);
            this.cuissonsPostCuisson.add(ref);
        }
    }

    /** Première aire de production (compatibilité avec l’ancien champ unique). */
    public ReferenceOpentheso getProduction() {
        return (productions == null || productions.isEmpty()) ? null : productions.get(0);
    }

    /** Remplace toute la liste par une seule production (import, dialogues, compatibilité). */
    public void setProduction(ReferenceOpentheso production) {
        if (this.productions == null) {
            this.productions = new ArrayList<>();
        }
        this.productions.clear();
        if (production != null) {
            production.setEntity(this);
            this.productions.add(production);
        }
    }

    /**
     * S'assure que les métadonnées existent, les crée si nécessaire
     */
    private void ensureMetadata() {
        if (metadata == null) {
            metadata = new EntityMetadata();
            metadata.setEntity(this);
        }
    }
}
