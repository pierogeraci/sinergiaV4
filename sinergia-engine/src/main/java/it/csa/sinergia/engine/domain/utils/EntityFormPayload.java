package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.model.*;
import java.util.*;

/** Shared by startup and event synchronization. Nested definitions are authoritative. */
public final class EntityFormPayload {
    private EntityFormPayload() {}

    public static List<Map<String, Object>> build(SinergiaEntity entity) {
        return build(entity, reference -> reference.getName());
    }

    public static List<Map<String, Object>> build(SinergiaEntity entity,
            java.util.function.Function<Reference, String> resolveName) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (entity.getProperties() != null) {
            entity.getProperties().stream().filter(p -> p != null && p.getStructuredId() == null)
                    .forEach(p -> result.add(property(p, resolveName)));
        }
        // Campi di audit: sempre noti al Client (sola lettura); la visibilità effettiva
        // resta governata dai permessi dell'entità.
        SystemProperties.forEntity(entity).forEach(p -> result.add(property(p, resolveName)));
        if (entity.getStructuredProperties() != null) {
            for (SinergiaStructuredProperty structure : entity.getStructuredProperties()) {
                if (structure == null) continue;
                Map<String, Object> parent = new HashMap<>();
                parent.put("name", structure.getName());
                labels(parent, structure.getName(), structure.getLabel(), structure.getPlaceholder());
                parent.put("type", "structure");
                parent.put("widget", "structure");
                parent.put("multiple", true);
                result.add(parent);
                if (structure.getProperties() != null) {
                    for (SinergiaProperty child : structure.getProperties()) {
                        if (child == null) continue;
                        Map<String, Object> mapped = property(child, resolveName);
                        mapped.put("parentName", structure.getName());
                        result.add(mapped);
                    }
                }
            }
        }
        return result;
    }

    private static Map<String, Object> property(SinergiaProperty p,
            java.util.function.Function<Reference, String> resolveName) {
        Map<String, Object> map = new HashMap<>();
        map.put("name", p.getPropertyName());
        labels(map, p.getPropertyName(), p.getLabel(), p.getPlaceholder());
        map.put("type", p.getType() == null ? "string" : p.getType().name().toLowerCase(Locale.ROOT));
        map.put("widget", p.getWidget() == null ? "textbox" : p.getWidget().name().toLowerCase(Locale.ROOT));
        map.put("validator", p.getValidator());
        map.put("listener", p.getListener());
        map.put("option", p.getOption() == null ? "none" : p.getOption().name().toLowerCase(Locale.ROOT));
        map.put("stringValue", p.getStringValue());
        map.put("datePattern", p.getDatePattern());
        map.put("searchable", p.isSearchable());
        map.put("tableColumn", p.isTableColumn());
        map.put("lookupTableColumn", p.isLookupTableColumn());
        map.put("sortable", p.isSortable());
        map.put("multiple", Boolean.TRUE.equals(p.getMultiple()));
        map.put("multipleLookup", Boolean.TRUE.equals(p.getMultipleLookup()));
        map.put("createAction", Boolean.TRUE.equals(p.getCreateAction()));
        map.put("filters", p.getFilters());
        if (p.getType() == SinergiaProperty.ZoonPropertyType.WEAKREFERENCE) {
            List<Map<String, Object>> references = new ArrayList<>();
            for (Reference reference : p.getEntityReferenceList() == null
                    ? Collections.<Reference>emptyList() : p.getEntityReferenceList()) {
                String name = resolveName.apply(reference);
                if (name == null || name.isBlank()) {
                    throw new IllegalArgumentException("Unresolved weakreference target for " + p.getPropertyName());
                }
                references.add(Map.of("name", name,
                        "includeDescendants", Boolean.TRUE.equals(reference.getIncludeDescendants())));
            }
            map.put("entityReferenceList", references);
        }
        return map;
    }

    private static void labels(Map<String, Object> map, String name, Multilingual label, Multilingual placeholder) {
        map.put("labelIt", label == null || label.getIt() == null ? name : label.getIt());
        map.put("labelEn", label == null || label.getEn() == null ? name : label.getEn());
        map.put("placeholderIt", placeholder == null || placeholder.getIt() == null ? "" : placeholder.getIt());
        map.put("placeholderEn", placeholder == null || placeholder.getEn() == null ? "" : placeholder.getEn());
    }
}
