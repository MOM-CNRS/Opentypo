package fr.cnrs.opentypo.application.import_typology;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Colonnes CSV communes aux profils Ceramique, Monnaie et Instrumentum.
 * Les colonnes specifiques sont portees par des classes dediees par profil.
 */
public final class TypologyImportConstants {

    private TypologyImportConstants() {
    }

    /** Séparateur pour listes multi-valeurs (images, alignements texte, etc.). */
    public static final String LIST_SEPARATOR = "\\|\\|";

    public static final String COL_CODE_CATEGORIE = "code_categorie";
    public static final String COL_CODE_GROUPE = "code_groupe";
    public static final String COL_CODE_SERIE = "code_serie";
    public static final String COL_CODE_TYPE = "code_type";

    public static final String COL_NOM_COMPLET_FR = "nom_complet_fr";
    public static final String COL_NOM_COMPLET_EN = "nom_complet_en";
    public static final String COL_APPELLATION_USUELLE = "appellation_usuelle";
    public static final String COL_DESCRIPTION_FR = "description_fr";
    public static final String COL_DESCRIPTION_EN = "description_en";
    /** Liste d'auteurs : {@code {Prénom, Nom}||{Prénom, Nom}} ; ancien nom de colonne : {@code auteurs_scientifiques}. */
    public static final String COL_AUTEUR_SCIENTIFIQUE = "auteur_scientifique";
    public static final String COL_ILLUSTRATIONS = "illustrations";
    public static final String COL_DATATION_PERIODE = "datation_periode";
    public static final String COL_DATATION_TPQ = "datation_tpq";
    public static final String COL_DATATION_TAQ = "datation_taq";
    public static final String COL_DATATION_COMMENTAIRE = "datation_commentaire";
    public static final String COL_PRODUCTION_VALUE = "production_value";
    public static final String COL_PRODUCTION_ATELIERS = "production_ateliers";
    public static final String COL_PRODUCTION_AIRE_CIRCULATION = "production_aire_circulation";
    public static final String COL_ATTESTATIONS_VALEUR = "attestations_valeur";
    public static final String COL_ATTESTATIONS_SITES_ARCHEOLOGIQUES = "attestations_sites_archeologiques";
    public static final String COL_ATTESTATIONS_CORPUS_LIE = "attestations_corpus_lie";
    public static final String COL_CARACT_PHYS_METROLOGIE = "caract_phys_metrologie";
    public static final String COL_CARACT_PHYS_FABRICATION = "caract_phys_fabrication";
    public static final String COL_REFERENCES_REFERENTIEL = "references_referentiel";
    public static final String COL_REFERENCES_TYPOLOGIE_SCIENTIFIQUE = "references_typologie_scientifique";
    /** Références bibliographiques « autres référentiels » ({@code rereference_bibliographique}). */
    public static final String COL_REFERENCES_AUTRESREFERENTIEL = "references_autresreferentiel";
    public static final String COL_RELATIONS_ALIGNEMENTS_INTERNE = "relations_alignements_interne";
    public static final String COL_RELATIONS_ALIGNEMENTS_EXTERNE = "relations_alignements_externe";
    /** Ancien nom d'en-tête ; conservé pour la compatibilité des CSV déjà produits. */
    public static final String COL_AUTEURS_SCIENTIFIQUES = "auteurs_scientifiques";
    public static final String COL_COMMENTAIRE = "commentaire";

    /**
     * Contenu minimal : uniquement la ligne d'en-tête (titres de colonnes), UTF-8.
     */
    public static String csvTemplateHeaderOnly() {
        return String.join(",", KNOWN_COLUMNS_COMMON) + "\n";
    }

    /**
     * Fichier modèle téléchargeable : en-tête + une ligne d'exemple complète.
     * {@link TypologyImportCollectionProfile#CERAMIQUE} → {@code import/typology-import-template-ceramique.csv} ;
     * {@link TypologyImportCollectionProfile#MONNAIE} → {@code import/typology-import-template-monnaie.csv} ;
     * {@link TypologyImportCollectionProfile#INSTRUMENTUM} → {@code import/typology-import-template-instrumentum.csv}.
     */
    public static String csvTemplateHeaderAndExample(TypologyImportCollectionProfile profile) {
        String resource = switch (profile) {
            case MONNAIE -> "import/typology-import-template-monnaie.csv";
            case INSTRUMENTUM -> "import/typology-import-template-instrumentum.csv";
            case CERAMIQUE, UNSUPPORTED -> "import/typology-import-template-ceramique.csv";
        };
        try (InputStream in = TypologyImportConstants.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                return switch (profile) {
                    case MONNAIE -> String.join(";", TypologyImportMonnaieConstants.KNOWN_COLUMNS_MONNAIE) + "\n";
                    case INSTRUMENTUM -> String.join(";", TypologyImportInstrumentumConstants.KNOWN_COLUMNS_INSTRUMENTUM) + "\n";
                    case CERAMIQUE, UNSUPPORTED -> String.join(";", TypologyImportCeramiqueConstants.KNOWN_COLUMNS_CERAMIQUE) + "\n";
                };
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return switch (profile) {
                case MONNAIE -> String.join(";", TypologyImportMonnaieConstants.KNOWN_COLUMNS_MONNAIE) + "\n";
                case INSTRUMENTUM -> String.join(";", TypologyImportInstrumentumConstants.KNOWN_COLUMNS_INSTRUMENTUM) + "\n";
                case CERAMIQUE, UNSUPPORTED -> String.join(";", TypologyImportCeramiqueConstants.KNOWN_COLUMNS_CERAMIQUE) + "\n";
            };
        }
    }

    /** Ordre des en-tetes CSV pour les champs communs uniquement. */
    public static final String[] KNOWN_COLUMNS_COMMON = new String[]{
            COL_CODE_CATEGORIE,
            COL_CODE_GROUPE,
            COL_CODE_SERIE,
            COL_CODE_TYPE,
            COL_NOM_COMPLET_FR,
            COL_NOM_COMPLET_EN,
            COL_APPELLATION_USUELLE,
            COL_DESCRIPTION_FR,
            COL_DESCRIPTION_EN,
            COL_AUTEUR_SCIENTIFIQUE,
            COL_ILLUSTRATIONS,
            COL_DATATION_PERIODE,
            COL_DATATION_TPQ,
            COL_DATATION_TAQ,
            COL_DATATION_COMMENTAIRE,
            COL_PRODUCTION_VALUE,
            COL_PRODUCTION_ATELIERS,
            COL_PRODUCTION_AIRE_CIRCULATION,
            COL_ATTESTATIONS_VALEUR,
            COL_ATTESTATIONS_SITES_ARCHEOLOGIQUES,
            COL_ATTESTATIONS_CORPUS_LIE,
            COL_CARACT_PHYS_METROLOGIE,
            COL_CARACT_PHYS_FABRICATION,
            COL_REFERENCES_REFERENTIEL,
            COL_REFERENCES_TYPOLOGIE_SCIENTIFIQUE,
            COL_REFERENCES_AUTRESREFERENTIEL,
            COL_RELATIONS_ALIGNEMENTS_INTERNE,
            COL_RELATIONS_ALIGNEMENTS_EXTERNE,
            COL_COMMENTAIRE
    };
}
