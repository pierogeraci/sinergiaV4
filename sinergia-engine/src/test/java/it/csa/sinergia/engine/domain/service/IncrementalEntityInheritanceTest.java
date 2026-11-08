package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.utils.EntityFormPayload;
import it.csa.sinergia.engine.domain.utils.IncrementalEntityInheritance;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class IncrementalEntityInheritanceTest {
    static SinergiaProperty field(String name) {
        SinergiaProperty p = new SinergiaProperty();
        p.setId(new ObjectId());
        p.setPropertyName(name);
        p.setLabel(new Multilingual(name));
        p.setPlaceholder(new Multilingual(""));
        p.setType(SinergiaProperty.ZoonPropertyType.STRING);
        p.setWidget(SinergiaProperty.ZoonPropertyWidget.TEXTBOX);
        p.setOption(SinergiaProperty.ZoonPropertyOption.NONE);
        return p;
    }

    static SinergiaStructuredProperty group(String name, SinergiaProperty... children) {
        SinergiaStructuredProperty group = new SinergiaStructuredProperty();
        group.setId(new ObjectId());
        group.setName(name);
        group.setLabel(new Multilingual(name));
        group.setPlaceholder(new Multilingual(""));
        group.setProperties(new ArrayList<>(List.of(children)));
        for (SinergiaProperty child : children) child.setStructuredId(group.getId());
        return group;
    }

    static SinergiaEntity entity(String name, SinergiaProperty... properties) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setId(new ObjectId());
        entity.setEntityName(name);
        entity.setLabelSingle(new Multilingual(name));
        entity.setLabelMulti(new Multilingual(name));
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY);
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        entity.setProperties(new ArrayList<>(List.of(properties)));
        return entity;
    }

    @Test
    void firstBaseThenReplacementAreAdditiveAndClientPayloadContainsNestedChildren() {
        SinergiaProperty local = field("local");
        local.setValidator("custom");
        SinergiaEntity existing = entity("PA", local);
        SinergiaEntity first = entity("baseA", field("code"));
        SinergiaStructuredProperty contacts = group("contacts", field("pec"));
        first.setStructuredProperties(new ArrayList<>(List.of(contacts)));
        // Simulate an imported stale flat copy: authoritative nested child still wins.
        SinergiaProperty stale = field("pec");
        stale.setStructuredId(new ObjectId());
        first.getProperties().add(stale);
        SinergiaEntity incoming = entity("PA");
        incoming.setId(existing.getId());
        IncrementalEntityInheritance.align(incoming, existing, first);
        assertEquals(List.of("local", "code"), incoming.getProperties().stream().map(SinergiaProperty::getPropertyName).toList());
        assertEquals("custom", incoming.getProperties().get(0).getValidator());
        SinergiaEntity replacement = entity("baseB", field("other"));
        SinergiaEntity changed = entity("PA");
        changed.setId(existing.getId());
        IncrementalEntityInheritance.align(changed, incoming, replacement);
        assertEquals(3, changed.getProperties().size());
        assertEquals(1, changed.getStructuredProperties().size());
        assertEquals(5, businessFields(changed));
        assertEquals(contacts.getId(), changed.getStructuredProperties().get(0).getProperties().get(0).getStructuredId());
        IncrementalEntityInheritance.align(changed, changed, replacement);
        assertEquals(3, changed.getProperties().size());
        assertEquals(1, changed.getStructuredProperties().get(0).getProperties().size());
    }

    @Test
    void sameDefinitionRetainsCustomizationAndAddsNewNestedChildrenWithoutMutatingBase() {
        SinergiaProperty p = field("pec");
        SinergiaStructuredProperty g = group("contacts", p);
        SinergiaEntity base = entity("base");
        base.setStructuredProperties(new ArrayList<>(List.of(g)));
        SinergiaEntity local = entity("PA");
        IncrementalEntityInheritance.align(local, local, base);
        local.getStructuredProperties().get(0).setAddRowListener("local-listener");
        local.getStructuredProperties().get(0).getProperties().get(0).setValidator("local-validator");
        SinergiaProperty phone = field("phone");
        phone.setStructuredId(g.getId());
        g.getProperties().add(phone);
        IncrementalEntityInheritance.align(local, local, base);
        assertEquals("local-listener", local.getStructuredProperties().get(0).getAddRowListener());
        assertEquals("local-validator", local.getStructuredProperties().get(0).getProperties().get(0).getValidator());
        assertNull(p.getValidator());
        assertNull(p.getEntityId());
        assertNull(g.getEntityId());
        assertEquals(2, local.getStructuredProperties().get(0).getProperties().size());
    }

    @Test
    void conflictsRejectDifferentIdsTypesGroupsAndSimpleVsStructuredNames() {
        SinergiaEntity local = entity("PA", field("code"));
        SinergiaEntity other = entity("base", field("code"));
        BusinessRuleViolationException ex = assertThrows(BusinessRuleViolationException.class,
                () -> IncrementalEntityInheritance.align(local, local, other));
        assertTrue(ex.getMessage().contains("code"));
        assertEquals(1, local.getProperties().size());
        other.getProperties().get(0).setId(local.getProperties().get(0).getId());
        other.getProperties().get(0).setType(SinergiaProperty.ZoonPropertyType.LONG);
        assertThrows(BusinessRuleViolationException.class, () -> IncrementalEntityInheritance.align(local, local, other));
        other.setProperties(null);
        other.setStructuredProperties(new ArrayList<>(List.of(group("code", field("child")))));
        assertThrows(BusinessRuleViolationException.class, () -> IncrementalEntityInheritance.align(local, local, other));
        SinergiaProperty nested = field("code");
        nested.setId(local.getProperties().get(0).getId());
        other.setStructuredProperties(new ArrayList<>(List.of(group("group", nested))));
        assertThrows(BusinessRuleViolationException.class, () -> IncrementalEntityInheritance.align(local, local, other));
    }

    @Test
    void changingBaseDoesNotCleanUpExistingLegacyFlatCopies() {
        SinergiaEntity local = entity("PA", field("local"));
        SinergiaProperty flat = field("pec");
        flat.setStructuredId(new ObjectId());
        local.getProperties().add(flat);
        SinergiaStructuredProperty group = group("contacts", field("pec"));
        local.setStructuredProperties(new ArrayList<>(List.of(group)));
        SinergiaEntity request = entity("PA");
        request.setId(local.getId());
        IncrementalEntityInheritance.align(request, local, entity("base", field("new")));
        assertEquals(3, request.getProperties().size());
        assertEquals(flat.getId(), request.getProperties().get(2).getId());
        assertEquals(flat.getStructuredId(), request.getProperties().get(2).getStructuredId());
        assertEquals(4, businessFields(request));
    }

    /** Campi del payload Client esclusi i quattro campi di audit virtuali. */
    static long businessFields(SinergiaEntity entity) {
        return EntityFormPayload.build(entity).stream()
                .filter(f -> !it.csa.sinergia.engine.domain.utils.SystemProperties.isSystemName((String) f.get("name")))
                .count();
    }
}
