package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.utils.EntityFormPayload;
import it.csa.sinergia.engine.domain.utils.SystemProperties;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class EntityFormPayloadTest {
    @Test
    void resolvesWeakreferenceNamesAndPreservesLookupSettings() {
        SinergiaEntity entity = new SinergiaEntity();
        SinergiaProperty p = new SinergiaProperty();
        p.setPropertyName("campowe");
        p.setType(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
        p.setMultiple(true);
        p.setMultipleLookup(true);
        p.setCreateAction(false);
        p.setFilters("[]");
        p.setEntityReferenceList(new ArrayList<>(List.of(
                new Reference(new ObjectId(), null, null, null, false))));
        entity.setProperties(new ArrayList<>(List.of(p)));
        Map<String, Object> field = EntityFormPayload.build(entity, ref -> "progetto").get(0);
        assertEquals(List.of(Map.of("name", "progetto", "includeDescendants", false)),
                field.get("entityReferenceList"));
        assertEquals(true, field.get("multipleLookup"));
        assertEquals(false, field.get("createAction"));
        assertEquals("[]", field.get("filters"));
        assertThrows(IllegalArgumentException.class, () -> EntityFormPayload.build(entity));
    }
    @Test
    void mapsNestedChildrenOnceDespiteStaleFlatReferences() {
        SinergiaEntity entity = new SinergiaEntity();
        SinergiaProperty flat = new SinergiaProperty();
        flat.setPropertyName("pec");
        flat.setStructuredId(new ObjectId());
        flat.setLabel(new Multilingual("Obsolete"));
        entity.setProperties(new ArrayList<>(List.of(flat)));
        SinergiaStructuredProperty parent = new SinergiaStructuredProperty();
        parent.setName("contactDetails");
        parent.setLabel(new Multilingual("Recapiti"));
        parent.setId(new ObjectId());
        SinergiaProperty child = new SinergiaProperty();
        child.setPropertyName("pec");
        child.setStructuredId(parent.getId());
        child.setLabel(new Multilingual("PEC"));
        child.setValidator("email");
        child.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        child.setStringValue("one,two");
        parent.setProperties(List.of(child));
        entity.setStructuredProperties(new ArrayList<>(List.of(parent)));

        var all = EntityFormPayload.build(entity);
        // Le quattro property di audit virtuali si aggiungono ai campi di business.
        assertEquals(4, all.stream().filter(f -> SystemProperties.isSystemName((String) f.get("name"))).count());
        var payload = all.stream().filter(f -> !SystemProperties.isSystemName((String) f.get("name"))).toList();
        assertEquals(2, payload.size());
        assertEquals("structure", payload.get(0).get("type"));
        assertEquals("Recapiti", payload.get(0).get("labelIt"));
        assertEquals("contactDetails", payload.get(1).get("parentName"));
        assertEquals("PEC", payload.get(1).get("labelIt"));
        assertEquals("email", payload.get(1).get("validator"));
        assertEquals("one,two", payload.get(1).get("stringValue"));
        var permissions = new ItemPermissionsDTO();
        permissions.addVisible("pec");
        permissions.addWritable("pec");
        it.csa.sinergia.engine.domain.utils.StructuredFieldPermissions.apply(permissions, entity);
        assertFalse(permissions.getVisible().contains("contactDetails_pec"));
        permissions.addVisible("contactDetails");
        it.csa.sinergia.engine.domain.utils.StructuredFieldPermissions.apply(permissions, entity);
        assertTrue(permissions.getVisible().contains("contactDetails_pec"));
        assertFalse(permissions.getWritable().contains("contactDetails_pec"));
        permissions.addWritable("contactDetails");
        it.csa.sinergia.engine.domain.utils.StructuredFieldPermissions.apply(permissions, entity);
        assertTrue(permissions.getWritable().contains("contactDetails_pec"));
    }

    @Test
    void structuresAreIncludedEvenWithoutFlatProperties() {
        SinergiaEntity entity = new SinergiaEntity();
        SinergiaStructuredProperty parent = new SinergiaStructuredProperty();
        parent.setName("contactDetails");
        parent.setProperties(List.of());
        entity.setStructuredProperties(new ArrayList<>(List.of(parent)));
        assertTrue(EntityFormPayload.build(entity).stream()
                .anyMatch(f -> "contactDetails".equals(f.get("name")) && "structure".equals(f.get("type"))));
        // Un'entità vuota espone comunque solo le quattro property di audit.
        assertTrue(EntityFormPayload.build(new SinergiaEntity()).stream()
                .allMatch(f -> SystemProperties.isSystemName((String) f.get("name"))));
        assertEquals(4, EntityFormPayload.build(new SinergiaEntity()).size());
    }
}
