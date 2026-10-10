package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.model.*;
import org.bson.types.ObjectId;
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

    /** Device keys sent to sinergia-entity, in the same order used by the Admin layout editor. */
    public static final List<String> LAYOUT_DEVICES = List.of("mobile", "tablet", "laptop", "desktop");

    /**
     * Effective form layout: the associated one when it still belongs to the entity,
     * otherwise the first available layout, otherwise none.
     */
    public static SinergiaLayout effectiveLayout(SinergiaEntity entity) {
        if (entity == null || entity.getLayouts() == null) return null;
        List<SinergiaLayout> layouts = entity.getLayouts().stream().filter(Objects::nonNull).toList();
        if (layouts.isEmpty()) return null;
        ObjectId defaultId = entity.getDefaultLayoutId();
        if (defaultId != null) {
            for (SinergiaLayout layout : layouts) {
                if (defaultId.equals(layout.getId())) return layout;
            }
        }
        return layouts.get(0);
    }

    /**
     * Layout payload for sinergia-entity, or null when the entity has no layout.
     * Components are resolved to the top-level property/structure names sent in "properties";
     * contents (assets) keep their dedicated form section and are not placed here.
     */
    public static Map<String, Object> buildLayout(SinergiaEntity entity) {
        SinergiaLayout layout = effectiveLayout(entity);
        if (layout == null) return null;
        Map<ObjectId, String> namesById = new HashMap<>();
        Set<String> knownNames = new HashSet<>();
        if (entity.getProperties() != null) {
            for (SinergiaProperty p : entity.getProperties()) {
                if (p == null || p.getStructuredId() != null || p.getPropertyName() == null) continue;
                if (p.getId() != null) namesById.put(p.getId(), p.getPropertyName());
                knownNames.add(p.getPropertyName());
            }
        }
        if (entity.getStructuredProperties() != null) {
            for (SinergiaStructuredProperty s : entity.getStructuredProperties()) {
                if (s == null || s.getName() == null) continue;
                if (s.getId() != null) namesById.put(s.getId(), s.getName());
                knownNames.add(s.getName());
            }
        }
        List<SinergiaAccordion> accordions = layout.getAccordions() == null
                ? List.of() : layout.getAccordions().stream().filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(SinergiaAccordion::getRow)).toList();
        List<Map<String, Object>> mappedAccordions = new ArrayList<>();
        for (SinergiaAccordion accordion : accordions) {
            Map<String, Object> mapped = new HashMap<>();
            String name = accordion.getName() != null && !accordion.getName().isBlank()
                    ? accordion.getName()
                    : accordion.getId() != null ? accordion.getId().toHexString() : "section" + mappedAccordions.size();
            mapped.put("name", name);
            Multilingual label = accordion.getLabel();
            mapped.put("labelIt", label != null && label.getIt() != null && !label.getIt().isBlank() ? label.getIt() : name);
            mapped.put("labelEn", label != null && label.getEn() != null && !label.getEn().isBlank() ? label.getEn() : name);
            mapped.put("row", accordion.getRow());
            Map<String, Object> devices = new HashMap<>();
            devices.put("mobile", components(accordion.getMobile(), namesById, knownNames));
            devices.put("tablet", components(accordion.getTablet(), namesById, knownNames));
            devices.put("laptop", components(accordion.getLaptop(), namesById, knownNames));
            devices.put("desktop", components(accordion.getDesktop(), namesById, knownNames));
            mapped.put("devices", devices);
            mappedAccordions.add(mapped);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("id", layout.getId() == null ? null : layout.getId().toHexString());
        result.put("name", layout.getName());
        result.put("accordions", mappedAccordions);
        return result;
    }

    private static List<Map<String, Object>> components(List<SinergiaAccordionComponent> components,
            Map<ObjectId, String> namesById, Set<String> knownNames) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (components == null) return result;
        for (SinergiaAccordionComponent component : components) {
            if (component == null || component.isContent()) continue;
            String name = component.getComponentId() == null ? null : namesById.get(component.getComponentId());
            if (name == null && component.getComponentName() != null && knownNames.contains(component.getComponentName())) {
                name = component.getComponentName();
            }
            if (name == null) continue; // component removed from the entity: nothing to place
            Map<String, Object> mapped = new HashMap<>();
            mapped.put("name", name);
            mapped.put("row", component.getRow());
            mapped.put("startingCol", component.getStartingCol());
            mapped.put("endingCol", component.getEndingCol());
            result.add(mapped);
        }
        return result;
    }

    private static void labels(Map<String, Object> map, String name, Multilingual label, Multilingual placeholder) {
        map.put("labelIt", label == null || label.getIt() == null ? name : label.getIt());
        map.put("labelEn", label == null || label.getEn() == null ? name : label.getEn());
        map.put("placeholderIt", placeholder == null || placeholder.getIt() == null ? "" : placeholder.getIt());
        map.put("placeholderEn", placeholder == null || placeholder.getEn() == null ? "" : placeholder.getEn());
    }
}
