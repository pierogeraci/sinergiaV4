#!/usr/bin/env python3
"""Aggiornamento del KJAR dei workflow e del container su KIE Server (Rocky).

Non ferma servizi e non riavvia KIE: installa il KJAR nel repository Maven
dell'istanza e ricrea il container tramite l'API REST di KIE.

  --check      verifica l'integrita del pacchetto (nessun accesso al server)
  --preflight  mostra stato del container e istanze attive (nessuna modifica)
  --apply      installa il KJAR e ricrea il container (richiede --confirm)
  --rollback   ripristina il KJAR del backup e ricrea il container

Un container gia presente con la stessa versione viene eliminato e ricreato solo
se non ha istanze attive, oppure con --accept-active-instances. Nessuna password
viene stampata.
"""
import argparse
import base64
import datetime
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import time
import urllib.error
import urllib.request

HERE = Path(__file__).resolve().parent
sys.dont_write_bytecode = True
spec = importlib.util.spec_from_file_location("update_code", HERE / "update-code.py")
updater = importlib.util.module_from_spec(spec)
spec.loader.exec_module(updater)

FORMAT = "sinergia-rocky-kjar-v1"


def sha256(path):
    return hashlib.sha256(Path(path).read_bytes()).hexdigest()


def verify_package(package):
    updater.verify(package)
    manifest = json.loads((package / "kjar/artifacts.json").read_text())
    if manifest.get("format") != FORMAT:
        raise ValueError("Pacchetto KJAR non supportato")
    for name, expected in manifest["files"].items():
        path = package / "kjar" / name
        if not path.is_file() or sha256(path) != expected:
            raise ValueError("Artefatto KJAR mancante o alterato: " + name)
    return manifest


class Kie:
    def __init__(self, config):
        token = base64.b64encode(f"sinergia:{config['kie_password']}".encode()).decode()
        self.headers = {"Accept": "application/json", "Content-Type": "application/json",
                        "Authorization": "Basic " + token}
        self.base = f"http://127.0.0.1:{config['ports']['kie']}/kie-server/services/rest/server/"
        self.opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))

    def call(self, path, method="GET", body=None, timeout=120):
        data = None if body is None else json.dumps(body).encode()
        request = urllib.request.Request(self.base + path, data=data, method=method,
                                         headers=self.headers)
        try:
            with self.opener.open(request, timeout=timeout) as response:
                value = json.loads(response.read() or b"{}")
        except urllib.error.HTTPError as error:
            raise RuntimeError(f"KIE {method} {path.split('/')[0]}: HTTP {error.code}")
        # KIE puo rispondere 200 con type FAILURE: non e un successo.
        if isinstance(value, dict) and value.get("type") == "FAILURE":
            raise RuntimeError(f"KIE {method} {path.split('/')[0]}: operazione fallita")
        return value

    def containers(self):
        items = self.call("containers")["result"]["kie-containers"].get("kie-container")
        if not isinstance(items, list):
            raise RuntimeError("Catalogo container KIE non valido")
        return {item["container-id"]: item for item in items}

    def active_instances(self, container):
        data = self.call("queries/processes/instances?status=1&page=0&pageSize=1000")
        return sum(1 for item in data.get("process-instance", [])
                   if item.get("container-id") == container)


def repository(root, manifest):
    return root / "maven" / Path(*manifest["groupId"].split(".")) / manifest["artifactId"] / manifest["version"]


def install_files(source, destination, owner):
    destination.mkdir(parents=True, exist_ok=True)
    shutil.chown(destination, owner, owner)
    for path in source:
        shutil.copy2(path, destination / path.name)
        os.chmod(destination / path.name, 0o644)
        shutil.chown(destination / path.name, owner, owner)
    if shutil.which("restorecon"):
        subprocess.run(["restorecon", "-RF", str(destination)], check=True)


def wait_started(kie, container, release, timeout):
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        try:
            item = kie.call("containers/" + container)["result"]["kie-container"]
            current = item.get("release-id", {})
            if (item.get("status") == "STARTED"
                    and all(current.get(k) == v for k, v in release.items())
                    and not any(m.get("severity") == "ERROR" for m in item.get("messages", []))):
                return
        except RuntimeError:
            pass
        time.sleep(3)
    raise RuntimeError("Container non STARTED con la release attesa: consultare journalctl")


def recreate(kie, container, release, existing, timeout):
    if existing:
        kie.call("containers/" + container, "DELETE")
    kie.call("containers/" + container, "PUT",
             {"container-id": container, "release-id": release})
    wait_started(kie, container, release, timeout)


def execute(args):
    package = args.package.resolve()
    manifest = verify_package(package)
    container = manifest["container"]
    release = {"group-id": manifest["groupId"], "artifact-id": manifest["artifactId"],
               "version": manifest["version"]}
    if args.check:
        print(f"Integrita pacchetto KJAR: OK ({container}).")
        return
    if os.geteuid() != 0:
        raise ValueError("Usare sudo")
    root, conf, config = updater.preflight(args.instance, recovering=bool(args.rollback))
    if not updater.active(args.instance, "kie"):
        raise ValueError("KIE non attivo; nessuna modifica")
    kie = Kie(config)
    existing = container in kie.containers()
    count = kie.active_instances(container) if existing else 0
    target = repository(root, manifest)
    names = sorted(manifest["files"])
    same = all((target / n).is_file() and sha256(target / n) == manifest["files"][n]
               for n in names)
    print(f"Container {container}: " + ("presente" if existing else "assente")
          + f"; istanze attive: {count}; KJAR installato: " + ("identico" if same else "diverso/assente"))
    if args.preflight:
        print("Preflight completo: nessuna modifica.")
        return
    if args.confirm != args.instance:
        raise ValueError("Richiesto --confirm NOME_ISTANZA")
    backups = root / "backups"
    backups.mkdir(exist_ok=True)
    if args.rollback:
        files = sorted(args.rollback.glob("*.jar")) + sorted(args.rollback.glob("*.pom"))
        if not (args.rollback / "state.json").is_file():
            raise ValueError("Backup KJAR non riconosciuto")
        previous = json.loads((args.rollback / "state.json").read_text())
        if previous.get("container") != container:
            raise ValueError("Il backup appartiene a un altro container")
        if count and not args.accept_active_instances:
            raise ValueError("Istanze attive: ripetere con --accept-active-instances")
        install_files(files, target, config['user'])
        recreate(kie, container, release, existing, args.timeout)
        print("KJAR precedente ripristinato e container STARTED.")
        return
    if same and existing:
        print("KJAR gia installato: nessuna modifica.")
        return
    if existing and count and not args.accept_active_instances:
        raise ValueError(f"{count} istanze attive nel container: completarle, oppure ripetere "
                         "con --accept-active-instances")
    stamp = datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%dT%H%M%SZ")
    backup = backups / f"kjar-{stamp}"
    backup.mkdir(mode=0o700)
    for path in (target.glob("*") if target.is_dir() else []):
        if path.suffix in (".jar", ".pom"):
            shutil.copy2(path, backup / path.name)
    (backup / "state.json").write_text(json.dumps({"container": container, "version": manifest["version"],
                                                    "containerExisted": existing}, indent=2) + "\n")
    print("BACKUP_KJAR=" + str(backup))
    install_files([package / "kjar" / n for n in names], target, config["user"])
    recreate(kie, container, release, existing, args.timeout)
    kie.call(f"containers/{container}/processes/definitions/{manifest['process']}")
    print(f"Container {container} STARTED, processo {manifest['process']} presente.")
    print("Rollback: sudo python3 bin/kie-kjar-update.py --instance "
          f"{args.instance} --rollback {backup} --confirm {args.instance}")


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--package", type=Path, default=HERE.parent)
    parser.add_argument("--instance", default="test")
    modes = parser.add_mutually_exclusive_group(required=True)
    modes.add_argument("--check", action="store_true")
    modes.add_argument("--preflight", action="store_true")
    modes.add_argument("--apply", action="store_true")
    modes.add_argument("--rollback", type=Path, metavar="BACKUP_KJAR")
    parser.add_argument("--confirm")
    parser.add_argument("--accept-active-instances", action="store_true")
    parser.add_argument("--timeout", type=int, default=300)
    args = parser.parse_args()
    execute(args)


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print("Operazione non completata: " + str(error) if isinstance(error, (ValueError, RuntimeError))
              else "Operazione non completata: " + type(error).__name__, file=sys.stderr)
        sys.exit(1)
