"""Distribution contracts shared by the builder, installer and offline tests."""
from pathlib import Path
import re
import shutil
import zipfile

SQL_ENTRYPOINTS = (
    "sinergia-infra/db/postgres/install.sql",
    "sinergia-infra/local/seed-workplace-widgets.sql",
)
KEYCLOAK_PROVIDER = "WEB-INF/lib/uberfire-security-management-keycloak-7.74.1.Final.jar"
WILDFLY_PROVIDER = "WEB-INF/lib/uberfire-security-management-wildfly-7.74.1.Final.jar"


def sql_graph(root, entrypoints=SQL_ENTRYPOINTS):
    """Resolve every relative psql include, including conditional branches."""
    root = Path(root).resolve()
    visited, active = set(), set()

    def visit(relative):
        path = (root / relative).resolve()
        if not path.is_relative_to(root) or not path.is_file():
            raise ValueError(f"Missing or unsafe SQL include: {relative}")
        if path in active:
            raise ValueError(f"Cyclic SQL include: {relative}")
        if path in visited:
            return
        active.add(path)
        for line in path.read_text().splitlines():
            match = re.match(r"^\s*\\(ir|i)\s+(.+?)\s*$", line)
            if not match:
                continue
            name = match[2]
            if match[1] != "ir" or not re.fullmatch(r"[\w./-]+|\'[\w./-]+\'|\"[\w./-]+\"", name):
                raise ValueError(f"Only literal relative \\ir includes supported: {line}")
            name = name.strip("'\"")
            if Path(name).is_absolute():
                raise ValueError(f"Absolute SQL include: {line}")
            visit((path.parent / name).relative_to(root))
        active.remove(path)
        visited.add(path)

    for entry in entrypoints:
        visit(entry)
    return sorted(path.relative_to(root) for path in visited)


def copy_sql_graph(repo, destination):
    repo, destination = Path(repo), Path(destination)
    for relative in sql_graph(repo):
        target = destination / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(repo / relative, target)
    sql_graph(destination)


def validate_business_central(archive):
    with zipfile.ZipFile(archive) as war:
        names = war.namelist()
        if len(names) != len(set(names)):
            raise ValueError("Duplicate Business Central WAR entries")
        for required in (KEYCLOAK_PROVIDER, WILDFLY_PROVIDER, "WEB-INF/web.xml"):
            if required not in names:
                raise ValueError(f"Missing Business Central entry: {required}")
        descriptor = war.read("WEB-INF/web.xml")
        if b"login-config" not in descriptor or b"security-constraint" not in descriptor:
            raise ValueError("Business Central login constraints missing")


def prepare_business_central(original, destination):
    """Create a local-auth deployment copy; never mutate the vendor WAR."""
    original, destination = Path(original), Path(destination)
    if original.resolve() == destination.resolve():
        raise ValueError("Business Central original must be preserved")
    validate_business_central(original)
    with zipfile.ZipFile(original) as source, zipfile.ZipFile(destination, "w") as target:
        target.comment = source.comment
        for entry in source.infolist():
            if entry.filename != KEYCLOAK_PROVIDER:
                target.writestr(entry, source.read(entry.filename))


if __name__ == "__main__":
    import argparse
    parser = argparse.ArgumentParser()
    parser.add_argument("repo", type=Path)
    parser.add_argument("destination", type=Path)
    args = parser.parse_args()
    copy_sql_graph(args.repo, args.destination)