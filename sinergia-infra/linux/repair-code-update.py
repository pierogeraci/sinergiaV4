#!/usr/bin/env python3
"""Repair access to fully deployed binaries and finish an interrupted update."""
import argparse
import datetime
import fcntl
import importlib.util
import json
import os
from pathlib import Path
import sys

spec = importlib.util.spec_from_file_location(
    "updater", Path(__file__).resolve().with_name("update-code.py"))
updater = importlib.util.module_from_spec(spec)
spec.loader.exec_module(updater)

READ_CHECK = """
import sys
from pathlib import Path
for value in sys.argv[1:]:
    root = Path(value)
    entries = [root, *root.rglob('*')] if root.is_dir() else [root]
    for path in entries:
        if path.is_dir():
            list(path.iterdir())
        else:
            with path.open('rb') as stream:
                stream.read(1)
"""


def code_permissions(path):
    """Keep recovery compatible with the original updater shipped to the server."""
    entries = [path, *path.rglob("*")] if path.is_dir() else [path]
    if any(entry.is_symlink() for entry in entries):
        raise ValueError("Link simbolici non ammessi nei percorsi del codice")
    for entry in entries:
        entry.chmod(0o755 if entry.is_dir() else 0o644)


def repair(args):
    if os.geteuid() != 0:
        raise ValueError("Usare sudo")
    if not args.maintenance or args.confirm_repair != args.instance:
        raise ValueError("Richiesti --maintenance e --confirm-repair NOME_ISTANZA")
    required = ("preflight", "verify", "stop", "save_state", "command",
                "checksums", "digest", "unit", "start", "FORMAT", "SERVICES", "TARGETS")
    if not all(hasattr(updater, name) for name in required):
        raise ValueError("Updater locale non compatibile: nessun servizio fermato")
    root, conf, config = updater.preflight(args.instance)
    backup = args.backup.resolve()
    if backup.parent != (root / "backups").resolve():
        raise ValueError("Richiesto backup codice originale di questa istanza")
    with (root / "backups/.code-update.lock").open("a") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        state = json.loads((backup / "state.json").read_text())
        if (state.get("format") != updater.FORMAT or state.get("instance") != args.instance
                or state.get("applied") != list(updater.TARGETS)
                or state.get("phase") not in ("installed", "failed", "repair-failed",
                                               "repairing-permissions")):
            raise ValueError("Riparazione consentita solo per codice completamente sostituito e non completato")
        selected = state.get("activeBefore")
        if not isinstance(selected, list) or not set(selected).issubset(updater.SERVICES):
            raise ValueError("Stato dei servizi originali non valido")
        updater.verify(backup / "previous")
        # No new binaries, no restore, no change to environment or runtime state.
        updater.stop(args.instance)
        state["phase"] = "repairing-permissions"
        updater.save_state(backup, state)
        try:
            for target in updater.TARGETS:
                path = root / "release" / target
                code_permissions(path)
                updater.command("chown", "-R", "root:root", path)
                updater.command("restorecon", "-RF", path)
            updater.command("runuser", "-u", config["user"], "--", "python3", "-c",
                            READ_CHECK, *[root / "release" / target for target in updater.TARGETS])
            print("Lettura di JAR e UI con l'account dei servizi: OK", flush=True)
            (backup / "installed.json").write_text(json.dumps({
                target: updater.checksums(root / "release" / target)
                if (root / "release" / target).is_dir()
                else updater.digest(root / "release" / target)
                for target in updater.TARGETS
            }, indent=2) + "\n")
            if not args.leave_stopped:
                for service in selected:
                    updater.command("systemctl", "reset-failed", updater.unit(args.instance, service))
                updater.start(args.instance, config, selected, args.timeout)
            state["phase"] = "complete"
            state["permissionRepairUtc"] = datetime.datetime.now(datetime.timezone.utc).isoformat()
            updater.save_state(backup, state)
            print("Riparazione completata; backup originale conservato.")
        except Exception:
            # Keep the known installed binaries in place; do not restore databases.
            state["phase"] = "repair-failed"
            updater.save_state(backup, state)
            updater.stop(args.instance)
            raise


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--instance", default="test")
    parser.add_argument("--backup", required=True, type=Path)
    parser.add_argument("--maintenance", action="store_true")
    parser.add_argument("--confirm-repair")
    parser.add_argument("--leave-stopped", action="store_true")
    parser.add_argument("--timeout", type=int, default=240)
    args = parser.parse_args()
    if args.timeout < 1:
        parser.error("--timeout deve essere positivo")
    repair(args)


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print("Riparazione non completata: " + str(error)
              if isinstance(error, (ValueError, RuntimeError))
              else "Riparazione non completata: " + type(error).__name__
              + " (errno=" + str(getattr(error, "errno", None)) + "). Consultare i log sul server.",
              file=sys.stderr)
        sys.exit(1)