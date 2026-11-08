package it.csa.sinergia.engine.infrastructure.codengine;

import io.mongock.api.annotations.ChangeUnit;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.infrastructure.persistence.entity.AssociationConfigDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RuleConfigurationDocument;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MongoFirstInstallSeedTest {
    private static final String PACKAGE = "it.csa.sinergia.engine.infrastructure.changelog.";

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void allTechnicalSeedsUseTechnicalDatabaseAndCurrentRuleSources() throws Exception {
        MongoDbOutputPort port = mock(MongoDbOutputPort.class);
        var units = List.of(
            "AssociationConfigurationBooleanSetup", "AssociationConfigurationDateSetup",
            "AssociationConfigurationDoubleSetup", "AssociationConfigurationLongSetup",
            "AssociationConfigurationStringSetup", "AssociationConfigurationWeakReferenceSetup",
            "RuleConfigurationActionSetup", "RuleConfigurationCreationSetup",
            "RuleConfigurationEntityactionSetup", "RuleConfigurationPrincipalSetup",
            "RuleConfigurationTitleSetup", "RuleConfigurationValidationSetup",
            "RuleConfigurationValuesSetup");
        for (String name : units) {
            var type = Class.forName(PACKAGE + name);
            assertTrue(type.isAnnotationPresent(ChangeUnit.class), name);
            var unit = type.getConstructor(MongoDbOutputPort.class).newInstance(port);
            type.getMethod("changeSet").invoke(unit);
        }
        var document = ArgumentCaptor.forClass(Object.class);
        var database = ArgumentCaptor.forClass(String.class);
        var collection = ArgumentCaptor.forClass(String.class);
        verify(port, times(units.size())).save(document.capture(), database.capture(), collection.capture());
        int associations = 0, rules = 0;
        for (int i = 0; i < units.size(); i++) {
            assertEquals("SinergiaEngine", database.getAllValues().get(i));
            Object value = document.getAllValues().get(i);
            if (value instanceof AssociationConfigDocument config) {
                associations++;
                assertEquals("AssociationConfig", collection.getAllValues().get(i));
                assertNotNull(config.getType());
                assertNotNull(config.getValues());
            } else if (value instanceof RuleConfigurationDocument config) {
                rules++;
                assertEquals("RuleConfigurationDocument", collection.getAllValues().get(i));
                assertNotNull(config.getRuleType());
                assertNotNull(config.getRuleCode());
                // Entity actions have no built-in implementation: the author supplies it.
                if ("entityaction".equals(config.getRuleType())) {
                    assertEquals("", config.getRuleCode());
                } else {
                    assertFalse(config.getRuleCode().isBlank());
                }
                assertFalse(config.getRuleCode().contains("it.hndigee."));
                assertFalse(config.getRuleCode().contains("\"zoonSDK\""));
            } else fail("Unexpected seed document: " + value);
        }
        assertEquals(6, associations);
        assertEquals(7, rules);
    }

    @Test
    void hardCodedKieCredentialsAreNotRegisteredAsAutomaticSeeds() throws Exception {
        for (String name : List.of("BusinessCentralTenantConfig", "KieServerTenantConfig",
                "KieServerTenantConfigV2", "KieServerTenantConfigV3")) {
            assertFalse(Class.forName(PACKAGE + name).isAnnotationPresent(ChangeUnit.class), name);
        }
    }
}