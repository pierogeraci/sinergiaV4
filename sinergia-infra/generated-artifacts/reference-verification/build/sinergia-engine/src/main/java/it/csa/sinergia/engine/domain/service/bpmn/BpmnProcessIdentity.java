package it.csa.sinergia.engine.domain.service.bpmn;

import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Allinea l'identità del processo BPMN a quella scelta nell'Admin: id = chiave del processo, nome = nome
 * della versione.
 *
 * <p>L'editor crea ogni nuovo processo con id e nome {@code default}: senza questo allineamento tutte le
 * versioni pubblicate comparirebbero nel catalogo KIE (e quindi nella «Definizione» del workflow di
 * un'entità) come {@code default}. Oltre all'attributo {@code id} del processo vengono aggiornati i
 * riferimenti che puntano al vecchio id ({@code processRef} dei partecipanti, {@code bpmnElement} del
 * diagramma, {@code elementRef} dei parametri di simulazione). Il testo non viene riscritto se è già allineato.
 */
public final class BpmnProcessIdentity {

    private static final Set<String> REFERENCE_ATTRIBUTES = Set.of("processRef", "bpmnElement", "elementRef");

    private BpmnProcessIdentity() {
    }

    /**
     * @param processId la chiave del processo (già validata)
     * @param name      il nome della versione; se vuoto il nome nel BPMN resta invariato
     * @return il BPMN allineato, identico all'originale se non serve alcuna modifica o se il documento non
     * contiene esattamente un processo (in quel caso la costruzione del KJAR segnalerà l'errore)
     * @throws BpmnGatewayNormalizer.InvalidXmlException se il testo non è XML ben formato
     */
    public static String apply(String bpmn, String processId, String name) {
        if (bpmn == null || bpmn.isBlank() || processId == null || processId.isBlank()) return bpmn;
        Document doc = BpmnGatewayNormalizer.parse(bpmn);
        Element root = doc.getDocumentElement();
        List<Element> processes = new ArrayList<>();
        for (var node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && BpmnGatewayNormalizer.BPMN_NS.equals(element.getNamespaceURI())
                    && "process".equals(element.getLocalName())) {
                processes.add(element);
            }
        }
        if (processes.size() != 1) return bpmn;
        Element process = processes.get(0);
        boolean changed = false;

        String oldId = process.getAttribute("id");
        if (!processId.equals(oldId)) {
            if (!oldId.isEmpty()) replaceReferences(doc, oldId, processId);
            process.setAttribute("id", processId);
            changed = true;
        }
        String trimmedName = name == null ? "" : name.trim();
        if (!trimmedName.isEmpty() && !trimmedName.equals(process.getAttribute("name"))) {
            process.setAttribute("name", trimmedName);
            changed = true;
        }
        return changed ? BpmnGatewayNormalizer.serialize(doc) : bpmn;
    }

    private static void replaceReferences(Document doc, String oldId, String newId) {
        NodeList all = doc.getElementsByTagName("*");
        for (int i = 0; i < all.getLength(); i++) {
            NamedNodeMap attributes = all.item(i).getAttributes();
            for (int a = 0; a < attributes.getLength(); a++) {
                Attr attr = (Attr) attributes.item(a);
                String local = attr.getLocalName() != null ? attr.getLocalName() : attr.getName();
                if (REFERENCE_ATTRIBUTES.contains(local) && oldId.equals(attr.getValue())) {
                    attr.setValue(newId);
                }
            }
        }
    }
}
