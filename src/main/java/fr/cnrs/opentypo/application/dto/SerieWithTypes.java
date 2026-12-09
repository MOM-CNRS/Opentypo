package fr.cnrs.opentypo.application.dto;

import fr.cnrs.opentypo.domain.entity.Entity;

import java.util.List;

/**
 * DTO regroupant une série et la liste de ses types, pour l'affichage unifié série → types.
 * Accesseurs {@code get*} explicites pour l'EL Facelets (records Java).
 */
public record SerieWithTypes(Entity serie, List<Entity> types) {

    public Entity getSerie() {
        return serie;
    }

    public List<Entity> getTypes() {
        return types != null ? types : List.of();
    }

    /** Nombre de types (pour EL / Facelets). */
    public int typesCount() {
        return getTypes().size();
    }

    public int getTypesCount() {
        return typesCount();
    }
}
