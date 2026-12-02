#!/usr/bin/env python3
"""Build/apply a binary-only update for an existing derived Client workspace."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import re
import shutil
import tempfile
import time
import xml.etree.ElementTree as ET
import zipfile

FROZEN = ("log-manager", "communicator", "sinergia-user-manager",
          "sinergia-configurator", "sinergia-entity", "sinergia-engine",
          "sinergia-core", "sinergia-api", "sinergia-utils")
EDITABLE_JAVA = ("sinergia-client", "sinergia-client-doc", "sinergia-client-api")
FORMAT = "sinergia-client-binary-update-v1"
ADMIN_ROOT = "runtime/ui/admin/"
ADMIN_CONFIG = ADMIN_ROOT + "assets/environment/"


def admin_asset(name):
    return (name.startswith(ADMIN_ROOT) and not name.startswith(ADMIN_CONFIG)
            and PurePosixPath(name).suffix.lower() not in {".map", ".ts", ".java", ".pem", ".key"})


def digest(file):
    h = hashlib.sha256()
    with Path(file).open("rb") as stream:
        for block in iter(lambda: stream.read(1 << 20), b""):
            h.update(block)
    return h.hexdigest()


def safe(root, name):
    p = PurePosixPath(name)
    if not name or p.is_absolute() or ".." in p.parts or "\\" in name:
        raise ValueError("Percorso non valido")
    target = root.joinpath(*p.parts)
    for part in (target, *target.parents):
        if part == root:
            break
        if part.is_symlink():
            raise ValueError("Link simbolico non consentito")
    return target


def allowed(name):
    return (admin_asset(name) or name in {f"runtime/jars/{n}.jar" for n in FROZEN} or bool(re.fullmatch(
        r"runtime/maven/(?:[\w.-]+/)+sinergia-utils/[\w.-]+/sinergia-utils-[\w.-]+\.(jar|pom)", name)))


def sums(file):
    result = {}
    for line in file.read_text().splitlines():
        sha, name = line.split("  ", 1)
        if not re.fullmatch("[0-9a-f]{64}", sha) or name in result:
            raise ValueError("Inventario non valido")
        safe(file.parent, name)
        result[name] = sha
    return result


def sum_bytes(values):
    return "".join(f"{sha}  {name}\n" for name, sha in sorted(values.items())).encode()


def atomic_copy(source, target):
    target.parent.mkdir(parents=True, exist_ok=True)
    fd, tmp = tempfile.mkstemp(prefix=".binary-update-", dir=target.parent)
    os.close(fd)
    try:
        shutil.copyfile(source, tmp)
        os.chmod(tmp, target.stat().st_mode & 0o777 if target.exists() else 0o644)
        os.replace(tmp, target)
    finally:
        Path(tmp).unlink(missing_ok=True)


def apply(package, workspace, commit=False, services_stopped=False):
    package, workspace = Path(package).resolve(), Path(workspace).resolve()
    config = json.loads((workspace / "workspace.json").read_text())
    if config.get("format") != "sinergia-client-workspace-v1" or set(config.get("frozenServices", [])) != set(FROZEN):
        raise ValueError("La destinazione non è il workspace Client derivato previsto")
    manifest = json.loads((package / "update.json").read_text())
    if manifest.get("format") != FORMAT or not isinstance(manifest.get("files"), dict):
        raise ValueError("Formato aggiornamento non valido")
    files = manifest["files"]
    if not {f"runtime/jars/{n}.jar" for n in FROZEN}.issubset(files):
        raise ValueError("Aggiornamento incompleto")
    inventory = safe(workspace, "runtime/SHA256SUMS")
    original = sums(inventory)
    root_inventory = safe(workspace, "SHA256SUMS")
    outer = sums(root_inventory)
    changes = {}
    if manifest.get("adminUiIncluded") is True and ADMIN_ROOT + "index.html" not in files:
        raise ValueError("Admin UI incompleta: manca index.html")
    if any(name.startswith(ADMIN_ROOT) for name in files) and manifest.get("adminUiIncluded") is not True:
        raise ValueError("Metadati Admin UI mancanti")
    for name, metadata in files.items():
        if not allowed(name):
            raise ValueError("File fuori ambito: " + name)
        source = safe(package / "payload", name)
        target = safe(workspace, name)
        if source.stat().st_size != metadata["bytes"] or digest(source) != metadata["sha256"]:
            raise ValueError("File del pacchetto alterato: " + name)
        if name in original:
            if not target.is_file() or digest(target) != original[name]:
                raise ValueError("Componente locale modificato o mancante: " + name)
        elif target.exists():
            raise ValueError("File locale non inventariato: " + name)
        changes[name] = source
        original[name] = outer[name] = metadata["sha256"]
        if name.startswith("runtime/maven/") and safe(workspace, ".state/maven").is_dir():
            cache = ".state/maven/" + name.removeprefix("runtime/maven/")
            safe(workspace, cache)
            changes[cache] = source
    removed = []
    if manifest.get("adminUiIncluded") is True:
        for name in list(original):
            if name.startswith(ADMIN_CONFIG):
                config_file = safe(workspace, name)
                if not config_file.is_file():
                    raise ValueError("Configurazione Admin UI mancante: " + name)
                original[name] = outer[name] = digest(config_file)
                continue
            if name.startswith(ADMIN_ROOT) and not name.startswith(ADMIN_CONFIG) and name not in files:
                target = safe(workspace, name)
                if not target.is_file() or digest(target) != original[name]:
                    raise ValueError("Componente locale modificato o mancante: " + name)
                changes[name] = None
                removed.append(name)
                del original[name]
                outer.pop(name, None)
    if not commit:
        return {"checked": True, "applied": False, "files": len(changes), "removedAdminFiles": len(removed)}
    if not services_stopped:
        raise ValueError("Fermare i servizi e specificare --services-stopped")

    # Every replacement and checksum inventory is backed up, and an interrupted
    # application is rolled back. No source, configuration or database is touched.
    base = safe(workspace, ".state/binary-updates")
    base.mkdir(parents=True, exist_ok=True)
    backup = Path(tempfile.mkdtemp(prefix=datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ-"), dir=base))
    generated = backup / "new-inventories"
    generated.mkdir()
    (generated / "runtime").write_bytes(sum_bytes(original))
    outer["runtime/SHA256SUMS"] = digest(generated / "runtime")
    (generated / "outer").write_bytes(sum_bytes(outer))
    changes["runtime/SHA256SUMS"] = generated / "runtime"
    changes["SHA256SUMS"] = generated / "outer"
    existed = {}
    for name in changes:
        target = safe(workspace, name)
        existed[name] = target.exists()
        if target.exists():
            destination = backup / "original" / name
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(target, destination)
    (backup / "changed.json").write_text(json.dumps(existed, indent=2) + "\n")
    changed = []
    try:
        for name, source in changes.items():
            changed.append(name)
            if source is None:
                safe(workspace, name).unlink()
            else:
                atomic_copy(source, safe(workspace, name))
        for name, metadata in files.items():
            if digest(safe(workspace, name)) != metadata["sha256"]:
                raise ValueError("Verifica finale non riuscita")
    except BaseException:
        for name in reversed(changed):
            target = safe(workspace, name)
            if existed[name]:
                shutil.copy2(backup / "original" / name, target)
            else:
                target.unlink(missing_ok=True)
        raise
    return {"checked": True, "applied": True, "files": len(changes), "backup": str(backup),
            "removedAdminFiles": len(removed)}


def build(root, logs, output, admin_ui_dist=None):
    root, logs, output = Path(root).resolve(), Path(logs).resolve(), Path(output).resolve()
    output.mkdir(parents=True, exist_ok=False)
    stage = output / "sinergiapa-librerie"
    stage.mkdir()
    manifest = {"format": FORMAT, "createdAt": datetime.now(timezone.utc).isoformat(),
                "engineFolderScopeLimit": None, "uiFolderScopeLimitUnchanged": 50,
                "adminUiIncluded": True, "adminEnvironmentPreserved": True,
                "files": {}, "referenceFiles": {}}
    ns = {"m": "http://maven.apache.org/POM/4.0.0"}
    for module in FROZEN + EDITABLE_JAVA:
        log = logs / ("build-" + module + ".log")
        if not log.is_file() or "BUILD SUCCESS" not in log.read_text(errors="replace"):
            raise ValueError("Build non riuscito: " + module)
        pom = root / module / "pom.xml"
        xml = ET.parse(pom).getroot()
        version = xml.findtext("m:version", namespaces=ns)
        jar = root / module / "target" / f"{module}-{version}.jar"
        if not jar.is_file() or time.time() - jar.stat().st_mtime > 3600:
            raise ValueError("Build non recente: " + module)
        frozen = module in FROZEN
        name = f"runtime/jars/{module}.jar" if frozen else f"compiled-client-reference/{module}.jar"
        dest = stage / ("payload" if frozen else "reference") / name
        dest.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(jar, dest)
        manifest["files" if frozen else "referenceFiles"][name] = {
            "sha256": digest(dest), "bytes": dest.stat().st_size}
        if module == "sinergia-utils":
            group = xml.findtext("m:groupId", namespaces=ns) or xml.findtext("m:parent/m:groupId", namespaces=ns)
            location = group.replace(".", "/") + f"/{module}/{version}/"
            for src, filename in ((jar, jar.name), (pom, f"{module}-{version}.pom")):
                name = "runtime/maven/" + location + filename
                if not allowed(name):
                    raise ValueError("Coordinate Maven non previste")
                dest = stage / "payload" / name
                dest.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(src, dest)
                manifest["files"][name] = {"sha256": digest(dest), "bytes": dest.stat().st_size}
    admin = (Path(admin_ui_dist).resolve() if admin_ui_dist else
             root / "sinergia-admin-ui/dist/sinergia-admin-ui")
    admin_log = logs / "build-sinergia-admin-ui.log"
    if not admin_log.is_file() or "BUILD SUCCESS" not in admin_log.read_text(errors="replace"):
        raise ValueError("Build Admin UI non riuscito")
    if not (admin / "index.html").is_file() or time.time() - (admin / "index.html").stat().st_mtime > 3600:
        raise ValueError("Build Admin UI mancante o non recente")
    for source in sorted(admin.rglob("*")):
        if source.is_symlink():
            raise ValueError("Link simbolico nella build Admin UI")
        if not source.is_file():
            continue
        name = ADMIN_ROOT + source.relative_to(admin).as_posix()
        if not admin_asset(name):
            continue
        dest = safe(stage / "payload", name)
        dest.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source, dest)
        manifest["files"][name] = {"sha256": digest(dest), "bytes": dest.stat().st_size}
    (stage / "update.json").write_text(json.dumps(manifest, indent=2) + "\n")
    shutil.copyfile(__file__, stage / "binary_update.py")
    shutil.copyfile(root / "sinergia-wiki/aggiornamento-binari-sinergiapa.md", stage / "ISTRUZIONI.md")
    (stage / "SHA256SUMS").write_bytes(sum_bytes({
        str(p.relative_to(stage)): digest(p) for p in sorted(stage.rglob("*")) if p.is_file()}))
    archive = output / "sinergiapa-librerie.zip"
    with zipfile.ZipFile(archive, "x", zipfile.ZIP_DEFLATED, compresslevel=6) as z:
        for file in sorted(stage.rglob("*")):
            if file.is_file():
                z.write(file, str(file.relative_to(output)))
    with zipfile.ZipFile(archive) as z:
        if z.testzip() is not None:
            raise ValueError("ZIP non integro")
    sha = digest(archive)
    archive.with_name(archive.name + ".sha256").write_text(f"{sha}  {archive.name}\n")
    return {"zip": str(archive), "sha256": sha, "bytes": archive.stat().st_size,
            "frozenServices": len(FROZEN), "compiledClientBackends": len(EDITABLE_JAVA),
            "adminUiFiles": sum(n.startswith(ADMIN_ROOT) for n in manifest["files"])}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    b = sub.add_parser("build")
    b.add_argument("--root", type=Path, required=True)
    b.add_argument("--logs", type=Path, required=True)
    b.add_argument("--output", type=Path, required=True)
    b.add_argument("--admin-ui-dist", type=Path)
    a = sub.add_parser("apply")
    a.add_argument("--package", type=Path, default=Path(__file__).resolve().parent)
    a.add_argument("--workspace", type=Path, required=True)
    a.add_argument("--apply", action="store_true")
    a.add_argument("--services-stopped", action="store_true")
    args = parser.parse_args()
    result = (build(args.root, args.logs, args.output, args.admin_ui_dist) if args.command == "build" else
              apply(args.package, args.workspace, args.apply, args.services_stopped))
    print(json.dumps(result, indent=2))


if __name__ == "__main__":
    try:
        main()
    except (ValueError, OSError, KeyError) as exc:
        raise SystemExit(str(exc)) from None
