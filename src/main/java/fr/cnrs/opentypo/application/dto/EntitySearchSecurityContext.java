package fr.cnrs.opentypo.application.dto;

import java.io.Serializable;

/**
 * Paramètres de visibilité passés à {@code fn_entity_search}.
 */
public record EntitySearchSecurityContext(
        boolean authenticated,
        boolean admin,
        long[] allowedCollectionIds
) implements Serializable {
}
