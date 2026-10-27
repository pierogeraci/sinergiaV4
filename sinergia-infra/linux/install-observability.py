#!/usr/bin/env python3
"""Centralizzazione dei log Sinergia su Rocky Linux: journal persistente, Loki, Alloy, Grafana.

Script autonomo (nessun import da altri moduli del pacchetto): si può copiare da solo
sul server. Non modifica i servizi Sinergia né SELinux; non apre porte nel firewall.

Azioni:
  install  installa o riallinea tutto (idempotente), poi esegue verify
  verify   controlla servizi, ricezione dei log, journal e dinieghi SELinux
  render   scrive le configurazioni in una directory, senza root (revisione/test)
  remove   ferma e disabilita Loki/Alloy/Grafana e toglie le configurazioni Sinergia;
           pacchetti, dati e journal persistente restano

Uso tipico sul server:
  sudo python3 install-observability.py --instance test install
  sudo python3 install-observability.py --instance test verify
"""
import argparse
import datetime
import glob
import ipaddress
import json
import os
import re
import secrets
import shutil
import socket
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

MARKER = "Generato da install-observability.py"
# Versioni provate insieme (configurazioni validate con questi binari).
VERSIONS = {"loki": "3.7.9", "alloy": "1.21.2", "grafana": "13.2.4"}
STATE_DIR = Path("/etc/sinergia/observability")
GRAFANA_ENV = STATE_DIR / "grafana-admin.env"
# install-os.sh scrive journald.conf.d/sinergia-test.conf (1G): i drop-in si applicano in
# ordine alfabetico, quindi il nome "zz-" garantisce che questi valori prevalgano.
JOURNALD_DROPIN = "/etc/systemd/journald.conf.d/zz-sinergia-observability.conf"
SERVICES = ("loki", "alloy", "grafana-server")
JAVA_SERVICES = ("log-manager|communicator|sinergia-[a-z-]+|kie|business-central")
DATASOURCE_UID = "sinergia-loki"


# ---------------------------------------------------------------- configurazioni

def loki_config(a):
    return f"""# {MARKER}: non modificare a mano, rieseguire lo script.
auth_enabled: false

server:
  http_listen_address: 127.0.0.1
  http_listen_port: {a.loki_port}
  grpc_listen_address: 127.0.0.1
  grpc_listen_port: {a.loki_grpc_port}
  log_level: warn

common:
  instance_addr: 127.0.0.1
  path_prefix: /var/lib/loki
  storage:
    filesystem:
      chunks_directory: /var/lib/loki/chunks
      rules_directory: /var/lib/loki/rules
  replication_factor: 1
  ring:
    kvstore:
      store: inmemory

schema_config:
  configs:
    - from: 2026-01-01
      store: tsdb
      object_store: filesystem
      schema: v13
      index:
        prefix: index_
        period: 24h

limits_config:
  retention_period: {a.retention_days * 24}h
  reject_old_samples: true
  reject_old_samples_max_age: 168h
  ingestion_rate_mb: 16
  ingestion_burst_size_mb: 32
  per_stream_rate_limit: 8MB
  per_stream_rate_limit_burst: 32MB
  max_line_size: 512KB
  max_line_size_truncate: true
  allow_structured_metadata: true
  volume_enabled: true
  max_query_series: 5000

compactor:
  working_directory: /var/lib/loki/compactor
  compaction_interval: 10m
  retention_enabled: true
  retention_delete_delay: 2h
  delete_request_store: filesystem

query_range:
  results_cache:
    cache:
      embedded_cache:
        enabled: true
        max_size_mb: 100

pattern_ingester:
  enabled: false

frontend:
  encoding: protobuf

analytics:
  reporting_enabled: false
"""


def alloy_process_block(instance):
    """Pipeline comune (usata anche dai test con una sorgente file al posto del journal)."""
    java = JAVA_SERVICES
    return f"""loki.process "sinergia" {{
  // Righe di unità non Sinergia: scartate (doppia protezione oltre al relabel).
  stage.match {{
    selector            = "{{instance=\\"{instance}\\", service=\\"\\"}}"
    action              = "drop"
    drop_counter_reason = "non_sinergia"
  }}

  // Java (Spring Boot 2/3) e WildFly: stack trace su più righe in un solo evento.
  stage.match {{
    selector = "{{service=~\\"{java}\\"}}"

    stage.multiline {{
      firstline     = "^(\\\\d{{4}}-\\\\d{{2}}-\\\\d{{2}}[ T]|\\\\d{{2}}:\\\\d{{2}}:\\\\d{{2}},\\\\d{{3}} )"
      max_wait_time = "3s"
      max_lines     = 500
    }}

    stage.regex {{
      expression = "^\\\\S+(?: \\\\S+)?\\\\s+(?P<level>TRACE|DEBUG|INFO|WARN|WARNING|ERROR|FATAL)\\\\s"
    }}
  }}

  stage.match {{
    selector = "{{service=\\"postgres\\"}}"

    stage.regex {{
      expression = "\\\\s(?P<level>DEBUG\\\\d?|LOG|INFO|NOTICE|WARNING|ERROR|FATAL|PANIC):\\\\s"
    }}
  }}

  stage.match {{
    selector = "{{service=\\"mongo\\"}}"

    stage.regex {{
      expression = "\\"s\\":\\"(?P<level>[A-Z])"
    }}
  }}

  // Livelli uniformi fra Java, PostgreSQL e MongoDB.
  stage.template {{
    source   = "level"
    template = "{{{{ if or (eq .Value \\"WARNING\\") (eq .Value \\"W\\") }}}}WARN{{{{ else if or (eq .Value \\"LOG\\") (eq .Value \\"NOTICE\\") (eq .Value \\"I\\") }}}}INFO{{{{ else if eq .Value \\"E\\" }}}}ERROR{{{{ else if or (eq .Value \\"PANIC\\") (eq .Value \\"F\\") }}}}FATAL{{{{ else if or (eq .Value \\"D\\") (eq .Value \\"DEBUG1\\") (eq .Value \\"DEBUG2\\") (eq .Value \\"DEBUG3\\") (eq .Value \\"DEBUG4\\") (eq .Value \\"DEBUG5\\") }}}}DEBUG{{{{ else }}}}{{{{ .Value }}}}{{{{ end }}}}"
  }}

  stage.labels {{
    values = {{ level = "" }}
  }}

  // Mascheramento di credenziali e token (vale solo per la copia in Loki).
  stage.replace {{
    expression = "(?i)(?:password|passwd|pwd|secret|token|apikey|api_key|api-key)[\\"']?\\\\s*[:=]\\\\s*[\\"']?([^\\"',;&\\\\s}}]+)"
    replace    = "***"
  }}

  stage.replace {{
    expression = "(?i)bearer\\\\s+([A-Za-z0-9._~+/=-]+)"
    replace    = "***"
  }}

  stage.replace {{
    expression = "(eyJ[A-Za-z0-9_-]+\\\\.[A-Za-z0-9_-]+\\\\.[A-Za-z0-9_-]+)"
    replace    = "***"
  }}

  forward_to = [loki.write.local.receiver]
}}
"""


def alloy_write_block(loki_port):
    return f"""loki.write "local" {{
  endpoint {{
    url = "http://127.0.0.1:{loki_port}/loki/api/v1/push"

    // Con Loki fermo i tentativi proseguono fino a circa 7 giorni: nel frattempo
    // la lettura del journal si ferma e riprende dal punto raggiunto.
    min_backoff_period  = "500ms"
    max_backoff_period  = "5m"
    max_backoff_retries = 2000
  }}
}}
"""


def alloy_config(a):
    unit = re.escape(f"sinergia-{a.instance}-")
    unit = unit.replace("\\", "\\\\")
    return f"""// {MARKER}: non modificare a mano, rieseguire lo script.
logging {{
  level  = "warn"
  format = "logfmt"
}}

loki.relabel "sinergia_journal" {{
  forward_to = []

  rule {{
    source_labels = ["__journal__systemd_unit"]
    regex         = "{unit}.+\\\\.service"
    action        = "keep"
  }}

  rule {{
    source_labels = ["__journal__systemd_unit"]
    regex         = "{unit}(.+)\\\\.service"
    target_label  = "service"
  }}

  rule {{
    source_labels = ["__journal__systemd_unit"]
    target_label  = "unit"
  }}
}}

loki.source.journal "sinergia" {{
  max_age       = "72h"
  relabel_rules = loki.relabel.sinergia_journal.rules
  labels        = {{ instance = "{a.instance}", host = constants.hostname }}
  forward_to    = [loki.process.sinergia.receiver]
}}

{alloy_process_block(a.instance)}
{alloy_write_block(a.loki_port)}"""


def journald_conf(a):
    return f"""# {MARKER}
[Journal]
Storage=persistent
SystemMaxUse={a.journal_max_use}
MaxRetentionSec={a.journal_retention}
RateLimitIntervalSec=30s
RateLimitBurst=50000
"""


def repo_file():
    return f"""# {MARKER}
[grafana]
name=Grafana Labs (Loki, Alloy, Grafana OSS)
baseurl=https://rpm.grafana.com
repo_gpgcheck=1
enabled=1
gpgcheck=1
gpgkey=https://rpm.grafana.com/gpg.key
sslverify=1
sslcacert=/etc/pki/tls/certs/ca-bundle.crt
priority=10
includepkgs=loki alloy grafana
"""


def loki_dropin():
    return f"""# {MARKER}
[Service]
Restart=always
RestartSec=5
LimitNOFILE=65536
MemoryHigh=900M
MemoryMax=1200M
CPUWeight=50
IOWeight=50
"""


def alloy_dropin():
    return f"""# {MARKER}
[Unit]
Wants=loki.service
After=loki.service

[Service]
SupplementaryGroups=systemd-journal adm
Environment=GOMEMLIMIT=400MiB
MemoryMax=600M
CPUWeight=50
IOWeight=50
"""


def grafana_dropin(a):
    return f"""# {MARKER}
[Unit]
Wants=loki.service
After=loki.service

[Service]
EnvironmentFile=-{GRAFANA_ENV}
Environment=GF_SERVER_HTTP_ADDR={a.grafana_listen_address}
Environment=GF_SERVER_HTTP_PORT={a.grafana_port}
Environment=GF_USERS_ALLOW_SIGN_UP=false
Environment=GF_AUTH_ANONYMOUS_ENABLED=false
Environment=GF_ANALYTICS_REPORTING_ENABLED=false
Environment=GF_ANALYTICS_CHECK_FOR_UPDATES=false
Environment=GF_ANALYTICS_CHECK_FOR_PLUGIN_UPDATES=false
Environment=GF_SNAPSHOTS_EXTERNAL_ENABLED=false
Environment=GF_NEWS_NEWS_FEED_ENABLED=false
MemoryMax=768M
CPUWeight=50
"""


def datasource_yaml(a):
    return f"""# {MARKER}
apiVersion: 1
datasources:
  - name: Loki Sinergia
    uid: {DATASOURCE_UID}
    type: loki
    access: proxy
    url: http://127.0.0.1:{a.loki_port}
    isDefault: true
    editable: false
    jsonData:
      maxLines: 5000
      timeout: 120
"""


def dashboards_provider_yaml():
    return f"""# {MARKER}
apiVersion: 1
providers:
  - name: sinergia
    folder: Sinergia
    type: file
    disableDeletion: true
    allowUiUpdates: false
    updateIntervalSeconds: 60
    options:
      path: /etc/grafana/dashboards/sinergia
"""


def dashboard_json(a):
    ds = {"type": "loki", "uid": DATASOURCE_UID}
    base = f'instance="{a.instance}", service=~"$service"'
    panels = [
        {
            "id": 1, "type": "timeseries", "title": "Errori e avvisi per servizio",
            "datasource": ds, "gridPos": {"h": 8, "w": 12, "x": 0, "y": 0},
            "targets": [{"refId": "A", "datasource": ds, "queryType": "range",
                         "legendFormat": "{{service}} {{level}}",
                         "expr": f'sum by (service, level) (count_over_time({{{base}, level=~"ERROR|FATAL|WARN"}} [$__interval]))'}],
            "fieldConfig": {"defaults": {"custom": {"drawStyle": "bars", "fillOpacity": 60,
                                                    "stacking": {"mode": "normal"}}}, "overrides": []},
            "options": {"legend": {"displayMode": "table", "placement": "right", "calcs": ["sum"]}},
        },
        {
            "id": 2, "type": "timeseries", "title": "Volume dei log per servizio",
            "datasource": ds, "gridPos": {"h": 8, "w": 12, "x": 12, "y": 0},
            "targets": [{"refId": "A", "datasource": ds, "queryType": "range",
                         "legendFormat": "{{service}}",
                         "expr": f'sum by (service) (count_over_time({{{base}}} [$__interval]))'}],
            "fieldConfig": {"defaults": {"custom": {"drawStyle": "bars", "fillOpacity": 60,
                                                    "stacking": {"mode": "normal"}}}, "overrides": []},
            "options": {"legend": {"displayMode": "table", "placement": "right", "calcs": ["sum"]}},
        },
        {
            "id": 3, "type": "logs", "title": "Log",
            "datasource": ds, "gridPos": {"h": 20, "w": 24, "x": 0, "y": 8},
            "targets": [{"refId": "A", "datasource": ds, "queryType": "range",
                         "expr": f'{{{base}, level=~"$level"}} |~ "(?i)$cerca"'}],
            "options": {"showTime": True, "wrapLogMessage": True, "sortOrder": "Descending",
                        "enableLogDetails": True, "dedupStrategy": "none",
                        "showLabels": False, "showCommonLabels": False},
        },
    ]
    templating = [
        {"name": "service", "label": "Servizio", "type": "query", "datasource": ds,
         "query": {"type": 1, "label": "service", "stream": f'{{instance="{a.instance}"}}',
                   "refId": "LokiVariableQueryEditor-VariableQuery"},
         "definition": f'label_values({{instance="{a.instance}"}}, service)',
         "refresh": 2, "includeAll": True, "multi": True, "allValue": ".+", "sort": 1,
         "current": {"selected": True, "text": ["All"], "value": ["$__all"]}},
        {"name": "level", "label": "Livello", "type": "custom",
         "query": "TRACE,DEBUG,INFO,WARN,ERROR,FATAL",
         "includeAll": True, "multi": True, "allValue": ".*",
         "current": {"selected": True, "text": ["All"], "value": ["$__all"]}},
        {"name": "cerca", "label": "Cerca (regex)", "type": "textbox", "query": "",
         "current": {"value": "", "text": ""}},
    ]
    return json.dumps({
        "uid": f"sinergia-log-{a.instance}", "title": f"Sinergia {a.instance} - Log",
        "tags": ["sinergia", "log"], "timezone": "browser", "editable": False,
        "schemaVersion": 39, "version": 1, "refresh": "30s",
        "time": {"from": "now-1h", "to": "now"},
        "templating": {"list": templating}, "panels": panels,
        "description": MARKER,
    }, indent=2, ensure_ascii=False) + "\n"


def update_sysconfig_alloy(text, a):
    """Imposta solo CUSTOM_ARGS e CONFIG_FILE, conservando il resto del file del pacchetto."""
    custom = f'CUSTOM_ARGS="--server.http.listen-addr=127.0.0.1:{a.alloy_port} --disable-reporting"'
    config = 'CONFIG_FILE="/etc/alloy/config.alloy"'
    for key, line in (("CUSTOM_ARGS", custom), ("CONFIG_FILE", config)):
        pattern = re.compile(rf"^{key}=.*$", re.M)
        text = pattern.sub(line, text) if pattern.search(text) else text.rstrip("\n") + "\n" + line + "\n"
    return text


def rendered(a):
    """Percorso assoluto -> (contenuto, proprietario, gruppo, modo)."""
    return {
        JOURNALD_DROPIN: (journald_conf(a), "root", "root", 0o644),
        "/etc/yum.repos.d/grafana.repo": (repo_file(), "root", "root", 0o644),
        "/etc/loki/config.yml": (loki_config(a), "root", "loki", 0o640),
        "/etc/systemd/system/loki.service.d/60-sinergia.conf": (loki_dropin(), "root", "root", 0o644),
        "/etc/alloy/config.alloy": (alloy_config(a), "root", "alloy", 0o640),
        "/etc/systemd/system/alloy.service.d/60-sinergia.conf": (alloy_dropin(), "root", "root", 0o644),
        "/etc/systemd/system/grafana-server.service.d/60-sinergia.conf":
            (grafana_dropin(a), "root", "root", 0o644),
        "/etc/grafana/provisioning/datasources/sinergia-loki.yaml":
            (datasource_yaml(a), "root", "grafana", 0o640),
        "/etc/grafana/provisioning/dashboards/sinergia.yaml":
            (dashboards_provider_yaml(), "root", "grafana", 0o640),
        f"/etc/grafana/dashboards/sinergia/sinergia-log-{a.instance}.json":
            (dashboard_json(a), "root", "grafana", 0o640),
    }


# ---------------------------------------------------------------- utilità di sistema

def log(msg):
    print(f"[{datetime.datetime.now():%H:%M:%S}] {msg}", flush=True)


def run(*args, check=True, capture=False):
    return subprocess.run([str(x) for x in args], check=check, text=True,
                          stdout=subprocess.PIPE if capture else None,
                          stderr=subprocess.STDOUT if capture else None)


def write_file(path, content, owner, group, mode, stamp):
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    if path.exists():
        current = path.read_text(errors="replace")
        if current == content:
            shutil.chown(path, owner, group)
            path.chmod(mode)
            return False
        if MARKER not in current:
            backup = path.with_name(f"{path.name}.sinergia-bak-{stamp}")
            shutil.copy2(path, backup)
            log(f"Copia di sicurezza: {backup}")
    fd, tmp = tempfile.mkstemp(dir=path.parent, prefix=f".{path.name}.")
    with os.fdopen(fd, "w") as handle:
        handle.write(content)
    shutil.chown(tmp, owner, group)
    os.chmod(tmp, mode)
    os.replace(tmp, path)
    return True


def http_get(url, timeout=5):
    with urllib.request.urlopen(url, timeout=timeout) as response:
        return response.status, response.read().decode(errors="replace")


def wait_http(url, expect, seconds):
    deadline = time.time() + seconds
    last = ""
    while time.time() < deadline:
        try:
            status, body = http_get(url)
            if status == 200 and expect in body:
                return True
            last = f"HTTP {status}: {body[:200]}"
        except (urllib.error.URLError, ConnectionError, OSError) as exc:
            last = str(exc)
        time.sleep(3)
    raise RuntimeError(f"{url} non pronto dopo {seconds}s ({last})")


def port_open(port, address="127.0.0.1"):
    with socket.socket() as probe:
        probe.settimeout(1)
        return probe.connect_ex((address, port)) == 0


def grafana_health_url(a):
    address = f"[{a.grafana_listen_address}]" if ":" in a.grafana_listen_address else a.grafana_listen_address
    return f"http://{address}:{a.grafana_port}/api/health"


def active(unit):
    return run("systemctl", "is-active", "--quiet", unit, check=False).returncode == 0


def user_exists(name):
    return run("getent", "passwd", name, check=False, capture=True).returncode == 0


def require_root():
    if os.geteuid() != 0:
        raise SystemExit("Eseguire con sudo/root sul server Rocky.")


# ---------------------------------------------------------------- azioni

def preflight(a):
    os_release = Path("/etc/os-release").read_text() if Path("/etc/os-release").exists() else ""
    if not re.search(r'^ID_LIKE=.*(rhel|fedora)|^ID="?(rocky|rhel|almalinux)', os_release, re.M):
        raise SystemExit("Sistema non riconosciuto come Rocky/RHEL: interrotto.")
    if not Path(f"/etc/sinergia/{a.instance}").is_dir():
        raise SystemExit(f"Istanza Sinergia '{a.instance}' non trovata in /etc/sinergia.")
    for port, unit in ((a.loki_port, "loki"), (a.loki_grpc_port, "loki"),
                       (a.alloy_port, "alloy"), (a.grafana_port, "grafana-server")):
        address = a.grafana_listen_address if unit == "grafana-server" else "127.0.0.1"
        if port_open(port, address) and not active(unit):
            raise SystemExit(f"Porta {port} già occupata da un altro processo (attesa per {unit}).")
    try:
        with socket.socket() as probe:
            probe.bind((a.grafana_listen_address, 0))
    except OSError as exc:
        raise SystemExit(f"Indirizzo Grafana {a.grafana_listen_address} non disponibile sul server: {exc}") from exc
    free = shutil.disk_usage("/var").free / 2**30
    if free < a.min_free_gb:
        raise SystemExit(f"Spazio libero su /var {free:.1f} GiB < {a.min_free_gb} GiB richiesti.")
    available = 0
    for line in Path("/proc/meminfo").read_text().splitlines():
        if line.startswith("MemAvailable:"):
            available = int(line.split()[1]) / 2**20
    if available < 2.5:
        log(f"ATTENZIONE: memoria disponibile {available:.1f} GiB; Loki+Alloy+Grafana "
            "sono limitati a circa 2,5 GiB complessivi.")
    selinux = run("getenforce", check=False, capture=True).stdout.strip() if shutil.which("getenforce") else "assente"
    log(f"SELinux: {selinux} (lo script non ne modifica lo stato)")


def setup_journald(a, stamp):
    path = JOURNALD_DROPIN
    content, owner, group, mode = rendered(a)[path]
    changed = write_file(path, content, owner, group, mode, stamp)
    journal = Path("/var/log/journal")
    created = not journal.is_dir()
    journal.mkdir(mode=0o2755, exist_ok=True)
    run("systemd-tmpfiles", "--create", "--prefix", "/var/log/journal")
    if shutil.which("restorecon"):
        run("restorecon", "-RF", journal)
    if changed or created:
        log("Riavvio di systemd-journald (i servizi non vengono riavviati)")
        run("systemctl", "restart", "systemd-journald")
    run("journalctl", "--flush")


def install_packages(a):
    if a.rpm_dir:
        rpms = sorted(glob.glob(str(Path(a.rpm_dir) / "*.rpm")))
        if not rpms:
            raise SystemExit(f"Nessun RPM in {a.rpm_dir}")
        run("dnf", "-y", "install", *rpms)
    else:
        names = ["loki", "alloy", "grafana"] if a.latest else [f"{n}-{v}" for n, v in VERSIONS.items()]
        run("dnf", "-y", "install", *names)
    for pkg in ("loki", "alloy", "grafana"):
        out = run("rpm", "-q", pkg, capture=True, check=False)
        if out.returncode:
            raise RuntimeError(f"Pacchetto {pkg} non installato")
        log(f"Installato: {out.stdout.strip()}")


def validate_configs():
    run("/usr/bin/loki", "-config.file=/etc/loki/config.yml", "-verify-config", "-log.level=warn")
    run("/usr/bin/alloy", "validate", "/etc/alloy/config.alloy")
    for path in ("/etc/grafana/provisioning/datasources/sinergia-loki.yaml",):
        if not Path(path).is_file():
            raise RuntimeError(f"Configurazione mancante: {path}")


def install(a):
    require_root()
    stamp = datetime.datetime.now().strftime("%Y%m%d%H%M%S")
    started = datetime.datetime.now()
    preflight(a)
    files = rendered(a)
    setup_journald(a, stamp)

    write_file("/etc/yum.repos.d/grafana.repo", *files["/etc/yum.repos.d/grafana.repo"], stamp)

    # L'RPM di Loki avvia subito il servizio con la propria configurazione (porte su tutte
    # le interfacce, dati in /tmp). Il file è "noreplace": scriverlo prima dell'installazione
    # fa partire Loki già con la configurazione locale.
    if not user_exists("loki"):
        run("useradd", "--system", "--user-group", "--home-dir", "/var/lib/loki",
            "--no-create-home", "--shell", "/sbin/nologin", "loki")
    data = Path("/var/lib/loki")
    data.mkdir(mode=0o750, exist_ok=True)
    shutil.chown(data, "loki", "loki")
    data.chmod(0o750)
    write_file("/etc/loki/config.yml", *files["/etc/loki/config.yml"], stamp)
    write_file("/etc/systemd/system/loki.service.d/60-sinergia.conf",
               *files["/etc/systemd/system/loki.service.d/60-sinergia.conf"], stamp)
    run("systemctl", "daemon-reload")

    install_packages(a)

    for path, (content, owner, group, mode) in files.items():
        if path in (JOURNALD_DROPIN, "/etc/yum.repos.d/grafana.repo"):
            continue
        write_file(path, content, owner, group, mode, stamp)
    sysconfig = Path("/etc/sysconfig/alloy")
    write_file(sysconfig, update_sysconfig_alloy(sysconfig.read_text(), a), "root", "root", 0o644, stamp)
    for directory in ("/etc/grafana/dashboards", "/etc/grafana/dashboards/sinergia"):
        shutil.chown(directory, "root", "grafana")
        Path(directory).chmod(0o755)

    STATE_DIR.mkdir(mode=0o700, parents=True, exist_ok=True)
    STATE_DIR.chmod(0o700)
    # La password iniziale vale solo alla creazione del database di Grafana: non generarne
    # una nuova se il database esiste già (sarebbe ignorata e fuorviante).
    if not GRAFANA_ENV.exists():
        if Path("/var/lib/grafana/grafana.db").exists():
            log("Grafana ha già un database: password admin invariata "
                "(per reimpostarla vedere la pagina wiki 'Centralizzazione dei log').")
        else:
            password = secrets.token_urlsafe(24)
            write_file(GRAFANA_ENV, f"# {MARKER}\nGF_SECURITY_ADMIN_USER=admin\n"
                       f"GF_SECURITY_ADMIN_PASSWORD={password}\n", "root", "root", 0o600, stamp)

    if shutil.which("restorecon"):
        run("restorecon", "-RF", "/etc/loki", "/etc/alloy", "/etc/grafana", "/etc/sysconfig",
            "/etc/systemd/system", "/etc/systemd/journald.conf.d", "/etc/yum.repos.d",
            STATE_DIR, "/var/lib/loki", "/var/lib/alloy", "/var/lib/grafana")

    validate_configs()
    run("systemctl", "daemon-reload")
    for unit in SERVICES:
        run("systemctl", "enable", unit)
    log("Avvio di Loki")
    run("systemctl", "restart", "loki")
    wait_http(f"http://127.0.0.1:{a.loki_port}/ready", "ready", 180)
    log("Avvio di Alloy")
    run("systemctl", "restart", "alloy")
    wait_http(f"http://127.0.0.1:{a.alloy_port}/-/ready", "", 90)
    log("Avvio di Grafana")
    run("systemctl", "restart", "grafana-server")
    wait_http(grafana_health_url(a), '"ok"', 180)

    state = {"installed": started.isoformat(timespec="seconds"), "instance": a.instance,
             "packages": {p: run("rpm", "-q", p, capture=True).stdout.strip()
                          for p in ("loki", "alloy", "grafana")},
             "ports": {"loki": a.loki_port, "loki_grpc": a.loki_grpc_port,
                       "alloy": a.alloy_port, "grafana": a.grafana_port},
             "retention_days": a.retention_days,
             "grafana_listen_address": a.grafana_listen_address}
    (STATE_DIR / "state.json").write_text(json.dumps(state, indent=2) + "\n")
    log("Installazione completata; attendo 20 secondi la prima ricezione dei log")
    time.sleep(20)
    return verify(a, since=started)


def effective_settings(cat_config):
    """Ultimo valore di ogni chiave nell'output di `systemd-analyze cat-config`."""
    values = {}
    for line in cat_config.splitlines():
        line = line.strip()
        if not line or line.startswith(("#", ";", "[")) or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key.strip()] = value.strip()
    return values


def loki_query(a, query):
    url = (f"http://127.0.0.1:{a.loki_port}/loki/api/v1/query?"
           + urllib.parse.urlencode({"query": query}))
    status, body = http_get(url, timeout=60)
    data = json.loads(body)
    if data.get("status") != "success":
        raise RuntimeError(f"Query Loki fallita: {body[:300]}")
    return data["data"]["result"]


def verify(a, since=None):
    require_root()
    problems, warnings = [], []
    for unit in SERVICES:
        state = run("systemctl", "is-active", unit, check=False, capture=True).stdout.strip()
        print(f"  {unit:15} {state}")
        if state != "active":
            problems.append(f"{unit} non attivo")
    for name, url, expect in (("Loki", f"http://127.0.0.1:{a.loki_port}/ready", "ready"),
                              ("Alloy", f"http://127.0.0.1:{a.alloy_port}/-/ready", ""),
                              ("Grafana", grafana_health_url(a), '"ok"')):
        try:
            status, body = http_get(url)
            ok = status == 200 and expect in body
        except (urllib.error.URLError, OSError) as exc:
            ok, body = False, str(exc)
        print(f"  {name:15} {'pronto' if ok else 'NON pronto'}")
        if not ok:
            problems.append(f"{name} non pronto ({body[:120]})")

    received = {}
    try:
        result = loki_query(a, f'sum by (service) (count_over_time({{instance="{a.instance}"}}[1h]))')
        received = {r["metric"].get("service", "?"): int(float(r["value"][1])) for r in result}
    except Exception as exc:  # noqa: BLE001 - riportato come problema
        problems.append(f"Interrogazione Loki fallita: {exc}")
    print("\n  Righe ricevute in Loki nell'ultima ora:")
    for service, count in sorted(received.items()):
        print(f"    {service:24} {count}")
    if not received:
        problems.append("Nessun log Sinergia ricevuto in Loki nell'ultima ora")
    units = run("systemctl", "list-units", "--type=service", "--state=active", "--no-legend",
                "--plain", f"sinergia-{a.instance}-*", check=False, capture=True).stdout
    running = sorted(re.findall(rf"sinergia-{re.escape(a.instance)}-(\S+)\.service", units))
    silent = [s for s in running if s not in received]
    if silent:
        warnings.append("Servizi attivi senza righe nell'ultima ora (normale se silenziosi): "
                        + ", ".join(silent))

    journal = Path("/var/log/journal")
    if not journal.is_dir() or not any(journal.rglob("*.journal")):
        problems.append("Journal non persistente: /var/log/journal vuota o assente")
    effective = effective_settings(run("systemd-analyze", "cat-config", "systemd/journald.conf",
                                       check=False, capture=True).stdout)
    print(f"\n  journald effettivo: Storage={effective.get('Storage', '?')} "
          f"SystemMaxUse={effective.get('SystemMaxUse', '?')} "
          f"MaxRetentionSec={effective.get('MaxRetentionSec', '?')}")
    if effective.get("Storage") != "persistent":
        problems.append("journald non configurato come persistente")
    for key, wanted in (("SystemMaxUse", a.journal_max_use), ("MaxRetentionSec", a.journal_retention)):
        if effective.get(key) != wanted:
            warnings.append(f"journald {key}={effective.get(key)} invece di {wanted}: "
                            "un altro file in /etc/systemd/journald.conf.d prevale")
    usage = run("journalctl", "--disk-usage", check=False, capture=True).stdout.strip()
    print(f"\n  {usage}")
    suppressed = run("journalctl", "-u", "systemd-journald", "--since", "-24h", "-o", "cat",
                     check=False, capture=True).stdout
    count = len(re.findall(r"Suppressed \d+ messages", suppressed))
    if count:
        warnings.append(f"journald ha soppresso messaggi {count} volte nelle ultime 24 ore "
                        "(log troppo verbosi: ridurre i livelli o aumentare RateLimitBurst)")
    loki_size = run("du", "-sh", "/var/lib/loki", check=False, capture=True).stdout.split("\t")[0]
    print(f"  Spazio dati Loki: {loki_size or '?'}")

    if shutil.which("ps"):
        domains = run("ps", "-eZ", check=False, capture=True).stdout
        for line in domains.splitlines():
            if re.search(r"\s(loki|alloy|grafana)$", line):
                print(f"  SELinux contesto: {line.split()[0]}  {line.split()[-1]}")
    if shutil.which("ausearch"):
        start = (since or datetime.datetime.now() - datetime.timedelta(hours=24))
        avc = run("ausearch", "-m", "AVC,USER_AVC", "-ts", start.strftime("%m/%d/%Y"),
                  start.strftime("%H:%M:%S"), "-i", check=False, capture=True).stdout
        hits = [l for l in avc.splitlines() if re.search(r"comm=(loki|alloy|grafana)", l)]
        if hits:
            problems.append(f"{len(hits)} dinieghi SELinux per loki/alloy/grafana "
                            "(vedere: ausearch -m AVC -c loki|alloy|grafana -i)")

    print()
    for w in warnings:
        print(f"AVVISO: {w}")
    for p in problems:
        print(f"PROBLEMA: {p}")
    if problems:
        return 1
    where = (f"password iniziale admin in {GRAFANA_ENV}" if GRAFANA_ENV.exists()
             else "password admin già personalizzata")
    access = (f"http://{a.grafana_listen_address}:{a.grafana_port}"
              if a.grafana_listen_address != "127.0.0.1"
              else f"http://127.0.0.1:{a.grafana_port} (tramite tunnel SSH)")
    print(f"Verifica completata. Grafana: {access}; {where}")
    return 0


def render(a):
    out = Path(a.output).resolve()
    for path, (content, _owner, _group, _mode) in rendered(a).items():
        target = out / path.lstrip("/")
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(content)
    print(f"Configurazioni scritte in {out}")
    return 0


def remove(a):
    require_root()
    stamp = datetime.datetime.now().strftime("%Y%m%d%H%M%S")
    for unit in SERVICES:
        run("systemctl", "disable", "--now", unit, check=False)
    for path in rendered(a):
        p = Path(path)
        if path == JOURNALD_DROPIN:
            continue  # il journal persistente resta: è utile anche senza Loki
        if p.exists() and MARKER in p.read_text(errors="replace"):
            p.rename(p.with_name(f"{p.name}.sinergia-removed-{stamp}"))
            log(f"Disattivato: {p}")
    run("systemctl", "daemon-reload")
    print("Servizi fermati. Pacchetti e dati restano: per eliminarli\n"
          "  sudo dnf remove loki alloy grafana\n"
          "  sudo rm -rf /var/lib/loki /var/lib/alloy /var/lib/grafana /etc/sinergia/observability")
    return 0


def parse(argv=None):
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("action", choices=("install", "verify", "render", "remove"))
    p.add_argument("--instance", default="test")
    p.add_argument("--retention-days", type=int, default=30, help="conservazione in Loki (giorni)")
    p.add_argument("--journal-max-use", default="4G", help="spazio massimo del journal")
    p.add_argument("--journal-retention", default="30d", help="conservazione del journal")
    p.add_argument("--loki-port", type=int, default=3100)
    p.add_argument("--loki-grpc-port", type=int, default=9095)
    p.add_argument("--alloy-port", type=int, default=12345)
    p.add_argument("--grafana-port", type=int, default=3000)
    p.add_argument("--grafana-listen-address", default="127.0.0.1",
                   help="IPv4 locale su cui ascolta Grafana (default 127.0.0.1)")
    p.add_argument("--min-free-gb", type=float, default=10)
    p.add_argument("--rpm-dir", help="installare da RPM locali invece che dal repository")
    p.add_argument("--latest", action="store_true", help="ultime versioni invece di quelle provate")
    p.add_argument("--output", help="directory di destinazione per render")
    a = p.parse_args(argv)
    if not re.fullmatch(r"[a-z0-9][a-z0-9-]*", a.instance):
        p.error("--instance non valido")
    if not re.fullmatch(r"\d+[KMG]", a.journal_max_use):
        p.error("--journal-max-use: usare ad esempio 4G")
    if not re.fullmatch(r"\d+(d|day|days|month|week)", a.journal_retention):
        p.error("--journal-retention: usare ad esempio 30d")
    if a.retention_days < 1:
        p.error("--retention-days deve essere almeno 1")
    try:
        parsed_address = ipaddress.IPv4Address(a.grafana_listen_address)
        if (parsed_address.is_unspecified or parsed_address.is_multicast
                or parsed_address == ipaddress.IPv4Address("255.255.255.255")):
            raise ValueError("serve un indirizzo IPv4 unicast assegnato al server")
    except ValueError as exc:
        p.error(f"--grafana-listen-address non valido: {exc}")
    if a.action == "render" and not a.output:
        p.error("render richiede --output")
    return a


def main(argv=None):
    a = parse(argv)
    try:
        return {"install": install, "verify": verify, "render": render, "remove": remove}[a.action](a)
    except subprocess.CalledProcessError as exc:
        print(f"ERRORE: comando fallito ({exc.returncode}): {' '.join(map(str, exc.cmd))}", file=sys.stderr)
        return 2
    except RuntimeError as exc:
        print(f"ERRORE: {exc}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())
