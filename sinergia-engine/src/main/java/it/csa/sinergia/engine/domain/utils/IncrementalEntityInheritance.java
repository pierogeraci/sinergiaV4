package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.*;
import org.bson.types.ObjectId;
import org.springframework.beans.BeanUtils;

import java.util.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.ENTITY_INHERITANCE_CONFLICT_ERROR_CODE;

/**
 * Additive inheritance for an existing entity. Never imports authorization or layout
 * configuration, never removes old fields and never writes item data.
 * Nested children, not stale flat copies, define structured membership.
 */
public final class IncrementalEntityInheritance {
    private IncrementalEntityInheritance() {}

    public static void align(SinergiaEntity incoming, SinergiaEntity persisted, SinergiaEntity base) {
        // Legacy flat copies are not authoritative, but changing a base is not a cleanup.
        // Preserve those already on the entity; do not import more from the new base.
        Map<ObjectId, SinergiaProperty> flat = new LinkedHashMap<>();
        retainFlatCopies(flat, incoming, incoming.getId());
        retainFlatCopies(flat, persisted, incoming.getId());
        Fields fields = new Fields(incoming.getId());
        // The request can customize an existing definition, but omission cannot delete it
        // as a side effect of changing the base.
        fields.add(incoming);
        fields.add(persisted);
        if (base != null) fields.add(base);
        incoming.setProperties(new ArrayList<>(fields.simple.values()));
        incoming.getProperties().addAll(flat.values());
        incoming.setStructuredProperties(new ArrayList<>(fields.groups.values()));
    }

    private static void retainFlatCopies(Map<ObjectId, SinergiaProperty> flat, SinergiaEntity source, ObjectId entityId) {
        if (source.getProperties() == null) return;
        for (SinergiaProperty p : source.getProperties()) {
            if (p != null && p.getStructuredId() != null) {
                flat.putIfAbsent(p.getId(), copy(p, entityId, p.getStructuredId()));
            }
        }
    }

    private static final class Fields {
        private final ObjectId entityId;
        private final Map<String, SinergiaProperty> simple = new LinkedHashMap<>();
        private final Map<String, SinergiaStructuredProperty> groups = new LinkedHashMap<>();
        private final Map<String, Definition> names = new HashMap<>();
        private final Map<ObjectId, Definition> ids = new HashMap<>();

        private Fields(ObjectId entityId) { this.entityId = entityId; }

        private void add(SinergiaEntity source) {
            if (source.getProperties() != null) {
                for (SinergiaProperty p : source.getProperties()) {
                    if (p != null && p.getStructuredId() == null) {
                        register(p.getPropertyName(), p.getId(), "", p.getType());
                        simple.computeIfAbsent(p.getPropertyName(), ignored -> copy(p, entityId, null));
                    }
                }
            }
            if (source.getStructuredProperties() == null) return;
            for (SinergiaStructuredProperty group : source.getStructuredProperties()) {
                if (group == null) continue;
                register(group.getName(), group.getId(), "@structure", null);
                SinergiaStructuredProperty target = groups.computeIfAbsent(group.getName(), ignored -> {
                    SinergiaStructuredProperty result = new SinergiaStructuredProperty();
                    BeanUtils.copyProperties(group, result);
                    result.setEntityId(entityId);
                    result.setLabel(copy(group.getLabel()));
                    result.setPlaceholder(copy(group.getPlaceholder()));
                    result.setProperties(new ArrayList<>());
                    return result;
                });
                if (group.getProperties() == null) continue;
                for (SinergiaProperty p : group.getProperties()) {
                    if (p == null) continue;
                    register(p.getPropertyName(), p.getId(), group.getName(), p.getType());
                    if (target.getProperties().stream().noneMatch(child -> child.getId().equals(p.getId()))) {
                        target.getProperties().add(copy(p, entityId, target.getId()));
                    }
                }
            }
        }

        private void register(String name, ObjectId id, String scope, SinergiaProperty.ZoonPropertyType type) {
            if (name == null || name.isBlank() || id == null) {
                throw conflict(name, "definizione senza nome o identificativo");
            }
            Definition definition = new Definition(name, id, scope, type);
            Definition byName = names.putIfAbsent(name, definition);
            Definition byId = ids.putIfAbsent(id, definition);
            if ((byName != null && !byName.equals(definition)) || (byId != null && !byId.equals(definition))) {
                throw conflict(name, "identificativo, tipo o appartenenza al gruppo differenti");
            }
        }
    }

    private record Definition(String name, ObjectId id, String scope, SinergiaProperty.ZoonPropertyType type) {}

    private static BusinessRuleViolationException conflict(String name, String detail) {
        return new BusinessRuleViolationException(
                "Conflitto nell'eredità del campo '" + name + "': " + detail
                        + ". Nessun campo viene sovrascritto; risolvere il conflitto prima di cambiare tipo base.",
                ENTITY_INHERITANCE_CONFLICT_ERROR_CODE);
    }

    private static Multilingual copy(Multilingual source) {
        return source == null ? null : new Multilingual(source.getIt(), source.getEn());
    }

    private static SinergiaProperty copy(SinergiaProperty source, ObjectId entityId, ObjectId structuredId) {
        SinergiaProperty target = new SinergiaProperty();
        BeanUtils.copyProperties(source, target);
        target.setEntityId(entityId);
        target.setStructuredId(structuredId);
        target.setLabel(copy(source.getLabel()));
        target.setPlaceholder(copy(source.getPlaceholder()));
        if (source.getEntityReferenceList() != null) {
            target.setEntityReferenceList(new ArrayList<>(source.getEntityReferenceList().stream().map(ref ->
                    new Reference(ref.getId(), ref.getName(), ref.getLabelIT(), ref.getLabelEN(),
                            ref.getIncludeDescendants())).toList()));
        }
        return target;
    }
}
