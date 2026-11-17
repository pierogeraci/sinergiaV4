package it.csa.sinergia.engine.integration;

import it.csa.sinergia.engine.application.outputport.BpmnContainerPort;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Status;
import it.csa.sinergia.engine.domain.service.BpmnPublicationService;
import it.csa.sinergia.engine.domain.service.BpmnPublicationServiceTest;
import it.csa.sinergia.engine.infrastructure.jbpmn.KieBpmnContainerAdapter;
import it.csa.sinergia.engine.infrastructure.workflow.KieServicesClientFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.kie.server.api.marshalling.MarshallingFormat;
import org.kie.server.client.KieServicesConfiguration;
import org.kie.server.client.KieServicesFactory;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Pubblicazione su un KIE Server locale reale. Attiva con KIE_TEST_URL (es.
 * http://127.0.0.1:18180/kie-server/services/rest/server) e KIE_SERVER_USER/KIE_SERVER_PASSWORD.
 * Ogni prova usa una chiave nuova e rimuove il proprio container.
 */
@EnabledIfEnvironmentVariable(named = "KIE_TEST_URL", matches = ".+")
class BpmnPublicationKieTest {
    private static final String SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"200\" height=\"100\">"
            + "<rect width=\"180\" height=\"80\"/></svg>";

    @Test
    void realKiePublishesVerifiesAndCleansUp() throws Exception {
        KieServicesConfiguration conf = KieServicesFactory.newRestConfiguration(System.getenv("KIE_TEST_URL"),
                System.getenv("KIE_SERVER_USER"), System.getenv("KIE_SERVER_PASSWORD"));
        conf.setMarshallingFormat(MarshallingFormat.JSON);
        conf.setTimeout(120_000);
        var factory = mock(KieServicesClientFactory.class);
        when(factory.getClientForTenant(anyString())).thenReturn(KieServicesFactory.newKieServicesClient(conf));
        var adapter = new KieBpmnContainerAdapter(factory);
        ReflectionTestUtils.setField(adapter, "mavenRepository", System.getProperty("user.home") + "/.m2/repository");

        String bpmn = new String(getClass().getResourceAsStream("/bpmn/prova-completa.bpmn2").readAllBytes(), StandardCharsets.UTF_8);
        var repo = new BpmnPublicationServiceTest.InMemoryRepository();
        var service = new BpmnPublicationService(repo, adapter, Duration.ofSeconds(150), Duration.ofSeconds(1));
        String key = "kie-test-" + System.currentTimeMillis();
        var draft = repo.createDraft("tenant_a", key, "Prova", bpmn, List.of(), "admin");
        draft.setSvg(SVG);
        String id = draft.getId();

        var published = service.publish("tenant_a", id, "admin");
        try {
            assertEquals(Status.PUBLISHED, published.getStatus(), published.getFailureCode() + " " + published.getFailureDetail());
            var state = adapter.findContainer("tenant_a", published.getContainerId()).orElseThrow();
            assertTrue(state.started());
            assertEquals(0, adapter.countActiveInstances("tenant_a", published.getContainerId()));
            var process = adapter.findProcess("tenant_a", published.getContainerId(), key).orElseThrow();
            assertTrue(process.variables().keySet().containsAll(List.of("esito", "responsabile", "itemId")), process.variables().toString());

            int containersBefore = containerCount(adapter, published.getContainerId());
            var again = service.publish("tenant_a", id, "admin");
            assertEquals(published.getContainerId(), again.getContainerId());
            assertEquals(containersBefore, containerCount(adapter, published.getContainerId()));

            // Ritiro: nessun workflow di entità lo usa, nessuna istanza attiva -> container rimosso davvero.
            var unpublication = new it.csa.sinergia.engine.domain.service.BpmnUnpublicationService(repo, adapter,
                    (db, containerId) -> List.of());
            assertTrue(unpublication.usage("tenant_a", id).unpublishable());
            assertEquals(Status.UNPUBLISHED, unpublication.unpublish("tenant_a", id, "admin").getStatus());
            assertFalse(adapter.containerExists("tenant_a", published.getContainerId()));
        } finally {
            if (published.getContainerId() != null && adapter.containerExists("tenant_a", published.getContainerId())) {
                adapter.disposeContainer("tenant_a", published.getContainerId());
            }
            if (published.getContainerId() != null) {
                assertTrue(adapter.findContainer("tenant_a", published.getContainerId()).isEmpty());
            }
        }
    }

    @Test
    void realKieRejectedBpmnLeavesFailedVersionAndNoContainer() throws Exception {
        KieServicesConfiguration conf = KieServicesFactory.newRestConfiguration(System.getenv("KIE_TEST_URL"),
                System.getenv("KIE_SERVER_USER"), System.getenv("KIE_SERVER_PASSWORD"));
        conf.setMarshallingFormat(MarshallingFormat.JSON);
        conf.setTimeout(120_000);
        var factory = mock(KieServicesClientFactory.class);
        when(factory.getClientForTenant(anyString())).thenReturn(KieServicesFactory.newKieServicesClient(conf));
        var adapter = new KieBpmnContainerAdapter(factory);
        ReflectionTestUtils.setField(adapter, "mavenRepository", System.getProperty("user.home") + "/.m2/repository");

        // BPMN ben formato ma con script non compilabile: KIE rifiuta il container.
        String bpmn = new String(getClass().getResourceAsStream("/bpmn/approval-process.bpmn2").readAllBytes(), StandardCharsets.UTF_8)
                .replace("<bpmn2:userTask id=\"_approve\" name=\"Approve\">",
                        "<bpmn2:scriptTask id=\"_approve\" name=\"Approve\" scriptFormat=\"http://www.java.com/java\">"
                                + "<bpmn2:script>int x = ;</bpmn2:script>")
                .replace("</bpmn2:userTask>", "</bpmn2:scriptTask>");
        var repo = new BpmnPublicationServiceTest.InMemoryRepository();
        var service = new BpmnPublicationService(repo, adapter, Duration.ofSeconds(150), Duration.ofSeconds(1));
        var draft = repo.createDraft("tenant_a", "kie-bad-" + System.currentTimeMillis(), "Rotto", bpmn, List.of(), "admin");
        draft.setSvg(SVG);
        String id = draft.getId();

        var result = service.publish("tenant_a", id, "admin");
        assertEquals(Status.FAILED, result.getStatus());
        assertNotNull(result.getFailureCode());
        assertNull(result.getContainerId());
        String containerId = "tenant_a." + result.getProcessKey() + "_1.0." + result.getVersion();
        assertTrue(adapter.findContainer("tenant_a", containerId).isEmpty(), "nessun container residuo");
        System.out.println("KIE-REJECT " + result.getFailureCode() + ": " + result.getFailureDetail());
    }

    @Test
    void realKieProcessCompletedDuringTestStartIsPublished() throws Exception {
        KieServicesConfiguration conf = KieServicesFactory.newRestConfiguration(System.getenv("KIE_TEST_URL"),
                System.getenv("KIE_SERVER_USER"), System.getenv("KIE_SERVER_PASSWORD"));
        conf.setMarshallingFormat(MarshallingFormat.JSON);
        conf.setTimeout(120_000);
        var factory = mock(KieServicesClientFactory.class);
        when(factory.getClientForTenant(anyString())).thenReturn(KieServicesFactory.newKieServicesClient(conf));
        var adapter = new KieBpmnContainerAdapter(factory);
        ReflectionTestUtils.setField(adapter, "mavenRepository", System.getProperty("user.home") + "/.m2/repository");

        // Nessuno stato di attesa: l'istanza è già COMPLETED al ritorno dell'avvio e KIE darebbe 404 all'abort.
        // Lo script fallisce se la variabile di prova non arriva: verifica che KIE accetti la variabile non dichiarata.
        String bpmn = new String(getClass().getResourceAsStream("/bpmn/approval-process.bpmn2").readAllBytes(), StandardCharsets.UTF_8)
                .replace("<bpmn2:userTask id=\"_approve\" name=\"Approve\">",
                        "<bpmn2:scriptTask id=\"_approve\" name=\"Approve\" scriptFormat=\"http://www.java.com/java\">")
                .replace("</bpmn2:userTask>", "<bpmn2:script>if (!Boolean.TRUE.equals(kcontext.getVariable(\"sinergiaPublicationTest\"))) throw new RuntimeException(\"variabile di prova assente\");</bpmn2:script></bpmn2:scriptTask>");
        var repo = new BpmnPublicationServiceTest.InMemoryRepository();
        var service = new BpmnPublicationService(repo, adapter, Duration.ofSeconds(150), Duration.ofSeconds(1));
        var draft = repo.createDraft("tenant_a", "kie-auto-" + System.currentTimeMillis(), "Automatico", bpmn, List.of(), "admin");
        draft.setSvg(SVG);
        String id = draft.getId();

        var published = service.publish("tenant_a", id, "admin");
        try {
            assertEquals(Status.PUBLISHED, published.getStatus(), published.getFailureCode() + " " + published.getFailureDetail());
            assertEquals(0, adapter.countActiveInstances("tenant_a", published.getContainerId()));
        } finally {
            if (published.getContainerId() != null) {
                adapter.disposeContainer("tenant_a", published.getContainerId());
            }
        }
    }

    /**
     * Gruppo tecnico aggiunto in pubblicazione: ogni forma di assegnazione nasce Ready, l'utente tecnico KIE la prende
     * in carico e il processo arriva alla fine passando per rami paralleli, sottoprocesso e gateway esclusivo.
     * Con un gruppo che l'utente tecnico non possiede, KIE rifiuta il claim e la diagnostica lo riconosce.
     */
    @Test
    void realKieTechnicalGroupLetsTheTechnicalUserDriveEveryTask() throws Exception {
        KieServicesConfiguration conf = KieServicesFactory.newRestConfiguration(System.getenv("KIE_TEST_URL"),
                System.getenv("KIE_SERVER_USER"), System.getenv("KIE_SERVER_PASSWORD"));
        conf.setMarshallingFormat(MarshallingFormat.JSON);
        conf.setTimeout(120_000);
        var client = KieServicesFactory.newKieServicesClient(conf);
        var factory = mock(KieServicesClientFactory.class);
        when(factory.getClientForTenant(anyString())).thenReturn(client);
        var adapter = new KieBpmnContainerAdapter(factory);
        ReflectionTestUtils.setField(adapter, "mavenRepository", System.getProperty("user.home") + "/.m2/repository");
        String user = System.getenv("KIE_SERVER_USER");
        String group = System.getenv().getOrDefault("KIE_TECHNICAL_GROUP", "kie-server");
        var processes = client.getServicesClient(org.kie.server.client.ProcessServicesClient.class);
        var tasks = client.getServicesClient(org.kie.server.client.UserTaskServicesClient.class);

        String bpmn = new String(getClass().getResourceAsStream("/bpmn/gruppo-tecnico.bpmn2").readAllBytes(), StandardCharsets.UTF_8);
        var repo = new BpmnPublicationServiceTest.InMemoryRepository();
        var service = new BpmnPublicationService(repo, adapter, Duration.ofSeconds(150), Duration.ofSeconds(1), group);
        String key = "kie-group-" + System.currentTimeMillis();
        var draft = repo.createDraft("tenant_a", key, "Gruppo tecnico", bpmn, List.of(), "admin");
        draft.setSvg(SVG);
        var published = service.publish("tenant_a", draft.getId(), "admin");
        String containerId = published.getContainerId();
        List<Long> started = new java.util.ArrayList<>();
        try {
            assertEquals(Status.PUBLISHED, published.getStatus(), published.getFailureCode() + " " + published.getFailureDetail());

            // gruppi valorizzato + ramo di default; gruppi assente + ramo condizionato.
            for (var variables : List.<java.util.Map<String, Object>>of(java.util.Map.of("gruppi", "ufficio"),
                    java.util.Map.of("esito", "NO"))) {
                long pid = processes.startProcess(containerId, key, variables);
                started.add(pid);
                java.util.Map<String, List<String>> owners = new java.util.TreeMap<>();
                for (int step = 0; step < 20; step++) {
                    assertTrue(tasks.findTasksByStatusByProcessInstanceId(pid, List.of("Created", "Reserved"), 0, 50).isEmpty(),
                            "nessun task Created/Reserved: il motore vede solo i Ready");
                    var ready = tasks.findTasksByStatusByProcessInstanceId(pid, List.of("Ready"), 0, 50);
                    if (ready.isEmpty()) break;
                    for (var task : ready) {
                        var instance = tasks.getTaskInstance(containerId, task.getId(), false, false, true);
                        owners.put(task.getName(), instance.getPotentialOwners());
                        tasks.claimTask(containerId, task.getId(), user);
                        tasks.startTask(containerId, task.getId(), user);
                        tasks.completeTask(containerId, task.getId(), user, java.util.Map.of());
                    }
                }
                System.out.println("KIE-GROUP " + variables + " -> " + owners);
                assertEquals(java.util.Set.of("Senza gruppo", "Gruppo di business", "Solo attore", "Gruppo da espressione",
                        "Gruppo tecnico già presente"), owners.keySet());
                owners.values().forEach(o -> assertTrue(o.contains(group), o.toString()));
                assertEquals(1, owners.get("Gruppo tecnico già presente").stream().filter(group::equals).count());
                assertTrue(owners.get("Gruppo di business").contains("ufficio"));
                assertTrue(owners.get("Solo attore").contains("mario"));
                assertEquals(2, processes.getProcessInstance(containerId, pid).getState(), "processo completato");
                var ends = processes.findNodeInstancesByType(containerId, pid, "END", 0, 100).stream()
                        .map(org.kie.server.api.model.instance.NodeInstance::getName).toList();
                assertTrue(ends.contains(variables.containsKey("esito") ? "Rifiutato" : "Approvato"), ends.toString());
            }
        } finally {
            for (Long pid : started) {
                try { processes.abortProcessInstance(containerId, pid); } catch (RuntimeException ignored) { }
            }
            if (containerId != null && adapter.containerExists("tenant_a", containerId)) {
                adapter.disposeContainer("tenant_a", containerId);
            }
        }

        // Gruppo che l'utente tecnico non possiede: task Ready ma claim negato, riconosciuto dalla diagnostica.
        var denied = new BpmnPublicationService(repo, adapter, Duration.ofSeconds(150), Duration.ofSeconds(1), "gruppo-non-posseduto");
        var other = repo.createDraft("tenant_a", key + "-neg", "Gruppo non posseduto", bpmn, List.of(), "admin");
        other.setSvg(SVG);
        var negative = denied.publish("tenant_a", other.getId(), "admin");
        String negContainer = negative.getContainerId();
        Long negPid = null;
        try {
            assertEquals(Status.PUBLISHED, negative.getStatus(), negative.getFailureCode() + " " + negative.getFailureDetail());
            negPid = processes.startProcess(negContainer, key + "-neg");
            var ready = tasks.findTasksByStatusByProcessInstanceId(negPid, List.of("Ready"), 0, 50);
            assertEquals(1, ready.size());
            long taskId = ready.get(0).getId();
            RuntimeException error = assertThrows(RuntimeException.class, () -> tasks.claimTask(negContainer, taskId, user));
            System.out.println("KIE-GROUP-DENIED " + error.getMessage());
            assertTrue((boolean) ReflectionTestUtils.invokeMethod(
                    it.csa.sinergia.engine.infrastructure.workflow.JbpmWorkflowEngine.class, "isPermissionDenied", error));
        } finally {
            if (negPid != null) {
                try { processes.abortProcessInstance(negContainer, negPid); } catch (RuntimeException ignored) { }
            }
            if (negContainer != null && adapter.containerExists("tenant_a", negContainer)) {
                adapter.disposeContainer("tenant_a", negContainer);
            }
        }
    }

    private static int containerCount(BpmnContainerPort port, String id) {
        return port.findContainer("tenant_a", id).isPresent() ? 1 : 0;
    }
}
