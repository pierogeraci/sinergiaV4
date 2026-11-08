package it.csa.sinergia.engine.infrastructure.workflow;

import com.mongodb.client.MongoClients;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import it.csa.sinergia.engine.domain.service.SinergiaWorkflowManagerConfigService;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import it.csa.sinergia.engine.infrastructure.mapper.ProcessDefinitionModelToJbpmProcessDefinition;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SinergiaKieLiveTest {
    @Test
    void missingTenantDoesNotBorrowTechnicalDatabaseCredentials() {
        var configs = mock(SinergiaWorkflowManagerConfigService.class);
        when(configs.findKieServerConfigByTenantId("missing", "SinergiaEngine")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
            () -> new KieServicesClientFactory(configs).getClientForTenant("missing"));
        verify(configs).findKieServerConfigByTenantId("missing", "SinergiaEngine");
        verifyNoMoreInteractions(configs);
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "SINERGIA_KIE_INTEGRATION", matches = "true")
    void engineStartsAndReadsActualRenamedProcessUsingNewMongoConfig() {
        boolean acceptance = "true".equals(System.getenv("SINERGIA_ACCEPTANCE_TEST"));
        String mongoUri = acceptance ? "mongodb://127.0.0.1:27029/?directConnection=true"
                : "mongodb://127.0.0.1:27028/?directConnection=true";
        try (var mongo = MongoClients.create(mongoUri)) {
            assertEquals(acceptance ? "rsSinergiaAcceptance" : "rsSinergiaStep8", mongo.getDatabase("admin")
                .runCommand(new Document("hello", 1)).getString("setName"));
            var database = mongo.getDatabase("SinergiaEngine");
            var stored = database.getCollection("KieServerConfig").find(new Document("tenantId", "master")).first();
            assertNotNull(stored);
            assertEquals("http://127.0.0.1:18180/kie-server/services/rest/server", stored.getString("url"));
            assertEquals(0, database.getCollection("KieServerConfig")
                .countDocuments(new Document("tenantId", "SinergiaEngine")));
            var config = new JbpmServerConfigDocument();
            config.setTenantId("master");
            config.setUrl(stored.getString("url"));
            config.setUsername(stored.getString("username"));
            config.setPassword(stored.getString("password"));
            var configs = mock(SinergiaWorkflowManagerConfigService.class);
            when(configs.findKieServerConfigByTenantId("master", "SinergiaEngine")).thenReturn(Optional.of(config));
            var engine = new JbpmWorkflowEngine(new KieServicesClientFactory(configs),
                mock(ProcessDefinitionModelToJbpmProcessDefinition.class));
            var id = engine.startProcessInstance("sinergia-workflows_1.0.0", "sinergia.ApprovalProcess", "master");
            assertTrue(id > 0);
            var instance = engine.getProcessInstanceById("sinergia-workflows_1.0.0", id, "master").orElseThrow();
            assertEquals("sinergia.ApprovalProcess", instance.getProcessId());
            assertEquals("sinergia-workflows_1.0.0", instance.getContainerId());
            assertEquals(id, instance.getId());
            assertTrue(instance.getState() == 1 || instance.getState() == 2);
        }
    }
}