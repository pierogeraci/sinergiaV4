#!/usr/bin/env python3
"""One-shot, scoped step-4 codemod. Never reads databases or historical dumps.

Java namespaces/types move together. Quoted data-contract names are deliberately
preserved, except Java source embedded in tests and fully-qualified class names.
Service distribution names and wire contracts belong to subsequent steps.
"""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
MODULES = [
    "zoon-utils", "zoon-api", "zoon-client", "zoon-configurator", "zoon-core",
    "zoon-engine", "zoon-entity", "zoon-user-manager", "communicator", "log-manager",
]
PACKAGES = [
    ("it.hndigee.zoon.zoon_utils", "it.csa.sinergia.utils"),
    ("it.hndigee.zoonengine", "it.csa.sinergia.engine"),
    ("it.hndigee.zoonclient", "it.csa.sinergia.client"),
    ("it.hndigee.zoon", "it.csa.sinergia"),
]
JAVA_TOKEN = re.compile(
    r'""".*?"""|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|'
    r'//[^\n]*|/\*.*?\*/|\b[A-Za-z_$][A-Za-z0-9_$]*\b',
    re.S,
)


def namespace(text):
    for old, new in PACKAGES:
        text = text.replace(old, new)
    return text


def main():
    if not (ROOT / "zoon-utils").exists():
        raise SystemExit("Already applied: original zoon-utils directory is absent.")
    sources = [p for m in MODULES for p in (ROOT / m / "src").rglob("*.java")]
    types = {p.stem: p.stem.replace("Zoon", "Sinergia") for p in sources if "Zoon" in p.stem}

    def symbols(text):
        return re.sub(r"\b[A-Za-z_$][A-Za-z0-9_$]*\b", lambda m: types.get(m[0], m[0]), text)

    def java(text):
        text = namespace(text)

        def token(m):
            value = m[0]
            if value.startswith(('"', "'")):
                # Java source fixtures and reflection-qualified class names, not
                # collection names, event names or JSON field names.
                if "it.csa.sinergia." in value or ("public class " in value):
                    return symbols(value)
                return value
            if value.startswith(("//", "/*")):
                return symbols(value)
            return types.get(value, value)

        return JAVA_TOKEN.sub(token, text)

    changed = 0
    for p in sources:
        before = p.read_text()
        after = java(before)
        # Move package directories and public type filenames together.
        target = p
        for old, new in PACKAGES:
            target = Path(str(target).replace(old.replace(".", "/"), new.replace(".", "/")))
        target = target.with_name(types.get(p.stem, p.stem) + p.suffix)
        if target != p and target.exists():
            raise RuntimeError(f"Collision: {target}")
        if before != after or target != p:
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text(after)
            if target != p:
                p.unlink()
            changed += 1

    for module in MODULES:
        pom = ROOT / module / "pom.xml"
        text = namespace(pom.read_text())
        if module == "zoon-engine":
            text = text.replace("<groupId>it.hndigee</groupId>",
                                "<groupId>it.csa.sinergia.engine</groupId>")
        text = text.replace("zoon-utils", "sinergia-utils")
        pom.write_text(text)
        # Include scanning/logging/configuration FQCNs, but not SQL/JSON dumps.
        for folder in ("src/main/resources", "src/test/resources"):
            for p in (ROOT / module / folder).rglob("*"):
                if p.is_file() and p.suffix in (".yaml", ".yml", ".properties", ".xml"):
                    old = p.read_text()
                    new = namespace(old)
                    if old != new:
                        p.write_text(new)
        for p in sorted((ROOT / module / "src").rglob("*"), reverse=True):
            if p.is_dir() and not any(p.iterdir()):
                p.rmdir()

    (ROOT / "zoon-utils").rename(ROOT / "sinergia-utils")
    # Only active build references to the shared library; do not change remote
    # repository URLs, application endpoints, archived docs, or snapshots.
    scripts = [ROOT / "scripts/post-merge.sh"]
    scripts += list((ROOT / "zoon-infra").rglob("*.sh"))
    for p in scripts:
        if any(part in ("backups", "snapshot", "snapshots") for part in p.parts):
            continue
        old = p.read_text()
        new = old.replace("zoon-utils", "sinergia-utils")
        new = new.replace("it/hndigee/sinergia-utils", "it/csa/sinergia/utils/sinergia-utils")
        if old != new:
            p.write_text(new)
    old_build = ROOT / "zoon-infra/local/build-zoon-utils.sh"
    if old_build.exists():
        old_build.rename(old_build.with_name("build-sinergia-utils.sh"))
    print(f"Updated/moved {changed} Java files; renamed {len(types)} Java type names.")


if __name__ == "__main__":
    main()