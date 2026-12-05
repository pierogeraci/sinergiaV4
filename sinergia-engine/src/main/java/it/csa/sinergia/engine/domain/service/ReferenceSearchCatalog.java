package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import org.bson.types.ObjectId;

import java.util.*;
import java.util.function.Function;

import static it.csa.sinergia.engine.domain.model.SinergiaEntity.SinergiaEntityStatus.PUBLISHED;

/** Request-local discovery only: no item reads, persisted state, or authorization cache. */
final class ReferenceSearchCatalog {
    private ReferenceSearchCatalog() { }

    static Set<String> targetNames(List<SinergiaEntity> entities, Set<String> searchableNames,
                                   Function<ObjectId, SinergiaEntity> historicalLookup) {
        Map<String, SinergiaEntity> current = new HashMap<>();
        for (SinergiaEntity entity : entities) {
            if (entity.getStatus() == PUBLISHED) current.put(entity.getEntityName(), entity);
        }
        Map<ObjectId, SinergiaEntity> history = new HashMap<>();
        Set<String> result = new TreeSet<>();
        Set<String> descendantRoots = new HashSet<>();
        for (SinergiaEntity source : current.values()) {
            // Sources are exactly the authorized searchable result types, not the tab catalog.
            if (!searchableNames.contains(source.getEntityName())) continue;
            // Same field resolution as the reverse search: structured children win over flat copies.
            for (ReferenceFields.Field field : ReferenceFields.fields(source)) {
                SinergiaProperty property = field.property();
                if (property.getEntityReferenceList() == null) continue;
                for (Reference reference : property.getEntityReferenceList()) {
                    if (reference == null || reference.getId() == null)
                        throw new IllegalArgumentException("Invalid reference search target");
                    // Historical definitions identify a logical name only; authorization,
                    // labels and publication always come from the current definition.
                    SinergiaEntity historical = history.computeIfAbsent(reference.getId(), historicalLookup);
                    if (historical == null || historical.getEntityName() == null)
                        throw new IllegalArgumentException("Unresolved reference search target");
                    String name = historical.getEntityName();
                    if (!current.containsKey(name)) continue;
                    if (searchableNames.contains(name)) result.add(name);
                    if (Boolean.TRUE.equals(reference.getIncludeDescendants())) descendantRoots.add(name);
                }
            }
        }
        if (!descendantRoots.isEmpty()) {
            for (String name : searchableNames) {
                SinergiaEntity candidate = current.get(name);
                if (candidate == null) continue;
                Set<ObjectId> visited = new HashSet<>();
                ObjectId parentId = candidate.getParentId();
                while (parentId != null) {
                    if (!visited.add(parentId))
                        throw new IllegalArgumentException("Cyclic reference search hierarchy");
                    SinergiaEntity historical = history.computeIfAbsent(parentId, historicalLookup);
                    if (historical == null)
                        throw new IllegalArgumentException("Unresolved reference search parent");
                    SinergiaEntity parent = current.get(historical.getEntityName());
                    if (parent == null) break;
                    if (descendantRoots.contains(parent.getEntityName())) {
                        result.add(name);
                        break;
                    }
                    parentId = parent.getParentId();
                }
            }
        }
        return result;
    }

    /** Nomi delle entità correnti antenate della destinazione (catena parentId, risolta per nome). */
    static Set<String> ancestorNames(SinergiaEntity destination, Function<ObjectId, SinergiaEntity> historicalLookup,
                                     Function<String, SinergiaEntity> currentLookup) {
        Set<String> result = new LinkedHashSet<>();
        Set<ObjectId> visited = new HashSet<>();
        ObjectId parentId = destination.getParentId();
        while (parentId != null) {
            if (!visited.add(parentId)) throw new IllegalArgumentException("Cyclic reference search hierarchy");
            SinergiaEntity historical = historicalLookup.apply(parentId);
            if (historical == null) throw new IllegalArgumentException("Unresolved reference search parent");
            SinergiaEntity parent = currentLookup.apply(historical.getEntityName());
            if (parent == null || parent.getStatus() != PUBLISHED) break;
            result.add(parent.getEntityName());
            parentId = parent.getParentId();
        }
        return result;
    }

    /**
     * Percorsi dell'identità referenziata nei campi della sorgente che possono puntare alla
     * destinazione: riferimento dichiarato alla destinazione stessa (per nome, anche su versioni
     * ritirate) oppure a un suo antenato con discendenti inclusi. Stessa risoluzione del catalogo.
     */
    static List<String> pathsTo(SinergiaEntity source, String destinationName, Set<String> destinationAncestors,
                                Function<ObjectId, SinergiaEntity> historicalLookup) {
        Set<String> paths = new LinkedHashSet<>();
        for (ReferenceFields.Field field : ReferenceFields.fields(source)) {
            SinergiaProperty property = field.property();
            if (property.getEntityReferenceList() == null) continue;
            for (Reference reference : property.getEntityReferenceList()) {
                if (reference == null || reference.getId() == null)
                    throw new IllegalArgumentException("Invalid reference search target");
                SinergiaEntity historical = historicalLookup.apply(reference.getId());
                if (historical == null || historical.getEntityName() == null)
                    throw new IllegalArgumentException("Unresolved reference search target");
                String name = historical.getEntityName();
                if (destinationName.equals(name)
                        || (Boolean.TRUE.equals(reference.getIncludeDescendants()) && destinationAncestors.contains(name))) {
                    paths.add(field.itemIdPath());
                    break;
                }
            }
        }
        return List.copyOf(paths);
    }
}
