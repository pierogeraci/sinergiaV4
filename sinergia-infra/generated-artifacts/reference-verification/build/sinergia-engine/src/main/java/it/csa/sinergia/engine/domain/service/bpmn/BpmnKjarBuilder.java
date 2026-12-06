package it.csa.sinergia.engine.domain.service.bpmn;

import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Issue;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.IssueSeverity;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Crea un KJAR minimo e riproducibile contenente BPMN, SVG e i metadati Maven/KIE.
 * La struttura e i contenuti corrispondono a {@code docs/prova-editor-bpmn/kie_prova.py:build_kjar}.
 */
public final class BpmnKjarBuilder {

    private static final String KIE_MODULE =
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                    + "<kmodule xmlns=\"http://www.drools.org/xsd/kmodule\"/>\n";
    private static final String BPMN_NS = BpmnGatewayNormalizer.BPMN_NS;
    private static final Pattern MAVEN_PART = Pattern.compile("[A-Za-z0-9_][A-Za-z0-9_.-]*");
    private static final Pattern MAVEN_VERSION = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.+-]*");
    private static final Pattern JAVA_PACKAGE = Pattern.compile(
            "[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)*");
    private static final Pattern PROCESS_ID = Pattern.compile("[A-Za-z_][A-Za-z0-9_.-]*");
    private static final LocalDateTime FIXED_ZIP_TIME = LocalDateTime.of(1980, 1, 1, 0, 0);

    public record BuildResult(
            String groupId,
            String artifactId,
            String version,
            String processId,
            String packageName,
            byte[] jarBytes,
            String pomXml,
            List<Issue> validationIssues,
            List<String> technicalGroupSkippedTaskIds) {
        public BuildResult {
            jarBytes = jarBytes.clone();
            validationIssues = List.copyOf(validationIssues);
            technicalGroupSkippedTaskIds = List.copyOf(technicalGroupSkippedTaskIds);
        }

        public BuildResult(String groupId, String artifactId, String version, String processId, String packageName,
                           byte[] jarBytes, String pomXml, List<Issue> validationIssues) {
            this(groupId, artifactId, version, processId, packageName, jarBytes, pomXml, validationIssues, List.of());
        }

        @Override
        public byte[] jarBytes() {
            return jarBytes.clone();
        }
    }

    /** Errori BPMN che bloccano la costruzione. Gli avvisi restano disponibili nel risultato. */
    public static final class BuildException extends RuntimeException {
        private final List<Issue> issues;

        public BuildException(List<Issue> issues) {
            super("BPMN_KJAR_BUILD_VALIDATION_FAILED");
            this.issues = List.copyOf(issues);
        }

        public List<Issue> getIssues() {
            return issues;
        }
    }

    /** Nome del listener di callback inserito nei KJAR del server. */
    static final String HOOK_CLASS = "it.csa.sinergia.kiehook.SinergiaCallbackListener";
    static final String RULE_HANDLER_CLASS = "it.csa.sinergia.kiehook.SinergiaRuleTaskHandler";
    private static final String RULE_HANDLER_RESOURCE = "kie-hook/" + RULE_HANDLER_CLASS.replace('.', '/') + ".class";
    private static final String RULE_HANDLER_ENTRY = RULE_HANDLER_CLASS.replace('.', '/') + ".class";
    private static final String HOOK_RESOURCE = "kie-hook/" + HOOK_CLASS.replace('.', '/') + ".class";
    private static final String HOOK_CLASS_ENTRY = HOOK_CLASS.replace('.', '/') + ".class";
    /** Descriptor generato dal server: l'unico ammesso, solo per registrare il listener. */
    private static final String HOOK_DESCRIPTOR =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<deployment-descriptor xsi:schemaLocation=\"http://www.jboss.org/jbpm deployment-descriptor.xsd\""
                    + " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">\n"
                    + "  <event-listeners>\n"
                    + "    <event-listener>\n"
                    + "      <resolver>reflection</resolver>\n"
                    + "      <identifier>" + HOOK_CLASS + "</identifier>\n"
                    + "      <parameters/>\n"
                    + "    </event-listener>\n"
                    + "  </event-listeners>\n"
                    + "  <work-item-handlers>\n"
                    + "    <work-item-handler>\n"
                    + "      <resolver>mvel</resolver>\n"
                    + "      <identifier>new " + RULE_HANDLER_CLASS + "(ksession)</identifier>\n"
                    + "      <parameters/>\n"
                    + "      <name>" + BpmnGatewayNormalizer.RULE_TASK_NAME + "</name>\n"
                    + "    </work-item-handler>\n"
                    + "  </work-item-handlers>\n"
                    + "</deployment-descriptor>\n";

    /** Gruppo tecnico aggiunto al GroupId dei task umani del KJAR; null = BPMN dei task invariato. */
    private final String technicalGroup;

    public BpmnKjarBuilder() {
        this(null);
    }

    /**
     * @param technicalGroup gruppo garantito nel GroupId di ogni task umano della copia inserita nel KJAR
     *                       (vedi {@link BpmnTechnicalGroupAssigner}); null per non modificare i task
     */
    public BpmnKjarBuilder(String technicalGroup) {
        this.technicalGroup = technicalGroup == null ? null : BpmnTechnicalGroupAssigner.requireValidGroup(technicalGroup);
    }

    public BuildResult build(String bpmnText, String svgText, String groupId, String artifactId, String version) {
        return build(bpmnText, svgText, groupId, artifactId, version, null);
    }

    /**
     * Con {@code tenantId} il KJAR include il listener che avvisa il server a ogni avanzamento del processo
     * (riallineamento degli item). Senza tenant il KJAR non ha descriptor né listener.
     */
    public BuildResult build(String bpmnText, String svgText, String groupId, String artifactId, String version, String tenantId) {
        validateCoordinates(groupId, artifactId, version);
        BpmnGatewayNormalizer.Result normalized = BpmnGatewayNormalizer.normalize(bpmnText);
        List<Issue> errors = normalized.issues().stream()
                .filter(issue -> issue.severity() == IssueSeverity.ERROR)
                .toList();
        if (!errors.isEmpty()) throw new BuildException(errors);

        ProcessInfo process = readProcessInfo(normalized.bpmn());
        BpmnSvgValidator.requireValid(svgText);
        String packageFolder = process.packageName().replace('.', '/') + "/";
        String fileStem = process.id().substring(process.id().lastIndexOf('.') + 1);
        String pomXml = pomXml(groupId, artifactId, version);

        Map<String, byte[]> entries = new TreeMap<>();
        put(entries, "META-INF/kmodule.xml", KIE_MODULE);
        put(entries, "META-INF/maven/" + groupId + "/" + artifactId + "/pom.xml", pomXml);
        put(entries, "META-INF/maven/" + groupId + "/" + artifactId + "/pom.properties",
                "groupId=" + groupId + "\nartifactId=" + artifactId + "\nversion=" + version + "\n");
        // Con il listener (tenant) i Business rule task diventano work item eseguiti dal server.
        // Prima le variabili: la conversione delle regole collega l'esito solo se il processo lo dichiara.
        String kjarBpmn = tenantId != null
                ? BpmnGatewayNormalizer.convertBusinessRuleTasks(BpmnSinergiaVariables.apply(normalized.bpmn()).bpmn())
                : normalized.bpmn();
        List<String> groupSkipped = List.of();
        if (technicalGroup != null) {
            // Solo la copia nel KJAR: la bozza salvata resta quella dell'editor.
            BpmnTechnicalGroupAssigner.Result assigned = BpmnTechnicalGroupAssigner.apply(kjarBpmn, technicalGroup);
            kjarBpmn = assigned.bpmn();
            groupSkipped = assigned.skippedTaskIds();
        }
        put(entries, packageFolder + fileStem + ".bpmn2", kjarBpmn);
        put(entries, packageFolder + process.id() + "-svg.svg", svgText);
        if (!BpmnElementPolicy.checkPackageEntries(entries.keySet()).isEmpty()) {
            throw new IllegalStateException("Il KJAR generato contiene un file non ammesso");
        }
        if (tenantId != null) {
            if (tenantId.isBlank() || tenantId.chars().anyMatch(Character::isISOControl)) {
                throw new IllegalArgumentException("tenant non valido per il listener");
            }
            // Aggiunti dopo il controllo: il descriptor dell'utente resta vietato, questo è generato dal server.
            put(entries, BpmnElementPolicy.DEPLOYMENT_DESCRIPTOR, HOOK_DESCRIPTOR);
            put(entries, "META-INF/sinergia-hook.properties", "tenantId=" + tenantId.replace("\\", "\\\\") + "\n");
            entries.put(HOOK_CLASS_ENTRY, loadHookClass(HOOK_RESOURCE));
            entries.put(RULE_HANDLER_ENTRY, loadHookClass(RULE_HANDLER_RESOURCE));
        }
        return new BuildResult(groupId, artifactId, version, process.id(), process.packageName(),
                zip(entries), pomXml, normalized.issues(), groupSkipped);
    }

    private static byte[] loadHookClass(String resource) {
        try (java.io.InputStream in = BpmnKjarBuilder.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("Listener di callback assente dal pacchetto del server");
            }
            return in.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Lettura del listener di callback non riuscita", e);
        }
    }

    private static void validateCoordinates(String groupId, String artifactId, String version) {
        if (groupId == null || groupId.isBlank()
                || !java.util.Arrays.stream(groupId.split("\\.", -1)).allMatch(part -> MAVEN_PART.matcher(part).matches())) {
            throw new IllegalArgumentException("groupId Maven non valido");
        }
        if (artifactId == null || !MAVEN_PART.matcher(artifactId).matches()) {
            throw new IllegalArgumentException("artifactId Maven non valido");
        }
        if (version == null || !MAVEN_VERSION.matcher(version).matches()) {
            throw new IllegalArgumentException("versione Maven non valida");
        }
    }

    private static ProcessInfo readProcessInfo(String bpmn) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            Document doc = factory.newDocumentBuilder().parse(new InputSource(new StringReader(bpmn)));
            Element root = doc.getDocumentElement();
            if (!BPMN_NS.equals(root.getNamespaceURI()) || !"definitions".equals(root.getLocalName())) {
                throw new IllegalArgumentException("La radice BPMN deve essere definitions");
            }
            List<Element> processes = new ArrayList<>();
            for (var node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
                if (node instanceof Element element && BPMN_NS.equals(element.getNamespaceURI())
                        && "process".equals(element.getLocalName())) {
                    processes.add(element);
                }
            }
            if (processes.size() != 1) {
                throw new IllegalArgumentException("Il KJAR richiede esattamente un processo BPMN");
            }
            Element process = processes.get(0);
            String processId = process.getAttribute("id");
            String packageName = process.getAttributeNS(BpmnGatewayNormalizer.DROOLS_NS, "packageName");
            if (!PROCESS_ID.matcher(processId).matches()
                    || processId.endsWith(".") || processId.contains("..")) {
                throw new IllegalArgumentException("Id processo BPMN non valido per il nome del file");
            }
            if (!JAVA_PACKAGE.matcher(packageName).matches()) {
                throw new IllegalArgumentException("drools:packageName assente o non valido");
            }
            return new ProcessInfo(processId, packageName);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new BpmnGatewayNormalizer.InvalidXmlException(e);
        }
    }

    private static String pomXml(String groupId, String artifactId, String version) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<project xmlns=\"http://maven.apache.org/POM/4.0.0\">\n"
                + "  <modelVersion>4.0.0</modelVersion>\n"
                + "  <groupId>" + groupId + "</groupId>\n"
                + "  <artifactId>" + artifactId + "</artifactId>\n"
                + "  <version>" + version + "</version>\n"
                + "  <packaging>kjar</packaging>\n"
                + "</project>\n";
    }

    private static void put(Map<String, byte[]> entries, String name, String content) {
        entries.put(name, content.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] zip(Map<String, byte[]> entries) {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            try (ZipOutputStream zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {
                zip.setLevel(Deflater.DEFAULT_COMPRESSION);
                for (var entryData : entries.entrySet()) {
                    ZipEntry entry = new ZipEntry(entryData.getKey());
                    entry.setTimeLocal(FIXED_ZIP_TIME);
                    entry.setMethod(ZipEntry.DEFLATED);
                    zip.putNextEntry(entry);
                    zip.write(entryData.getValue());
                    zip.closeEntry();
                }
            }
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Creazione del KJAR non riuscita", e);
        }
    }

    private record ProcessInfo(String id, String packageName) {
    }
}
