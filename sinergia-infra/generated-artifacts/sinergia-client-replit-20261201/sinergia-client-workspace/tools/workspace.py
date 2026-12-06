#!/usr/bin/env python3
"""Run the isolated Client workspace. Never connects to a remote database."""
import argparse
import atexit
import hashlib
import json
import os
from pathlib import Path
import secrets
import shutil
import signal
import socket
import subprocess
import sys
import tarfile
import time

ROOT = Path(__file__).resolve().parents[1]
STATE = ROOT / ".state"
CACHE = ROOT / "runtime/cache"
DATA = STATE / "databases"
PG_PORT = int(os.environ.get("SINERGIA_WORKSPACE_PG_PORT", "55433"))
MONGO_PORT = int(os.environ.get("SINERGIA_WORKSPACE_MONGO_PORT", "27029"))
PG = ["-h", "127.0.0.1", "-p", str(PG_PORT), "-U", "postgres", "--no-password"]
JAVA_MODULES = ("sinergia-client-doc", "sinergia-client", "sinergia-client-api")
UI_MODULES = ("sinergia-client-ui-doc", "sinergia-client-ui")
PORTS = {
    "log-manager": 8080, "communicator": 8099, "sinergia-user-manager": 8082,
    "sinergia-configurator": 8087, "sinergia-entity": 8084, "sinergia-core": 8088,
    "sinergia-api": 8090, "sinergia-engine": 8085, "sinergia-client-doc": 8086,
    "sinergia-client": 8083, "sinergia-client-api": 8091,
}
CHILDREN = []
LOGS = []


def digest(file):
    h = hashlib.sha256()
    with Path(file).open("rb") as f:
        for b in iter(lambda: f.read(1 << 20), b""):
            h.update(b)
    return h.hexdigest()


def run(command, **kwargs):
    """Errors go to a private log, never echo environment or database content."""
    kwargs.setdefault("cwd", ROOT)
    directory = STATE / "logs"
    directory.mkdir(parents=True, exist_ok=True, mode=0o700)
    logfile = directory / "operations.log"
    with logfile.open("ab") as log:
        os.chmod(logfile, 0o600)
        kwargs.setdefault("stdout", log)
        kwargs.setdefault("stderr", log)
        return subprocess.run([str(x) for x in command], check=True, **kwargs)


def verify_sums(file, base):
    expected = set()
    for line in file.read_text().splitlines():
        h, relative = line.split("  ", 1)
        p = Path(relative)
        if (len(h) != 64 or any(c not in "0123456789abcdef" for c in h)
                or p.is_absolute() or ".." in p.parts or relative in expected):
            raise ValueError("Manifest checksum non valido")
        f = base / p
        if f.is_symlink() or not f.is_file() or not f.resolve().is_relative_to(base.resolve()):
            raise ValueError("Percorso file non valido")
        if digest(f) != h:
            raise ValueError("File modificato o incompleto: " + relative)
        expected.add(relative)
    if not expected:
        raise ValueError("Manifest checksum vuoto")
    return expected


def verify():
    config = json.loads((ROOT / "workspace.json").read_text())
    if config["format"] != "sinergia-client-workspace-v1":
        raise ValueError("Formato workspace non valido")
    verify_sums(ROOT / "runtime/SHA256SUMS", ROOT)
    if any((ROOT / module / "src").exists() for module in config["frozenServices"]):
        raise ValueError("Sorgenti di un servizio congelato presenti")
    if (ROOT / ".git/objects/info/alternates").exists():
        raise ValueError("Repository Git collegato a sorgenti esterni")
    encrypted = ROOT / config["data"]["file"]
    if digest(encrypted) != config["data"]["sha256"]:
        raise ValueError("Snapshot cifrato incompleto")
    return config


def is_open(port):
    with socket.socket() as s:
        s.settimeout(0.2)
        return s.connect_ex(("127.0.0.1", port)) == 0


def wait_port(port, process, seconds=120):
    end = time.monotonic() + seconds
    while time.monotonic() < end:
        if process.poll() is not None:
            raise RuntimeError("Servizio terminato prima dell'avvio: porta " + str(port))
        if is_open(port):
            return
        time.sleep(0.5)
    raise RuntimeError("Avvio scaduto: porta " + str(port))


def spawn(name, command, env=None, cwd=ROOT):
    (STATE / "logs").mkdir(parents=True, exist_ok=True, mode=0o700)
    log = (STATE / "logs" / (name + ".log")).open("ab")
    os.chmod(log.name, 0o600)
    LOGS.append(log)
    process = subprocess.Popen([str(x) for x in command], cwd=cwd,
                               env=env, stdout=log, stderr=log,
                               start_new_session=True)
    CHILDREN.append(process)
    return process


def cleanup():
    # Only terminate children created by this invocation, never a PID/port
    # discovered in another workspace or an earlier session.
    for p in reversed(CHILDREN):
        if p.poll() is None:
            try:
                os.killpg(p.pid, signal.SIGINT if p.args[0].endswith("postgres")
                          else signal.SIGTERM)
            except ProcessLookupError:
                pass
    for p in reversed(CHILDREN):
        try:
            p.wait(timeout=25)
        except subprocess.TimeoutExpired:
            try:
                os.killpg(p.pid, signal.SIGKILL)
            except ProcessLookupError:
                pass
            p.wait()
    CHILDREN.clear()
    for f in LOGS:
        f.close()
    LOGS.clear()


atexit.register(cleanup)


def extract_tar(source, destination, strip=False):
    destination.mkdir(parents=True, exist_ok=True)
    with tarfile.open(source, "r:gz") as tar:
        members = tar.getmembers()
        for m in members:
            p = Path(m.name)
            if p.is_absolute() or ".." in p.parts or m.isdev():
                raise ValueError("Archivio runtime non sicuro")
            if strip:
                m.name = str(Path(*p.parts[1:])) if len(p.parts) > 1 else "."
        tar.extractall(destination, members=members, filter="data")


def setup():
    verify()
    STATE.mkdir(exist_ok=True, mode=0o700)
    CACHE.mkdir(exist_ok=True)
    for command in ("node", "mvn", "postgres", "initdb", "mongod", "openssl"):
        if not shutil.which(command):
            raise ValueError("Tool non installato dal progetto Replit: " + command)
    run([sys.executable, ROOT / "tools/download-runtime.py", ROOT / "runtime/vendor"])
    for name, target in (("jdk11.tar.gz", "jdk11"), ("jdk24.tar.gz", "jdk24"),
                         ("wildfly.tar.gz", "wildfly-26.1.3.Final")):
        directory = CACHE / target
        if not directory.exists():
            extract_tar(ROOT / "runtime/vendor" / name, directory, strip=True)
    deployments = CACHE / "wildfly-26.1.3.Final/standalone/deployments"
    deployments.mkdir(parents=True, exist_ok=True)
    if not (deployments / "kie-server.war").exists():
        shutil.copyfile(ROOT / "runtime/vendor/kie-server.war",
                        deployments / "kie-server.war")
    # Only compiled Maven artifacts/POM metadata, never application sources.
    repository = STATE / "maven"
    for f in (ROOT / "runtime/maven").rglob("*"):
        if f.is_file():
            relative = f.relative_to(ROOT / "runtime/maven")
            target = repository / relative
            target.parent.mkdir(parents=True, exist_ok=True)
            if target.exists() and digest(target) != digest(f):
                raise ValueError("Artefatto Maven preesistente diverso: " + str(relative))
            if not target.exists():
                shutil.copyfile(f, target)
    keydir = STATE / "local-jwt"
    if not keydir.exists():
        keydir.mkdir(mode=0o700)
        run(["openssl", "genpkey", "-algorithm", "RSA", "-pkeyopt",
             "rsa_keygen_bits:2048", "-out", keydir / "private_pkcs8.pem"])
        os.chmod(keydir / "private_pkcs8.pem", 0o600)
        run(["openssl", "pkey", "-in", keydir / "private_pkcs8.pem", "-pubout",
             "-out", keydir / "public.pem"])
    if not all((keydir / n).is_file() for n in ("private_pkcs8.pem", "public.pem")):
        raise ValueError("Inizializzazione chiavi incompleta: nessuna rigenerazione implicita")
    if not (STATE / "callback-token").exists():
        (STATE / "callback-token").write_text(secrets.token_urlsafe(48))
        os.chmod(STATE / "callback-token", 0o600)
    print("Runtime compilato verificato; chiavi locali indipendenti pronte.")


def database_processes(initialize=False):
    for port in (PG_PORT, MONGO_PORT):
        if is_open(port):
            raise ValueError("Porta già occupata: nessun collegamento al database esistente")
    pgdata, mongodata = DATA / "postgresql", DATA / "mongodb"
    if initialize:
        if DATA.exists() and any(DATA.iterdir()):
            raise ValueError("Directory dati non vuota: inizializzazione rifiutata")
        pgdata.mkdir(parents=True, mode=0o700)
        mongodata.mkdir(mode=0o700)
        run(["initdb", "-D", pgdata, "-U", "postgres", "--no-locale",
             "--encoding=UTF8", "--auth=trust"])
    if not (pgdata / "PG_VERSION").is_file() or not mongodata.is_dir():
        raise ValueError("Database locali non inizializzati")
    postgres = spawn("postgres", ["postgres", "-D", pgdata, "-h", "127.0.0.1",
                     "-p", str(PG_PORT), "-k", STATE, "-c", "shared_buffers=64MB",
                     "-c", "max_connections=100", "-c", "max_worker_processes=4"])
    mongo = spawn("mongo", ["mongod", "--dbpath", mongodata, "--bind_ip", "127.0.0.1",
                  "--port", str(MONGO_PORT), "--replSet", "rsSinergiaAcceptance",
                  "--wiredTigerCacheSizeGB", "0.25"])
    wait_port(PG_PORT, postgres)
    wait_port(MONGO_PORT, mongo)
    if initialize:
        run(["node", ROOT / "tools/snapshot.cjs", "initialize", DATA, MONGO_PORT])
    return postgres, mongo


def sql(text, database="postgres"):
    run(["psql", "-X", *PG, "-d", database, "-v", "ON_ERROR_STOP=1", "-f", "-"],
        input=text, text=True)


def import_data():
    config = verify()
    if (STATE / "READY").exists() or (DATA.exists() and any(DATA.iterdir())):
        raise ValueError("Database già presenti: ripristino rifiutato, nessuna cancellazione")
    if not os.environ.get("SINERGIA_TRANSFER_KEY"):
        raise ValueError("Configurare SINERGIA_TRANSFER_KEY nei Secrets del nuovo progetto")
    setup()
    private = ROOT / ".private-import"
    if private.exists():
        raise ValueError("Importazione precedente presente: esaminarla senza sovrascriverla")
    private.mkdir(mode=0o700)
    clear = private / "snapshot.tar.gz"
    run(["node", ROOT / "tools/transfer.cjs", "decrypt",
         ROOT / config["data"]["file"], clear])
    unpacked = private / "snapshot"
    extract_tar(clear, unpacked)
    verify_sums(unpacked / "SHA256SUMS", unpacked)
    manifest = json.loads((unpacked / "snapshot.json").read_text())
    if manifest["format"] != "sinergia-client-snapshot-v1":
        raise ValueError("Formato snapshot non valido")
    if manifest["postgresDatabases"] != ["postgres", "sinergia_acceptance", "sinergia_jbpm"]:
        raise ValueError("Inventario PostgreSQL inatteso")
    database_processes(initialize=True)
    try:
        # No role passwords or global SQL from the source installation.
        sql("CREATE ROLE sinergia LOGIN; CREATE ROLE sinergia_jbpm LOGIN;"
            "CREATE ROLE sinergia_jbpm_owner NOLOGIN;")
        for name in manifest["postgresDatabases"]:
            if name != "postgres":
                sql('CREATE DATABASE "' + name + '";')
            run(["pg_restore", *PG, "--exit-on-error", "--single-transaction",
                 "--clean", "--if-exists", "--no-owner", "--no-acl", "-d", name,
                 unpacked / "postgres" / (name + ".dump")])
            # Verify content, counts and sequences before changing technical
            # configuration for the new installation.
            from audit import inventory
            if inventory(name, PG_PORT) != manifest["postgresFingerprints"][name]:
                raise ValueError("Contenuto PostgreSQL ripristinato non corrispondente")
        install_id = manifest["kieInstallId"]
        import uuid
        uuid.UUID(install_id)
        sql("COMMENT ON DATABASE sinergia_jbpm IS 'sinergia-kie-install:" + install_id + "';")
        sql("GRANT CONNECT ON DATABASE sinergia_jbpm TO sinergia_jbpm;")
        sql("GRANT USAGE ON SCHEMA public TO sinergia_jbpm;"
            "GRANT SELECT,INSERT,UPDATE,DELETE ON ALL TABLES IN SCHEMA public TO sinergia_jbpm;"
            "GRANT USAGE,SELECT,UPDATE ON ALL SEQUENCES IN SCHEMA public TO sinergia_jbpm;",
            "sinergia_jbpm")
        run(["node", ROOT / "tools/snapshot.cjs", "restore", unpacked / "mongo", MONGO_PORT])
        wf = CACHE / "wildfly-26.1.3.Final/standalone"
        for f in (unpacked / "kie-data").rglob("*"):
            if f.is_file():
                target = wf / "data" / f.relative_to(unpacked / "kie-data")
                target.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(f, target)
        for filename in ("sinergia-replit.xml", "kie-server.xml"):
            source = unpacked / filename
            if source.is_file():
                from workflow_catalog import prepare_catalog
                decision = config.get("workflowArtifacts", {})
                if decision.get("rebuildMissing", False):
                    raise ValueError("Ricostruzione workflow non autorizzata")
                skipped = prepare_catalog(
                    source, ROOT / filename, STATE / "maven",
                    decision.get("acceptedUnavailable", []),
                    STATE / "original-catalogs",
                    "http://127.0.0.1:18180/kie-server/services/rest/server")
                report = STATE / "workflows-unavailable.json"
                previous = json.loads(report.read_text()) if report.exists() else {}
                previous[filename] = skipped
                report.write_text(json.dumps(previous, indent=2) + "\n")
        (STATE / "READY").write_text(json.dumps({
            "format": "sinergia-client-workspace-ready-v1",
            "pgPort": PG_PORT, "mongoPort": MONGO_PORT,
            "snapshotSha256": config["data"]["sha256"],
        }))
        shutil.rmtree(private)
        print("Copia dei dati ripristinata sui soli database nuovi del progetto.")
    finally:
        cleanup()


def build(module):
    verify()
    if module not in JAVA_MODULES + UI_MODULES + ("all",):
        raise ValueError("Si possono compilare solo i cinque moduli autorizzati")
    targets = JAVA_MODULES + UI_MODULES if module == "all" else (module,)
    env = os.environ.copy()
    env.pop("SINERGIA_TRANSFER_KEY", None)
    env["JAVA_HOME"] = str(CACHE / "jdk11")
    env["PATH"] = env["JAVA_HOME"] + "/bin:" + env["PATH"]
    env["JAVA_TOOL_OPTIONS"] = "-XX:ActiveProcessorCount=2 -Xmx768m"
    for name in targets:
        print("Compilazione " + name, flush=True)
        if name in JAVA_MODULES:
            run(["mvn", "-s", ROOT / "tools/maven-settings.xml",
                 "-Dmaven.repo.local=" + str(STATE / "maven"), "package",
                 "-DskipTests", "-q"], cwd=ROOT / name, env=env,
                stdout=None, stderr=None)
        else:
            if not (ROOT / name / "node_modules").exists():
                run(["npm", "ci", "--legacy-peer-deps"], cwd=ROOT / name,
                    stdout=None, stderr=None)
            run(["npx", "ng", "build", "--configuration", "development"],
                cwd=ROOT / name, stdout=None, stderr=None)


def runtime_env():
    # Do not forward transfer keys or inherited application/database secrets
    # into child services, even if the new project already has unrelated envs.
    keys = ("PATH", "HOME", "USER", "LANG", "LC_ALL", "TERM", "TMPDIR",
            "LD_LIBRARY_PATH", "NIX_LD", "NIX_LD_LIBRARY_PATH", "REPLIT_DEV_DOMAIN")
    env = {k: os.environ[k] for k in keys if k in os.environ}
    # Refuse inherited remote/old settings by explicitly overriding every DB URL.
    env.update({
        "PGHOST": "127.0.0.1", "PGPORT": str(PG_PORT), "PGDATABASE": "postgres",
        "PGUSER": "postgres", "PGPASSWORD": "",
        "SINERGIA_WORKSPACE_PG_PORT": str(PG_PORT),
        "SINERGIA_WORKSPACE_MONGO_PORT": str(MONGO_PORT),
        "POSTGRES_URI": f"jdbc:postgresql://127.0.0.1:{PG_PORT}/postgres",
        "POSTGRES_USER": "postgres", "POSTGRES_PWD": "",
        "SPRING_DATA_MONGODB_URI": f"mongodb://127.0.0.1:{MONGO_PORT}/master?directConnection=true",
        "MONGODB_URI": f"mongodb://127.0.0.1:{MONGO_PORT}/master?directConnection=true",
        "AUTH_MODE": "local", "LOCAL_JWT_ISSUER": "http://localhost:8085/local-auth",
        "SINERGIA_BRANDING_DIR": str(ROOT / "branding"),
        "LOCAL_JWT_PUBLIC_KEY_PATH": str(STATE / "local-jwt/public.pem"),
        "LOCAL_JWT_PRIVATE_KEY_PATH": str(STATE / "local-jwt/private_pkcs8.pem"),
        "API_INTEGRATIONS_PRIVATE_KEY_PATH": str(STATE / "local-jwt/private_pkcs8.pem"),
        "CLIENT_API_INTEGRATIONS_REGISTRY_PATH": str(STATE / "client-api/integrations.json"),
        "SINERGIA_ENGINE_API_URL": "http://127.0.0.1:8085/ws-impl",
        "KIE_SERVER_HOST": "http://127.0.0.1", "KIE_SERVER_PORT": "18180",
        "BUSINESS_CENTRAL_URL": "http://127.0.0.1:8081/business-central",
        "JAVA_TOOL_OPTIONS": "-XX:ActiveProcessorCount=2 -Xmx768m",
        "WORKFLOW_CALLBACK_TOKEN": (STATE / "callback-token").read_text().strip(),
        "WORKFLOW_ADMIN_USER_ID": "sinergia",
        "MICROSERVICE_LOG_MANAGER_URL": "http://127.0.0.1:8080",
        "MICROSERVICE_LOG_SYSMANAGER_URL": "http://127.0.0.1:8080",
        "MICROSERVICE_COMMUNICATOR_URL": "http://127.0.0.1:8099",
        "MICROSERVICE_CONFIGURATOR_URL": "http://127.0.0.1:8087",
        "MICROSERVICE_CORE_URL": "http://127.0.0.1:8088",
        "MICROSERVICE_ENTITY_URL": "http://127.0.0.1:8084",
        "MICROSERVICE_USER_MANAGER_URL": "http://127.0.0.1:8082",
    })
    origins = ["http://localhost:5000", "http://127.0.0.1:5000",
               "http://localhost:5001", "http://localhost:4200"]
    if env.get("REPLIT_DEV_DOMAIN"):
        origins.append("https://" + env["REPLIT_DEV_DOMAIN"])
    env["CORS_URL"] = ",".join(origins)
    config = json.loads((ROOT / "workspace.json").read_text())
    kie = json.loads((STATE / "kie-user.json").read_text())
    env["KIE_SERVER_USER"] = kie["username"]
    env["KIE_SERVER_PASSWORD"] = kie["password"]
    env["WORKFLOW_ADMIN_USER_ID"] = kie["username"]
    for key, value in config.get("workflowRuleTask", {}).items():
        if key in ("WORKFLOW_RULE_TASK_PROFILE_ID", "WORKFLOW_RULE_TASK_USER_ID"):
            env[key] = value
    return env


def start_kie(env):
    # The copied persistence marker and PostgreSQL database must agree.
    run([sys.executable, ROOT / "tools/replit_kie_persistence.py", "prepare"], env=env)
    wf = CACHE / "wildfly-26.1.3.Final"
    credentials = json.loads((STATE / "kie-user.json").read_text())
    user, password = credentials["username"], credentials["password"]
    conf = wf / "standalone/configuration"
    # Rebuild only the new workspace's WildFly authentication database.
    (conf / "application-users.properties").write_text(
        user + "=" + hashlib.md5((user + ":ApplicationRealm:" + password).encode()).hexdigest() + "\n")
    (conf / "application-roles.properties").write_text(user + "=kie-server,rest-all\n")
    for name in ("application-users.properties", "application-roles.properties"):
        os.chmod(conf / name, 0o600)
    kie_env = env.copy()
    kie_env["JAVA_HOME"] = str(CACHE / "jdk11")
    kie_env["PATH"] = kie_env["JAVA_HOME"] + "/bin:" + env["PATH"]
    kie_env["JAVA_OPTS"] = (
        "-Xms128m -Xmx768m -XX:ActiveProcessorCount=2 -Djava.net.preferIPv4Stack=true "
        "-Dorg.kie.server.id=sinergia-replit "
        "-Dorg.kie.server.location=http://127.0.0.1:18180/kie-server/services/rest/server "
        f"-Dkie.maven.settings.custom={ROOT}/tools/maven-settings.xml "
        f"-Dmaven.repo.local={STATE}/maven "
        "-Dorg.kie.server.persistence.ds=java:jboss/datasources/SinergiaJbpmDS "
        "-Dorg.kie.server.persistence.dialect=org.hibernate.dialect.PostgreSQL95Dialect "
        "-Dorg.kie.persistence.postgresql.useBytea=true "
        "-Dorg.kie.persistence.postgresql.useText=true "
        "-Dsinergia.callback.url=http://127.0.0.1:8085/internal/workflow/callback "
        "-Dsinergia.callback.token=" + env["WORKFLOW_CALLBACK_TOKEN"])
    proc = spawn("kie", ["bash", wf / "bin/standalone.sh", "-c", "standalone-full.xml",
                 "-Djboss.socket.binding.port-offset=10100", "-b", "127.0.0.1",
                 "-bmanagement", "127.0.0.1"], env=kie_env)
    wait_port(18180, proc, 240)


def start(legacy=False, client_api=False):
    verify()
    if not (STATE / "RESUME_AUTHORIZED").is_file():
        raise ValueError("Prima dell'avvio autorizzare esplicitamente la ripresa "
                         "dei workflow copiati con authorize-start --confirm-resume")
    ready = json.loads((STATE / "READY").read_text())
    if ready["pgPort"] != PG_PORT or ready["mongoPort"] != MONGO_PORT:
        raise ValueError("Porte diverse da quelle del ripristino")
    if any(is_open(p) for p in (*PORTS.values(), 18180, 5000, 4200)):
        raise ValueError("Servizi o porte preesistenti: nessun arresto automatico")
    database_processes()
    env = runtime_env()
    start_kie(env)
    order = ("log-manager", "communicator", "sinergia-user-manager",
             "sinergia-configurator", "sinergia-entity", "sinergia-engine",
             "sinergia-core", "sinergia-api", "sinergia-client-doc")
    if legacy:
        order += ("sinergia-client",)
    if client_api:
        order += ("sinergia-client-api",)
    for name in order:
        service_env = env.copy()
        service_env["SERVER_PORT"] = str(PORTS[name])
        if name == "sinergia-engine":
            service_env["MICROSERVICE_ENTITY_URL"] += "/sinergia-entity"
        if name == "sinergia-client-doc":
            service_env["SPRING_APPLICATION_JSON"] = json.dumps({
                "logging": {"level": {"it.csa.sinergia.client_doc.aop.aspect": "OFF"}}})
        candidates = list((ROOT / name / "target").glob("*.jar")) if name in JAVA_MODULES else []
        candidates = [p for p in candidates if not any(n in p.name for n in ("sources", "javadoc"))]
        jar = candidates[0] if len(candidates) == 1 else ROOT / "runtime/jars" / (name + ".jar")
        jdk = "jdk24" if name == "sinergia-engine" else "jdk11"
        command = [CACHE / jdk / "bin/java", "-Dserver.address=127.0.0.1"]
        if name == "sinergia-engine":
            command += ["-Dsinergia.engine.config.bpmn.maven-repository=" + str(STATE / "maven")]
        if name == "log-manager":
            for package in ("java.nio", "java.lang.reflect", "java.lang", "java.util",
                            "java.text", "java.io", "java.lang.ref"):
                command += ["--add-opens", "java.base/" + package + "=ALL-UNNAMED"]
            command += ["--add-opens", "java.management/javax.management=ALL-UNNAMED"]
        proc = spawn(name, command + ["-jar", jar], env=service_env)
        wait_port(PORTS[name], proc, 240)
    for kind, directory in (("admin", ROOT / "runtime/ui/admin"),
                            ("client-doc", ROOT / "sinergia-client-ui-doc/dist/sinergia-client-ui-doc")):
        if not (directory / "index.html").is_file():
            raise ValueError("UI non compilata: eseguire tools/workspace.py build all")
        spawn("ui-" + kind, ["node", ROOT / "tools/serve-ui.js", kind, directory], env=env)
    if legacy:
        spawn("ui-client", ["node", ROOT / "tools/serve-ui.js", "client",
              ROOT / "sinergia-client-ui/dist/sinergia-client-ui"], env=env)
    print("Sinergia Documentale pronto; stop del workflow arresta solo questi processi.", flush=True)
    while all(p.poll() is None for p in CHILDREN):
        time.sleep(2)
    raise RuntimeError("Un componente si è fermato: consultare .state/logs")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command", choices=["check", "setup", "import-data", "build", "start",
                                           "authorize-start"])
    parser.add_argument("module", nargs="?", default="all")
    parser.add_argument("--legacy", action="store_true")
    parser.add_argument("--client-api", action="store_true")
    parser.add_argument("--confirm-resume", action="store_true")
    args = parser.parse_args()
    os.umask(0o077)
    signal.signal(signal.SIGTERM, lambda *_: sys.exit(0))
    if args.command == "check":
        verify()
        print("Workspace e componenti compilati verificati")
    elif args.command == "setup":
        setup()
    elif args.command == "import-data":
        import_data()
    elif args.command == "build":
        build(args.module)
    elif args.command == "authorize-start":
        verify()
        if not args.confirm_resume or not (STATE / "READY").is_file():
            raise ValueError("Richiesta conferma esplicita dopo importazione riuscita")
        (STATE / "RESUME_AUTHORIZED").write_text(
            "Operatore: autorizzata ripresa dei workflow copiati e delle integrazioni configurate.\n")
        print("Ripresa autorizzata. Run può attivare timer e integrazioni dei dati copiati.")
    else:
        start(args.legacy, args.client_api)


if __name__ == "__main__":
    try:
        main()
    except (ValueError, RuntimeError) as error:
        print("Operazione rifiutata: " + str(error), file=sys.stderr)
        raise SystemExit(1)
    except (subprocess.CalledProcessError, OSError, KeyError):
        print("Operazione non completata. Controllare prerequisiti e log privati .state/logs; "
              "nessuna cancellazione automatica dei dati.", file=sys.stderr)
        raise SystemExit(1)
