"""Step 8: rename live KIE sources, never snapshots or packaged legacy binaries."""
from pathlib import Path
root = Path(__file__).resolve().parents[1]
replacements = {
    "it.hndigee.zoon": "it.csa.sinergia",
    "it\\hndigee\\zoon": "it\\csa\\sinergia",
    "zoon-workflows": "sinergia-workflows",
    "zoon.ApprovalProcess": "sinergia.ApprovalProcess",
    "_zoon-approval-defs": "_sinergia-approval-defs",
    "zoon-kjar": "sinergia-kjar",
    "build-zoon-kjar": "build-sinergia-kjar",
    "Zoon Workflows": "Sinergia Workflows",
}
for folder in ("zoon-infra/kie", "zoon-infra/local", "zoon-infra/local-windows",
               "zoon-infra/scripts", "zoon-infra/infrastructure", "zoon-engine/src/test"):
    for p in (root / folder).rglob("*"):
        if any(s in p.parts for s in ("target", "builds", "data-snapshot", "node_modules")):
            continue
        if not p.is_file() or p.suffix not in (".xml", ".bpmn2", ".sh", ".bat", ".java", ".md"):
            continue
        text = before = p.read_text()
        for old, new in replacements.items():
            text = text.replace(old, new)
        if text != before:
            p.write_text(text)
for old, new in (("zoon-infra/kie/zoon-kjar", "zoon-infra/kie/sinergia-kjar"),
                 ("zoon-infra/local/build-zoon-kjar.sh", "zoon-infra/local/build-sinergia-kjar.sh")):
    if (root / old).exists():
        (root / old).rename(root / new)