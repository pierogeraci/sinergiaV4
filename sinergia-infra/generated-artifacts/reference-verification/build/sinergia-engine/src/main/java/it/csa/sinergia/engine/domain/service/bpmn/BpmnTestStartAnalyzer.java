package it.csa.sinergia.engine.domain.service.bpmn;

import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Issue;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.IssueSeverity;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Individua il codice che gira durante l'avvio di prova della pubblicazione.
 *
 * <p>KIE esegue l'istanza in modo sincrono fino al primo stato di attesa (task umano, evento intermedio in
 * attesa): script, regole e sottoprocessi chiamati prima di quel punto girano davvero, con i loro effetti
 * esterni (misurato su KIE 7.74). Il controllo non blocca: produce un avviso per ogni nodo, così l'Admin
 * può mostrarlo prima della pubblicazione. Lo script può riconoscere la prova dalla variabile
 * {@link #TEST_START_VARIABLE}.
 *
 * <p>L'analisi segue i flussi dall'evento di inizio senza definizione e sovrastima: percorre tutti i rami
 * dei gateway e prosegue anche dopo un sottoprocesso embedded. Eventi di bordo, sottoprocessi a evento e
 * segnali lanciati verso altri processi non sono seguiti.
 */
public final class BpmnTestStartAnalyzer {

    public static final String ISSUE_RUNS_DURING_TEST_START = "RUNS_DURING_TEST_START";
    /** Variabile valorizzata a {@code true} nell'avvio di prova della pubblicazione. */
    public static final String TEST_START_VARIABLE = "sinergiaPublicationTest";

    private static final String BPMN = BpmnGatewayNormalizer.BPMN_NS;
    private static final String DROOLS = BpmnGatewayNormalizer.DROOLS_NS;
    private static final Set<String> WAIT_STATES = Set.of("userTask", "intermediateCatchEvent", "receiveTask",
            "eventBasedGateway");
    private static final Set<String> CODE_NODES = Set.of("scriptTask", "businessRuleTask", "callActivity");

    private BpmnTestStartAnalyzer() {
    }

    static List<Issue> check(Document doc) {
        Map<String, Element> nodes = new HashMap<>();
        Map<String, List<String>> targets = new HashMap<>();
        NodeList all = doc.getElementsByTagNameNS(BPMN, "*");
        for (int i = 0; i < all.getLength(); i++) {
            Element element = (Element) all.item(i);
            if ("sequenceFlow".equals(element.getLocalName())) {
                targets.computeIfAbsent(element.getAttribute("sourceRef"), k -> new ArrayList<>())
                        .add(element.getAttribute("targetRef"));
            } else if (!element.getAttribute("id").isBlank()) {
                nodes.put(element.getAttribute("id"), element);
            }
        }

        Deque<Element> queue = new ArrayDeque<>();
        NodeList processes = doc.getElementsByTagNameNS(BPMN, "process");
        for (int i = 0; i < processes.getLength(); i++) {
            queue.addAll(noneStartEvents((Element) processes.item(i)));
        }

        Map<String, Issue> found = new LinkedHashMap<>();
        Set<String> visited = new HashSet<>();
        while (!queue.isEmpty()) {
            Element node = queue.poll();
            String id = node.getAttribute("id");
            if (!visited.add(id)) continue;
            String type = node.getLocalName();

            if (hasScript(node, "onEntry-script")) warn(found, node, "onEntry");
            if (WAIT_STATES.contains(type)) continue;
            if (CODE_NODES.contains(type)) warn(found, node, type);
            if (hasScript(node, "onExit-script")) warn(found, node, "onExit");

            if ("subProcess".equals(type) && !"true".equalsIgnoreCase(node.getAttribute("triggeredByEvent"))) {
                queue.addAll(noneStartEvents(node));
            }
            for (String target : targets.getOrDefault(id, List.of())) {
                Element next = nodes.get(target);
                if (next != null) queue.add(next);
            }
        }
        return new ArrayList<>(found.values());
    }

    private static void warn(Map<String, Issue> found, Element node, String kind) {
        String id = node.getAttribute("id");
        Map<String, String> params = new LinkedHashMap<>();
        params.put("type", kind);
        if (!node.getAttribute("name").isBlank()) params.put("name", node.getAttribute("name"));
        found.putIfAbsent(id + "|" + kind, new Issue(ISSUE_RUNS_DURING_TEST_START, id, params, IssueSeverity.WARNING));
    }

    /** Eventi di inizio diretti dello scope senza definizione: quelli usati da un avvio esplicito. */
    private static List<Element> noneStartEvents(Element scope) {
        List<Element> result = new ArrayList<>();
        for (Node child = scope.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element e && BPMN.equals(e.getNamespaceURI()) && "startEvent".equals(e.getLocalName())
                    && !hasEventDefinition(e)) {
                result.add(e);
            }
        }
        return result;
    }

    private static boolean hasEventDefinition(Element event) {
        for (Node child = event.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element e && BPMN.equals(e.getNamespaceURI())
                    && e.getLocalName().endsWith("EventDefinition")) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasScript(Element node, String localName) {
        NodeList scripts = node.getElementsByTagNameNS(DROOLS, localName);
        for (int i = 0; i < scripts.getLength(); i++) {
            Element script = (Element) scripts.item(i);
            // Solo gli script del nodo stesso, non quelli dei nodi annidati in un sottoprocesso.
            Node owner = script.getParentNode() == null ? null : script.getParentNode().getParentNode();
            if (owner == node && !script.getTextContent().isBlank()) return true;
        }
        return false;
    }
}
