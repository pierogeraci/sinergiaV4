package it.csa.sinergia.engine.domain.service.bpmn;

import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Issue;
import org.junit.jupiter.api.Test;

import java.util.List;

import static it.csa.sinergia.engine.domain.service.bpmn.BpmnGatewayNormalizer.*;
import static org.junit.jupiter.api.Assertions.*;

class BpmnGatewayNormalizerTest {

    static final String COND = "<bpmn2:conditionExpression xsi:type=\"bpmn2:tFormalExpression\" "
            + "language=\"http://www.java.com/java\"><![CDATA[return \"OK\".equals(esito) && a < b;]]></bpmn2:conditionExpression>";

    /** Gateway _g con flussi _f1 (c1) e _f2 (c2). */
    static String bpmn(String gatewayAttrs, String c1, String c2, boolean droolsNs) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" "
                + "xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\""
                + (droolsNs ? " xmlns:drools=\"http://www.jboss.org/drools\"" : "")
                + " id=\"_d\" targetNamespace=\"http://www.omg.org/bpmn20\">"
                + "<bpmn2:process id=\"p\" isExecutable=\"true\">"
                + "<bpmn2:startEvent id=\"_s\"/>"
                + "<bpmn2:exclusiveGateway id=\"_g\" " + gatewayAttrs + "/>"
                + "<bpmn2:endEvent id=\"_e1\"/><bpmn2:endEvent id=\"_e2\"/>"
                + "<bpmn2:sequenceFlow id=\"_f0\" sourceRef=\"_s\" targetRef=\"_g\"/>"
                + "<bpmn2:sequenceFlow id=\"_f1\" sourceRef=\"_g\" targetRef=\"_e1\">" + c1 + "</bpmn2:sequenceFlow>"
                + "<bpmn2:sequenceFlow id=\"_f2\" sourceRef=\"_g\" targetRef=\"_e2\">" + c2 + "</bpmn2:sequenceFlow>"
                + "</bpmn2:process></bpmn2:definitions>";
    }

    private static String bpmnWithErrors(String errors) {
        return "<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" "
                + "xmlns:drools=\"http://www.jboss.org/drools\">"
                + "<bpmn2:error id=\"ERR_RIAPERTURA\" errorCode=\"ERR_RIAPERTURA\"/>"
                + errors
                + "<bpmn2:process id=\"p\"><bpmn2:boundaryEvent id=\"_catch\">"
                + "<bpmn2:errorEventDefinition errorRef=\"ERR_RIAPERTURA\"/>"
                + "</bpmn2:boundaryEvent></bpmn2:process></bpmn2:definitions>";
    }

    private static String attr(String bpmn, String name) {
        var m = java.util.regex.Pattern.compile("<bpmn2:exclusiveGateway[^>]* " + name + "=\"([^\"]*)\"").matcher(bpmn);
        return m.find() ? m.group(1) : null;
    }

    @Test
    void defaultOnlyGetsDgAndIsStableWhenRepeated() {
        var r = normalize(bpmn("default=\"_f2\"", COND, "", true));
        assertTrue(r.changed());
        assertTrue(r.issues().isEmpty());
        assertEquals("_f2", attr(r.bpmn(), "drools:dg"));
        assertEquals("_f2", attr(r.bpmn(), "default"));
        assertTrue(r.bpmn().contains("<![CDATA[return \"OK\".equals(esito) && a < b;]]>"), "CDATA conservato");
        var again = normalize(r.bpmn());
        assertFalse(again.changed());
        assertSame(r.bpmn(), again.bpmn());
    }

    @Test
    void droolsNamespaceIsDeclaredWhenMissing() {
        var r = normalize(bpmn("default=\"_f2\"", COND, "", false));
        assertTrue(r.changed());
        assertTrue(r.bpmn().contains("xmlns:drools=\"http://www.jboss.org/drools\""));
        assertEquals("_f2", attr(r.bpmn(), "drools:dg"));
        assertFalse(normalize(r.bpmn()).changed());
    }

    @Test
    void dgOnlyGivesDefault() {
        assertEquals("_f2", attr(normalize(bpmn("drools:dg=\"_f2\"", COND, "", true)).bpmn(), "default"));
        var named = normalize(bpmn("drools:dg=\"Riapri : _f2\"", COND, "", true));
        assertEquals("_f2", attr(named.bpmn(), "default"));
        assertEquals("Riapri : _f2", attr(named.bpmn(), "drools:dg"), "il valore di dg non viene riscritto");
        assertTrue(named.issues().isEmpty());
    }

    @Test
    void consistentGatewayIsUntouched() {
        String xml = bpmn("default=\"_f2\" drools:dg=\"_f2\"", COND, "", true);
        var r = normalize(xml);
        assertFalse(r.changed());
        assertSame(xml, r.bpmn());
        assertTrue(r.issues().isEmpty());
        assertTrue(normalize(bpmn("default=\"_f2\" drools:dg=\"X : _f2\"", COND, "", true)).issues().isEmpty());
    }

    @Test
    void mismatchIsReportedNotResolved() {
        var r = normalize(bpmn("default=\"_f1\" drools:dg=\"_f2\"", COND, "", true));
        assertFalse(r.changed());
        assertEquals(List.of(new Issue(ISSUE_DEFAULT_MISMATCH, "_g", java.util.Map.of("default", "_f1", "dg", "_f2"))), r.issues());
    }

    @Test
    void defaultThatIsNotAnOutgoingFlowIsReported() {
        var r = normalize(bpmn("default=\"_f0\"", COND, COND, true));
        assertFalse(r.changed());
        assertEquals(List.of(new Issue(ISSUE_DEFAULT_NOT_OUTGOING, "_g", java.util.Map.of("flow", "_f0"))), r.issues());
        assertEquals(ISSUE_DEFAULT_NOT_OUTGOING,
                normalize(bpmn("drools:dg=\"Nome : _zz\"", COND, COND, true)).issues().get(0).code());
    }

    @Test
    void everyNonDefaultBranchNeedsACondition() {
        // Con default: il ramo non di default senza condizione fa fallire il deploy su KIE.
        var withDefault = normalize(bpmn("default=\"_f2\" drools:dg=\"_f2\"", "", "", true));
        assertEquals(List.of(new Issue(ISSUE_BRANCH_WITHOUT_CONDITION, "_f1", java.util.Map.of("gateway", "_g"))), withDefault.issues());
        // Senza default: tutti i rami.
        var none = normalize(bpmn("", "", "", true));
        assertEquals(List.of("_f1", "_f2"), none.issues().stream().map(Issue::elementId).toList());
        assertTrue(normalize(bpmn("", COND, COND, true)).issues().isEmpty());
        // Condizione vuota = assente.
        var blank = normalize(bpmn("", COND, "<bpmn2:conditionExpression xsi:type=\"bpmn2:tFormalExpression\">  </bpmn2:conditionExpression>", true));
        assertEquals("_f2", blank.issues().get(0).elementId());
    }

    @Test
    void convergingGatewayAndNestedGatewayAreHandled() {
        String converging = "<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\">"
                + "<bpmn2:process id=\"p\"><bpmn2:exclusiveGateway id=\"_g\"/><bpmn2:endEvent id=\"_e\"/>"
                + "<bpmn2:sequenceFlow id=\"_a\" sourceRef=\"_x\" targetRef=\"_g\"/>"
                + "<bpmn2:sequenceFlow id=\"_b\" sourceRef=\"_g\" targetRef=\"_e\"/></bpmn2:process></bpmn2:definitions>";
        var r = normalize(converging);
        assertFalse(r.changed());
        assertTrue(r.issues().isEmpty());

        String nested = bpmn("default=\"_f2\"", COND, "", true)
                .replace("<bpmn2:process id=\"p\" isExecutable=\"true\">", "<bpmn2:process id=\"p\"><bpmn2:subProcess id=\"_sp\">")
                .replace("</bpmn2:process>", "</bpmn2:subProcess></bpmn2:process>");
        assertEquals("_f2", attr(normalize(nested).bpmn(), "drools:dg"));
    }

    @Test
    void identicalErrorDefinitionsAreRemovedButReferencesRemain() {
        // Come nell'output reale dell'editor: due definizioni identiche con lo stesso id.
        String xml = bpmnWithErrors("<bpmn2:error errorCode=\"ERR_RIAPERTURA\" id=\"ERR_RIAPERTURA\"/>");
        var result = normalize(xml);
        assertTrue(result.changed());
        assertTrue(result.issues().isEmpty());
        assertEquals(1, occurrences(result.bpmn(), "<bpmn2:error "));
        assertEquals(1, occurrences(result.bpmn(), "errorRef=\"ERR_RIAPERTURA\""));
        var again = normalize(result.bpmn());
        assertEquals(result.bpmn(), again.bpmn());
        assertFalse(again.changed());
    }

    @Test
    void conflictingDefinitionsWithSameIdArePreservedAndReported() {
        String xml = bpmnWithErrors("<bpmn2:error id=\"ERR_RIAPERTURA\" errorCode=\"DIFFERENT\"/>");
        var result = normalize(xml);
        assertFalse(result.changed());
        assertEquals(2, occurrences(result.bpmn(), "<bpmn2:error "));
        assertEquals(List.of(new Issue(ISSUE_ERROR_DEFINITION_CONFLICT, "ERR_RIAPERTURA",
                java.util.Map.of("id", "ERR_RIAPERTURA"))), result.issues());
    }

    @Test
    void unrelatedErrorsAndErrorEventDefinitionsAreNotDeduplicated() {
        String xml = "<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\">"
                + "<bpmn2:error id=\"E1\" errorCode=\"C1\"/><bpmn2:error id=\"E2\" errorCode=\"C2\"/>"
                + "<bpmn2:process id=\"p\"><bpmn2:errorEventDefinition id=\"D1\" errorRef=\"E1\"/>"
                + "<bpmn2:errorEventDefinition id=\"D1\" errorRef=\"E1\"/></bpmn2:process></bpmn2:definitions>";
        var result = normalize(xml);
        assertFalse(result.changed());
        assertTrue(result.issues().isEmpty());
        assertEquals(2, occurrences(result.bpmn(), "<bpmn2:error "));
        assertEquals(2, occurrences(result.bpmn(), "<bpmn2:errorEventDefinition "));
    }

    @Test
    void errorsWithoutIdsAreNotMistakenForDuplicates() {
        String xml = "<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\">"
                + "<bpmn2:error errorCode=\"C1\"/><bpmn2:error errorCode=\"C1\"/>"
                + "</bpmn2:definitions>";
        var result = normalize(xml);
        assertFalse(result.changed());
        assertTrue(result.issues().isEmpty());
        assertEquals(2, occurrences(result.bpmn(), "<bpmn2:error "));
    }

    @Test
    void unsupportedElementsAndCustomTasksAreReportedWithoutChangingThemIncludingNestedTasks() {
        String xml = definitions("<bpmn2:process id='p'>"
                + "<bpmn2:serviceTask id='service' name='Java service'/>"
                + "<bpmn2:sendTask id='send'/>"
                + "<bpmn2:receiveTask id='receive'/>"
                + customTask("log", "Log")
                + customTask("rest", "Rest")
                + customTask("email", "Email")
                + customTask("webservice", "WebService")
                + "<bpmn2:endEvent id='message-end'><bpmn2:messageEventDefinition id='message-def'/></bpmn2:endEvent>"
                + "<bpmn2:subProcess id='nested'><bpmn2:serviceTask id='nested-service'/></bpmn2:subProcess>"
                + "</bpmn2:process>");

        var result = normalize(xml);

        assertFalse(result.changed());
        assertEquals(xml, result.bpmn(), "i nodi vietati restano nella bozza senza modifiche");
        assertEquals(List.of("service", "send", "receive", "log", "rest", "email", "webservice",
                        "message-end", "nested-service"),
                result.issues().stream().map(Issue::elementId).toList());
        assertTrue(result.issues().stream().allMatch(i -> ISSUE_ELEMENT_NOT_ALLOWED.equals(i.code())));
        assertEquals("serviceTask", result.issues().get(0).params().get("type"));
        assertEquals("task", result.issues().get(3).params().get("type"));
        assertEquals("Log", result.issues().get(3).params().get("taskType"));
        assertEquals("messageEventDefinition", result.issues().get(7).params().get("type"));
        assertEquals("endEvent", result.issues().get(7).params().get("eventType"));
    }

    @Test
    void supportedTaskAndEventTypesDoNotProduceUnsupportedElementIssues() {
        String xml = definitions("<bpmn2:process id='p'>"
                + "<bpmn2:scriptTask id='script'/>"
                + "<bpmn2:userTask id='user'/>"
                + "<bpmn2:businessRuleTask id='rule'/>"
                + "<bpmn2:callActivity id='call'/>"
                + "<bpmn2:intermediateCatchEvent id='signal-wait'><bpmn2:signalEventDefinition/></bpmn2:intermediateCatchEvent>"
                + "<bpmn2:intermediateThrowEvent id='signal-send'><bpmn2:signalEventDefinition/></bpmn2:intermediateThrowEvent>"
                + "</bpmn2:process>");

        assertTrue(normalize(xml).issues().isEmpty());
    }

    private static String definitions(String body) {
        return "<bpmn2:definitions xmlns:bpmn2='http://www.omg.org/spec/BPMN/20100524/MODEL'>"
                + body + "</bpmn2:definitions>";
    }

    private static String customTask(String id, String taskName) {
        return "<bpmn2:task id='" + id + "' name='Custom work item'>"
                + "<bpmn2:ioSpecification><bpmn2:dataInput id='" + id + "-name' name='TaskName'/>"
                + "</bpmn2:ioSpecification><bpmn2:dataInputAssociation targetRef='" + id + "-name'>"
                + "<bpmn2:assignment><bpmn2:from>" + taskName + "</bpmn2:from></bpmn2:assignment>"
                + "</bpmn2:dataInputAssociation></bpmn2:task>";
    }

    private static int occurrences(String text, String needle) {
        int count = 0;
        for (int from = 0; (from = text.indexOf(needle, from)) >= 0; from += needle.length()) count++;
        return count;
    }

    @Test
    void invalidXmlAndDoctypeAreRejected() {
        assertThrows(InvalidXmlException.class, () -> normalize("<a>"));
        assertThrows(InvalidXmlException.class, () -> normalize(""));
        assertThrows(InvalidXmlException.class, () -> normalize(
                "<?xml version=\"1.0\"?><!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><x>&e;</x>"));
    }
}
