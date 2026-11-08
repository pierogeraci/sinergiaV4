#!/usr/bin/env python3
"""Check real KIE deployments using current Rocky configuration, not Replit credentials."""
import argparse
import base64
import importlib.util
import json
import os
from pathlib import Path
import pwd
import shutil
import sys
import urllib.error
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
import zipfile

HERE = Path(__file__).resolve().parent
# Package verification forbids additional files, including import-created pyc.
sys.dont_write_bytecode = True
spec = importlib.util.spec_from_file_location("migration", HERE / "migrate-replit-rocky.py")
migration = importlib.util.module_from_spec(spec)
spec.loader.exec_module(migration)
RELEASE = {"group-id": "it.csa.sinergia", "artifact-id": "sinergia-workflows", "version": "1.0.0"}
CONTAINER = "sinergia-workflows_1.0.0"


def endpoint(value, expected_port):
    url = urllib.parse.urlsplit(value)
    if (url.scheme not in ("http", "https") or url.hostname not in ("localhost", "127.0.0.1", "::1")
            or url.username or url.password or url.query or url.fragment
            or url.port != expected_port):
        raise RuntimeError("Endpoint KIE Rocky inatteso: correggerlo localmente, senza usare valori Replit")
    suffix = "/kie-server/services/rest/server"
    if url.path.rstrip("/") not in ("", suffix):
        raise RuntimeError("Percorso REST KIE inatteso")
    return urllib.parse.urlunsplit((url.scheme, url.netloc, suffix, "", ""))


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def rest(url, config, body=None):
    credentials = f"{config['username']}:{config['password']}".encode()
    headers = {"Authorization": "Basic " + base64.b64encode(credentials).decode(),
               "Accept": "application/json", "Content-Type": "application/json"}
    request = urllib.request.Request(url, headers=headers,
        data=json.dumps(body).encode() if body is not None else None,
        method="PUT" if body is not None else "GET")
    try:
        with urllib.request.build_opener(NoRedirect).open(request, timeout=120) as response:
            value = json.load(response)
    except Exception:
        raise RuntimeError("Richiesta KIE fallita; dettagli e credenziali omessi") from None
    if not isinstance(value, dict) or ("type" in value and value["type"] != "SUCCESS"):
        raise RuntimeError("KIE ha restituito un fallimento semantico, anche se HTTP era positivo")
    return value


def catalog(value):
    try:
        containers = value["result"]["kie-containers"]["kie-container"]
    except (KeyError, TypeError):
        raise RuntimeError("Catalogo KIE non interpretabile") from None
    if not isinstance(containers, list):
        raise RuntimeError("Catalogo KIE non interpretabile")
    return {entry["container-id"]: entry for entry in containers}


def artifact_directory(rocky):
    return rocky.root / "maven/it/csa/sinergia/sinergia-workflows/1.0.0"


def verify_existing_artifact(rocky, requirements):
    """Read-only preflight; never equate different ZIP hashes with wrong BPMN."""
    directory = artifact_directory(rocky)
    jar = directory / "sinergia-workflows-1.0.0.jar"
    pom = directory / "sinergia-workflows-1.0.0.pom"
    if not jar.is_file() or not pom.is_file():
        raise RuntimeError("Artefatto Rocky incompleto: servono JAR e POM locali")
    if pom.stat().st_size > 2 * 1024 * 1024:
        raise RuntimeError("POM Rocky troppo grande per la verifica")
    try:
        document = ET.parse(pom).getroot()
        for field, key in (("groupId", "group-id"), ("artifactId", "artifact-id"), ("version", "version")):
            if document.findtext("{*}" + field) != RELEASE[key]:
                raise RuntimeError("Coordinate del POM Rocky diverse da quelle richieste")
        processes = set()
        with zipfile.ZipFile(jar) as archive:
            if "META-INF/kmodule.xml" not in archive.namelist():
                raise RuntimeError("Il JAR Rocky non contiene il modulo KIE")
            for entry in archive.infolist():
                if entry.filename.lower().endswith((".bpmn", ".bpmn2")):
                    if entry.file_size > 8 * 1024 * 1024:
                        raise RuntimeError("BPMN Rocky troppo grande per la verifica")
                    process_document = ET.fromstring(archive.read(entry))
                    processes.update(p.get("id") for p in process_document.findall(".//{*}process"))
        required = {r["process"] for r in requirements if r["container"] == CONTAINER}
        if not required or not required.issubset(processes):
            raise RuntimeError("Il JAR Rocky non contiene tutti i processi richiesti dal database")
    except (ET.ParseError, zipfile.BadZipFile, OSError):
        raise RuntimeError("JAR/POM Rocky non leggibile o non valido") from None


def install_artifacts(rocky, package):
    directory = artifact_directory(rocky)
    # Validate BOTH files before changing directories or installing either one.
    for extension in ("jar", "pom"):
        source = package / "artifacts" / f"sinergia-workflows-1.0.0.{extension}"
        target = directory / source.name
        if target.exists() and migration.sha(target) != migration.sha(source):
            raise RuntimeError(f"Artefatto Rocky diverso ({source.name}): non viene sovrascritto. "
                               "Per riutilizzarlo, verificare con --deploy-missing --use-existing-artifact")
    user = pwd.getpwnam(rocky.c["user"])
    for parent in [directory, *directory.parents]:
        if parent == rocky.root / "maven":
            break
        parent.mkdir(parents=True, exist_ok=True, mode=0o750)
        os.chown(parent, user.pw_uid, user.pw_gid)
    for extension in ("jar", "pom"):
        source = package / "artifacts" / f"sinergia-workflows-1.0.0.{extension}"
        target = directory / source.name
        if not target.exists():
            with target.open("xb") as stream, source.open("rb") as original:
                shutil.copyfileobj(original, stream)
            target.chmod(0o640)
            os.chown(target, user.pw_uid, user.pw_gid)


def verify_requirements(requirements, containers, definitions):
    for requirement in requirements:
        container = containers.get(requirement["container"])
        if not container or container.get("status") != "STARTED":
            state = container.get("status", "SCONOSCIUTO") if container else "ASSENTE"
            raise RuntimeError(f"Container {json.dumps(requirement['container'])}: "
                               f"stato {json.dumps(state)}, richiesto STARTED")
        if requirement["container"] == CONTAINER:
            release = container.get("resolved-release-id") or container.get("release-id")
            if release != RELEASE:
                raise RuntimeError("Il container standard punta a un artefatto diverso")
        processes = definitions(requirement["container"]).get("processes")
        if not isinstance(processes, list) or not any(
                item.get("process-id") == requirement["process"] and
                item.get("container-id") == requirement["container"] for item in processes):
            raise RuntimeError("Processo richiesto assente nelle definizioni KIE reali")


def execute(args):
    if os.geteuid() != 0:
        raise RuntimeError("Usare sudo sul server Rocky")
    package = args.package.resolve()
    migration.verify_package(package)
    rocky = migration.Rocky(args.instance, package / "bin/mongo-transfer.cjs")
    state = json.loads(migration.safe_run(
        ["node", rocky.helper], data=json.dumps({
            "action": "workflow-state", "uri": rocky.uri, "modules": str(rocky.modules),
            "tenant": rocky.c["tenant"]}).encode()))
    config = state["config"]
    if not all(isinstance(config.get(key), str) and config[key] for key in ("url", "username", "password")):
        raise RuntimeError("Configurazione KIE Rocky incompleta")
    base = endpoint(config["url"], rocky.c["ports"]["kie"])
    containers = catalog(rest(base + "/containers", config))
    if args.deploy_missing and any(
            req["container"] == CONTAINER and CONTAINER not in containers
            for req in state["requirements"]):
        if args.use_existing_artifact:
            verify_existing_artifact(rocky, state["requirements"])
            print("JAR/POM Rocky verificati e mantenuti: nessun artefatto sovrascritto.")
        else:
            install_artifacts(rocky, package)
        rest(base + "/containers/" + CONTAINER, config,
             {"container-id": CONTAINER, "release-id": RELEASE})
        containers = catalog(rest(base + "/containers", config))
    cache = {}
    def definitions(container):
        if container not in cache:
            query = urllib.parse.urlencode({"containerId": container, "pageSize": 1000})
            cache[container] = rest(base + "/queries/processes/definitions?" + query, config)
        return cache[container]
    verify_requirements(state["requirements"], containers, definitions)
    print(f"Verifica KIE: {len(state['requirements'])} coppie container/processo presenti e STARTED.")
    print("Nessuna richiesta API di avvio istanze inviata; nessun container esistente sostituito.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--package", type=Path, default=HERE.parent)
    parser.add_argument("--instance", default="test")
    parser.add_argument("--deploy-missing", action="store_true",
                        help="Install bundled KJAR and deploy ONLY if the standard container is absent")
    parser.add_argument("--use-existing-artifact", action="store_true",
                        help="With --deploy-missing, validate and reuse Rocky JAR/POM without changing them")
    args = parser.parse_args()
    if args.use_existing_artifact and not args.deploy_missing:
        parser.error("--use-existing-artifact richiede --deploy-missing")
    try:
        execute(args)
    except RuntimeError as error:
        parser.exit(1, "ERRORE: " + str(error) + "\n")
    except Exception:
        parser.exit(1, "ERRORE: verifica non completata; dettagli riservati omessi.\n")


if __name__ == "__main__":
    main()