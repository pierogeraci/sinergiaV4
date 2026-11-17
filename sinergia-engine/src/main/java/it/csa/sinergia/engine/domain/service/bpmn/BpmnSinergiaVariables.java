package it.csa.sinergia.engine.domain.service.bpmn;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Dichiara nel processo le variabili che Sinergia passa a KIE (correlazione item↔istanza ed esito).
 *
 * <p>KIE scarta in silenzio le variabili non dichiarate: senza di esse il callback non ritrova l'item e le regole
 * non sanno su quale item lavorare. Le variabili già presenti (stesso id o nome) restano com'erano, con il loro tipo.
 * Si applica solo alla copia inserita nel KJAR; la bozza non cambia. Idempotente.
 */
public final class BpmnSinergiaVariables {

    /** Variabili dichiarate se mancanti, tutte stringhe. */
    public static final List<String> NAMES = List.of("sinergiaItemId", "sinergiaEntityName", "sinergiaCollection",
            "sinergiaTenantId", "esito");

    private static final String BPMN_NS = BpmnGatewayNormalizer.BPMN_NS;
    /** Figli del process che, nello schema BPMN, precedono le property. */
    private static final Set<String> BEFORE_PROPERTIES = Set.of("documentation", "extensionElements", "auditing",
            "monitoring", "property");

    /** @param added nomi aggiunti, nell'ordine di {@link #NAMES} (vuoto = BPMN invariato) */
    public record Result(String bpmn, List<String> added) {
        public Result {
            added = List.copyOf(added);
        }
    }

    private BpmnSinergiaVariables() {
    }

    public static Result apply(String bpmn) {
        Document doc = BpmnGatewayNormalizer.parse(bpmn);
        NodeList processes = doc.getElementsByTagNameNS(BPMN_NS, "process");
        List<String> added = new ArrayList<>();
        for (int i = 0; i < processes.getLength(); i++) {
            Element process = (Element) processes.item(i);
            for (String name : NAMES) {
                if (declared(process, name)) continue;
                declare(doc, process, name);
                if (!added.contains(name)) added.add(name);
            }
        }
        return new Result(added.isEmpty() ? bpmn : BpmnGatewayNormalizer.serialize(doc), added);
    }

    private static boolean declared(Element process, String name) {
        for (Node c = process.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c instanceof Element e && BPMN_NS.equals(e.getNamespaceURI()) && "property".equals(e.getLocalName())
                    && (name.equals(e.getAttribute("id")) || name.equals(e.getAttribute("name")))) {
                return true;
            }
        }
        return false;
    }

    private static void declare(Document doc, Element process, String name) {
        String p = process.getPrefix() == null || process.getPrefix().isEmpty() ? "" : process.getPrefix() + ":";
        String itemId = uniqueId(doc, "_" + name + "Item");
        Element item = doc.createElementNS(BPMN_NS, p + "itemDefinition");
        item.setAttribute("id", itemId);
        item.setAttribute("structureRef", "String");
        process.getParentNode().insertBefore(item, firstProcess(process.getParentNode()));

        Element property = doc.createElementNS(BPMN_NS, p + "property");
        property.setAttribute("id", name);
        property.setAttribute("itemSubjectRef", itemId);
        property.setAttribute("name", name);
        Node anchor = null;
        for (Node c = process.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c instanceof Element e && BPMN_NS.equals(e.getNamespaceURI()) && !BEFORE_PROPERTIES.contains(e.getLocalName())) {
                anchor = c;
                break;
            }
        }
        process.insertBefore(property, anchor);
    }

    private static Node firstProcess(Node definitions) {
        for (Node c = definitions.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c instanceof Element e && BPMN_NS.equals(e.getNamespaceURI()) && "process".equals(e.getLocalName())) return c;
        }
        return null;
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
}
