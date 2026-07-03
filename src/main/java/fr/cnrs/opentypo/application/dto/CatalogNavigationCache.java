package fr.cnrs.opentypo.application.dto;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Cache LRU session des contextes catalogue (shell + enfants) pour éviter des requêtes SQL répétées.
 */
public final class CatalogNavigationCache implements Serializable {

    private static final long serialVersionUID = 1L;

    private record CacheKey(long entityId, boolean includeChildren, boolean includeFullEntity) implements Serializable {
    }

    private final int maxEntries;
    private transient LinkedHashMap<CacheKey, EntityCatalogContext> entries;

    public CatalogNavigationCache(int maxEntries) {
        this.maxEntries = Math.max(1, maxEntries);
    }

    public Optional<EntityCatalogContext> get(long entityId, boolean includeChildren, boolean includeFullEntity) {
        EntityCatalogContext cached = map().get(new CacheKey(entityId, includeChildren, includeFullEntity));
        return Optional.ofNullable(cached);
    }

    public void put(long entityId, boolean includeChildren, boolean includeFullEntity, EntityCatalogContext context) {
        if (context == null) {
            return;
        }
        map().put(new CacheKey(entityId, includeChildren, includeFullEntity), context);
    }

    public void invalidate(Long entityId) {
        if (entityId == null || entries == null) {
            return;
        }
        entries.keySet().removeIf(key -> key.entityId() == entityId.longValue());
    }

    public void invalidateAll() {
        if (entries != null) {
            entries.clear();
        }
    }

    private LinkedHashMap<CacheKey, EntityCatalogContext> map() {
        if (entries == null) {
            entries = new LinkedHashMap<>(maxEntries + 1, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<CacheKey, EntityCatalogContext> eldest) {
                    return size() > CatalogNavigationCache.this.maxEntries;
                }
            };
        }
        return entries;
    }
}
