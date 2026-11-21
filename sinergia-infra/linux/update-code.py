#!/usr/bin/env python3
"""Offline binary-only update of an existing native Rocky Sinergia instance."""
import argparse
import datetime
import fcntl
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import socket
import subprocess
import sys
import time
import uuid

SERVICES = (
    "log-manager", "communicator", "sinergia-user-manager",
    "sinergia-configurator", "sinergia-entity", "sinergia-engine",
    "sinergia-core", "sinergia-client", "sinergia-client-doc", "sinergia-api", "sinergia-client-api",
    "admin-ui", "client-ui", "client-doc-ui",
)
# Aggiunti dopo la prima distribuzione: sulle istanze che non li hanno ancora (nessuna
# unita systemd) l'aggiornamento li salta; si creano con bin/install-client-doc.py e
# bin/install-client-api.py.
OPTIONAL_SERVICES = ("sinergia-client-doc", "client-doc-ui", "sinergia-client-api")
OPTIONAL_PORTS = {"sinergia-client-doc": 8086, "client-doc-ui": 5000, "sinergia-client-api": 8091}
# Client originale: i file vengono aggiornati ma i servizi non devono mai essere avviati.
# Un drop-in systemd li rende non avviabili (anche da target e al riavvio del server);
# per riabilitarli creare /etc/sinergia/NOME/ABILITA-<servizio> e riavviare l'unita.
DISABLED_SERVICES = ("sinergia-client", "client-ui")
UI_KINDS = ("admin", "client", "client-doc")
TARGETS = ("jars", "ui", "bin/serve-ui.js")
FORMAT = "sinergia-rocky-code-update-v1"


def digest(path):
    h = hashlib.sha256()
    with Path(path).open("rb") as stream:
        for block in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(block)
    return h.hexdigest()


def checksums(directory):
    files = sorted(p for p in directory.rglob("*") if p.is_file()
                   and p.relative_to(directory).as_posix() != "SHA256SUMS")
    return "".join(f"{digest(p)}  {p.relative_to(directory).as_posix()}\n" for p in files)


def verify(directory):
    directory = directory.resolve()
    if not directory.is_dir() or directory.is_symlink():
        raise ValueError("Directory pacchetto non valida")
    entries = {}
    for line in (directory / "SHA256SUMS").read_text().splitlines():
        match = re.fullmatch(r"([a-f0-9]{64})  (.+)", line)
        if not match:
            raise ValueError("Checksum non valido")
        relative = Path(match[2])
        path = directory / relative
        if (relative.is_absolute() or ".." in relative.parts
                or relative.as_posix() in entries
                or not path.resolve().is_relative_to(directory)
                or path.is_symlink() or not path.is_file()
                or digest(path) != match[1]):
            raise ValueError("File mancante, modificato o percorso non sicuro")
        entries[relative.as_posix()] = match[1]
    actual = {p.relative_to(directory).as_posix() for p in directory.rglob("*") if p.is_file()}
    if not entries or actual != set(entries) | {"SHA256SUMS"}:
        raise ValueError("File aggiuntivi o mancanti")
    if any(p.is_symlink() for p in directory.rglob("*")):
        raise ValueError("Link simbolici non ammessi nel pacchetto")


def copy(source, destination):
    destination.parent.mkdir(parents=True, exist_ok=True)
    if source.is_dir():
        shutil.copytree(source, destination)
    else:
        shutil.copy2(source, destination)


def code_permissions(path):
    """Executable release is root-owned but readable by service accounts.

    ZIP extraction under umask 077 and copytree/copystat can retain 0700
    directories. Private backup/staging parents must not dictate runtime access.
    These targets contain public UI resources and packaged code, not credentials.
    """
    entries = [path, *path.rglob("*")] if path.is_dir() else [path]
    if any(entry.is_symlink() for entry in entries):
        raise ValueError("Link simbolici non ammessi nei percorsi del codice")
    for entry in entries:
        entry.chmod(0o755 if entry.is_dir() else 0o644)


def save_state(backup, state):
    temporary = backup / "state.tmp"
    temporary.write_text(json.dumps(state, indent=2) + "\n")
    os.replace(temporary, backup / "state.json")


def paths(instance):
    if not re.fullmatch(r"[a-z][a-z0-9-]{0,19}", instance):
        raise ValueError("Nome istanza non valido")
    return Path("/opt") / ("sinergia-" + instance), Path("/etc/sinergia") / instance


def command(*args):
    # Never echo environment files or private server output into a report.
    result = subprocess.run([str(a) for a in args], capture_output=True)
    if result.returncode:
        raise RuntimeError("Comando fallito: " + str(args[0]) + "; consultare i log sul server")
    return result.stdout.decode()


def unit(instance, service):
    return f"sinergia-{instance}-{service}.service"


def installed(instance, service):
    return service not in OPTIONAL_SERVICES or (
        Path("/etc/systemd/system") / unit(instance, service)).is_file()


def service_port(config, service):
    if service in config["ports"]:
        return config["ports"][service]
    return OPTIONAL_PORTS[service] + config.get("offset", 0)


def active(instance, service):
    return subprocess.run(["systemctl", "is-active", "--quiet", unit(instance, service)],
                          stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL).returncode == 0


def preflight(instance, recovering=False):
    root, conf = paths(instance)
    if root.is_symlink() or not (conf / "READY").is_file():
        raise ValueError("Richiesta installazione nativa completata con READY")
    config = json.loads((conf / "instance.json").read_text())
    if config.get("name") != instance:
        raise ValueError("Configurazione di un'altra istanza")
    for target in TARGETS:
        path = root / "release" / target
        if not path.exists() and recovering:
            continue
        if not path.exists() or path.is_symlink():
            raise ValueError("Layout release non compatibile: " + target)
        if path.is_dir() and any(p.is_symlink() for p in path.rglob("*")):
            raise ValueError("Link nella release: aggiornamento manuale necessario")
    for kind in ("admin", "client"):
        settings = root / f"release/ui/{kind}/assets/environment/environment.json"
        if settings.is_file():
            json.loads(settings.read_text())
        elif not recovering:
            raise ValueError("Configurazione UI mancante: " + kind)
    for service in SERVICES:
        if not installed(instance, service):
            hint = "install-client-api.py" if service == "sinergia-client-api" else "install-client-doc.py"
            print(service + ": non installato su questa istanza, saltato (vedi bin/" + hint + ")")
            continue
        if not (conf / (service + ".env")).is_file():
            raise ValueError("File ambiente servizio mancante: " + service)
        execution = command("systemctl", "show", unit(instance, service),
                            "--property=ExecStart", "--value")
        expected = (root / "release/bin/serve-ui.js" if service.endswith("-ui")
                    else root / "release/jars" / (service + ".jar"))
        if str(expected) not in execution:
            raise ValueError("Unita systemd non compatibile: " + service)
    if not shutil.which("restorecon"):
        raise ValueError("restorecon richiesto per conservare le etichette SELinux")
    for version in (11, 24):
        if not (root / f"runtime/jdk{version}/bin/java").is_file():
            raise ValueError("Runtime Java installato mancante")
    return root, conf, config


def stop(instance):
    for service in reversed(SERVICES):
        if installed(instance, service):
            command("systemctl", "stop", unit(instance, service))
    if any(active(instance, service) for service in SERVICES):
        raise RuntimeError("Servizi ancora attivi; sostituzione bloccata")


def disable_services(instance):
    """Rende non avviabili i servizi esclusi; idempotente, non tocca le unita originali."""
    _, conf = paths(instance)
    changed = False
    for service in DISABLED_SERVICES:
        dropin = Path("/etc/systemd/system") / (unit(instance, service) + ".d") / "10-non-avviare.conf"
        text = ("[Unit]\n# Servizio disattivato dall'aggiornamento: non deve essere avviato.\n"
                f"ConditionPathExists={conf / ('ABILITA-' + service)}\n")
        if not dropin.is_file() or dropin.read_text() != text:
            dropin.parent.mkdir(parents=True, exist_ok=True)
            dropin.write_text(text)
            dropin.chmod(0o644)
            changed = True
    if changed:
        command("systemctl", "daemon-reload")
    for service in DISABLED_SERVICES:
        if (Path("/etc/systemd/system") / unit(instance, service)).is_file():
            command("systemctl", "stop", unit(instance, service))
    if any(active(instance, service) for service in DISABLED_SERVICES):
        raise RuntimeError("Servizi disattivati ancora attivi")


def start(instance, config, selected, timeout):
    for service in SERVICES:
        if (service not in selected or service in DISABLED_SERVICES
                or not installed(instance, service)):
            continue
        command("systemctl", "start", unit(instance, service))
        deadline = time.monotonic() + timeout
        ready = False
        while time.monotonic() < deadline:
            if active(instance, service):
                try:
                    with socket.create_connection(("127.0.0.1", service_port(config, service)), timeout=2):
                        ready = True
                        break
                except OSError:
                    pass
            time.sleep(2)
        if not ready:
            raise RuntimeError("Servizio non pronto: " + service + "; consultare journalctl")
        print(service + ": attivo, porta aperta")


def prepare_targets(source, root, work):
    """Finish all copying before stopping services."""
    for target in TARGETS:
        destination = root / "release" / target
        prepared = work / "new" / target
        copy(source / target, prepared)
        if target == "ui":
            # Preserve the exact destination runtime settings, including unknown keys.
            for kind in UI_KINDS:
                relative = Path(kind) / "assets/environment/environment.json"
                current = destination / relative
                if current.is_file():
                    shutil.copy2(current, prepared / relative)
        code_permissions(prepared)


def ensure_branding(root):
    """Loghi per installazione (chiavi LOGO_* di environment.json), fuori da release/.

    Creata vuota se manca; se esiste non si tocca, ne il contenuto ne i permessi.
    """
    branding = root / "branding"
    if branding.exists() or branding.is_symlink():
        return
    branding.mkdir()
    branding.chmod(0o755)
    command("chown", "root:root", branding)
    command("restorecon", "-F", branding)


def deploy_targets(root, work, state, backup):
    """Journal each target; an interrupted update remains recoverable from backup."""
    for target in TARGETS:
        destination = root / "release" / target
        prepared = work / "new" / target
        old = work / "old" / target
        old.parent.mkdir(parents=True, exist_ok=True)
        had_destination = destination.exists()
        if had_destination:
            os.replace(destination, old)
        try:
            os.replace(prepared, destination)
        except Exception:
            if had_destination:
                os.replace(old, destination)
            raise
        state["applied"].append(target)
        save_state(backup, state)
        command("chown", "-R", "root:root", destination)
        code_permissions(destination)
        command("restorecon", "-RF", destination)


def execute(args):
    package = args.package.resolve()
    verify(package)
    manifest = json.loads((package / "update.json").read_text())
    if manifest.get("format") != FORMAT or manifest.get("services") != list(SERVICES):
        raise ValueError("Formato aggiornamento non supportato")
    required = [f"jars/{service}.jar" for service in SERVICES if not service.endswith("-ui")]
    required += ["bin/serve-ui.js", "ui/admin/index.html", "ui/client/index.html",
                 "ui/client-doc/index.html"]
    if not all((package / path).is_file() for path in required):
        raise ValueError("Pacchetto compilato incompleto")
    if args.check:
        print("Integrita ZIP estratto: OK; nessuna modifica al server.")
        return
    if os.geteuid() != 0:
        raise ValueError("Usare sudo per il controllo del server e l'aggiornamento")
    root, conf, config = preflight(args.instance, recovering=bool(args.rollback))
    if args.preflight:
        print("Layout, unita systemd e runtime: OK; nessun servizio fermato.")
        return
    if not args.maintenance or args.confirm_update != args.instance:
        raise ValueError("Richiesti --maintenance e --confirm-update NOME_ISTANZA")
    os.umask(0o077)
    backup_root = root / "backups"
    backup_root.mkdir(exist_ok=True)
    with (backup_root / ".code-update.lock").open("a") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        previous_states = [p for p in backup_root.glob("code-update-*/state.json")
                           if json.loads(p.read_text()).get("phase") not in
                           ("complete", "rolled-back", "preparing", "preparation-failed")]
        if previous_states and not args.rollback:
            raise ValueError("Aggiornamento precedente incompleto: recuperarlo con --rollback prima di procedere")
        selected = [service for service in SERVICES if active(args.instance, service)]
        if args.rollback:
            backup = args.rollback.resolve()
            if backup.parent != backup_root.resolve() or backup.is_symlink():
                raise ValueError("Usare il backup codice originale di questa istanza")
            state = json.loads((backup / "state.json").read_text())
            if state.get("instance") != args.instance or state.get("format") != FORMAT:
                raise ValueError("Backup di un'altra istanza o formato")
            verify(backup / "previous")
            source = backup / "previous"
            if not all((source / target).exists() for target in TARGETS):
                raise ValueError("Backup codice incompleto: usare il backup originale completo")
            selected = state["activeBefore"]
        else:
            source = package
        size = sum(p.stat().st_size for tree in (source, root / "release")
                   for target in TARGETS
                   for p in ([tree / target] if (tree / target).is_file()
                             else (tree / target).rglob("*")) if p.is_file())
        if shutil.disk_usage(root).free < size * 1.2 + 100 * 1024 * 1024:
            raise ValueError("Spazio insufficiente per backup e preparazione; nessun servizio fermato")
        identifier = datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%dT%H%M%SZ") + "-" + uuid.uuid4().hex[:8]
        backup = backup_root / ("code-update-" + identifier)
        backup.mkdir()
        state = {"format": FORMAT, "instance": args.instance, "activeBefore": selected,
                 "sourceVersion": manifest["builtUtc"], "phase": "preparing", "applied": [],
                 "missingBefore": [target for target in TARGETS
                                   if not (root / "release" / target).exists()],
                 "rollbackSource": str(args.rollback) if args.rollback else None}
        save_state(backup, state)
        for target in TARGETS:
            current = root / "release" / target
            if current.exists():
                copy(current, backup / "previous" / target)
        (backup / "previous/SHA256SUMS").write_text(checksums(backup / "previous"))
        verify(backup / "previous")
        print("BACKUP_CODICE=" + str(backup), flush=True)
        work = backup / "work"
        prepare_targets(source, root, work)
        state["phase"] = "stopping"
        save_state(backup, state)
        try:
            stop(args.instance)
            state["phase"] = "installing"
            save_state(backup, state)
            deploy_targets(root, work, state, backup)
            ensure_branding(root)
            disable_services(args.instance)
            state["phase"] = "installed"
            save_state(backup, state)
            verify(backup / "previous")
            # Record installed checksums (different from package for preserved UI settings).
            (backup / "installed.json").write_text(json.dumps({
                target: checksums(root / "release" / target)
                if (root / "release" / target).is_dir()
                else digest(root / "release" / target) for target in TARGETS
            }, indent=2) + "\n")
            if not args.leave_stopped:
                start(args.instance, config,
                      list(SERVICES) if args.start_all else selected, args.timeout)
            state["phase"] = "complete"
            save_state(backup, state)
            if args.rollback:
                original = args.rollback.resolve()
                original_state = json.loads((original / "state.json").read_text())
                original_state["phase"] = "rolled-back"
                original_state["recoveredBy"] = str(backup)
                save_state(original, original_state)
            print("Aggiornamento codice completato. Database, KIE, credenziali e configurazioni conservati.")
        except Exception:
            # No restart of partial/new state and no automatic database rollback.
            for service in reversed(SERVICES):
                subprocess.run(["systemctl", "stop", unit(args.instance, service)],
                               stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            state["phase"] = "failed"
            save_state(backup, state)
            print("Aggiornamento interrotto. Servizi applicativi lasciati fermi. Backup: " + str(backup),
                  file=sys.stderr)
            raise


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--package", type=Path, default=Path(__file__).resolve().parents[1])
    parser.add_argument("--instance", default="test")
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument("--check", action="store_true")
    modes.add_argument("--preflight", action="store_true")
    parser.add_argument("--maintenance", action="store_true")
    parser.add_argument("--confirm-update")
    parser.add_argument("--rollback", type=Path)
    restart = parser.add_mutually_exclusive_group()
    restart.add_argument("--leave-stopped", action="store_true")
    restart.add_argument("--start-all", action="store_true")
    parser.add_argument("--timeout", type=int, default=240)
    args = parser.parse_args()
    if args.timeout < 1:
        parser.error("--timeout deve essere positivo")
    execute(args)


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        # Do not expose private configuration, command arguments or server output.
        print("Operazione non completata: " + str(error) if isinstance(error, (ValueError, RuntimeError))
              else "Operazione non completata: " + type(error).__name__
              + " (errno=" + str(getattr(error, "errno", None)) + "). "
              + "Consultare lo stato del backup e i log sul server.",
              file=sys.stderr)
        sys.exit(1)