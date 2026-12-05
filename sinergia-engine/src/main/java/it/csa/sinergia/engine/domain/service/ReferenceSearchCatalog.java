package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import org.bson.types.ObjectId;

import java.util.*;
import java.util.function.Function;

import static it.csa.sinergia.engine.domain.model.SinergiaEntity.SinergiaEntityStatus.PUBLISHED;
import static it.csa.sinergia.engine.domain.model.SinergiaProperty.ZoonPropertyType.WEAKREFERENCE;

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
            List<SinergiaProperty> properties = new ArrayList<>();
            if (source.getProperties() != null) {
                source.getProperties().stream().filter(Objects::nonNull)
                        .filter(p -> p.getStructuredId() == null).forEach(properties::add);
            }
            if (source.getStructuredProperties() != null) {
                source.getStructuredProperties().stream().filter(Objects::nonNull)
                        .filter(p -> p.getProperties() != null)
                        .forEach(p -> properties.addAll(p.getProperties()));
            }
            for (SinergiaProperty property : properties) {
                if (property == null || property.getType() != WEAKREFERENCE
                        || property.getEntityReferenceList() == null) continue;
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
}
