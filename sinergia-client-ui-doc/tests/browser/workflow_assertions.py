"""Assertions shared by the real-browser test and fast negative controls."""
import base64
from xml.etree import ElementTree as ET


def image_svg(url):
    assert url.startswith("data:image/svg+xml;base64,"), "Popup did not load an SVG image"
    return base64.b64decode(url.split(",", 1)[1], validate=True).decode("utf-8")


def assert_diagram(svg, expected, previous=(), completed=False):
    """Accept both native KIE overlays and Sinergia's archived SVG decoration."""
    root = ET.fromstring(svg)
    assert root.tag == "{http://www.w3.org/2000/svg}svg"
    assert len(list(root.iter())) > 5, "Empty diagram"
    groups = list(root.iter("{http://www.w3.org/2000/svg}g"))
    # Stunner/KIE uses blue borders for active nodes, grey backgrounds for visited nodes.
    # A group id alone is NOT a highlight: every static node already has one.
    marked, visited = set(), set()
    for group in groups:
        identity = (group.get("bpmn2nodeid") or group.get("data-element-id") or group.get("id", ""))
        if group.get("data-sinergia-state") in ("active", "completed"):
            assert "sinergia-current-node" in group.get("class", "")
            marked.add(identity)
        for shape in group:
            sid = shape.get("id", "")
            if "shapeType=BORDER" in sid and (
                    shape.get("stroke", "").lower() == "#1e90ff"
                    or shape.get("fill", "").lower() == "#1e90ff"):
                marked.add(sid.split("?", 1)[0])
            if "shapeType=BACKGROUND" in sid and shape.get("fill", "").lower() == "#c0c0c0":
                visited.add(sid.split("?", 1)[0])
    decorated = any(g.get("data-sinergia-state") for g in groups)
    if completed and not decorated:
        assert not marked, "Completed instance still has an active node"
        assert expected in visited, "Reached End is not marked as completed"
        assert not {n for n in previous if n.startswith("_end")} & visited, "Wrong End was reached"
        return sorted(visited)
    assert marked == {expected}, f"Current node {expected} not exclusively highlighted (found {sorted(marked)})"
    assert not set(previous) & marked, "A previous/other-branch node is still highlighted"
    if decorated:
        matching = [g for g in groups if expected in (
            g.get("bpmn2nodeid"), g.get("data-element-id"), g.get("id"))]
        assert any(g.get("data-sinergia-state") == ("completed" if completed else "active")
                   for g in matching), "Wrong workflow state on highlighted node"
    return sorted(marked)
