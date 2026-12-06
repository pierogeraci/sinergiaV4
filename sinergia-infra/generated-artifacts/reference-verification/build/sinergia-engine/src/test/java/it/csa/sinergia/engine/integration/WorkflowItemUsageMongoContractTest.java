package it.csa.sinergia.engine.integration;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.*;
import it.csa.sinergia.engine.domain.exception.WorkflowInUseException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.service.WorkflowService;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantMongoDatabaseFactory;
import it.csa.sinergia.engine.infrastructure.persistence.WorkflowItemUsageMongoAdapter;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.net.ServerSocket;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Database temporaneo isolato: mai i dati dell'applicazione, nessun container Docker. */
@EnabledIfEnvironmentVariable(named = "WORKFLOW_TEST_MONGOD", matches = ".+")
class WorkflowItemUsageMongoContractTest {
    @TempDir Path temp;

    @Test
    void real_query_blocks_open_waiting_hidden_and_deleted_items_then_releases_terminal_cards() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        Process database = new ProcessBuilder(System.getenv("WORKFLOW_TEST_MONGOD"),
                "--dbpath", temp.toString(), "--bind_ip", "127.0.0.1", "--port", String.valueOf(port),
                "--quiet", "--wiredTigerCacheSizeGB", "0.25")
                .redirectErrorStream(true).redirectOutput(temp.resolve("mongo.log").toFile()).start();
        try (MongoClient client = MongoClients.create("mongodb://127.0.0.1:" + port
                + "/?serverSelectionTimeoutMS=10000")) {
            client.getDatabase("usage_test").runCommand(new Document("ping", 1));
            var adapter = new WorkflowItemUsageMongoAdapter(new MongoTemplate(
                    new TenantMongoDatabaseFactory(client, "usage_test")));
            var items = client.getDatabase("usage_test").getCollection("CaseInstances");
            // Nessun ACE o filtro di cancellazione deve sottrarre questi item al controllo.
            for (String status : List.of("Ready", "Reserved", "InProgress", "Suspended", "Completed")) {
                Document item = new Document("containerId", "v1").append("processId", "process")
                        .append("endDate", new java.util.Date())
                        .append("taskSummary", new Document("taskId", 17L).append("status", status));
                items.insertOne(item);
                assertThat(adapter.hasOpenItems("usage_test", "Case", "v1", "process")).isTrue();
                assertThat(adapter.hasStartedOpenItems("usage_test", "Case", "v1", "process")).isTrue();
                items.deleteMany(new Document());
            }
            // Attesa automatica senza task umano e riepilogo assente: rimane una pratica aperta.
            items.insertOne(new Document("containerId", "v1").append("processId", "process"));
            assertThat(adapter.hasOpenItems("usage_test", "Case", "v1", "process")).isTrue();
            assertThat(adapter.hasStartedOpenItems("usage_test", "Case", "v1", "process")).isFalse();
            items.updateMany(new Document(), new Document("$set", new Document("taskSummary", null)));
            assertThat(adapter.hasStartedOpenItems("usage_test", "Case", "v1", "process")).isFalse();
            // Riepilogo incompleto e attesa automatica restano protetti.
            for (Document summary : List.of(new Document(),
                    new Document("taskId", -2L).append("processInstanceId", 7L).append("status", "Waiting"))) {
                items.updateMany(new Document(), new Document("$set", new Document("taskSummary", summary)));
                assertThat(adapter.hasStartedOpenItems("usage_test", "Case", "v1", "process")).isTrue();
            }
            items.updateMany(new Document(), new Document("$unset", new Document("taskSummary", "")));
            items.updateMany(new Document(), new Document("$set", new Document("processInstanceId", 7L)));
            assertThat(adapter.hasStartedOpenItems("usage_test", "Case", "v1", "process")).isTrue();
            items.deleteMany(new Document());
            // Identità storica presente solo nel riepilogo.
            items.insertOne(new Document("taskSummary", new Document("containerId", "v1")
                    .append("processId", "process").append("taskId", 18L).append("status", "Ready")));
            assertThat(adapter.hasOpenItems("usage_test", "Case", "v1", "process")).isTrue();
            items.deleteMany(new Document());
            for (String terminal : List.of("Completed", "Aborted")) {
                items.insertOne(new Document("containerId", "v1").append("processId", "process")
                        .append("taskSummary", new Document("taskId", -1L).append("status", terminal)));
                assertThat(adapter.hasOpenItems("usage_test", "Case", "v1", "process")).isFalse();
                assertThat(adapter.hasStartedOpenItems("usage_test", "Case", "v1", "process")).isFalse();
            }
            // Nessuna contaminazione da altri container, processi, entità o tenant.
            items.insertOne(new Document("containerId", "v2").append("processId", "process"));
            items.insertOne(new Document("containerId", "v1").append("processId", "other"));
            client.getDatabase("other_tenant").getCollection("CaseInstances").insertOne(
                    new Document("containerId", "v1").append("processId", "process"));
            client.getDatabase("usage_test").getCollection("OtherInstances").insertOne(
                    new Document("containerId", "v1").append("processId", "process"));
            assertThat(adapter.hasOpenItems("usage_test", "Case", "v1", "process")).isFalse();
            assertEntityWithInstancesSuffixCannotLoseUsedWorkflow(client, adapter);
        } finally {
            database.destroy();
            if (!database.waitFor(15, TimeUnit.SECONDS)) database.destroyForcibly();
        }
    }

    private static void assertEntityWithInstancesSuffixCannotLoseUsedWorkflow(
            MongoClient client, WorkflowItemUsageMongoAdapter adapter) {
        // KIE a zero non basta: la pratica in Mongo non ha ancora una scheda terminale.
        client.getDatabase("usage_test").getCollection("CaseInstancesInstances").insertOne(
                new Document("containerId", "suffix-v1").append("processId", "process"));
        assertThat(adapter.hasOpenItems("usage_test", "CaseInstances", "suffix-v1", "process")).isTrue();
        var entities = mock(SinergiaEntityUseCase.class);
        var relations = mock(Workflow2EntityUseCase.class);
        var policies = mock(Policy2WorkflowUseCase.class);
        var events = mock(EventHandler.class);
        var kie = mock(BpmnContainerPort.class);
        when(kie.countActiveInstances("usage_test", "suffix-v1")).thenReturn(0L);
        var service = new WorkflowService(entities, relations, policies, events,
                mock(SinergiaWorkflowUseCase.class), kie, adapter);
        ObjectId entityId = new ObjectId();
        SinergiaWorkflow old = new SinergiaWorkflow();
        old.setId(new ObjectId());
        old.setProcess(new SinergiaProcess("suffix-v1", new ObjectId(), "process", List.of()));
        SinergiaWorkflow current = new SinergiaWorkflow();
        current.setId(new ObjectId());
        current.setProcess(new SinergiaProcess("suffix-v2", new ObjectId(), "process", List.of()));
        SinergiaEntity entity = new SinergiaEntity();
        entity.setId(entityId);
        entity.setEntityName("CaseInstances");
        entity.setWorkflows(new java.util.ArrayList<>(List.of(old, current)));
        entity.setDefaultWorkflowId(current.getId());
        when(entities.findById(entityId, "usage_test")).thenReturn(entity);
        when(relations.findByWorkflowId(old.getId(), "usage_test")).thenReturn(
                new Workflow2Entity(new ObjectId(), old.getId(), List.of(entityId)));
        assertThatThrownBy(() -> service.deleteById(old.getId(), entityId, "usage_test", "admin"))
                .isInstanceOf(WorkflowInUseException.class);
        verify(entities, never()).update(any(), anyString(), anyString());
        verify(entities, never()).simpleUpdate(any(), anyString(), anyString());
        verify(relations, never()).create(any(), anyString(), anyString());
        verifyNoInteractions(policies, events);
        assertThat(entity.getWorkflows()).containsExactly(old, current);
    }
}
