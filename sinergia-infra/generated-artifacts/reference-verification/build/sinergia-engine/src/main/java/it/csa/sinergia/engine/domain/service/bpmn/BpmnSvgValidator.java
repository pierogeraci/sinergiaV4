package it.csa.sinergia.engine.domain.service.bpmn;

import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import org.xml.sax.helpers.DefaultHandler;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.util.Set;

/** Verifica l'immagine archiviata e quella riletta da KIE, senza risolvere risorse XML esterne. */
public final class BpmnSvgValidator {
    private static final String NS = "http://www.w3.org/2000/svg";
    private static final Set<String> GRAPHICS = Set.of(
            "path", "rect", "circle", "ellipse", "line", "polyline", "polygon", "text", "use", "image");

    private BpmnSvgValidator() { }

    public static void requireValid(String svg) {
        if (svg == null || svg.isBlank()) {
            throw new IllegalArgumentException(
                    "Diagramma SVG assente: aprire il processo nel designer e salvare nuovamente prima di pubblicare");
        }
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            var builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new DefaultHandler());
            Element root = builder.parse(new InputSource(new StringReader(svg))).getDocumentElement();
            if (!NS.equals(root.getNamespaceURI()) || !"svg".equals(root.getLocalName())) {
                throw new IllegalArgumentException("La radice deve essere svg nel namespace SVG");
            }
            var children = root.getElementsByTagNameNS(NS, "*");
            for (int i = 0; i < children.getLength(); i++) {
                Element child = (Element) children.item(i);
                if (GRAPHICS.contains(child.getLocalName())) return;
            }
            throw new IllegalArgumentException("Il diagramma non contiene elementi grafici");
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Diagramma SVG non valido: rigenerare l'anteprima nel designer e salvare nuovamente", e);
        }
    }
}
