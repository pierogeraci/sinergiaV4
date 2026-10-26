package it.csa.sinergia.engine.domain.service.bpmn;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Generates a self-contained SVG from the BPMN-DI coordinates stored with a published version.
 * It is deliberately read-only: it never rebuilds or deploys the KJAR.
 */
public final class BpmnDiagramSvgRenderer {
    private static final String BPMN_NS = "http://www.omg.org/spec/BPMN/20100524/MODEL";
    private static final String BPMNDI_NS = "http://www.omg.org/spec/BPMN/20100524/DI";
    private static final String DC_NS = "http://www.omg.org/spec/DD/20100524/DC";
    private static final String DI_NS = "http://www.omg.org/spec/DD/20100524/DI";
    private static final double MARGIN = 20;

    public String render(String bpmn, String expectedProcessId) {
        if (bpmn == null || bpmn.isBlank() || expectedProcessId == null || expectedProcessId.isBlank()) {
            throw new IllegalArgumentException("BPMN archiviato o processId non disponibile");
        }

        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            Document document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(bpmn)));

            Map<String, Element> semanticElements = indexSemanticElements(document);
            Element diagramPlane = findDiagramPlane(document, expectedProcessId);
            List<Shape> shapes = readShapes(diagramPlane, semanticElements);
            List<Edge> edges = readEdges(diagramPlane, semanticElements);
            if (shapes.isEmpty()) {
                throw new IllegalArgumentException("Il BPMN archiviato non contiene forme BPMN-DI");
            }

            Bounds extent = calculateExtent(shapes, edges);
            return writeSvg(shapes, edges, extent);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Il diagramma BPMN archiviato non è renderizzabile", e);
        }
    }

    private static Map<String, Element> indexSemanticElements(Document document) {
        Map<String, Element> elements = new HashMap<>();
        var nodes = document.getElementsByTagNameNS(BPMN_NS, "*");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element element = (Element) nodes.item(i);
            String id = element.getAttribute("id");
            if (!id.isBlank()) elements.put(id, element);
        }
        return elements;
    }

    private static Element findDiagramPlane(Document document, String processId) {
        var diagrams = document.getElementsByTagNameNS(BPMNDI_NS, "BPMNDiagram");
        for (int i = 0; i < diagrams.getLength(); i++) {
            Element diagram = (Element) diagrams.item(i);
            var planes = diagram.getElementsByTagNameNS(BPMNDI_NS, "BPMNPlane");
            for (int j = 0; j < planes.getLength(); j++) {
                Element plane = (Element) planes.item(j);
                if (processId.equals(plane.getAttribute("bpmnElement"))) return plane;
            }
        }
        throw new IllegalArgumentException("Il BPMN archiviato non contiene il diagramma del processo richiesto");
    }

    private static List<Shape> readShapes(Element plane, Map<String, Element> semanticElements) {
        List<Shape> shapes = new ArrayList<>();
        var nodes = plane.getElementsByTagNameNS(BPMNDI_NS, "BPMNShape");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element shape = (Element) nodes.item(i);
            String elementId = shape.getAttribute("bpmnElement");
            Element semantic = semanticElements.get(elementId);
            if (semantic == null) {
                throw new IllegalArgumentException("Elemento BPMN-DI senza definizione BPMN");
            }
            Element bounds = firstDescendant(shape, DC_NS, "Bounds");
            if (bounds == null) throw new IllegalArgumentException("Forma BPMN-DI senza coordinate");
            Bounds box = new Bounds(
                    number(bounds, "x"),
                    number(bounds, "y"),
                    positiveNumber(bounds, "width"),
                    positiveNumber(bounds, "height"));
            String annotationText = "";
            if (semantic.getLocalName().equals("textAnnotation")) {
                Element text = firstDescendant(semantic, BPMN_NS, "text");
                if (text != null) annotationText = text.getTextContent().trim();
            }
            shapes.add(new Shape(elementId, semantic.getLocalName(), semantic.getAttribute("name"), box,
                    readLabelBounds(shape), annotationText));
        }
        shapes.sort(Comparator.comparingInt(shape -> isContainer(shape.type()) ? 0 : 1));
        return shapes;
    }

    private static List<Edge> readEdges(Element plane, Map<String, Element> semanticElements) {
        List<Edge> edges = new ArrayList<>();
        var nodes = plane.getElementsByTagNameNS(BPMNDI_NS, "BPMNEdge");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element edge = (Element) nodes.item(i);
            String elementId = edge.getAttribute("bpmnElement");
            Element semantic = semanticElements.get(elementId);
            if (semantic == null) {
                throw new IllegalArgumentException("Collegamento BPMN-DI senza definizione BPMN");
            }
            var waypointNodes = edge.getElementsByTagNameNS(DI_NS, "waypoint");
            List<Point> points = new ArrayList<>();
            for (int j = 0; j < waypointNodes.getLength(); j++) {
                Element waypoint = (Element) waypointNodes.item(j);
                points.add(new Point(number(waypoint, "x"), number(waypoint, "y")));
            }
            if (points.size() < 2) throw new IllegalArgumentException("Collegamento BPMN-DI senza waypoint sufficienti");
            edges.add(new Edge(elementId, semantic.getLocalName(), semantic.getAttribute("name"),
                    List.copyOf(points), readLabelBounds(edge)));
        }
        return edges;
    }

    private static Bounds readLabelBounds(Element parent) {
        Element label = firstDescendant(parent, BPMNDI_NS, "BPMNLabel");
        Element bounds = label == null ? null : firstDescendant(label, DC_NS, "Bounds");
        if (bounds == null) return null;
        return new Bounds(number(bounds, "x"), number(bounds, "y"),
                positiveNumber(bounds, "width"), positiveNumber(bounds, "height"));
    }

    private static Element firstDescendant(Element parent, String namespace, String localName) {
        var nodes = parent.getElementsByTagNameNS(namespace, localName);
        return nodes.getLength() == 0 ? null : (Element) nodes.item(0);
    }

    private static double number(Element element, String name) {
        double value = Double.parseDouble(element.getAttribute(name));
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Coordinata BPMN-DI non valida");
        return value;
    }

    private static double positiveNumber(Element element, String name) {
        double value = number(element, name);
        if (value <= 0) throw new IllegalArgumentException("Dimensione BPMN-DI non valida");
        return value;
    }

    private static Bounds calculateExtent(List<Shape> shapes, List<Edge> edges) {
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (Shape shape : shapes) {
            Bounds b = shape.bounds();
            minX = Math.min(minX, b.x());
            minY = Math.min(minY, b.y());
            maxX = Math.max(maxX, b.x() + b.width());
            maxY = Math.max(maxY, b.y() + b.height());
        }
        for (Edge edge : edges) {
            for (Point point : edge.points()) {
                minX = Math.min(minX, point.x());
                minY = Math.min(minY, point.y());
                maxX = Math.max(maxX, point.x());
                maxY = Math.max(maxY, point.y());
            }
        }
        return new Bounds(minX - MARGIN, minY - MARGIN,
                maxX - minX + 2 * MARGIN, maxY - minY + 2 * MARGIN);
    }

    private static String writeSvg(List<Shape> shapes, List<Edge> edges, Bounds extent) {
        StringBuilder svg = new StringBuilder(4096);
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" role=\"img\"")
                .append(" width=\"").append(format(extent.width())).append("\"")
                .append(" height=\"").append(format(extent.height())).append("\"")
                .append(" viewBox=\"").append(format(extent.x())).append(' ').append(format(extent.y()))
                .append(' ').append(format(extent.width())).append(' ').append(format(extent.height())).append("\">")
                .append("<defs><marker id=\"bpmn-arrow\" viewBox=\"0 0 10 10\" refX=\"9\" refY=\"5\"")
                .append(" markerWidth=\"8\" markerHeight=\"8\" orient=\"auto-start-reverse\">")
                .append("<path d=\"M 0 0 L 10 5 L 0 10 z\" fill=\"#334155\"/></marker></defs>")
                .append("<style>.bpmn-edge-line{fill:none;stroke:#334155;stroke-width:2}")
                .append(".bpmn-dashed{stroke-dasharray:6 4}.bpmn-shape{fill:#fff;stroke:#334155;stroke-width:2}")
                .append(".bpmn-container{fill:#fff;stroke:#64748b;stroke-width:1.5}")
                .append(".bpmn-label{fill:#0f172a;font:14px Arial,sans-serif}")
                .append(".bpmn-icon{fill:none;stroke:#334155;stroke-width:1.6;stroke-linecap:round;stroke-linejoin:round}")
                .append("</style>");
        for (Edge edge : edges) appendEdge(svg, edge);
        for (Shape shape : shapes) appendShape(svg, shape);
        return svg.append("</svg>").toString();
    }

    private static void appendEdge(StringBuilder svg, Edge edge) {
        svg.append("<g id=\"edge-").append(escape(edge.id())).append("\" data-element-id=\"")
                .append(escape(edge.id())).append("\" class=\"bpmn-edge bpmn-")
                .append(escape(edge.type())).append("\"><polyline class=\"bpmn-edge-line");
        if (edge.type().equals("messageFlow") || edge.type().equals("association")) {
            svg.append(" bpmn-dashed");
        }
        svg.append("\" points=\"");
        for (Point point : edge.points()) {
            svg.append(format(point.x())).append(',').append(format(point.y())).append(' ');
        }
        svg.append("\" marker-end=\"url(#bpmn-arrow)\"/>");
        if (!edge.name().isBlank()) {
            Point middle = edge.points().get(edge.points().size() / 2);
            appendLabel(svg, edge.name(), middle.x() + 5, middle.y() - 5, edge.labelBounds());
        }
        svg.append("</g>");
    }

    private static void appendShape(StringBuilder svg, Shape shape) {
        String type = shape.type();
        if (!isSupportedShape(type)) {
            throw new IllegalArgumentException("Tipo di forma BPMN non supportato: " + type);
        }
        Bounds b = shape.bounds();
        double cx = b.x() + b.width() / 2;
        double cy = b.y() + b.height() / 2;
        svg.append("<g id=\"node-").append(escape(shape.id())).append("\" data-element-id=\"")
                .append(escape(shape.id())).append("\" class=\"bpmn-node bpmn-")
                .append(escape(type)).append("\">");

        if (type.endsWith("Event")) {
            double radius = Math.min(b.width(), b.height()) / 2 - 2;
            svg.append("<circle class=\"bpmn-shape\" cx=\"").append(format(cx)).append("\" cy=\"")
                    .append(format(cy)).append("\" r=\"").append(format(radius)).append("\"/>");
            if (type.equals("endEvent")) {
                svg.append("<circle class=\"bpmn-shape\" fill=\"none\" cx=\"").append(format(cx))
                        .append("\" cy=\"").append(format(cy)).append("\" r=\"")
                        .append(format(radius - 4)).append("\"/>");
            } else if (type.equals("intermediateCatchEvent") || type.equals("intermediateThrowEvent")
                    || type.equals("boundaryEvent")) {
                svg.append("<circle class=\"bpmn-shape\" fill=\"none\" cx=\"").append(format(cx))
                        .append("\" cy=\"").append(format(cy)).append("\" r=\"")
                        .append(format(radius - 4)).append("\"/>");
            }
        } else if (type.endsWith("Gateway")) {
            svg.append("<polygon class=\"bpmn-shape\" points=\"")
                    .append(format(cx)).append(',').append(format(b.y())).append(' ')
                    .append(format(b.x() + b.width())).append(',').append(format(cy)).append(' ')
                    .append(format(cx)).append(',').append(format(b.y() + b.height())).append(' ')
                    .append(format(b.x())).append(',').append(format(cy)).append("\"/>");
            appendGatewayIcon(svg, type, cx, cy, Math.min(b.width(), b.height()) * 0.22);
        } else if (type.equals("textAnnotation")) {
            svg.append("<path class=\"bpmn-shape\" fill=\"none\" d=\"M ")
                    .append(format(b.x() + 10)).append(' ').append(format(b.y()))
                    .append(" H ").append(format(b.x())).append(" V ").append(format(b.y() + b.height()))
                    .append(" H ").append(format(b.x() + 10)).append("\"/>");
        } else {
            String shapeClass = isContainer(type) ? "bpmn-container" : "bpmn-shape";
            double radius = type.equals("participant") || type.equals("lane") ? 0 : 8;
            svg.append("<rect class=\"").append(shapeClass).append("\" x=\"").append(format(b.x()))
                    .append("\" y=\"").append(format(b.y())).append("\" width=\"").append(format(b.width()))
                    .append("\" height=\"").append(format(b.height())).append("\" rx=\"")
                    .append(format(radius)).append("\"/>");
            if (type.equals("userTask")) appendUserIcon(svg, b.x() + 14, b.y() + 13);
            if (type.equals("businessRuleTask")) appendRuleIcon(svg, b.x() + 12, b.y() + 14);
        }

        String label = shape.name();
        if (type.equals("textAnnotation") && label.isBlank()) label = shape.annotationText();
        if (!label.isBlank()) {
            double labelX = shape.labelBounds() == null ? cx : shape.labelBounds().x() + shape.labelBounds().width() / 2;
            double labelY = shape.labelBounds() == null ? cy : shape.labelBounds().y() + shape.labelBounds().height() / 2;
            if (shape.labelBounds() == null && type.endsWith("Event")) labelY = b.y() + b.height() + 16;
            appendLabel(svg, label, labelX, labelY, shape.labelBounds() == null ? b : shape.labelBounds());
        }
        svg.append("</g>");
    }

    private static void appendGatewayIcon(StringBuilder svg, String type, double cx, double cy, double r) {
        svg.append("<g class=\"bpmn-icon\">");
        if (type.equals("parallelGateway")) {
            svg.append("<path d=\"M ").append(format(cx - r)).append(' ').append(format(cy))
                    .append(" H ").append(format(cx + r)).append(" M ").append(format(cx)).append(' ')
                    .append(format(cy - r)).append(" V ").append(format(cy + r)).append("\"/>");
        } else if (type.equals("inclusiveGateway") || type.equals("eventBasedGateway")) {
            svg.append("<circle cx=\"").append(format(cx)).append("\" cy=\"").append(format(cy))
                    .append("\" r=\"").append(format(r)).append("\"/>");
        } else if (type.equals("exclusiveGateway") || type.equals("complexGateway")) {
            svg.append("<path d=\"M ").append(format(cx - r)).append(' ').append(format(cy - r))
                    .append(" L ").append(format(cx + r)).append(' ').append(format(cy + r))
                    .append(" M ").append(format(cx + r)).append(' ').append(format(cy - r))
                    .append(" L ").append(format(cx - r)).append(' ').append(format(cy + r)).append("\"/>");
        }
        svg.append("</g>");
    }

    private static void appendUserIcon(StringBuilder svg, double x, double y) {
        svg.append("<g class=\"bpmn-icon\"><circle cx=\"").append(format(x + 5)).append("\" cy=\"")
                .append(format(y + 4)).append("\" r=\"3\"/><path d=\"M ").append(format(x))
                .append(' ').append(format(y + 14)).append(" Q ").append(format(x + 5)).append(' ')
                .append(format(y + 7)).append(' ').append(format(x + 10)).append(' ').append(format(y + 14))
                .append("\"/></g>");
    }

    private static void appendRuleIcon(StringBuilder svg, double x, double y) {
        svg.append("<g class=\"bpmn-icon\"><path d=\"M ").append(format(x)).append(' ').append(format(y + 1))
                .append(" H ").append(format(x + 11)).append(" M ").append(format(x)).append(' ')
                .append(format(y + 6)).append(" H ").append(format(x + 11)).append(" M ")
                .append(format(x)).append(' ').append(format(y + 11)).append(" H ").append(format(x + 11))
                .append("\"/></g>");
    }

    private static void appendLabel(StringBuilder svg, String text, double x, double y, Bounds area) {
        List<String> lines = wrap(text, Math.max(8, (int) (area.width() / 8)));
        double lineHeight = 16;
        double firstY = y - ((lines.size() - 1) * lineHeight / 2) + 5;
        svg.append("<text class=\"bpmn-label\" text-anchor=\"middle\">");
        for (int i = 0; i < lines.size(); i++) {
            svg.append("<tspan x=\"").append(format(x)).append("\" y=\"")
                    .append(format(firstY + i * lineHeight)).append("\">")
                    .append(escape(lines.get(i))).append("</tspan>");
        }
        svg.append("</text>");
    }

    private static List<String> wrap(String text, int maxCharacters) {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.trim().split("\\s+")) {
            if (current.length() > 0 && current.length() + 1 + word.length() > maxCharacters) {
                lines.add(current.toString());
                current.setLength(0);
            }
            if (current.length() > 0) current.append(' ');
            current.append(word);
        }
        if (current.length() > 0) lines.add(current.toString());
        return lines;
    }

    private static boolean isContainer(String type) {
        return type.equals("participant") || type.equals("lane") || type.equals("subProcess")
                || type.equals("transaction");
    }

    private static boolean isSupportedShape(String type) {
        return type.endsWith("Event") || type.endsWith("Gateway") || isContainer(type)
                || type.endsWith("Task") || type.equals("callActivity") || type.equals("group")
                || type.equals("textAnnotation") || type.equals("dataObjectReference")
                || type.equals("dataStoreReference");
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }

    private static String format(double value) {
        if (value == Math.rint(value)) return Long.toString((long) value);
        return Double.toString(value);
    }

    private record Point(double x, double y) {
    }

    private record Bounds(double x, double y, double width, double height) {
    }

    private record Shape(String id, String type, String name, Bounds bounds, Bounds labelBounds, String annotationText) {
    }

    private record Edge(String id, String type, String name, List<Point> points, Bounds labelBounds) {
    }
}
