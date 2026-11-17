package it.csa.sinergia.engine.domain.service.bpmn;

import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.IssueSeverity;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.*;

class BpmnKjarBuilderTest {

    private static final String GROUP = "it.csa.sinergia.prova";
    private static final String ARTIFACT = "approval-workflow";
    private static final String VERSION = "1.2.3";
    private static final String SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\"><rect width=\"100\" height=\"50\"/></svg>";

    private final BpmnKjarBuilder builder = new BpmnKjarBuilder();

    private static String fixture(String name) throws Exception {
        return Files.readString(Path.of("../docs/prova-editor-bpmn/fixtures", name));
    }

    private static Map<String, byte[]> readEntries(byte[] jarBytes) throws Exception {
        Map<String, byte[]> entries = new TreeMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(jarBytes), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                assertFalse(entries.containsKey(entry.getName()), "entry duplicata: " + entry.getName());
                entries.put(entry.getName(), zip.readAllBytes());
            }
        }
        return entries;
    }

    @Test
    void buildsTheSameMinimalKjarLayoutAsThePythonReference() throws Exception {
        var result = builder.build(fixture("approval-process.bpmn2"), SVG, GROUP, ARTIFACT, VERSION);
        Map<String, byte[]> entries = readEntries(result.jarBytes());
        String propertiesPath = "META-INF/maven/" + GROUP + "/" + ARTIFACT + "/pom.properties";
        String pomPath = "META-INF/maven/" + GROUP + "/" + ARTIFACT + "/pom.xml";
        String bpmnPath = "it/csa/sinergia/workflows/ApprovalProcess.bpmn2";
        assertEquals("sinergia.ApprovalProcess", result.processId());
        assertEquals("it.csa.sinergia.workflows", result.packageName());
        assertEquals(List.of("META-INF/kmodule.xml", propertiesPath, pomPath, bpmnPath,
                        "it/csa/sinergia/workflows/sinergia.ApprovalProcess-svg.svg"),
                new ArrayList<>(entries.keySet()));
        assertEquals("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                        + "<kmodule xmlns=\"http://www.drools.org/xsd/kmodule\"/>\n",
                new String(entries.get("META-INF/kmodule.xml"), StandardCharsets.UTF_8));
        assertEquals(result.pomXml(), new String(entries.get(pomPath), StandardCharsets.UTF_8));
        assertTrue(new String(entries.get(propertiesPath), StandardCharsets.UTF_8)
                .contains("version=" + VERSION + "\n"));
        assertTrue(new String(entries.get(bpmnPath), StandardCharsets.UTF_8).contains("id=\"sinergia.ApprovalProcess\""));
        assertTrue(result.validationIssues().stream().anyMatch(i ->
                i.code().equals(BpmnElementPolicy.ISSUE_USER_TASK_WITHOUT_ACTOR_GROUP)
                        && i.severity() == IssueSeverity.WARNING));
    }

    @Test
    void withTenantAddsServerGeneratedListenerDescriptorAndClass() throws Exception {
        var result = builder.build(fixture("approval-process.bpmn2"), SVG, GROUP, ARTIFACT, VERSION, "master");
        Map<String, byte[]> entries = readEntries(result.jarBytes());
        String descriptor = new String(entries.get("META-INF/kie-deployment-descriptor.xml"), StandardCharsets.UTF_8);
        assertTrue(descriptor.contains("it.csa.sinergia.kiehook.SinergiaCallbackListener"));
        assertEquals("tenantId=master\n", new String(entries.get("META-INF/sinergia-hook.properties"), StandardCharsets.UTF_8));
        byte[] hook = entries.get("it/csa/sinergia/kiehook/SinergiaCallbackListener.class");
        assertNotNull(hook);
        assertEquals(55, ((hook[6] & 0xff) << 8) | (hook[7] & 0xff), "il listener deve essere compilato per Java 11");
        assertThrows(IllegalArgumentException.class,
                () -> builder.build(fixture("approval-process.bpmn2"), SVG, GROUP, ARTIFACT, VERSION, " "));
        assertFalse(readEntries(builder.build(fixture("approval-process.bpmn2"), SVG, GROUP, ARTIFACT, VERSION).jarBytes())
                .containsKey("META-INF/kie-deployment-descriptor.xml"));
    }

    private static String kjarBpmn(BpmnKjarBuilder.BuildResult result) throws Exception {
        return readEntries(result.jarBytes()).entrySet().stream().filter(e -> e.getKey().endsWith(".bpmn2"))
                .map(e -> new String(e.getValue(), StandardCharsets.UTF_8)).findFirst().orElseThrow();
    }

    @Test
    void technicalGroupIsAddedOnlyToTheKjarCopyAndDeterministically() throws Exception {
        String draft = fixture("approval-process.bpmn2");
        String copy = new String(draft);
        BpmnKjarBuilder withGroup = new BpmnKjarBuilder("kie-server");
        var first = withGroup.build(draft, SVG, GROUP, ARTIFACT, VERSION, "master");
        var second = withGroup.build(draft, SVG, GROUP, ARTIFACT, VERSION, "master");
        assertArrayEquals(first.jarBytes(), second.jarBytes(), "stesso BPMN, stesso KJAR (recupero e ripubblicazione)");
        assertEquals(copy, draft);
        String bpmn = kjarBpmn(first);
        assertTrue(bpmn.contains(">kie-server<"), bpmn);
        assertTrue(first.technicalGroupSkippedTaskIds().isEmpty());
        // L'avviso dell'editor riguarda la bozza, quindi resta anche se il KJAR ha il gruppo.
        assertTrue(first.validationIssues().stream().anyMatch(i ->
                i.code().equals(BpmnElementPolicy.ISSUE_USER_TASK_WITHOUT_ACTOR_GROUP)));
        assertFalse(kjarBpmn(builder.build(draft, SVG, GROUP, ARTIFACT, VERSION, "master")).contains("kie-server"));
        assertThrows(IllegalArgumentException.class, () -> new BpmnKjarBuilder(" "));
    }

    @Test
    void sinergiaVariablesAreDeclaredOnlyInTheKjarCopyWhenThereIsATenant() throws Exception {
        String draft = fixture("approval-process.bpmn2");
        String withTenant = kjarBpmn(builder.build(draft, SVG, GROUP, ARTIFACT, VERSION, "master"));
        for (String name : BpmnSinergiaVariables.NAMES) {
            assertTrue(withTenant.contains("<bpmn2:property id=\"" + name + "\""), name);
        }
        assertFalse(kjarBpmn(builder.build(draft, SVG, GROUP, ARTIFACT, VERSION)).contains("sinergiaItemId"));
        assertFalse(draft.contains("sinergiaItemId"));
    }

    @Test
    void withTenantBusinessRuleTasksBecomeServerRuleWorkItemsAndHandlerIsPackaged() throws Exception {
        String bpmn = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" "
                + "xmlns:drools=\"http://www.jboss.org/drools\" id=\"d\" targetNamespace=\"http://x\"><bpmn2:process id=\"it.csa.regola.Regola\" drools:packageName=\"it.csa.regola\" name=\"R\" isExecutable=\"true\">"
                + "<bpmn2:startEvent id=\"s\"><bpmn2:outgoing>f1</bpmn2:outgoing></bpmn2:startEvent>"
                + "<bpmn2:businessRuleTask id=\"b\" name=\"Calcola\" implementation=\"http://www.jboss.org/drools/rule\"><bpmn2:incoming>f1</bpmn2:incoming><bpmn2:outgoing>f2</bpmn2:outgoing></bpmn2:businessRuleTask>"
                + "<bpmn2:endEvent id=\"e\"><bpmn2:incoming>f2</bpmn2:incoming></bpmn2:endEvent>"
                + "<bpmn2:sequenceFlow id=\"f1\" sourceRef=\"s\" targetRef=\"b\"/><bpmn2:sequenceFlow id=\"f2\" sourceRef=\"b\" targetRef=\"e\"/>"
                + "</bpmn2:process></bpmn2:definitions>";
        Map<String, byte[]> entries = readEntries(builder.build(bpmn, SVG, GROUP, ARTIFACT, VERSION, "master").jarBytes());
        String kjarBpmn = entries.entrySet().stream().filter(e -> e.getKey().endsWith(".bpmn2"))
                .map(e -> new String(e.getValue(), StandardCharsets.UTF_8)).findFirst().orElseThrow();
        assertFalse(kjarBpmn.contains("businessRuleTask"));
        assertTrue(kjarBpmn.contains("taskName=\"SinergiaRule\""));
        assertTrue(kjarBpmn.contains("id=\"b\""));
        String descriptor = new String(entries.get("META-INF/kie-deployment-descriptor.xml"), StandardCharsets.UTF_8);
        assertTrue(descriptor.contains("new it.csa.sinergia.kiehook.SinergiaRuleTaskHandler(ksession)"));
        assertTrue(descriptor.contains("<name>SinergiaRule</name>"));
        byte[] handler = entries.get("it/csa/sinergia/kiehook/SinergiaRuleTaskHandler.class");
        assertNotNull(handler);
        assertEquals(55, ((handler[6] & 0xff) << 8) | (handler[7] & 0xff));
        // Senza tenant (nessun handler) il nodo resta com'è.
        String plain = new String(readEntries(builder.build(bpmn, SVG, GROUP, ARTIFACT, VERSION).jarBytes()).entrySet().stream()
                .filter(e -> e.getKey().endsWith(".bpmn2")).findFirst().orElseThrow().getValue(), StandardCharsets.UTF_8);
        assertTrue(plain.contains("businessRuleTask"));
    }

    @Test
    void outputIsByteForByteDeterministicAndIncludesSvgAtTheReferencePath() throws Exception {
        String bpmn = fixture("prova-completa.bpmn2");
        String svg = SVG;
        var first = builder.build(bpmn, svg, GROUP, ARTIFACT, VERSION);
        var second = builder.build(bpmn, svg, GROUP, ARTIFACT, VERSION);
        assertArrayEquals(first.jarBytes(), second.jarBytes());

        Map<String, byte[]> entries = readEntries(first.jarBytes());
        String svgPath = "it/csa/sinergia/prova/sinergia.ProvaCompleta-svg.svg";
        assertEquals(svg, new String(entries.get(svgPath), StandardCharsets.UTF_8));
        assertFalse(first.validationIssues().stream().anyMatch(i -> i.severity() == IssueSeverity.ERROR));

        List<String> names = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(first.jarBytes()), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                names.add(entry.getName());
                assertEquals(LocalDateTime.of(1980, 1, 1, 0, 0), entry.getTimeLocal());
            }
        }
        assertEquals(names.stream().sorted().toList(), names);
    }

    @Test
    void validationErrorsBlockBuildButWarningsAreRetained() {
        String unsupported = "<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\">"
                + "<bpmn2:process id=\"p\"><bpmn2:task id=\"x\"/></bpmn2:process></bpmn2:definitions>";
        var error = assertThrows(BpmnKjarBuilder.BuildException.class,
                () -> builder.build(unsupported, null, GROUP, ARTIFACT, VERSION));
        assertEquals(BpmnElementPolicy.ISSUE_UNSUPPORTED_ELEMENT, error.getIssues().get(0).code());

        String warningOnly = "<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" "
                + "xmlns:drools=\"http://www.jboss.org/drools\"><bpmn2:process id=\"p\" "
                + "drools:packageName=\"it.csa.test\"><bpmn2:userTask id=\"u\"/></bpmn2:process></bpmn2:definitions>";
        var built = builder.build(warningOnly, SVG, GROUP, ARTIFACT, VERSION);
        assertEquals(1, built.validationIssues().size());
        assertEquals(IssueSeverity.WARNING, built.validationIssues().get(0).severity());
    }

    @Test
    void rejectsInvalidCoordinatesAndAmbiguousProcessDefinitions() throws Exception {
        String bpmn = fixture("approval-process.bpmn2");
        assertThrows(IllegalArgumentException.class, () -> builder.build(bpmn, null, GROUP, "../escape", VERSION));
        assertThrows(IllegalArgumentException.class, () -> builder.build(bpmn, null, GROUP, ARTIFACT, "1.0/evil"));
        String twoProcesses = bpmn.replace("</bpmn2:definitions>",
                "<bpmn2:process id=\"second\" drools:packageName=\"it.csa.test\"/></bpmn2:definitions>");
        assertThrows(IllegalArgumentException.class,
                () -> builder.build(twoProcesses, null, GROUP, ARTIFACT, VERSION));
    }

    @Test
    void returnedJarBytesCannotBeMutatedByTheCaller() throws Exception {
        var result = builder.build(fixture("approval-process.bpmn2"), SVG, GROUP, ARTIFACT, VERSION);
        byte[] firstCopy = result.jarBytes();
        byte[] original = firstCopy.clone();
        firstCopy[0] = (byte) (firstCopy[0] ^ 0xff);
        assertArrayEquals(original, result.jarBytes());
    }

    @Test
    void missingOrInvalidSvgBlocksKjarEvenWithValidBpmn() throws Exception {
        String bpmn = fixture("approval-process.bpmn2");
        for (String svg : new String[]{null, "", " \n", "<svg/>", "<html><svg/></html>",
                "<svg xmlns=\"http://www.w3.org/2000/svg\">",
                "<svg xmlns=\"http://www.w3.org/2000/svg\"><title>vuoto</title></svg>",
                "<!DOCTYPE svg [<!ENTITY x SYSTEM \"file:///etc/passwd\">]>"
                        + "<svg xmlns=\"http://www.w3.org/2000/svg\"><text>&x;</text></svg>"}) {
            var error = assertThrows(IllegalArgumentException.class,
                    () -> builder.build(bpmn, svg, GROUP, ARTIFACT, VERSION));
            assertTrue(error.getMessage().contains("SVG"));
        }
    }
}
