"""Preserve workflow metadata while skipping explicitly accepted missing binaries."""
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET


def artifact_relative(group, artifact, version, extension):
    part = r"[A-Za-z0-9_][A-Za-z0-9_.-]*"
    if (not isinstance(group, str) or
            not all(re.fullmatch(part, p) for p in group.split(".")) or
            not isinstance(artifact, str) or not re.fullmatch(part, artifact) or
            not isinstance(version, str) or not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9_.+-]*", version) or
            extension not in (".jar", ".pom")):
        raise ValueError("Coordinate dell'artefatto non valide")
    return Path(group.replace(".", "/")) / artifact / version / (artifact + "-" + version + extension)


def available(repository, coordinates):
    base = Path(repository).resolve()
    for suffix in (".jar", ".pom"):
        f = base / artifact_relative(*coordinates, suffix)
        if not f.is_file() or f.is_symlink() or not f.resolve().is_relative_to(base):
            return False
    return True


def prepare_catalog(source, destination, repository, accepted_missing,
                    original_directory, location):
    """Never create an artifact, process or instance, or change persisted DB rows."""
    accepted = set()
    for record in accepted_missing:
        coordinates = tuple(record[k] for k in ("groupId", "artifactId", "version"))
        artifact_relative(*coordinates, ".jar")
        accepted.add(coordinates)
    tree = ET.parse(source)
    # Do not retain the source installation's controller credentials in the
    # plaintext copy of its catalog. The encrypted snapshot remains unmodified.
    for parent in list(tree.iter()):
        for child in list(parent):
            if child.tag == "controllers":
                child.clear()
            elif child.tag == "config-item":
                name = child.findtext("name") or ""
                if any(w in name.lower() for w in ("password", "token", "credential")):
                    parent.remove(child)
                elif name == "org.kie.server.location":
                    child.find("value").text = location
    # Keep the complete, sanitized catalog separately, even for skipped
    # containers. Do not silently discard metadata from the copied snapshot.
    original_directory.mkdir(parents=True, exist_ok=True, mode=0o700)
    tree.write(original_directory / Path(source).name, encoding="utf-8",
               xml_declaration=True)
    skipped = []
    for parent in list(tree.iter()):
        for child in list(parent):
            release = child.find("releaseId")
            if release is None:
                continue
            coordinates = tuple(release.findtext(k) or ""
                                for k in ("groupId", "artifactId", "version"))
            artifact_relative(*coordinates, ".jar")
            if available(repository, coordinates):
                continue
            if coordinates not in accepted:
                raise ValueError("Artefatto mancante non autorizzato: avvio rifiutato")
            parent.remove(child)
            skipped.append(dict(zip(("groupId", "artifactId", "version"), coordinates)))
    tree.write(destination, encoding="utf-8", xml_declaration=True)
    return skipped
