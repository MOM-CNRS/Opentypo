package fr.cnrs.opentypo.infrastructure.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Réglages de performance pour l'import typologique CSV.
 */
@Component
@ConfigurationProperties(prefix = "opentypo.typology-import")
@Getter
@Setter
public class OpentypoTypologyImportProperties {

    /**
     * Si {@code false}, l'analyse ne fait qu'une validation syntaxique des URLs d'images (pas de HEAD/GET réseau).
     */
    private boolean imageNetworkValidation = true;

    /**
     * Nombre de threads pour la validation réseau parallèle des URLs d'images (analyse).
     */
    private int imageValidationParallelism = 16;

    /**
     * Nombre maximal de lignes par appel à {@code fn_typology_import_rows} (au sein d'un même niveau hiérarchique).
     */
    private int sqlBatchSize = 100;

    /**
     * Si {@code false}, chaque ligne utilise {@code fn_typology_import_row} individuellement (repli).
     */
    private boolean sqlBatchEnabled = true;

    /**
     * Si {@code true}, le warm cache hiérarchie utilise {@code fn_typology_import_lookup} (sinon repli JPA).
     */
    private boolean sqlLookupEnabled = true;

}
