package fr.cnrs.opentypo.infrastructure.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Réglages de performance pour la navigation catalogue.
 */
@Component
@ConfigurationProperties(prefix = "opentypo.catalog")
@Getter
@Setter
public class OpentypoCatalogProperties {

    /**
     * Cache session des contextes shell (évite un aller-retour SQL lors d'une re-visite).
     */
    private boolean navigationCacheEnabled = true;

    /**
     * Nombre maximal d'entrées dans le cache LRU par session HTTP.
     */
    private int navigationCacheMaxEntries = 32;

}
