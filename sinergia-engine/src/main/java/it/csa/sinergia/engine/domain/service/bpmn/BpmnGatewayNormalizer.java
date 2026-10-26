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

    static final String BPMN_NS = "http://www.omg.org/spec/BPMN/20100524/MODEL";
    static final String DROOLS_NS = "http://www.jboss.org/drools";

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

    /** Nome del work item che il server registra per i Business rule task (handler del KJAR). */
    public static final String RULE_TASK_NAME = "SinergiaRule";

    /**
     * Trasforma i Business rule task in task con work item {@code SinergiaRule}: KIE non ha regole Sinergia
     * da eseguire, quindi il nodo chiede al server di eseguire la regola assegnata e attende il completamento.
     * Solo per il KJAR generato dal server (che include l'handler); il BPMN pubblicato non cambia.
     */
    public static String convertBusinessRuleTasks(String bpmn) {
        Document doc = parse(bpmn);
        List<Element> tasks = elements(doc, "businessRuleTask");
        if (tasks.isEmpty()) {
            return bpmn;
        }
        Element root = doc.getDocumentElement();
        String prefix = root.lookupPrefix(DROOLS_NS);
        if (prefix == null) {
            prefix = "drools";
            root.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, "xmlns:drools", DROOLS_NS);
        }
        boolean declaresEsito = elements(doc, "property").stream().anyMatch(e -> "esito".equals(e.getAttribute("id")));
        for (Element task : tasks) {
            String bpmnPrefix = task.getPrefix();
            String qualified = (bpmnPrefix == null || bpmnPrefix.isEmpty() ? "" : bpmnPrefix + ":") + "task";
            task.removeAttribute("implementation");
            Element renamed = (Element) doc.renameNode(task, BPMN_NS, qualified);
            renamed.setAttributeNS(DROOLS_NS, prefix + ":taskName", RULE_TASK_NAME);
            if (declaresEsito) {
                // Senza questa associazione KIE scarta il risultato del work item: l'esito non arriverebbe ai gateway.
                String p = bpmnPrefix == null || bpmnPrefix.isEmpty() ? "" : bpmnPrefix + ":";
                String outId = task.getAttribute("id") + "_esitoOutput";
                Element io = doc.createElementNS(BPMN_NS, p + "ioSpecification");
                Element dataOutput = doc.createElementNS(BPMN_NS, p + "dataOutput");
                dataOutput.setAttribute("id", outId);
                dataOutput.setAttribute("name", "esito");
                io.appendChild(dataOutput);
                io.appendChild(doc.createElementNS(BPMN_NS, p + "inputSet"));
                Element outputSet = doc.createElementNS(BPMN_NS, p + "outputSet");
                Element ref = doc.createElementNS(BPMN_NS, p + "dataOutputRefs");
                ref.setTextContent(outId);
                outputSet.appendChild(ref);
                io.appendChild(outputSet);
                Element association = doc.createElementNS(BPMN_NS, p + "dataOutputAssociation");
                Element source = doc.createElementNS(BPMN_NS, p + "sourceRef");
                source.setTextContent(outId);
                Element target = doc.createElementNS(BPMN_NS, p + "targetRef");
                target.setTextContent("esito");
                association.appendChild(source);
                association.appendChild(target);
                renamed.appendChild(io);
                renamed.appendChild(association);
            }
        }
        return serialize(doc);
    }

    private static List<Element> elements(Document doc, String localName) {
        NodeList nodes = doc.getElementsByTagNameNS(BPMN_NS, localName);
        List<Element> list = new ArrayList<>(nodes.getLength());
        for (int i = 0; i < nodes.getLength(); i++) list.add((Element) nodes.item(i));
        return list;
    }

    static Document parse(String bpmn) {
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

    static String serialize(Document doc) {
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
