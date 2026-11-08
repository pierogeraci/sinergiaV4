package it.csa.sinergia.engine.infrastructure.jbpmn;

import it.csa.sinergia.engine.domain.service.bpmn.BpmnKjarBuilder;
import it.csa.sinergia.engine.domain.service.bpmn.BpmnProcessIdentity;
import it.csa.sinergia.engine.domain.service.bpmn.BpmnSvgValidator;
import it.csa.sinergia.engine.infrastructure.workflow.KieServicesClientFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.kie.server.api.marshalling.MarshallingFormat;
import org.kie.server.client.KieServicesFactory;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.zip.ZipInputStream;
import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Prova opt-in su KIE reale: crea e rimuove esclusivamente un container univoco del test. */
@EnabledIfEnvironmentVariable(named = "BPMN_KIE_TEST", matches = "true")
class BpmnDiagramKieTest {
    @Test
    void javaKjarSvgIsActuallyServedByKieWithoutChangingExistingContainers() throws Exception {
        var config = KieServicesFactory.newRestConfiguration(
                required("KIE_SERVER_URL"), required("KIE_SERVER_USER"), required("KIE_SERVER_PASSWORD"));
        config.setMarshallingFormat(MarshallingFormat.JSON);
        config.setTimeout(120_000);
        var client = KieServicesFactory.newKieServicesClient(config);
        var factory = mock(KieServicesClientFactory.class);
        when(factory.getClientForTenant("diagram-test")).thenReturn(client);
        var adapter = new KieBpmnContainerAdapter(factory);
        ReflectionTestUtils.setField(adapter, "mavenRepository", required("BPMN_MAVEN_REPOSITORY"));
        var before = containerIds(client.listContainers().getResult().getContainers());
        String unique = UUID.randomUUID().toString().replace("-", "");
        String cid = "diagram-test-" + unique;
        String processId = "diagram." + unique;
        String bpmn = new String(getClass().getResourceAsStream("/bpmn/approval-process.bpmn2").readAllBytes(),
                StandardCharsets.UTF_8);
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"200\" height=\"100\">"
                + "<rect id=\"diagram-test-marker\" width=\"180\" height=\"80\"/></svg>";
        var kjar = new BpmnKjarBuilder().build(BpmnProcessIdentity.apply(bpmn, processId, "Diagramma test"),
                svg, "it.csa.sinergia.diagramtest", "diagram-" + unique, "1.0.0");
        String expectedPath = kjar.packageName().replace('.', '/') + "/" + processId + "-svg.svg";
        try (var zip = new ZipInputStream(new ByteArrayInputStream(kjar.jarBytes()))) {
            boolean found = false;
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (expectedPath.equals(entry.getName())) found = true;
            }
            assertTrue(found, expectedPath);
        }
        assertFalse(before.contains(cid));
        adapter.installArtifact(kjar);
        try {
            assertTrue(adapter.createContainer("diagram-test", cid, kjar).started());
            assertTrue(adapter.findContainer("diagram-test", cid).orElseThrow().started());
            assertTrue(adapter.findProcess("diagram-test", cid, processId).isPresent());
            String image = adapter.getProcessImage("diagram-test", cid, processId);
            BpmnSvgValidator.requireValid(image);
            assertTrue(image.contains("diagram-test-marker"), "KIE deve servire l'SVG incluso nel KJAR Java");
            System.out.println("KIE SVG verificato: " + expectedPath
                    + " -> /containers/" + cid + "/images/processes/" + processId);
        } finally {
            if (adapter.containerExists("diagram-test", cid)) adapter.disposeContainer("diagram-test", cid);
        }
        assertEquals(before, containerIds(client.listContainers().getResult().getContainers()));
    }

    private static Set<String> containerIds(java.util.List<org.kie.server.api.model.KieContainerResource> list) {
        return list.stream().map(org.kie.server.api.model.KieContainerResource::getContainerId)
                .collect(Collectors.toSet());
    }

    private static String required(String key) {
        String value = System.getenv(key);
        assertNotNull(value, "Variabile di test mancante: " + key);
        assertFalse(value.isBlank(), "Variabile di test vuota: " + key);
        return value;
    }
}
