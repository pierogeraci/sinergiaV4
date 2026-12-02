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
    void exposesFiveStableReadOnlyFields() {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setId(new ObjectId());
        List<SinergiaProperty> first = SystemProperties.forEntity(entity);
        List<SinergiaProperty> second = SystemProperties.forEntity(entity);
        assertEquals(5, first.size());
        for (int i = 0; i < first.size(); i++) {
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
        assertEquals(4, SystemProperties.forEntity(entity).size());
        assertFalse(SystemProperties.effectiveNames(entity).contains("creationDate"));
        assertEquals(4, SystemProperties.componentsForEntity(entity).size());
    }

    @Test
    void auditColumnsOnlyWhenEntityAsksForThem() {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setProperties(new ArrayList<>());
        assertTrue(SystemProperties.forForm(entity).stream().noneMatch(SinergiaProperty::isTableColumn));
        SinergiaProperty foldersBefore = folders(entity);
        entity.setShowAuditColumns(true);
        assertTrue(SystemProperties.forForm(entity).stream().allMatch(SinergiaProperty::isTableColumn));
        assertEquals(foldersBefore, folders(entity));
    }

    @Test
    void datePatternIsAMomentFormatThatFitsTheSyncedWidgetColumn() {
        // sinergia-entity salva il pattern in una colonna varchar(10).
        assertTrue(SystemProperties.DATE_PATTERN.length() <= 10);
        assertEquals("L LT", SystemProperties.DATE_PATTERN);
    }

    @Test
    void foldersHasDedicatedCapabilitiesAndBilingualLabels() {
        SinergiaProperty property = folders(new SinergiaEntity());
        assertEquals(new ObjectId("5f5e100000000000000000a5"), property.getId());
        assertEquals("Cartelle", property.getLabel().getIt());
        assertEquals("Folders", property.getLabel().getEn());
        assertTrue(property.isTableColumn());
        assertFalse(property.isSortable());
        assertFalse(property.isSearchable());
        assertFalse(property.isLookupTableColumn());
        assertFalse(property.getMultiple());
        assertFalse(property.getCreateAction());
        assertNull(property.getPropertyValue());
        assertTrue(SystemProperties.isSystemName(SystemProperties.FOLDERS));
        assertTrue(SystemProperties.isTableOnly(SystemProperties.FOLDERS));
        assertFalse(SystemProperties.isTableOnly(null));
        assertFalse(SystemProperties.isTableOnly(SystemProperties.CREATION_DATE));
        assertTrue(SystemProperties.effectiveNames(new SinergiaEntity()).contains(SystemProperties.FOLDERS));
    }

    @Test
    void formSubsetRemainsExactlyTheFourAuditFields() {
        assertEquals(List.of(SystemProperties.CREATION_DATE, SystemProperties.MODIFICATION_DATE,
                        SystemProperties.CREATION_USER, SystemProperties.MODIFICATION_USER),
                SystemProperties.forForm(new SinergiaEntity()).stream()
                        .map(SinergiaProperty::getPropertyName).toList());
        assertEquals(List.of("5f5e100000000000000000a1", "5f5e100000000000000000a2",
                        "5f5e100000000000000000a3", "5f5e100000000000000000a4"),
                SystemProperties.forForm(null).stream().map(p -> p.getId().toHexString()).toList());
    }

    @Test
    void copiesDoNotChangeGlobalDefinitionsOrOtherEntities() {
        SinergiaEntity first = new SinergiaEntity();
        first.setId(new ObjectId());
        SinergiaEntity second = new SinergiaEntity();
        second.setId(new ObjectId());
        SinergiaProperty copy = folders(first);
        copy.getLabel().setIt("Changed");
        copy.setSortable(true);
        copy.setTableColumn(false);

        SinergiaProperty resolved = SystemProperties.findById(copy.getId(), second.getId()).orElseThrow();
        assertEquals(second.getId(), resolved.getEntityId());
        assertEquals("Cartelle", resolved.getLabel().getIt());
        assertFalse(resolved.isSortable());
        assertTrue(resolved.isTableColumn());
        assertNotSame(copy, resolved);
    }

    @Test
    void virtualRegistryNeverAddsPropertiesToTheEntity() {
        SinergiaEntity entity = new SinergiaEntity();
        var original = new ArrayList<SinergiaProperty>();
        entity.setProperties(original);
        assertEquals(5, SystemProperties.forEntity(entity).size());
        assertEquals(5, SystemProperties.componentsForEntity(entity).size());
        assertTrue(original.isEmpty());
        assertSame(original, entity.getProperties());
    }

    @Test
    void legacyRealFoldersIsNotOverwrittenOrClassifiedAsComputedValue() {
        SinergiaEntity entity = new SinergiaEntity();
        SinergiaProperty legacy = new SinergiaProperty();
        legacy.setId(new ObjectId());
        legacy.setPropertyName(SystemProperties.FOLDERS);
        entity.setProperties(new ArrayList<>(List.of(legacy)));
        assertEquals(4, SystemProperties.forEntity(entity).size());
        assertFalse(SystemProperties.effectiveNames(entity).contains(SystemProperties.FOLDERS));
        assertSame(legacy, entity.getProperties().get(0));
    }

    private static SinergiaProperty folders(SinergiaEntity entity) {
        return SystemProperties.forEntity(entity).stream()
                .filter(p -> SystemProperties.FOLDERS.equals(p.getPropertyName()))
                .findFirst().orElseThrow();
    }
}
