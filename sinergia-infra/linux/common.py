"""Shared configuration for native, isolated test installations."""
import hashlib
import json
import os
from pathlib import Path
import re
import socket
import subprocess
import tarfile
import time
from urllib.parse import quote

SERVICES = {
    "log-manager": 8080, "communicator": 8099, "sinergia-user-manager": 8082,
    "sinergia-configurator": 8087, "sinergia-entity": 8084, "sinergia-client": 8083,
    "sinergia-core": 8088, "sinergia-api": 8090, "sinergia-engine": 8085,
    # Acquisizione documenti da sistemi esterni (chiavi proprie, distinte da sinergia-api).
    "sinergia-client-api": 8091,
    # Documentale: BFF dedicato e UI Documentale sulla 5000, Client standard sulla 5001.
    "sinergia-client-doc": 8086, "admin-ui": 4200, "client-ui": 5001, "client-doc-ui": 5000, "kie": 18180, "business-central": 18081,
    "postgres": 15432, "mongo": 37017,
}


# Servizi aggiunti dopo la prima distribuzione: assenti nelle istanze create prima.
OPTIONAL_SERVICES = ("sinergia-client-doc", "client-doc-ui", "sinergia-client-api")


def installed(c, service):
    """Un servizio opzionale e installato solo se esiste la sua unita systemd."""
    return service not in OPTIONAL_SERVICES or (Path("/etc/systemd/system") / unit_name(c, service)).is_file()


def port(c, service):
    """Porta del servizio; le istanze precedenti non hanno le chiavi dei servizi opzionali."""
    return c["ports"].get(service) or ports(c["offset"])[service]


def paths(name):
    if not re.fullmatch(r"[a-z][a-z0-9-]{0,19}", name):
        raise ValueError("Instance must match [a-z][a-z0-9-]{0,19}")
    return Path("/opt") / ("sinergia-" + name), Path("/etc/sinergia") / name


def ports(offset):
    if offset < 0 or offset > 20000:
        raise ValueError("Offset must be 0..20000")
    result = {key: val + offset for key, val in SERVICES.items()}
    result["kie-management"] = 19990 + offset
    result["bc-management"] = 19991 + offset
    result["bc-git"] = 19418 + offset
    result["bc-git-ssh"] = 18001 + offset
    for component, base in (("kie", 0), ("bc", 1000)):
        result[f"{component}-txn-recovery"] = 4712 + offset + base
        result[f"{component}-txn-status"] = 4713 + offset + base
        result[f"{component}-ajp"] = 8009 + offset + base
        result[f"{component}-https"] = result["kie" if component == "kie" else "business-central"] + 363
    if len(set(result.values())) != len(result):
        raise ValueError("Conflicting service ports")
    return result


def run(*args, **kwargs):
    return subprocess.run([str(a) for a in args], check=True, **kwargs)


def write(path, text, mode=0o640):
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text)
    path.chmod(mode)


def load(name):
    root, conf = paths(name)
    return root, conf, json.loads((conf / "instance.json").read_text())


def mongo_uri(c, admin=False):
    user, password = ("installer", c["mongo_admin_password"]) if admin else ("sinergia", c["mongo_password"])
    return (f"mongodb://{user}:{quote(password, safe='')}@127.0.0.1:{c['ports']['mongo']}/"
            f"{'' if admin else c['tenant']}?authSource=admin&replicaSet=sinergia&directConnection=true")


def pg(root, c, *args, capture=False, input=None):
    # Unix socket is in a private instance directory; TCP always uses SCRAM.
    cmd = ["runuser", "-u", c["user"], "--", "psql", "-X", "-v", "ON_ERROR_STOP=1",
           "-h", str(root / "data/socket"), "-p", str(c["ports"]["postgres"]),
           "-U", "postgres", "-d", "postgres", *args]
    return run(*cmd, capture_output=capture, text=True, input=input)


def unit_name(c, service):
    return f"sinergia-{c['name']}-{service}.service"


def unit(c, service, command, root):
    after = "network-online.target"
    if service not in ("postgres", "mongo"):
        after += " " + " ".join(unit_name(c, x) for x in ("postgres", "mongo"))
    return f"""[Unit]
Description=Sinergia {c['name']} - {service}
Wants=network-online.target
After={after}
StartLimitIntervalSec=0

[Service]
Type=simple
User={c['user']}
Group={c['user']}
WorkingDirectory={root}/data
EnvironmentFile=/etc/sinergia/{c['name']}/{service}.env
ExecStart={command}
Restart=always
RestartSec=10
TimeoutStopSec=90
KillMode=control-group
LimitNOFILE=65536
UMask=0027
NoNewPrivileges={"false" if service == "postgres" else "true"}
PrivateTmp=true
StandardOutput=journal
StandardError=journal
SyslogIdentifier=sinergia-{c['name']}-{service}

[Install]
WantedBy=multi-user.target
"""


def wait_port(port, timeout=180):
    until = time.monotonic() + timeout
    while time.monotonic() < until:
        try:
            with socket.create_connection(("127.0.0.1", port), timeout=2):
                return
        except OSError:
            time.sleep(2)
    raise RuntimeError(f"Service did not open port {port}; inspect journalctl")


def assert_free(values):
    for port in values:
        with socket.socket() as probe:
            try:
                probe.bind(("127.0.0.1", port))
            except OSError:
                raise RuntimeError(f"Port {port} is occupied; choose another --offset") from None


def extract(archive, dest, strip=False):
    dest = Path(dest)
    dest.mkdir(parents=True, exist_ok=True)
    with tarfile.open(archive) as tar:
        # Python's data filter rejects traversal and links outside the target.
        tar.extractall(dest, filter="data")
    if strip:
        children = list(dest.iterdir())
        if len(children) != 1 or not children[0].is_dir():
            raise ValueError("Expected one top-level directory in vendor archive")
        parent = children[0]
        for child in parent.iterdir():
            child.rename(dest / child.name)
        parent.rmdir()


def verify(directory):
    directory = Path(directory).resolve()
    entries = (directory / "SHA256SUMS").read_text().splitlines()
    if not entries:
        raise ValueError("Empty checksum manifest")
    for line in entries:
        digest, relative = line.split("  ", 1)
        f = (directory / relative).resolve()
        if not f.is_relative_to(directory) or not f.is_file():
            raise ValueError("Unsafe or missing manifest path")
        h = hashlib.sha256()
        with f.open("rb") as stream:
            for chunk in iter(lambda: stream.read(1024 * 1024), b""):
                h.update(chunk)
        if h.hexdigest() != digest:
            raise ValueError(f"Checksum mismatch: {relative}")


def require_root():
    if os.geteuid() != 0:
        raise SystemExit("Run using sudo/root on the test server")