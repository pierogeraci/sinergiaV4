package it.csa.sinergia.engine.domain.service.bpmn;

import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Issue;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.IssueSeverity;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.w3c.dom.Node;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Elenco degli elementi BPMN che il server dei workflow esegue davvero.
 *
 * <p>Con la configurazione standard di KIE (senza {@code kie-deployment-descriptor.xml}) il deploy riesce
 * anche per elementi senza work item handler, ma l'avvio dell'istanza fallisce con HTTP 500. Per questo
 * si ammette solo ciò che è stato eseguito su KIE 7.74 (prova di compatibilità), e si rifiuta il resto
 * prima della pubblicazione. Gli elementi non ammessi non vengono mai modificati né rimossi.
 *
 * <p>Ammessi: start/end event, script task, user task, gateway esclusivo e parallelo, sottoprocesso embedded
 * (anche multi-istanza), eventi intermedi e di bordo, business rule task, call activity. Le definizioni di
 * evento ammesse sono timer, segnale, errore e terminate.
 */
public final class BpmnElementPolicy {

    public static final String ISSUE_UNSUPPORTED_ELEMENT = "UNSUPPORTED_ELEMENT";
    public static final String ISSUE_UNSUPPORTED_EVENT_DEFINITION = "UNSUPPORTED_EVENT_DEFINITION";
    public static final String ISSUE_UNSUPPORTED_LOOP = "UNSUPPORTED_LOOP";
    public static final String ISSUE_UNSUPPORTED_PACKAGE_FILE = "UNSUPPORTED_PACKAGE_FILE";
    public static final String ISSUE_USER_TASK_WITHOUT_ACTOR_GROUP = "USER_TASK_WITHOUT_ACTOR_GROUP";
    public static final String ISSUE_SUBPROCESS_WITHOUT_OUTGOING_FLOW = "SUBPROCESS_WITHOUT_OUTGOING_FLOW";

    /** Nodi di flusso BPMN 2.0 che l'engine NON esegue (nella forma standard di KIE, senza descriptor). */
    private static final Set<String> UNSUPPORTED_FLOW_NODES = Set.of(
            "task", "serviceTask", "sendTask", "receiveTask", "manualTask",
            "adHocSubProcess", "transaction",
            "inclusiveGateway", "eventBasedGateway", "complexGateway",
            "implicitThrowEvent", "callChoreography", "choreographyTask", "subChoreography");

    private static final Set<String> SUPPORTED_EVENT_DEFINITIONS = Set.of(
            "timerEventDefinition", "signalEventDefinition", "errorEventDefinition", "terminateEventDefinition");

    /** Dopo il deploy il descriptor abiliterebbe gli handler: non ammesso nella prima versione. */
    static final String DEPLOYMENT_DESCRIPTOR = "META-INF/kie-deployment-descriptor.xml";

    private BpmnElementPolicy() {
    }

    /** Controlla il contenuto del BPMN. I problemi sono nell'ordine del documento. */
    static List<Issue> check(Document doc) {
        List<Issue> issues = new ArrayList<>();
        NodeList all = doc.getElementsByTagNameNS(BpmnGatewayNormalizer.BPMN_NS, "*");
        for (int i = 0; i < all.getLength(); i++) {
            Element element = (Element) all.item(i);
            String type = element.getLocalName();
            if (UNSUPPORTED_FLOW_NODES.contains(type)) {
                Map<String, String> params = new LinkedHashMap<>();
                params.put("type", type);
                String taskName = element.getAttributeNS(BpmnGatewayNormalizer.DROOLS_NS, "taskName");
                if (!taskName.isBlank()) params.put("taskName", taskName);
                issues.add(new Issue(ISSUE_UNSUPPORTED_ELEMENT, element.getAttribute("id"), params));
            } else if (type.endsWith("EventDefinition") && !SUPPORTED_EVENT_DEFINITIONS.contains(type)) {
                issues.add(new Issue(ISSUE_UNSUPPORTED_EVENT_DEFINITION, hostId(element), Map.of("type", type)));
            } else if (type.equals("standardLoopCharacteristics")
                    || (type.equals("multiInstanceLoopCharacteristics") && !isSubProcess(element.getParentNode()))) {
                issues.add(new Issue(ISSUE_UNSUPPORTED_LOOP, hostId(element), Map.of("type", type)));
            }
        }
        NodeList userTasks = doc.getElementsByTagNameNS(BpmnGatewayNormalizer.BPMN_NS, "userTask");
        for (int i = 0; i < userTasks.getLength(); i++) {
            Element task = (Element) userTasks.item(i);
            if (!hasActorOrGroup(task)) {
                Map<String, String> params = task.getAttribute("name").isBlank()
                        ? Map.of() : Map.of("name", task.getAttribute("name"));
                issues.add(new Issue(ISSUE_USER_TASK_WITHOUT_ACTOR_GROUP, task.getAttribute("id"), params,
                        IssueSeverity.WARNING));
            }
        }
        NodeList subProcesses = doc.getElementsByTagNameNS(BpmnGatewayNormalizer.BPMN_NS, "subProcess");
        for (int i = 0; i < subProcesses.getLength(); i++) {
            Element subprocess = (Element) subProcesses.item(i);
            // Event subprocesses are triggered by their start event and do not have a normal outgoing flow.
            if ("true".equalsIgnoreCase(subprocess.getAttribute("triggeredByEvent"))) continue;
            if (!hasNormalOutgoingFlow(subprocess)) {
                Map<String, String> params = subprocess.getAttribute("name").isBlank()
                        ? Map.of() : Map.of("name", subprocess.getAttribute("name"));
                issues.add(new Issue(ISSUE_SUBPROCESS_WITHOUT_OUTGOING_FLOW, subprocess.getAttribute("id"), params));
            }
        }
        issues.addAll(BpmnTestStartAnalyzer.check(doc));
        return issues;
    }

    private static boolean hasActorOrGroup(Element userTask) {
        for (Node child = userTask.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (!(child instanceof Element element)
                    || !BpmnGatewayNormalizer.BPMN_NS.equals(element.getNamespaceURI())) continue;
            if (("potentialOwner".equals(element.getLocalName()) || "humanPerformer".equals(element.getLocalName()))
                    && !element.getTextContent().isBlank()) {
                return true;
            }
        }
        if (hasAssignedInput(userTask, Set.of("ActorId", BpmnTechnicalGroupAssigner.GROUP_INPUT))) {
            return true;
        }
        var attributes = userTask.getAttributes();
        for (int i = 0; i < attributes.getLength(); i++) {
            Node attribute = attributes.item(i);
            String localName = attribute.getLocalName() == null ? attribute.getNodeName() : attribute.getLocalName();
            if (Set.of("actor", "actorId", "group", "groupId").contains(localName)
                    && !attribute.getNodeValue().isBlank()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Forma dell'editor: ActorId/GroupId come dataInput del task, valorizzati da un'assegnazione non vuota
     * o da una variabile di processo.
     */
    private static boolean hasAssignedInput(Element userTask, Set<String> inputNames) {
        Set<String> inputIds = new java.util.HashSet<>();
        NodeList inputs = userTask.getElementsByTagNameNS(BpmnGatewayNormalizer.BPMN_NS, "dataInput");
        for (int i = 0; i < inputs.getLength(); i++) {
            Element input = (Element) inputs.item(i);
            if (input.getParentNode().getParentNode() == userTask && inputNames.contains(input.getAttribute("name"))) {
                inputIds.add(input.getAttribute("id"));
            }
        }
        if (inputIds.isEmpty()) return false;
        for (Node child = userTask.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (!(child instanceof Element association)
                    || !BpmnGatewayNormalizer.BPMN_NS.equals(association.getNamespaceURI())
                    || !"dataInputAssociation".equals(association.getLocalName())) continue;
            String target = null;
            boolean valued = false;
            for (Node part = association.getFirstChild(); part != null; part = part.getNextSibling()) {
                if (!(part instanceof Element e) || !BpmnGatewayNormalizer.BPMN_NS.equals(e.getNamespaceURI())) continue;
                switch (e.getLocalName()) {
                    case "targetRef" -> target = e.getTextContent().trim();
                    case "sourceRef", "transformation" -> valued |= !e.getTextContent().isBlank();
                    case "assignment" -> {
                        NodeList from = e.getElementsByTagNameNS(BpmnGatewayNormalizer.BPMN_NS, "from");
                        valued |= from.getLength() > 0 && !from.item(0).getTextContent().isBlank();
                    }
                    default -> {
                    }
                }
            }
            if (valued && inputIds.contains(target)) return true;
        }
        return false;
    }

    private static boolean hasNormalOutgoingFlow(Element subprocess) {
        String id = subprocess.getAttribute("id");
        if (id.isBlank() || !(subprocess.getParentNode() instanceof Element scope)) return false;
        for (Node child = scope.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element flow
                    && BpmnGatewayNormalizer.BPMN_NS.equals(flow.getNamespaceURI())
                    && "sequenceFlow".equals(flow.getLocalName())
                    && id.equals(flow.getAttribute("sourceRef"))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Controlla i file di un pacchetto da pubblicare. Il descriptor dei deployment non è ammesso nella
     * prima versione; la regola resta separata dal BPMN per poterla estendere leggendo il descriptor.
     */
    public static List<Issue> checkPackageEntries(Collection<String> entryNames) {
        List<Issue> issues = new ArrayList<>();
        for (String name : entryNames) {
            if (DEPLOYMENT_DESCRIPTOR.equalsIgnoreCase(name)) {
                issues.add(new Issue(ISSUE_UNSUPPORTED_PACKAGE_FILE, null, Map.of("file", DEPLOYMENT_DESCRIPTOR)));
            }
        }
        return issues;
    }

    private static boolean isSubProcess(org.w3c.dom.Node node) {
        return node instanceof Element e && BpmnGatewayNormalizer.BPMN_NS.equals(e.getNamespaceURI())
                && "subProcess".equals(e.getLocalName());
    }

    private static String hostId(Element element) {
        return element.getParentNode() instanceof Element parent ? parent.getAttribute("id") : "";
    }
}
