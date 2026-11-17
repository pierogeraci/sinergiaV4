package it.csa.sinergia.engine.domain.service.bpmn;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BpmnTechnicalGroupAssignerTest {

    private static final String NS = BpmnGatewayNormalizer.BPMN_NS;
    private static final String GROUP = "kie-server";

    private static String process(String body) {
        return "<bpmn2:definitions xmlns:bpmn2=\"" + NS + "\" xmlns:drools=\"http://www.jboss.org/drools\" "
                + "xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"><bpmn2:process id=\"p\">" + body
                + "</bpmn2:process></bpmn2:definitions>";
    }

    private static String groupTask(String id, String value) {
        return "<bpmn2:userTask id=\"" + id + "\"><bpmn2:ioSpecification>"
                + "<bpmn2:dataInput id=\"" + id + "_G\" name=\"GroupId\"/>"
                + "<bpmn2:inputSet><bpmn2:dataInputRefs>" + id + "_G</bpmn2:dataInputRefs></bpmn2:inputSet>"
                + "<bpmn2:outputSet/></bpmn2:ioSpecification>"
                + "<bpmn2:dataInputAssociation><bpmn2:targetRef>" + id + "_G</bpmn2:targetRef><bpmn2:assignment>"
                + "<bpmn2:from xsi:type=\"bpmn2:tFormalExpression\"><![CDATA[" + value + "]]></bpmn2:from>"
                + "<bpmn2:to xsi:type=\"bpmn2:tFormalExpression\">" + id + "_G</bpmn2:to>"
                + "</bpmn2:assignment></bpmn2:dataInputAssociation></bpmn2:userTask>";
    }

    /** Valore GroupId effettivo del task, letto come lo legge jBPM: dataInput "GroupId" → assegnazione. */
    private static String groupIdOf(String bpmn, String taskId) {
        Document doc = BpmnGatewayNormalizer.parse(bpmn);
        Element task = byId(doc, taskId);
        String inputId = null;
        NodeList inputs = task.getElementsByTagNameNS(NS, "dataInput");
        for (int i = 0; i < inputs.getLength(); i++) {
            Element input = (Element) inputs.item(i);
            if ("GroupId".equals(input.getAttribute("name"))) {
                assertNull(inputId, "dataInput GroupId duplicato");
                inputId = input.getAttribute("id");
            }
        }
        if (inputId == null) return null;
        String value = null;
        for (Element association : children(task, "dataInputAssociation")) {
            if (!inputId.equals(children(association, "targetRef").get(0).getTextContent().trim())) continue;
            assertNull(value, "associazione GroupId duplicata");
            Element assignment = children(association, "assignment").get(0);
            value = children(assignment, "from").get(0).getTextContent();
            assertEquals(inputId, children(assignment, "to").get(0).getTextContent());
        }
        // Il dataInput deve essere dichiarato nell'inputSet, come scrive l'editor.
        String finalInputId = inputId;
        assertTrue(children(children(task, "ioSpecification").get(0), "inputSet").stream()
                .flatMap(set -> children(set, "dataInputRefs").stream())
                .anyMatch(ref -> finalInputId.equals(ref.getTextContent())));
        return value;
    }

    private static Element byId(Document doc, String id) {
        NodeList all = doc.getElementsByTagNameNS(NS, "*");
        for (int i = 0; i < all.getLength(); i++) {
            if (id.equals(((Element) all.item(i)).getAttribute("id"))) return (Element) all.item(i);
        }
        throw new AssertionError("elemento assente: " + id);
    }

    private static List<Element> children(Element parent, String localName) {
        List<Element> list = new ArrayList<>();
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && NS.equals(e.getNamespaceURI()) && localName.equals(e.getLocalName())) list.add(e);
        }
        return list;
    }

    private static List<String> childNames(Element parent) {
        List<String> list = new ArrayList<>();
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e) list.add(e.getLocalName());
        }
        return list;
    }

    @Test
    void taskWithoutGroupGetsAnIoSpecificationInSchemaOrder() {
        String bpmn = process("<bpmn2:userTask id=\"u\" name=\"Approva\"><bpmn2:incoming>f1</bpmn2:incoming>"
                + "<bpmn2:outgoing>f2</bpmn2:outgoing></bpmn2:userTask>");
        var result = BpmnTechnicalGroupAssigner.apply(bpmn, GROUP);
        assertEquals(List.of("u"), result.changedTaskIds());
        assertEquals(GROUP, groupIdOf(result.bpmn(), "u"));
        Element task = byId(BpmnGatewayNormalizer.parse(result.bpmn()), "u");
        assertEquals(List.of("incoming", "outgoing", "ioSpecification", "dataInputAssociation"), childNames(task));
        assertEquals(List.of("dataInput", "inputSet", "outputSet"), childNames(children(task, "ioSpecification").get(0)));
    }

    @Test
    void existingIoSpecificationKeepsOtherInputsAndOrder() {
        String bpmn = process("<bpmn2:userTask id=\"u\"><bpmn2:ioSpecification>"
                + "<bpmn2:dataInput id=\"u_T\" name=\"TaskName\"/><bpmn2:dataOutput id=\"u_O\" name=\"esito\"/>"
                + "<bpmn2:inputSet><bpmn2:dataInputRefs>u_T</bpmn2:dataInputRefs></bpmn2:inputSet>"
                + "<bpmn2:outputSet><bpmn2:dataOutputRefs>u_O</bpmn2:dataOutputRefs></bpmn2:outputSet></bpmn2:ioSpecification>"
                + "<bpmn2:dataInputAssociation><bpmn2:targetRef>u_T</bpmn2:targetRef><bpmn2:assignment>"
                + "<bpmn2:from>Approva</bpmn2:from><bpmn2:to>u_T</bpmn2:to></bpmn2:assignment></bpmn2:dataInputAssociation>"
                + "<bpmn2:dataOutputAssociation><bpmn2:sourceRef>u_O</bpmn2:sourceRef><bpmn2:targetRef>esito</bpmn2:targetRef>"
                + "</bpmn2:dataOutputAssociation></bpmn2:userTask>");
        String out = BpmnTechnicalGroupAssigner.apply(bpmn, GROUP).bpmn();
        assertEquals(GROUP, groupIdOf(out, "u"));
        Element task = byId(BpmnGatewayNormalizer.parse(out), "u");
        assertEquals(List.of("ioSpecification", "dataInputAssociation", "dataInputAssociation", "dataOutputAssociation"),
                childNames(task));
        assertEquals(List.of("dataInput", "dataInput", "dataOutput", "inputSet", "outputSet"),
                childNames(children(task, "ioSpecification").get(0)));
    }

    @Test
    void emptyGroupIdIsReplacedAndExplicitOrDynamicGroupsAreExtended() {
        String bpmn = process(groupTask("empty", " ") + groupTask("biz", "ufficio,legale")
                + groupTask("dyn", "#{gruppi}"));
        var result = BpmnTechnicalGroupAssigner.apply(bpmn, GROUP);
        assertEquals(List.of("empty", "biz", "dyn"), result.changedTaskIds());
        assertEquals(GROUP, groupIdOf(result.bpmn(), "empty"));
        assertEquals("ufficio,legale," + GROUP, groupIdOf(result.bpmn(), "biz"));
        assertEquals("#{gruppi}," + GROUP, groupIdOf(result.bpmn(), "dyn"));
    }

    @Test
    void groupAlreadyPresentLeavesTheDocumentUntouched() {
        String bpmn = process(groupTask("a", GROUP) + groupTask("b", "ufficio, " + GROUP));
        var result = BpmnTechnicalGroupAssigner.apply(bpmn, GROUP);
        assertSame(bpmn, result.bpmn());
        assertTrue(result.changedTaskIds().isEmpty());
        // Somiglianza parziale non basta: il token deve essere esatto.
        assertEquals("kie-server-2," + GROUP,
                groupIdOf(BpmnTechnicalGroupAssigner.apply(process(groupTask("c", "kie-server-2")), GROUP).bpmn(), "c"));
    }

    @Test
    void transformationIsIdempotent() {
        String bpmn = process("<bpmn2:userTask id=\"u\"/>" + groupTask("b", "ufficio"));
        String once = BpmnTechnicalGroupAssigner.apply(bpmn, GROUP).bpmn();
        var twice = BpmnTechnicalGroupAssigner.apply(once, GROUP);
        assertSame(once, twice.bpmn());
        assertTrue(twice.changedTaskIds().isEmpty());
        assertEquals("ufficio," + GROUP, groupIdOf(twice.bpmn(), "b"));
    }

    @Test
    void actorOnlyTaskKeepsItsActorAndGetsTheGroup() {
        String owner = "<bpmn2:potentialOwner><bpmn2:resourceAssignmentExpression>"
                + "<bpmn2:formalExpression>mario</bpmn2:formalExpression></bpmn2:resourceAssignmentExpression></bpmn2:potentialOwner>";
        String out = BpmnTechnicalGroupAssigner.apply(process("<bpmn2:userTask id=\"u\">" + owner + "</bpmn2:userTask>"), GROUP).bpmn();
        assertEquals(GROUP, groupIdOf(out, "u"));
        Element task = byId(BpmnGatewayNormalizer.parse(out), "u");
        assertEquals(List.of("ioSpecification", "dataInputAssociation", "potentialOwner"), childNames(task));
        assertEquals("mario", children(task, "potentialOwner").get(0).getTextContent());
    }

    @Test
    void tasksInsideSubProcessesAreCoveredAndOtherNodesUntouched() {
        String bpmn = process("<bpmn2:subProcess id=\"sp\"><bpmn2:subProcess id=\"inner\">"
                + "<bpmn2:userTask id=\"deep\"/></bpmn2:subProcess></bpmn2:subProcess>"
                + "<bpmn2:businessRuleTask id=\"r\"/><bpmn2:exclusiveGateway id=\"g\"/>");
        var result = BpmnTechnicalGroupAssigner.apply(bpmn, GROUP);
        assertEquals(List.of("deep"), result.changedTaskIds());
        assertEquals(GROUP, groupIdOf(result.bpmn(), "deep"));
        Document doc = BpmnGatewayNormalizer.parse(result.bpmn());
        assertTrue(childNames(byId(doc, "r")).isEmpty());
        assertTrue(childNames(byId(doc, "g")).isEmpty());
    }

    @Test
    void groupMappedFromAVariableIsLeftUnchangedAndReported() {
        String bpmn = process("<bpmn2:userTask id=\"u\"><bpmn2:ioSpecification>"
                + "<bpmn2:dataInput id=\"u_G\" name=\"GroupId\"/><bpmn2:inputSet><bpmn2:dataInputRefs>u_G</bpmn2:dataInputRefs>"
                + "</bpmn2:inputSet><bpmn2:outputSet/></bpmn2:ioSpecification>"
                + "<bpmn2:dataInputAssociation><bpmn2:sourceRef>gruppi</bpmn2:sourceRef><bpmn2:targetRef>u_G</bpmn2:targetRef>"
                + "</bpmn2:dataInputAssociation></bpmn2:userTask>");
        var result = BpmnTechnicalGroupAssigner.apply(bpmn, GROUP);
        assertSame(bpmn, result.bpmn());
        assertEquals(List.of("u"), result.skippedTaskIds());
    }

    @Test
    void generatedIdsDoNotCollideWithExistingOnes() {
        String bpmn = process("<bpmn2:userTask id=\"u\"/><bpmn2:scriptTask id=\"u_GroupIdInputX\"/>");
        String out = BpmnTechnicalGroupAssigner.apply(bpmn, GROUP).bpmn();
        assertEquals(GROUP, groupIdOf(out, "u"));
        assertNotNull(byId(BpmnGatewayNormalizer.parse(out), "u_GroupIdInputX2"));
    }

    @Test
    void xsiNamespaceIsDeclaredWhenMissing() {
        String bpmn = "<definitions xmlns=\"" + NS + "\"><process id=\"p\"><userTask id=\"u\"/></process></definitions>";
        String out = BpmnTechnicalGroupAssigner.apply(bpmn, GROUP).bpmn();
        assertEquals(GROUP, groupIdOf(out, "u"));
        assertTrue(out.contains("xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\""), out);
    }

    @Test
    void invalidGroupNamesAreRejected() {
        for (String group : new String[]{null, "", " ", " kie", "a,b", "#{x}", "a\nb"}) {
            assertThrows(IllegalArgumentException.class, () -> BpmnTechnicalGroupAssigner.requireValidGroup(group), "" + group);
        }
        assertEquals("gruppo tecnico", BpmnTechnicalGroupAssigner.requireValidGroup("gruppo tecnico"));
    }

    @Test
    void editorFixtureTasksAllReceiveTheGroup() throws Exception {
        Path dir = Path.of("../docs/prova-editor-bpmn/fixtures");
        if (!Files.isDirectory(dir)) return;
        try (var files = Files.list(dir)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".bpmn2")).toList()) {
                String bpmn = Files.readString(file);
                String out = BpmnTechnicalGroupAssigner.apply(bpmn, GROUP).bpmn();
                NodeList tasks = BpmnGatewayNormalizer.parse(out).getElementsByTagNameNS(NS, "userTask");
                for (int i = 0; i < tasks.getLength(); i++) {
                    String id = ((Element) tasks.item(i)).getAttribute("id");
                    String value = groupIdOf(out, id);
                    assertTrue(BpmnTechnicalGroupAssigner.containsGroup(value, GROUP), file + " " + id + ": " + value);
                }
            }
        }
    }
}
