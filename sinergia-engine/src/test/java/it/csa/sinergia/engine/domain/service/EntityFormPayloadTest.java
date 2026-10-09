package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.utils.EntityFormPayload;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class EntityFormPayloadTest {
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

        var payload = EntityFormPayload.build(entity);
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
        assertEquals("contactDetails", EntityFormPayload.build(entity).get(0).get("name"));
        assertTrue(EntityFormPayload.build(new SinergiaEntity()).isEmpty());
    }
}
