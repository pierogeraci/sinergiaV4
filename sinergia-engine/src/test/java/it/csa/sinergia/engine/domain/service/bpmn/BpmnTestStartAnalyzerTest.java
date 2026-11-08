package it.csa.sinergia.engine.domain.service.bpmn;

import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Issue;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.IssueSeverity;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Avvisi sul codice eseguito dall'avvio di prova: solo ciò che precede il primo stato di attesa. */
class BpmnTestStartAnalyzerTest {

    private static List<Issue> warnings(String processBody) {
        String xml = "<bpmn2:definitions xmlns:bpmn2='http://www.omg.org/spec/BPMN/20100524/MODEL'"
                + " xmlns:drools='http://www.jboss.org/drools'><bpmn2:process id='p'>" + processBody
                + "</bpmn2:process></bpmn2:definitions>";
        return BpmnGatewayNormalizer.normalize(xml).issues().stream()
                .filter(i -> BpmnTestStartAnalyzer.ISSUE_RUNS_DURING_TEST_START.equals(i.code())).toList();
    }

    private static String flow(String id, String from, String to) {
        return "<bpmn2:sequenceFlow id='" + id + "' sourceRef='" + from + "' targetRef='" + to + "'/>";
    }

    @Test
    void scriptsBeforeTheFirstWaitAreWarningsAndLaterOnesAreNot() {
        var issues = warnings("<bpmn2:startEvent id='s'/>"
                + "<bpmn2:scriptTask id='init' name='Init'><bpmn2:script>x</bpmn2:script></bpmn2:scriptTask>"
                + "<bpmn2:userTask id='u'><bpmn2:potentialOwner><bpmn2:resourceAssignmentExpression>"
                + "<bpmn2:formalExpression>a</bpmn2:formalExpression></bpmn2:resourceAssignmentExpression>"
                + "</bpmn2:potentialOwner></bpmn2:userTask>"
                + "<bpmn2:scriptTask id='after'><bpmn2:script>y</bpmn2:script></bpmn2:scriptTask>"
                + "<bpmn2:endEvent id='e'/>"
                + flow("f1", "s", "init") + flow("f2", "init", "u") + flow("f3", "u", "after") + flow("f4", "after", "e"));
        assertEquals(List.of("init"), issues.stream().map(Issue::elementId).toList());
        assertEquals(IssueSeverity.WARNING, issues.get(0).severity());
        assertEquals("scriptTask", issues.get(0).params().get("type"));
        assertEquals("Init", issues.get(0).params().get("name"));
    }

    @Test
    void allGatewayBranchesEmbeddedSubprocessAndCodeNodesAreFollowed() {
        var issues = warnings("<bpmn2:startEvent id='s'/>"
                + "<bpmn2:parallelGateway id='g'/>"
                + "<bpmn2:businessRuleTask id='rule'/>"
                + "<bpmn2:subProcess id='sub'><bpmn2:startEvent id='ss'/>"
                + "<bpmn2:scriptTask id='inner'><bpmn2:script>z</bpmn2:script></bpmn2:scriptTask>"
                + flow("i1", "ss", "inner") + "</bpmn2:subProcess>"
                + "<bpmn2:callActivity id='call'/>"
                + "<bpmn2:endEvent id='e'/>"
                + flow("f1", "s", "g") + flow("f2", "g", "rule") + flow("f3", "g", "sub")
                + flow("f4", "sub", "call") + flow("f5", "call", "e") + flow("f6", "rule", "e"));
        assertEquals(List.of("rule", "inner", "call"), issues.stream().map(Issue::elementId).sorted(
                java.util.Comparator.comparing(List.of("rule", "inner", "call")::indexOf)).toList());
    }

    @Test
    void onEntryOfWaitStateRunsButOnExitDoesNot() {
        String scripts = "<bpmn2:extensionElements><drools:onEntry-script><drools:script>a</drools:script>"
                + "</drools:onEntry-script><drools:onExit-script><drools:script>b</drools:script>"
                + "</drools:onExit-script></bpmn2:extensionElements>";
        var issues = warnings("<bpmn2:startEvent id='s'/><bpmn2:userTask id='u'>" + scripts + "</bpmn2:userTask>"
                + flow("f1", "s", "u"));
        assertEquals(1, issues.size());
        assertEquals("onEntry", issues.get(0).params().get("type"));
    }

    @Test
    void unreachableScriptsAndSignalStartsAreIgnored() {
        var issues = warnings("<bpmn2:startEvent id='sig'><bpmn2:signalEventDefinition/></bpmn2:startEvent>"
                + "<bpmn2:scriptTask id='bySignal'><bpmn2:script>x</bpmn2:script></bpmn2:scriptTask>"
                + "<bpmn2:scriptTask id='orphan'><bpmn2:script>x</bpmn2:script></bpmn2:scriptTask>"
                + flow("f1", "sig", "bySignal"));
        assertTrue(issues.isEmpty());
    }
}
