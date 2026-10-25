package it.csa.sinergia.engine.domain.service.bpmn;

import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Issue;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Rende coerente il ramo di default dei gateway esclusivi e controlla i rami condizionati.
 *
 * <p>L'editor scrive il ramo di default sia nell'attributo standard {@code default} sia in {@code drools:dg}
 * e, aprendo un BPMN che ha solo {@code default}, lo perde. Senza default il gateway ha un ramo senza
 * condizione e KIE rifiuta la pubblicazione ("Split does not have a constraint"). Per questo:
 * <ul>
 *   <li>solo {@code default}: si aggiunge {@code drools:dg} con l'id del flusso;</li>
 *   <li>solo {@code drools:dg}: si ricava {@code default} dall'id (il valore può essere {@code "nome : id"});</li>
 *   <li>entrambi ma diversi: nessuna scelta silenziosa, si segnala il problema;</li>
 *   <li>ogni ramo uscente, tranne il default, deve avere una condizione (verificato su KIE 7.74, anche
 *       quando esiste un default).</li>
 * </ul>
 * Un gateway con un solo ramo uscente (convergente) non viene toccato. Il testo non viene riscritto se
 * non serve alcuna modifica.
 */
public final class BpmnGatewayNormalizer {

    public static final String ISSUE_DEFAULT_NOT_OUTGOING = "GATEWAY_DEFAULT_NOT_OUTGOING";
    public static final String ISSUE_DEFAULT_MISMATCH = "GATEWAY_DEFAULT_MISMATCH";
    public static final String ISSUE_BRANCH_WITHOUT_CONDITION = "GATEWAY_BRANCH_WITHOUT_CONDITION";
    public static final String ISSUE_ERROR_DEFINITION_CONFLICT = "ERROR_DEFINITION_CONFLICT";
    public static final String ISSUE_ELEMENT_NOT_ALLOWED = "ELEMENT_NOT_ALLOWED";

    static final String BPMN_NS = "http://www.omg.org/spec/BPMN/20100524/MODEL";
    static final String DROOLS_NS = "http://www.jboss.org/drools";
    private static final Set<String> UNSUPPORTED_TASK_NAMES = Set.of("log", "rest", "email", "webservice");
    private static final Set<String> UNSUPPORTED_ELEMENT_TYPES =
            Set.of("serviceTask", "sendTask", "receiveTask");

    /** @param bpmn il testo normalizzato (identico all'originale se {@code changed} è falso) */
    public record Result(String bpmn, boolean changed, List<Issue> issues) {
    }

    /** Il testo non è XML ben formato (o contiene una DOCTYPE, che non viene mai accettata). */
    public static class InvalidXmlException extends RuntimeException {
        public InvalidXmlException(Throwable cause) {
            super("BPMN non è XML valido", cause);
        }
    }

    private BpmnGatewayNormalizer() {
    }

    public static Result normalize(String bpmn) {
        Document doc = parse(bpmn);
        Element root = doc.getDocumentElement();
        Map<String, List<Element>> outgoingBySource = new LinkedHashMap<>();
        for (Element flow : elements(doc, "sequenceFlow")) {
            outgoingBySource.computeIfAbsent(flow.getAttribute("sourceRef"), k -> new ArrayList<>()).add(flow);
        }

        List<Issue> issues = new ArrayList<>();
        boolean changed = deduplicateErrors(doc, issues);
        findUnsupportedElements(doc, issues);
        for (Element gateway : elements(doc, "exclusiveGateway")) {
            String gatewayId = gateway.getAttribute("id");
            List<Element> outgoing = outgoingBySource.getOrDefault(gatewayId, List.of());
            if (outgoing.size() < 2) continue;

            String standard = gateway.getAttribute("default");
            String dg = gateway.getAttributeNS(DROOLS_NS, "dg");
            String defaultId = standard;

            if (!standard.isEmpty() && !dg.isEmpty()) {
                if (!dgFlowId(dg).equals(standard)) {
                    issues.add(new Issue(ISSUE_DEFAULT_MISMATCH, gatewayId, Map.of("default", standard, "dg", dg)));
                    continue;
                }
            } else if (!standard.isEmpty()) {
                if (isOutgoing(outgoing, standard)) {
                    setDg(root, gateway, standard);
                    changed = true;
                }
            } else if (!dg.isEmpty()) {
                defaultId = dgFlowId(dg);
                if (isOutgoing(outgoing, defaultId)) {
                    gateway.setAttribute("default", defaultId);
                    changed = true;
                }
            }

            if (!defaultId.isEmpty() && !isOutgoing(outgoing, defaultId)) {
                issues.add(new Issue(ISSUE_DEFAULT_NOT_OUTGOING, gatewayId, Map.of("flow", defaultId)));
                continue;
            }
            for (Element flow : outgoing) {
                if (flow.getAttribute("id").equals(defaultId)) continue;
                if (!hasCondition(flow)) {
                    issues.add(new Issue(ISSUE_BRANCH_WITHOUT_CONDITION, flow.getAttribute("id"),
                            Map.of("gateway", gatewayId)));
                }
            }
        }
        issues.addAll(BpmnElementPolicy.check(doc));
        return new Result(changed ? serialize(doc) : bpmn, changed, issues);
    }

    /**
     * Rileva i nodi senza handler disponibile nella prima versione. La ricerca usa tutti i discendenti
     * BPMN, quindi include anche i task dentro sottoprocessi embedded, senza riscrivere i nodi.
     */
    private static void findUnsupportedElements(Document doc, List<Issue> issues) {
        for (Element element : elements(doc, "*")) {
            String type = element.getLocalName();
            if (UNSUPPORTED_ELEMENT_TYPES.contains(type)) {
                issues.add(new Issue(ISSUE_ELEMENT_NOT_ALLOWED, element.getAttribute("id"),
                        Map.of("type", type)));
            } else if ("task".equals(type)) {
                String customTaskName = customTaskName(element);
                if (isUnsupportedTaskName(customTaskName)) {
                    issues.add(new Issue(ISSUE_ELEMENT_NOT_ALLOWED, element.getAttribute("id"),
                            Map.of("type", "task", "taskType", customTaskName)));
                }
            } else if (isUnsupportedTaskName(type.endsWith("Task")
                    ? type.substring(0, type.length() - "Task".length()) : type)) {
                // Compatibilità con task custom serializzati come elementi BPMN dedicati.
                issues.add(new Issue(ISSUE_ELEMENT_NOT_ALLOWED, element.getAttribute("id"),
                        Map.of("type", type)));
            } else if ("messageEventDefinition".equals(type) && isMessageSend(element)) {
                Element event = (Element) element.getParentNode();
                issues.add(new Issue(ISSUE_ELEMENT_NOT_ALLOWED, event.getAttribute("id"),
                        Map.of("type", type, "eventType", event.getLocalName())));
            }
        }
    }

    private static boolean isMessageSend(Element messageDefinition) {
        Node parent = messageDefinition.getParentNode();
        if (!(parent instanceof Element event) || !BPMN_NS.equals(event.getNamespaceURI())) return false;
        return "intermediateThrowEvent".equals(event.getLocalName())
                || "endEvent".equals(event.getLocalName());
    }

    private static String customTaskName(Element task) {
        String taskName = task.getAttribute("taskName");
        if (!taskName.isBlank()) return taskName.trim();
        if (isUnsupportedTaskName(task.getAttribute("name"))) return task.getAttribute("name").trim();

        for (Element input : descendants(task, "dataInput")) {
            if (!"TaskName".equalsIgnoreCase(input.getAttribute("name"))) continue;
            String inputId = input.getAttribute("id");
            for (Element association : descendants(task, "dataInputAssociation")) {
                if (!inputId.equals(association.getAttribute("targetRef"))) continue;
                for (Element from : descendants(association, "from")) {
                    String value = from.getTextContent();
                    if (isUnsupportedTaskName(value)) return value.trim();
                }
            }
        }
        return null;
    }

    private static boolean isUnsupportedTaskName(String name) {
        return name != null && UNSUPPORTED_TASK_NAMES.contains(name.trim().toLowerCase(java.util.Locale.ROOT));
    }

    private static List<Element> descendants(Element parent, String localName) {
        NodeList nodes = parent.getElementsByTagNameNS(BPMN_NS, localName);
        List<Element> result = new ArrayList<>(nodes.getLength());
        for (int i = 0; i < nodes.getLength(); i++) result.add((Element) nodes.item(i));
        return result;
    }

    /**
     * Elimina le definizioni BPMN `<error>` duplicate con lo stesso id e lo stesso contenuto.
     * Se un id ricorre con definizioni diverse, le conserva tutte e registra un problema: scegliere
     * automaticamente una definizione in conflitto potrebbe cambiare il significato dei riferimenti
     * `errorRef` presenti nel processo.
     */
    private static boolean deduplicateErrors(Document doc, List<Issue> issues) {
        Map<String, Element> firstById = new HashMap<>();
        Map<String, String> signatureById = new HashMap<>();
        boolean changed = false;
        for (Element error : elements(doc, "error")) {
            String id = error.getAttribute("id");
            if (id.isBlank()) continue;

            String signature = elementSignature(error);
            Element first = firstById.putIfAbsent(id, error);
            if (first == null) {
                signatureById.put(id, signature);
            } else if (signatureById.get(id).equals(signature)) {
                error.getParentNode().removeChild(error);
                changed = true;
            } else {
                issues.add(new Issue(ISSUE_ERROR_DEFINITION_CONFLICT, id, Map.of("id", id)));
            }
        }
        return changed;
    }

    /** Firma XML indipendente dall'ordine degli attributi e dal solo whitespace di formattazione. */
    private static String elementSignature(Element element) {
        StringBuilder signature = new StringBuilder();
        signature.append('{').append(element.getNamespaceURI()).append('}')
                .append(element.getLocalName()).append(attributesSignature(element)).append('[');
        for (Node child = element.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element childElement) {
                signature.append(elementSignature(childElement));
            } else if (child.getNodeType() == Node.TEXT_NODE || child.getNodeType() == Node.CDATA_SECTION_NODE) {
                String text = child.getNodeValue();
                if (text != null && !text.isBlank()) {
                    signature.append("#text:").append(text);
                }
            }
        }
        return signature.append("]]").toString();
    }

    private static String attributesSignature(Element element) {
        Map<String, String> attributes = new TreeMap<>();
        var nodes = element.getAttributes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node attribute = nodes.item(i);
            if (XMLConstants.XMLNS_ATTRIBUTE_NS_URI.equals(attribute.getNamespaceURI())) continue;
            String key = "{" + attribute.getNamespaceURI() + "}" +
                    (attribute.getLocalName() == null ? attribute.getNodeName() : attribute.getLocalName());
            attributes.put(key, attribute.getNodeValue());
        }
        return attributes.toString();
    }

    /** {@code drools:dg} contiene l'id del flusso, oppure {@code "nome : id"}: conta l'ultimo segmento. */
    static String dgFlowId(String dg) {
        int separator = dg.lastIndexOf(" : ");
        return (separator < 0 ? dg : dg.substring(separator + 3)).trim();
    }

    private static boolean isOutgoing(List<Element> outgoing, String flowId) {
        return outgoing.stream().anyMatch(f -> f.getAttribute("id").equals(flowId));
    }

    private static boolean hasCondition(Element flow) {
        for (Node n = flow.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && BPMN_NS.equals(e.getNamespaceURI())
                    && "conditionExpression".equals(e.getLocalName())) {
                String text = e.getTextContent();
                return text != null && !text.isBlank();
            }
        }
        return false;
    }

    private static void setDg(Element root, Element gateway, String flowId) {
        String prefix = root.lookupPrefix(DROOLS_NS);
        if (prefix == null) {
            prefix = "drools";
            root.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, "xmlns:drools", DROOLS_NS);
        }
        gateway.setAttributeNS(DROOLS_NS, prefix + ":dg", flowId);
    }

    private static List<Element> elements(Document doc, String localName) {
        NodeList nodes = doc.getElementsByTagNameNS(BPMN_NS, localName);
        List<Element> list = new ArrayList<>(nodes.getLength());
        for (int i = 0; i < nodes.getLength(); i++) list.add((Element) nodes.item(i));
        return list;
    }

    private static Document parse(String bpmn) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            return factory.newDocumentBuilder().parse(new InputSource(new StringReader(bpmn)));
        } catch (SAXException | IOException | ParserConfigurationException e) {
            throw new InvalidXmlException(e);
        }
    }

    private static String serialize(Document doc) {
        try {
            var transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.INDENT, "no");
            transformer.setOutputProperty(OutputKeys.STANDALONE, "no");
            StringWriter out = new StringWriter();
            transformer.transform(new DOMSource(doc), new StreamResult(out));
            return out.toString();
        } catch (javax.xml.transform.TransformerException e) {
            throw new IllegalStateException("Serializzazione del BPMN non riuscita", e);
        }
    }
}
