package com.warehouse.model;

import java.util.*;
import java.util.function.Predicate;

/**
 * Custom bounded generic registry demonstrating parametric polymorphism ({@code <T extends AbstractAgent>}).
 * Provides O(1) lookup by entity ID, predicate filtering, and type-safe subtype projection without raw casts.
 *
 * @param <T> concrete or abstract agent subtype stored in this registry
 */
public class EntityRegistry<T extends AbstractAgent> {
    private final Map<String, T> byId = new LinkedHashMap<>();

    public synchronized void register(T entity) {
        Objects.requireNonNull(entity, "Entity must not be null");
        byId.put(entity.getId(), entity);
    }

    public synchronized void registerAll(Collection<? extends T> entities) {
        if (entities == null) return;
        for (T entity : entities) {
            if (entity != null) {
                byId.put(entity.getId(), entity);
            }
        }
    }

    public synchronized Optional<T> unregister(String id) {
        return Optional.ofNullable(byId.remove(id));
    }

    public synchronized Optional<T> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public synchronized List<T> findAll(Predicate<? super T> filter) {
        Objects.requireNonNull(filter, "Filter predicate must not be null");
        List<T> result = new ArrayList<>();
        for (T entity : byId.values()) {
            if (filter.test(entity)) {
                result.add(entity);
            }
        }
        return Collections.unmodifiableList(result);
    }

    /**
     * Generic subtype projection method returning all registered entities assignable to {@code subtype}.
     */
    public synchronized <S extends T> List<S> findByType(Class<S> subtype) {
        Objects.requireNonNull(subtype, "Subtype class must not be null");
        List<S> result = new ArrayList<>();
        for (T entity : byId.values()) {
            if (subtype.isInstance(entity)) {
                result.add(subtype.cast(entity));
            }
        }
        return Collections.unmodifiableList(result);
    }

    public synchronized List<T> all() {
        return List.copyOf(byId.values());
    }

    public synchronized int size() {
        return byId.size();
    }

    public synchronized void clear() {
        byId.clear();
    }
}
