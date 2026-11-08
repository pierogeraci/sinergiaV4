package it.csa.sinergia.engine.domain.service.bpmn;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/** Id e nome del processo allineati a chiave e nome scelti nell'Admin, con i riferimenti interni. */
class BpmnProcessIdentityTest {

    /** Forma prodotta dall'editor per un processo nuovo: id e nome «default», pool e diagramma che lo citano. */
    private static final String EDITOR_DEFAULT = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" \
            xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI" xmlns:drools="http://www.jboss.org/drools" \
            xmlns:bpsim="http://www.bpsim.org/schemas/1.0" id="_d">\
            <bpmn2:collaboration id="_c"><bpmn2:participant id="_p" name="Pool Participant" processRef="default"/></bpmn2:collaboration>\
            <bpmn2:process id="default" drools:packageName="com.example" name="default" isExecutable="true">\
            <bpmn2:startEvent id="_s"/></bpmn2:process>\
            <bpmndi:BPMNDiagram><bpmndi:BPMNPlane bpmnElement="default"/></bpmndi:BPMNDiagram>\
            <bpsim:Scenario id="default" name="Simulationscenario"><bpsim:ElementParameters elementRef="_s"/></bpsim:Scenario>\
            </bpmn2:definitions>""";

    @Test
    void renamesProcessAndItsReferences() {
        String out = BpmnProcessIdentity.apply(EDITOR_DEFAULT, "sinergia.processo", "processo start stop");
        assertTrue(out.matches("(?s).*<bpmn2:process [^>]*id=\"sinergia.processo\".*"), out);
        assertTrue(out.contains("name=\"processo start stop\""), out);
        assertTrue(out.contains("processRef=\"sinergia.processo\""), out);
        assertTrue(out.contains("bpmnElement=\"sinergia.processo\""), out);
        // Lo scenario di simulazione ha un id proprio che coincide per caso: non è un riferimento al processo.
        assertTrue(out.contains("<bpsim:Scenario id=\"default\""), out);
        assertTrue(out.contains("elementRef=\"_s\""), out);
        assertFalse(out.contains("processRef=\"default\"") || out.contains("bpmnElement=\"default\""), out);
    }

    @Test
    void alreadyAlignedTextIsReturnedUnchanged() {
        String aligned = BpmnProcessIdentity.apply(EDITOR_DEFAULT, "sinergia.processo", "Processo");
        assertSame(aligned, BpmnProcessIdentity.apply(aligned, "sinergia.processo", "Processo"));
    }

    @Test
    void blankNameKeepsTheExistingName() {
        String out = BpmnProcessIdentity.apply(EDITOR_DEFAULT, "chiave", "  ");
        assertTrue(out.contains("id=\"chiave\""));
        assertTrue(out.contains("name=\"default\""));
    }

    @Test
    void alignedProcessBuildsAKjarWithTheKeyAsProcessId() throws Exception {
        String bpmn = new String(getClass().getResourceAsStream("/bpmn/approval-process.bpmn2").readAllBytes(),
                StandardCharsets.UTF_8);
        String out = BpmnProcessIdentity.apply(bpmn, "approvazione.fatture", "Approvazione fatture");
        var kjar = new BpmnKjarBuilder().build(out,
                "<svg xmlns=\"http://www.w3.org/2000/svg\"><rect width=\"100\" height=\"50\"/></svg>",
                "it.csa.sinergia.process", "tenant.approvazione.fatture", "1.0.1");
        assertEquals("approvazione.fatture", kjar.processId());
    }

    @Test
    void documentWithoutASingleProcessIsLeftToTheKjarValidation() {
        String none = "<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\"/>";
        assertSame(none, BpmnProcessIdentity.apply(none, "chiave", "Nome"));
    }

    @Test
    void malformedXmlIsRejected() {
        assertThrows(BpmnGatewayNormalizer.InvalidXmlException.class,
                () -> BpmnProcessIdentity.apply("<non chiuso", "chiave", "Nome"));
    }
}
