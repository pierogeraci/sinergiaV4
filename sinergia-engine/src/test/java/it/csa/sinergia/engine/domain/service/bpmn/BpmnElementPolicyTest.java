package it.csa.sinergia.engine.domain.service.bpmn;

import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Issue;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.IssueSeverity;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.domain.service.bpmn.BpmnElementPolicy.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class BpmnElementPolicyTest {

    private static String process(String body) {
        return "<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" "
                + "xmlns:drools=\"http://www.jboss.org/drools\"><bpmn2:process id=\"p\">" + body
                + "</bpmn2:process></bpmn2:definitions>";
    }

    private static List<Issue> issues(String body) {
        return BpmnGatewayNormalizer.normalize(process(body)).issues();
    }

    @Test
    void supportedElementsProduceNoIssues() {
        assertTrue(issues("<bpmn2:startEvent id=\"s\"/><bpmn2:scriptTask id=\"a\"/>"
                + "<bpmn2:userTask id=\"u\" drools:taskName=\"Human Task\"><bpmn2:potentialOwner>"
                + "<bpmn2:resourceAssignmentExpression><bpmn2:formalExpression>#{actor}</bpmn2:formalExpression>"
                + "</bpmn2:resourceAssignmentExpression></bpmn2:potentialOwner></bpmn2:userTask>"
                + "<bpmn2:parallelGateway id=\"pg\"/>"
                + "<bpmn2:businessRuleTask id=\"b\"/><bpmn2:callActivity id=\"c\"/>"
                + "<bpmn2:intermediateThrowEvent id=\"n\"/>"
                + "<bpmn2:intermediateCatchEvent id=\"t\"><bpmn2:timerEventDefinition/></bpmn2:intermediateCatchEvent>"
                + "<bpmn2:intermediateCatchEvent id=\"g\"><bpmn2:signalEventDefinition signalRef=\"x\"/></bpmn2:intermediateCatchEvent>"
                + "<bpmn2:boundaryEvent id=\"e\"><bpmn2:errorEventDefinition errorRef=\"E\"/></bpmn2:boundaryEvent>"
                + "<bpmn2:endEvent id=\"x\"><bpmn2:terminateEventDefinition/></bpmn2:endEvent>"
                + "<bpmn2:subProcess id=\"sp\"><bpmn2:multiInstanceLoopCharacteristics/></bpmn2:subProcess>"
                + "<bpmn2:sequenceFlow id=\"sp-out\" sourceRef=\"sp\" targetRef=\"end\"/>").isEmpty());
    }

    @Test
    void userTaskWithoutActorOrGroupIsAWarning() {
        assertEquals(List.of(new Issue(ISSUE_USER_TASK_WITHOUT_ACTOR_GROUP, "_approve",
                        Map.of("name", "Approve"), IssueSeverity.WARNING)),
                issues("<bpmn2:userTask id=\"_approve\" name=\"Approve\"/>"));
        assertTrue(issues("<bpmn2:userTask id=\"_approve\"><bpmn2:potentialOwner>"
                + "<bpmn2:resourceAssignmentExpression><bpmn2:formalExpression>#{reviewers}</bpmn2:formalExpression>"
                + "</bpmn2:resourceAssignmentExpression></bpmn2:potentialOwner></bpmn2:userTask>").isEmpty());
        assertTrue(issues("<bpmn2:userTask id=\"_approve\" groupId=\"approvers\"/>").isEmpty());
    }

    private static String editorInput(String name, String association) {
        return "<bpmn2:userTask id=\"_approve\" name=\"Approve\"><bpmn2:ioSpecification>"
                + "<bpmn2:dataInput id=\"_approve_In\" name=\"" + name + "\"/><bpmn2:inputSet>"
                + "<bpmn2:dataInputRefs>_approve_In</bpmn2:dataInputRefs></bpmn2:inputSet><bpmn2:outputSet/>"
                + "</bpmn2:ioSpecification>" + association + "</bpmn2:userTask>";
    }

    private static String assignment(String value) {
        return "<bpmn2:dataInputAssociation><bpmn2:targetRef>_approve_In</bpmn2:targetRef><bpmn2:assignment>"
                + "<bpmn2:from>" + value + "</bpmn2:from><bpmn2:to>_approve_In</bpmn2:to></bpmn2:assignment>"
                + "</bpmn2:dataInputAssociation>";
    }

    @Test
    void groupOrActorAsEditorDataInputIsRecognised() {
        assertTrue(issues(editorInput("GroupId", assignment("kie-server"))).isEmpty());
        assertTrue(issues(editorInput("ActorId", assignment("#{actor}"))).isEmpty());
        assertTrue(issues(editorInput("GroupId", "<bpmn2:dataInputAssociation><bpmn2:sourceRef>gruppi</bpmn2:sourceRef>"
                + "<bpmn2:targetRef>_approve_In</bpmn2:targetRef></bpmn2:dataInputAssociation>")).isEmpty());
        // Vuoto, senza associazione o su un altro input: resta l'avviso.
        for (String body : List.of(editorInput("GroupId", assignment(" ")), editorInput("GroupId", ""),
                editorInput("TaskName", assignment("kie-server")))) {
            assertEquals(List.of(ISSUE_USER_TASK_WITHOUT_ACTOR_GROUP), issues(body).stream().map(Issue::code).toList(), body);
        }
    }

    @Test
    void embeddedSubProcessWithoutNormalOutgoingFlowIsAnError() {
        assertEquals(List.of(new Issue(ISSUE_SUBPROCESS_WITHOUT_OUTGOING_FLOW, "_embedded",
                        Map.of("name", "Approve"))),
                issues("<bpmn2:subProcess id=\"_embedded\" name=\"Approve\"><bpmn2:startEvent id=\"_start\"/>"
                        + "<bpmn2:endEvent id=\"_end\"/></bpmn2:subProcess>"));
        assertTrue(issues("<bpmn2:subProcess id=\"_embedded\"><bpmn2:startEvent id=\"_start\"/>"
                + "<bpmn2:endEvent id=\"_end\"/></bpmn2:subProcess>"
                + "<bpmn2:sequenceFlow id=\"out\" sourceRef=\"_embedded\" targetRef=\"_outside\"/>").isEmpty());
        assertTrue(issues("<bpmn2:subProcess id=\"_eventSub\" triggeredByEvent=\"true\"/>").isEmpty());
    }

    @Test
    void customTasksAreRejectedWithTheirTaskName() {
        for (String name : List.of("Log", "Rest", "Email", "WebService")) {
            assertEquals(List.of(new Issue(ISSUE_UNSUPPORTED_ELEMENT, "x",
                            Map.of("type", "task", "taskName", name))),
                    issues("<bpmn2:task id=\"x\" drools:taskName=\"" + name + "\" name=\"" + name + "\"/>"), name);
        }
        assertEquals(Map.of("type", "task"), issues("<bpmn2:task id=\"x\"/>").get(0).params());
    }

    @Test
    void unsupportedElementTypesAreRejectedAtAnyDepth() {
        var found = issues("<bpmn2:subProcess id=\"sp\"><bpmn2:serviceTask id=\"a\"/>"
                + "<bpmn2:sendTask id=\"b\"/></bpmn2:subProcess><bpmn2:receiveTask id=\"c\"/>"
                + "<bpmn2:manualTask id=\"d\"/><bpmn2:inclusiveGateway id=\"e\"/><bpmn2:adHocSubProcess id=\"f\"/>"
                + "<bpmn2:sequenceFlow id=\"sp-out\" sourceRef=\"sp\" targetRef=\"end\"/>");
        assertEquals(List.of("a", "b", "c", "d", "e", "f"), found.stream().map(Issue::elementId).toList());
        assertTrue(found.stream().allMatch(i -> i.code().equals(ISSUE_UNSUPPORTED_ELEMENT)));
        assertEquals("serviceTask", found.get(0).params().get("type"));
    }

    @Test
    void messageAndOtherEventDefinitionsAreRejectedOnTheOwningEvent() {
        var found = issues("<bpmn2:endEvent id=\"m\"><bpmn2:messageEventDefinition messageRef=\"x\"/></bpmn2:endEvent>"
                + "<bpmn2:startEvent id=\"s\"><bpmn2:conditionalEventDefinition/></bpmn2:startEvent>"
                + "<bpmn2:boundaryEvent id=\"c\"><bpmn2:compensateEventDefinition/></bpmn2:boundaryEvent>");
        assertEquals(List.of(
                new Issue(ISSUE_UNSUPPORTED_EVENT_DEFINITION, "m", Map.of("type", "messageEventDefinition")),
                new Issue(ISSUE_UNSUPPORTED_EVENT_DEFINITION, "s", Map.of("type", "conditionalEventDefinition")),
                new Issue(ISSUE_UNSUPPORTED_EVENT_DEFINITION, "c", Map.of("type", "compensateEventDefinition"))), found);
    }

    @Test
    void loopsAreAllowedOnlyAsMultiInstanceSubProcess() {
        var found = issues("<bpmn2:scriptTask id=\"a\"><bpmn2:multiInstanceLoopCharacteristics/></bpmn2:scriptTask>"
                + "<bpmn2:subProcess id=\"b\"><bpmn2:standardLoopCharacteristics/></bpmn2:subProcess>"
                + "<bpmn2:sequenceFlow id=\"b-out\" sourceRef=\"b\" targetRef=\"end\"/>");
        assertEquals(List.of(
                new Issue(ISSUE_UNSUPPORTED_LOOP, "a", Map.of("type", "multiInstanceLoopCharacteristics")),
                new Issue(ISSUE_UNSUPPORTED_LOOP, "b", Map.of("type", "standardLoopCharacteristics"))), found);
    }

    @Test
    void elementsAreNeverModifiedOrRemoved() {
        String xml = process("<bpmn2:serviceTask id=\"a\"/>");
        var result = BpmnGatewayNormalizer.normalize(xml);
        assertFalse(result.changed());
        assertSame(xml, result.bpmn());
    }

    @Test
    void deploymentDescriptorInThePackageIsRejected() {
        assertEquals(List.of(new Issue(ISSUE_UNSUPPORTED_PACKAGE_FILE, null,
                        Map.of("file", "META-INF/kie-deployment-descriptor.xml"))),
                checkPackageEntries(List.of("META-INF/kmodule.xml", "META-INF/kie-deployment-descriptor.xml")));
        assertTrue(checkPackageEntries(List.of("META-INF/kmodule.xml", "p.bpmn2")).isEmpty());
    }

    @Test
    void realProcessesAreAccepted() throws Exception {
        for (String file : List.of("approval-process.bpmn2", "prova-completa.bpmn2")) {
            Path path = Path.of("../docs/prova-editor-bpmn/fixtures", file);
            assumeTrue(Files.exists(path));
            var unsupported = BpmnGatewayNormalizer.normalize(Files.readString(path)).issues().stream()
                    .filter(i -> i.code().startsWith("UNSUPPORTED_")).toList();
            assertTrue(unsupported.isEmpty(), file + " " + unsupported);
        }
    }
}
