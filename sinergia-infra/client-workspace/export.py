#!/usr/bin/env python3
"""Allow-listed export of the Client development workspace, never a Git clone.

This exporter does not initialize, restore, stop or change source databases.
Data capture is a separate explicitly authorized operation. Only encrypted
snapshots can enter a distributable workspace.
"""
import argparse
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import re
import shutil
import stat
import tempfile
import tomllib
import zipfile

ROOT = Path(__file__).resolve().parents[2]
HERE = Path(__file__).resolve().parent
EDITABLE = (
    "sinergia-client-ui-doc", "sinergia-client-doc",
    "sinergia-client-ui", "sinergia-client", "sinergia-client-api",
)
JAVA = ("sinergia-client-doc", "sinergia-client", "sinergia-client-api")
FROZEN = (
    "log-manager", "communicator", "sinergia-user-manager",
    "sinergia-configurator", "sinergia-entity", "sinergia-engine",
    "sinergia-core", "sinergia-api", "sinergia-utils",
)
SKIP_DIRS = {
    ".git", ".angular", ".idea", ".vscode", "node_modules", "target", "dist",
    "coverage", "logs", "generated-artifacts", "screenshots", "__pycache__",
}
ROOT_FILES = {
    "pom.xml", "package.json", "package-lock.json", "angular.json",
    "karma.conf.js", "proxy.conf.json", "README.md",
}
SOURCE_DIRS = {"src", "public", "scripts", "tests"}
DENIED_SUFFIXES = {".pem", ".key", ".p12", ".pfx", ".jks", ".keystore", ".dump"}
PACKAGED_NAMES = {"replit-config.toml.in": ".replit", "replit-nix.in": "replit.nix"}
catalog_spec = importlib.util.spec_from_file_location(
    "client_workflow_catalog", HERE / "template/tools/workflow_catalog.py")
catalog = importlib.util.module_from_spec(catalog_spec)
catalog_spec.loader.exec_module(catalog)


def digest(path):
    h = hashlib.sha256()
    with Path(path).open("rb") as stream:
        for block in iter(lambda: stream.read(1 << 20), b""):
            h.update(block)
    return h.hexdigest()


def allowed_source(relative):
    parts = relative.parts
    if not parts or any(p in SKIP_DIRS for p in parts):
        return False
    if any(p.startswith(".env") for p in parts):
        return False
    if relative.suffix.lower() in DENIED_SUFFIXES:
        return False
    if len(parts) == 1:
        return relative.name in ROOT_FILES or (
            relative.name.startswith("tsconfig") and relative.suffix == ".json")
    return parts[0] in SOURCE_DIRS


def copy_module(source, destination):
    if source.is_symlink() or not source.is_dir():
        raise ValueError("Modulo sorgente non valido")
    for directory, dirs, names in os.walk(source, followlinks=False):
        base = Path(directory)
        dirs[:] = [n for n in dirs if n not in SKIP_DIRS and
                   (base != source or n in SOURCE_DIRS)]
        for name in dirs + names:
            f = base / name
            if f.is_symlink():
                raise ValueError("Link simbolico nel modulo: " + source.name)
        for name in names:
            f = base / name
            relative = f.relative_to(source)
            if allowed_source(relative):
                target = destination / relative
                target.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(f, target)


def prepare_tooling(stage):
    tools = stage / "tools"
    tools.mkdir(exist_ok=True)
    serve = (ROOT / "sinergia-infra/scripts/serve-ui.js").read_text()
    serve = serve.replace("path.resolve(__dirname, '../..')", "path.resolve(__dirname, '..')")
    serve = serve.replace("'sinergia-admin-ui/dist/sinergia-admin-ui'", "'runtime/ui/admin'")
    (tools / "serve-ui.js").write_text(serve)
    persistence = (ROOT / "sinergia-infra/scripts/replit_kie_persistence.py").read_text()
    persistence = persistence.replace(".parents[2]", ".parents[1]")
    persistence = persistence.replace('"sinergia-infra/linux/cache"', '"runtime/cache"')
    persistence = persistence.replace('ROOT / "sinergia-infra"', 'ROOT / "runtime"')
    persistence = persistence.replace(
        'PG_HOST, PG_PORT = "127.0.0.1", "55433"',
        'PG_HOST, PG_PORT = "127.0.0.1", os.environ.get("SINERGIA_WORKSPACE_PG_PORT", "55433")')
    persistence = persistence.replace(
        'MONGO_URL = "mongodb://127.0.0.1:27029/?directConnection=true&serverSelectionTimeoutMS=5000"',
        'MONGO_URL = "mongodb://127.0.0.1:" + os.environ.get("SINERGIA_WORKSPACE_MONGO_PORT", "27029")'
        ' + "/?directConnection=true&serverSelectionTimeoutMS=5000"')
    (tools / "replit_kie_persistence.py").write_text(persistence)
    cache = ROOT / "sinergia-infra/linux/cache"
    vendor = stage / "runtime/vendor"
    vendor.mkdir()
    shutil.copyfile(cache / "runtime-lock.json", vendor / "runtime-lock.json")
    # Include only the public, pinned distribution files, never the private
    # contents of the source runtime cache. Initial setup needs no large download.
    for name, metadata in json.loads((vendor / "runtime-lock.json").read_text()).items():
        if name not in {"jdk11.tar.gz", "jdk24.tar.gz", "wildfly.tar.gz",
                        "kie-server.war", "business-central.war"}:
            raise ValueError("Runtime pubblico non riconosciuto")
        source = cache / name
        if digest(source) != metadata["sha256"]:
            raise ValueError("Runtime pubblico non corrispondente al checksum")
        shutil.copyfile(source, vendor / name)
    shutil.copyfile(ROOT / "sinergia-infra/linux/download-runtime.py", tools / "download-runtime.py")
    npm = stage / "runtime/vendor-npm"
    npm.mkdir()
    for f in (cache / "vendor-npm").glob("*.tgz"):
        shutil.copyfile(f, npm / f.name)
    for module in ("sinergia-client-ui-doc", "sinergia-client-ui"):
        for name in ("package.json", "package-lock.json"):
            f = stage / module / name
            text = f.read_text()
            text = re.sub(r"file:(?:/home/runner/workspace/)?sinergia-infra/linux/cache/vendor-npm/",
                          "file:../runtime/vendor-npm/", text)
            # Some npm lockfiles resolve their relative tarball path without file:.
            text = text.replace("../sinergia-infra/linux/cache/vendor-npm/", "../runtime/vendor-npm/")
            f.write_text(text)
        f = stage / module / "src/assets/environment/environment.json"
        data = json.loads(f.read_text())
        data["AUTH_MODE"] = "local"
        data["BASE_PATH_BE"] = "/sinergia-client-doc" if module.endswith("-doc") else "/sinergia-client"
        f.write_text(json.dumps(data, indent=2) + "\n")
    branding = ROOT / "branding"
    if branding.is_dir():
        for f in branding.rglob("*"):
            if f.is_symlink():
                raise ValueError("Link simbolico nel branding")
            if f.is_file() and f.suffix.lower() in {
                    ".svg", ".png", ".jpg", ".jpeg", ".webp", ".ico"}:
                target = stage / "branding" / f.relative_to(branding)
                target.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(f, target)
    # Only binary dependencies/POMs: no settings.xml, source JARs or Git history.
    source_repo = Path.home() / ".m2/repository"
    for f in source_repo.rglob("*"):
        if not f.is_file() or f.is_symlink():
            continue
        if f.suffix not in {".jar", ".pom", ".xml"}:
            continue
        if f.name.endswith(("-sources.jar", "-javadoc.jar")):
            continue
        target = stage / "runtime/maven" / f.relative_to(source_repo)
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(f, target)
    modules = ROOT / "sinergia-infra/node_modules"
    if not (modules / "mongodb").is_dir():
        raise ValueError("Driver MongoDB locale assente")
    shutil.copytree(modules, stage / "runtime/node_modules", symlinks=True,
                    ignore=shutil.ignore_patterns(".bin", "test", "tests", "*.map"))
    # The two editable UIs ship with an initial build too; subsequent builds
    # compile only their own source trees.
    for module in ("sinergia-client-ui-doc", "sinergia-client-ui"):
        shutil.copytree(ROOT / module / "dist", stage / module / "dist",
                        symlinks=True, ignore=shutil.ignore_patterns("_downloads"))
        for f in (stage / module / "dist").rglob("environment.json"):
            data = json.loads(f.read_text())
            data["AUTH_MODE"] = "local"
            data["BASE_PATH_BE"] = "/sinergia-client-doc" if module.endswith("-doc") else "/sinergia-client"
            f.write_text(json.dumps(data, indent=2) + "\n")


def archive_path(name):
    path = Path(name)
    if path.is_absolute() or ".." in path.parts or "\\" in name:
        raise ValueError("Percorso ZIP non sicuro")
    return path


def copy_runtime(archive, destination):
    """Use an already verified full binary release, not service source trees."""
    prefix = "sinergia-rocky-aggiornamento/"
    with zipfile.ZipFile(archive) as bundle:
        sums = bundle.read(prefix + "SHA256SUMS").decode().splitlines()
        expected = {}
        for line in sums:
            match = re.fullmatch(r"([0-9a-f]{64})  (.+)", line)
            if not match:
                raise ValueError("Manifest release non valido")
            archive_path(match[2])
            expected[match[2]] = match[1]
        actual = {n[len(prefix):] for n in bundle.namelist()
                  if n.startswith(prefix) and not n.endswith("/")}
        if actual != set(expected) | {"SHA256SUMS"}:
            raise ValueError("Inventario release non valido")
        for name in sorted(expected):
            relative = archive_path(name)
            wanted = ((len(relative.parts) == 2 and relative.parts[0] == "jars"
                       and relative.stem in FROZEN + JAVA)
                      or name.startswith("ui/admin/")
                      or name.startswith("kjar/")
                      or name.startswith("kie/"))
            if relative.suffix in {".map", ".ts", ".java"}:
                wanted = False
            if not wanted:
                continue
            target = destination / "runtime" / relative
            target.parent.mkdir(parents=True, exist_ok=True)
            with bundle.open(prefix + name) as stream, target.open("xb") as sink:
                h = hashlib.sha256()
                while block := stream.read(1 << 20):
                    sink.write(block)
                    h.update(block)
            if h.hexdigest() != expected[name]:
                raise ValueError("Checksum release non corrispondente: " + name)
    for name in FROZEN + JAVA:
        if not (destination / "runtime/jars" / (name + ".jar")).is_file():
            raise ValueError("JAR mancante: " + name)
    if not (destination / "runtime/ui/admin/index.html").is_file():
        raise ValueError("Admin UI compilata mancante")


def validate_tree(directory):
    for f in directory.rglob("*"):
        relative = f.relative_to(directory)
        if f.is_symlink():
            raise ValueError("Link simbolico nell'export")
        if ".git" in relative.parts:
            raise ValueError("Storico Git incluso per errore")
        if f.is_file() and f.suffix == ".java" and relative.parts[0] not in EDITABLE:
            raise ValueError("Sorgente Java fuori ambito: " + str(relative))
        if f.is_file() and f.suffix.lower() in DENIED_SUFFIXES:
            raise ValueError("Materiale privato incluso per errore")
    for module in EDITABLE:
        if not (directory / module / "src").is_dir():
            raise ValueError("Sorgente richiesto assente: " + module)


def supplement_maven(stage, repository):
    """Add original binary artifacts from a backup; never overwrite current ones."""
    count = 0
    if repository is None:
        return count
    if repository.is_symlink() or not repository.is_dir():
        raise ValueError("Repository aggiuntivo non valido")
    for f in repository.rglob("*"):
        if f.suffix not in (".jar", ".pom") or f.name.endswith(("-sources.jar", "-javadoc.jar")):
            continue
        if f.is_symlink() or not f.is_file():
            raise ValueError("Artefatto originale non valido")
        relative = f.relative_to(repository)
        if len(relative.parts) < 4:
            raise ValueError("Percorso Maven originale non valido")
        group = ".".join(relative.parts[:-3])
        artifact, version = relative.parts[-3:-1]
        if relative != catalog.artifact_relative(group, artifact, version, f.suffix):
            raise ValueError("Nome Maven originale non corrispondente")
        target = stage / "runtime/maven" / relative
        if not target.exists():
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(f, target)
            count += 1
    return count


def export(args):
    provenance_file = args.snapshot.parent / "runtime-artifacts.json"
    if not provenance_file.is_file():
        raise ValueError("Inventario degli artefatti dello snapshot mancante")
    provenance = json.loads(provenance_file.read_text())
    if (provenance.get("snapshotSha256") != digest(args.snapshot)
            or provenance.get("format") != "sinergia-runtime-artifacts-v1"):
        raise ValueError("Inventario non corrispondente allo snapshot")
    accept_missing = getattr(args, "accept_missing_workflows", False)
    extra_maven = getattr(args, "extra_maven", None)
    if ((not provenance.get("complete") or provenance.get("missing")) and
            not accept_missing and extra_maven is None):
        raise ValueError("Runtime dello snapshot incompleto: recuperare gli artefatti KIE originali")
    if args.output.exists():
        raise ValueError("Scegliere una nuova directory di output")
    args.output.mkdir(parents=True)
    stage = args.output / "sinergia-client-workspace"
    stage.mkdir()
    for module in EDITABLE:
        copy_module(ROOT / module, stage / module)
    copy_runtime(args.release, stage)
    scaffold = HERE / "template"
    if not scaffold.is_dir():
        raise ValueError("Template workspace assente")
    shutil.copytree(scaffold, stage, dirs_exist_ok=True,
                    ignore=shutil.ignore_patterns("__pycache__", "*.pyc"))
    project_config = tomllib.loads((stage / "replit-config.toml.in").read_text())
    if project_config["workflows"]["workflow"][0]["tasks"][0]["waitForPort"] != 5000:
        raise ValueError("Configurazione della preview non valida")
    shutil.copyfile(HERE / "transfer.cjs", stage / "tools/transfer.cjs")
    prepare_tooling(stage)
    added = supplement_maven(stage, extra_maven)
    unavailable = {}
    for record in provenance.get("missing", []):
        gav = tuple(record[k] for k in ("groupId", "artifactId", "version"))
        catalog.artifact_relative(*gav, record["extension"])
        if not catalog.available(stage / "runtime/maven", gav):
            unavailable[gav] = dict(zip(("groupId", "artifactId", "version"), gav))
    missing = [unavailable[k] for k in sorted(unavailable)]
    if missing and not accept_missing:
        raise ValueError("Pacchetti workflow mancanti: serve una decisione esplicita")
    workflow_inventory = {
        "mode": "preserve-available", "rebuildMissing": False,
        "acceptedUnavailable": missing, "addedOriginalFiles": added,
        "sourceSnapshotWasIncomplete": not provenance.get("complete", False),
    }
    (stage / "runtime/workflow-artifacts.json").write_text(
        json.dumps(workflow_inventory, indent=2) + "\n")
    (stage / "WORKFLOW-NON-DISPONIBILI.md").write_text(
        "# Workflow non disponibili nella copia\n\n"
        "Decisione esplicita: non ricostruire i pacchetti mancanti.\n\n"
        "Tutti i dati e il catalogo originale restano nello snapshot cifrato. "
        "L'importazione conserva anche il catalogo sanificato completo in "
        "`.state/original-catalogs/`. Solo i container con JAR e POM disponibili "
        "saranno inclusi nel catalogo di avvio, senza creare processi né istanze.\n\n"
        + "".join("- `" + ":".join(k) + "`\n" for k in sorted(unavailable)))
    guide = ROOT / "sinergia-wiki/progetto-client-separato-replit.md"
    shutil.copyfile(guide, stage / "README.md")
    shutil.copyfile(guide.with_suffix(".html"), stage / "README.html")
    if args.snapshot:
        # The clear-text snapshot never enters the project export.
        with args.snapshot.open("rb") as stream:
            if stream.read(8) != b"SINWSP01":
                raise ValueError("È ammesso soltanto uno snapshot cifrato autenticato")
        target = stage / ".transfer/snapshot.enc"
        target.parent.mkdir()
        shutil.copyfile(args.snapshot, target)
    else:
        raise ValueError("Snapshot cifrato richiesto per la copia dei dati concordata")
    manifest = {
        "format": "sinergia-client-workspace-v1",
        "editableModules": list(EDITABLE), "frozenServices": list(FROZEN),
        "sourceHistoryIncluded": False, "sourceEnvironmentFilesIncluded": False,
        "technicalCredentials": "regenerated-on-import",
        "data": {"file": ".transfer/snapshot.enc",
                 "sha256": digest(stage / ".transfer/snapshot.enc"),
                 "encryption": "AES-256-GCM/scrypt",
                 "restorePolicy": "explicit-once-empty-independent-databases-only"},
        "releaseSha256": digest(args.release),
        "workflowArtifacts": workflow_inventory,
    }
    development = tomllib.loads((ROOT / ".replit").read_text()).get(
        "userenv", {}).get("development", {})
    # Technical actor references are part of the copied workflow contract, not
    # credentials. Do not copy the rest of the original environment.
    manifest["workflowRuleTask"] = {
        key: development[key]
        for key in ("WORKFLOW_RULE_TASK_PROFILE_ID", "WORKFLOW_RULE_TASK_USER_ID")
        if development.get(key)
    }
    frozen = stage / "runtime/SHA256SUMS"
    frozen.write_text("".join(
        digest(f) + "  " + str(f.relative_to(stage)) + "\n"
        for f in sorted((stage / "runtime").rglob("*")) if f.is_file()))
    (stage / "workspace.json").write_text(json.dumps(manifest, indent=2) + "\n")
    validate_tree(stage)
    sums = stage / "SHA256SUMS"
    sums.write_text("".join(
        digest(f) + "  " + PACKAGED_NAMES.get(str(f.relative_to(stage)), str(f.relative_to(stage))) + "\n"
        for f in sorted(stage.rglob("*")) if f.is_file()))
    archive = args.output / "sinergia-client-workspace.zip"
    with zipfile.ZipFile(archive, "x", zipfile.ZIP_DEFLATED, compresslevel=6) as bundle:
        for f in sorted(stage.rglob("*")):
            if f.is_file():
                name = str(f.relative_to(stage))
                info = zipfile.ZipInfo.from_file(f, PACKAGED_NAMES.get(name, name))
                info.compress_type = (zipfile.ZIP_STORED if f.suffix.lower() in
                                      {".gz", ".tgz", ".enc", ".war"} else zipfile.ZIP_DEFLATED)
                info.external_attr = (stat.S_IFREG | 0o644) << 16
                with bundle.open(info, "w") as sink, f.open("rb") as stream:
                    shutil.copyfileobj(stream, sink, 1 << 20)
    with zipfile.ZipFile(archive) as bundle:
        if bundle.testzip() is not None:
            raise ValueError("Archivio esportato corrotto")
    (args.output / (archive.name + ".sha256")).write_text(
        digest(archive) + "  " + archive.name + "\n")
    return archive


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--release", required=True, type=Path)
    parser.add_argument("--snapshot", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--extra-maven", type=Path)
    parser.add_argument("--accept-missing-workflows", action="store_true")
    args = parser.parse_args()
    try:
        print(export(args))
    except Exception as exc:
        print("Export non completato: " + str(exc))
        raise SystemExit(1)
