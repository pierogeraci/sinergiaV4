#!/usr/bin/env python3
"""Step 5: explicit wire-contract map, shared by backend and UI producers."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
FIELDS = """zoonEntityModelId zoonEntity zoonDocs zoonDoc zoonNote zoonAttachment
zoonTag zoonFolder zoonType zoonJobs zoonFileAsset zoonAssetVersion zoonParentId
zoonAncestors zoonGeneralSearch zoonTagSearch zoonAssetSearch zoonParentSearch
zoonSDK hasEmbeddedZoonDocContent""".split()
COLLECTIONS = """ZoonEngine ZoonEntityModel ZoonEntityHierarchy
ZoonApplicationRoleModel ZoonApplicationRoleHierarchy""".split()
BACKENDS = ["sinergia-utils", "zoon-api", "zoon-client", "zoon-configurator",
            "zoon-core", "zoon-engine", "zoon-entity", "zoon-user-manager",
            "communicator", "log-manager"]


def transform(text):
    for old in sorted(FIELDS, key=len, reverse=True):
        new = old.replace("zoon", "sinergia").replace("Zoon", "Sinergia")
        text = text.replace(old, new)
        text = text.replace(old[0].upper() + old[1:], new[0].upper() + new[1:])
    for old in sorted(COLLECTIONS, key=len, reverse=True):
        text = text.replace(old, old.replace("Zoon", "Sinergia"))
    text = re.sub(r'Zoon(\w*?(?:Created|Updated|Deleted))\b', r'Sinergia\1', text)
    text = text.replace("ZOON_SDK", "SINERGIA_SDK")
    text = text.replace("api/zoon", "api/sinergia")
    text = text.replace("zoon-system", "sinergia-system")
    text = text.replace("/zoon-structured-property", "/sinergia-structured-property")
    text = text.replace('"/zoon"', '"/sinergia"')
    text = text.replace("zoonengine.", "sinergia.engine.")
    text = text.replace("zoonengine:", "sinergia.engine:")
    text = text.replace('"zoonengine"', '"sinergia.engine"')
    # Match context paths, not physical paths such as /zoon-client/src.
    text = re.sub(r'/zoon-(api|client|core|entity|configurator|user-manager|engine)(?=/|[\"\'\s}]|$)',
                  r'/sinergia-\1', text)
    # Relative module/template paths are physical files, not HTTP endpoints.
    text = re.sub(r"""(['"])(\.[^'"\n]*)\1""",
                  lambda m: m[1] + re.sub(
                      r'/sinergia-(api|client|core|entity|configurator|user-manager|engine)(?=/)',
                      r'/zoon-\1', m[2]) + m[1], text)
    return text


def files():
    for module in BACKENDS + ["zoon-admin-ui", "zoon-client-ui"]:
        yield from (ROOT / module / "src").rglob("*")
    for ui in ("zoon-admin-ui", "zoon-client-ui"):
        yield from (ROOT / ui).glob("proxy*.json")


if __name__ == "__main__":
    count = 0
    for p in files():
        if p.name == "BackendWireContractTest.java":
            continue  # Negative assertions intentionally retain the old keys.
        if not p.is_file() or p.suffix not in (".java", ".ts", ".html", ".json", ".yml", ".yaml", ".properties"):
            continue
        if any(x in ("business-process", "node_modules", "target") for x in p.parts):
            continue
        before = p.read_text()
        after = transform(before)
        if after != before:
            p.write_text(after)
            count += 1
    print(f"Updated {count} source/configuration files.")