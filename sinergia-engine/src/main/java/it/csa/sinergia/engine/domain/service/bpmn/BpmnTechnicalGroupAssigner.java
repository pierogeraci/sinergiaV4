package it.csa.sinergia.engine.domain.service.bpmn;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Garantisce che ogni task umano del BPMN abbia fra i gruppi (GroupId) il gruppo tecnico configurato.
 *
 * <p>Il motore avanza i task con l'utente tecnico KIE del tenant e cerca solo task {@code Ready}: un task senza
 * gruppo resta {@code Created}, un task con il solo attore nasce {@code Reserved}, un task con soli gruppi di
 * business non può essere preso in carico dall'utente tecnico. Aggiungendo il gruppo tecnico (mai un attore) il
 * task resta {@code Ready} e l'utente tecnico ne è potential owner. Le autorizzazioni Sinergia non cambiano:
 * derivano dalle policy, non dalle assegnazioni KIE.
 *
 * <p>Si applica solo alla copia del BPMN inserita nel KJAR; la bozza non cambia. La trasformazione è idempotente:
 * un GroupId che contiene già il gruppo resta invariato. Attore e altri parametri non vengono toccati. Il GroupId
 * mappato da una variabile di processo (sourceRef o transformation) non si può estendere in modo sicuro: il task
 * resta invariato ed è riportato in {@link Result#skippedTaskIds()}.
 */
public final class BpmnTechnicalGroupAssigner {

    /** Separatore standard dei gruppi in jBPM ({@code org.jbpm.ht.user.separator} non impostato). */
    public static final String SEPARATOR = ",";
    static final String GROUP_INPUT = "GroupId";

    private static final String BPMN_NS = BpmnGatewayNormalizer.BPMN_NS;
    private static final String XSI_NS = "http://www.w3.org/2001/XMLSchema-instance";
    /** Figli del task che, nello schema BPMN, seguono ioSpecification. */
    private static final Set<String> AFTER_IO_SPECIFICATION = Set.of("property", "dataInputAssociation",
            "dataOutputAssociation", "potentialOwner", "humanPerformer", "performer", "resourceRole",
            "multiInstanceLoopCharacteristics", "standardLoopCharacteristics", "rendering");
    /** Figli del task che, nello schema BPMN, seguono le dataInputAssociation. */
    private static final Set<String> AFTER_INPUT_ASSOCIATIONS = Set.of("dataOutputAssociation", "potentialOwner",
            "humanPerformer", "performer", "resourceRole", "multiInstanceLoopCharacteristics",
            "standardLoopCharacteristics", "rendering");

    /**
     * @param bpmn            BPMN risultante (identico all'input se nulla è cambiato)
     * @param changedTaskIds  task umani a cui è stato aggiunto il gruppo tecnico
     * @param skippedTaskIds  task umani con GroupId da variabile, lasciati invariati
     */
    public record Result(String bpmn, List<String> changedTaskIds, List<String> skippedTaskIds) {
        public Result {
            changedTaskIds = List.copyOf(changedTaskIds);
            skippedTaskIds = List.copyOf(skippedTaskIds);
        }
    }

    private BpmnTechnicalGroupAssigner() {
    }

    /** Nome del gruppo valido per GroupId: non vuoto, senza spazi ai bordi, separatori, espressioni o controlli. */
    public static String requireValidGroup(String group) {
        if (group == null || group.isBlank() || !group.strip().equals(group) || group.contains(SEPARATOR)
                || group.contains("#{") || group.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Gruppo tecnico dei task non valido");
        }
        return group;
    }

    public static Result apply(String bpmn, String technicalGroup) {
        requireValidGroup(technicalGroup);
        Document doc = BpmnGatewayNormalizer.parse(bpmn);
        NodeList tasks = doc.getElementsByTagNameNS(BPMN_NS, "userTask");
        List<String> changed = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (int i = 0; i < tasks.getLength(); i++) {
            Element task = (Element) tasks.item(i);
            switch (ensureGroup(doc, task, technicalGroup)) {
                case CHANGED -> changed.add(task.getAttribute("id"));
                case SKIPPED -> skipped.add(task.getAttribute("id"));
                case UNCHANGED -> {
                }
            }
        }
        String out = changed.isEmpty() ? bpmn : BpmnGatewayNormalizer.serialize(doc);
        return new Result(out, changed, skipped);
    }

    /** true se il valore GroupId (lista separata da virgole) contiene già il gruppo. */
    static boolean containsGroup(String groupIds, String group) {
        return groupIds != null && Arrays.stream(groupIds.split(SEPARATOR)).map(String::trim).anyMatch(group::equals);
    }

    private enum Outcome { CHANGED, UNCHANGED, SKIPPED }

    private static Outcome ensureGroup(Document doc, Element task, String group) {
        String p = prefix(task);
        Element io = child(task, "ioSpecification");
        Element dataInput = io == null ? null : groupInput(io);
        if (dataInput != null) {
            String inputId = dataInput.getAttribute("id");
            Element association = associationFor(task, inputId);
            if (association != null) {
                Element from = assignmentFrom(association, inputId);
                if (from == null) {
                    // Valore da variabile o trasformazione: non estendibile senza cambiarne il significato.
                    return child(association, "sourceRef") != null || child(association, "transformation") != null
                            ? Outcome.SKIPPED : addAssignment(doc, association, inputId, group, p);
                }
                String current = from.getTextContent();
                if (containsGroup(current, group)) return Outcome.UNCHANGED;
                from.setTextContent(current == null || current.isBlank()
                        ? group : current.strip() + SEPARATOR + group);
                return Outcome.CHANGED;
            }
            insertAssociation(doc, task, inputId, group, p);
            return Outcome.CHANGED;
        }
        if (io == null) {
            io = doc.createElementNS(BPMN_NS, p + "ioSpecification");
            insertBefore(task, io, AFTER_IO_SPECIFICATION);
        }
        String inputId = uniqueId(doc, task.getAttribute("id") + "_" + GROUP_INPUT + "InputX");
        Element input = doc.createElementNS(BPMN_NS, p + "dataInput");
        input.setAttribute("id", inputId);
        input.setAttribute("name", GROUP_INPUT);
        insertBefore(io, input, Set.of("dataOutput", "inputSet", "outputSet"));
        Element inputSet = child(io, "inputSet");
        if (inputSet == null) {
            inputSet = doc.createElementNS(BPMN_NS, p + "inputSet");
            insertBefore(io, inputSet, Set.of("outputSet"));
        }
        Element ref = doc.createElementNS(BPMN_NS, p + "dataInputRefs");
        ref.setTextContent(inputId);
        insertBefore(inputSet, ref, Set.of("optionalInputRefs", "whileExecutingInputRefs", "outputSetRefs"));
        if (child(io, "outputSet") == null) {
            io.appendChild(doc.createElementNS(BPMN_NS, p + "outputSet"));
        }
        insertAssociation(doc, task, inputId, group, p);
        return Outcome.CHANGED;
    }

    private static Element groupInput(Element io) {
        for (Element input : children(io, "dataInput")) {
            if (GROUP_INPUT.equals(input.getAttribute("name"))) return input;
        }
        return null;
    }

    private static Element associationFor(Element task, String inputId) {
        for (Element association : children(task, "dataInputAssociation")) {
            Element target = child(association, "targetRef");
            if (target != null && inputId.equals(target.getTextContent().trim())) return association;
        }
        return null;
    }

    private static Element assignmentFrom(Element association, String inputId) {
        for (Element assignment : children(association, "assignment")) {
            Element to = child(assignment, "to");
            Element from = child(assignment, "from");
            if (from != null && (to == null || inputId.equals(to.getTextContent().trim()))) return from;
        }
        return null;
    }

    private static void insertAssociation(Document doc, Element task, String inputId, String group, String p) {
        Element association = doc.createElementNS(BPMN_NS, p + "dataInputAssociation");
        Element target = doc.createElementNS(BPMN_NS, p + "targetRef");
        target.setTextContent(inputId);
        association.appendChild(target);
        addAssignment(doc, association, inputId, group, p);
        insertBefore(task, association, AFTER_INPUT_ASSOCIATIONS);
    }

    private static Outcome addAssignment(Document doc, Element association, String inputId, String group, String p) {
        Element assignment = doc.createElementNS(BPMN_NS, p + "assignment");
        assignment.appendChild(formal(doc, p + "from", group));
        assignment.appendChild(formal(doc, p + "to", inputId));
        association.appendChild(assignment);
        return Outcome.CHANGED;
    }

    private static Element formal(Document doc, String qualifiedName, String text) {
        Element element = doc.createElementNS(BPMN_NS, qualifiedName);
        Element root = doc.getDocumentElement();
        String prefix = root.lookupPrefix(BPMN_NS);
        String xsi = root.lookupPrefix(XSI_NS);
        if (xsi == null) {
            xsi = "xsi";
            root.setAttributeNS(javax.xml.XMLConstants.XMLNS_ATTRIBUTE_NS_URI, "xmlns:xsi", XSI_NS);
        }
        element.setAttributeNS(XSI_NS, xsi + ":type", (prefix == null ? "" : prefix + ":") + "tFormalExpression");
        element.setTextContent(text);
        return element;
    }

    private static void insertBefore(Element parent, Element newChild, Set<String> following) {
        for (Node child = parent.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element e && BPMN_NS.equals(e.getNamespaceURI()) && following.contains(e.getLocalName())) {
                parent.insertBefore(newChild, child);
                return;
            }
        }
        parent.appendChild(newChild);
    }

    private static String uniqueId(Document doc, String base) {
        String id = base;
        for (int n = 2; idInUse(doc, id); n++) id = base + n;
        return id;
    }

    private static boolean idInUse(Document doc, String id) {
        NodeList all = doc.getElementsByTagName("*");
        for (int i = 0; i < all.getLength(); i++) {
            if (id.equals(((Element) all.item(i)).getAttribute("id"))) return true;
        }
        return false;
    }

    private static String prefix(Element element) {
        String prefix = element.getPrefix();
        return prefix == null || prefix.isEmpty() ? "" : prefix + ":";
    }

    private static Element child(Element parent, String localName) {
        List<Element> found = children(parent, localName);
        return found.isEmpty() ? null : found.get(0);
    }

    private static List<Element> children(Element parent, String localName) {
        List<Element> list = new ArrayList<>();
        for (Node child = parent.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element e && BPMN_NS.equals(e.getNamespaceURI()) && localName.equals(e.getLocalName())) {
                list.add(e);
            }
        }
        return list;
    }
}
