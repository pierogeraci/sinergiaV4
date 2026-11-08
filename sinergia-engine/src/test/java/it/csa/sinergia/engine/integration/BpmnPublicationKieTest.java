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

    private static int containerCount(BpmnContainerPort port, String id) {
        return port.findContainer("tenant_a", id).isPresent() ? 1 : 0;
    }
}
