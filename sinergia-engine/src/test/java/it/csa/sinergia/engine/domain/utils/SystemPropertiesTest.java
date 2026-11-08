package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SystemPropertiesTest {

    @Test
    void exposesFourStableReadOnlyFields() {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setId(new ObjectId());
        List<SinergiaProperty> first = SystemProperties.forEntity(entity);
        List<SinergiaProperty> second = SystemProperties.forEntity(entity);
        assertEquals(4, first.size());
        for (int i = 0; i < 4; i++) {
            assertEquals(first.get(i).getId(), second.get(i).getId());
            assertTrue(SystemProperties.isSystemId(first.get(i).getId()));
            assertEquals(entity.getId(), first.get(i).getEntityId());
        }
        assertTrue(SystemProperties.isSystemName("creationUser"));
        assertFalse(SystemProperties.isSystemName("title"));
    }

    @Test
    void realPropertyWithSameNameWins() {
        SinergiaEntity entity = new SinergiaEntity();
        SinergiaProperty real = new SinergiaProperty();
        real.setId(new ObjectId());
        real.setPropertyName("creationDate");
        real.setLabel(new Multilingual("a", "a"));
        entity.setProperties(new ArrayList<>(List.of(real)));
        assertEquals(3, SystemProperties.forEntity(entity).size());
        assertFalse(SystemProperties.effectiveNames(entity).contains("creationDate"));
        assertEquals(3, SystemProperties.componentsForEntity(entity).size());
    }

    @Test
    void auditColumnsOnlyWhenEntityAsksForThem() {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setProperties(new ArrayList<>());
        assertTrue(SystemProperties.forEntity(entity).stream().noneMatch(SinergiaProperty::isTableColumn));
        entity.setShowAuditColumns(true);
        assertTrue(SystemProperties.forEntity(entity).stream().allMatch(SinergiaProperty::isTableColumn));
    }

    @Test
    void datePatternIsAMomentFormatThatFitsTheSyncedWidgetColumn() {
        // sinergia-entity salva il pattern in una colonna varchar(10).
        assertTrue(SystemProperties.DATE_PATTERN.length() <= 10);
        assertEquals("L LT", SystemProperties.DATE_PATTERN);
    }
}
