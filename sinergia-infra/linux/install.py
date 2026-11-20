#!/usr/bin/env python3
"""One-shot installer. Never overwrites an existing instance, database or unit."""
import argparse
import base64
import hashlib
import json
import os
from pathlib import Path
import platform
import re
import secrets
import shutil
import subprocess
import time
import uuid

from common import (SERVICES, assert_free, extract, mongo_uri, paths, pg, ports,
                    require_root, run, unit, unit_name, verify, wait_port, write)
from release_content import prepare_business_central


def grant_runtime_access(root, user):
    """Root-owned config/runtime: grant read/traverse, never group write.

    Do not recurse into credentials, JWT keys, Mongo keyfile or database data.
    """
    root = Path(root)
    for relative in ("mongo.conf", "maven-settings.xml"):
        path = root / relative
        run("chgrp", user, path)
        path.chmod(0o640)
    runtime = root / "runtime"
    run("chown", "-R", "root:root", runtime)
    for directory in [runtime, *sorted(p for p in runtime.rglob("*") if p.is_dir() and not p.is_symlink())]:
        run("chgrp", user, directory)
        directory.chmod((directory.stat().st_mode & 0o777 | 0o050) & ~0o020)


def envfile(path, values):
    for value in values.values():
        if "\n" in str(value) or "\r" in str(value):
            raise ValueError("Invalid multiline environment value")
    write(path, "".join(f'{key}="{str(value).replace(chr(34), chr(92) + chr(34))}"\n'
                        for key, value in values.items()), 0o600)


def environment(c, root, conf):
    p = c["ports"]
    url = lambda name: f"http://127.0.0.1:{p[name]}"
    return {
        "AUTH_MODE": "local", "KEYCLOAK_REALM": c["tenant"], "SINERGIA_TENANT": c["tenant"],
        "PGHOST": "127.0.0.1", "PGPORT": p["postgres"], "PGDATABASE": c["database"],
        "PGUSER": "sinergia", "PGPASSWORD": c["pg_password"],
        "POSTGRES_URI": f"jdbc:postgresql://127.0.0.1:{p['postgres']}/{c['database']}",
        "POSTGRES_USER": "sinergia", "POSTGRES_PWD": c["pg_password"],
        "SPRING_DATA_MONGODB_URI": mongo_uri(c), "MONGODB_URI": mongo_uri(c),
        "SINERGIA_ENGINE_API_URL": url("sinergia-engine") + "/ws-impl",
        "SINERGIA_ENGINE_WSIMPL_URL": url("sinergia-engine") + "/ws-impl",
        "MICROSERVICE_ENGINE_URL": url("sinergia-engine"),
        "MICROSERVICE_CORE_URL": url("sinergia-core"),
        "MICROSERVICE_ENTITY_URL": url("sinergia-entity"),
        "MICROSERVICE_CONFIGURATOR_URL": url("sinergia-configurator"),
        "MICROSERVICE_USER_MANAGER_URL": url("sinergia-user-manager"),
        "MICROSERVICE_COMMUNICATOR_URL": url("communicator"),
        "MICROSERVICE_LOG_MANAGER_URL": url("log-manager"),
        "MICROSERVICE_LOG_SYSMANAGER_URL": url("log-manager"),
        "LOCAL_JWT_ISSUER": url("sinergia-engine") + "/local-auth",
        "LOCAL_CLIENT_JWT_ISSUER": url("sinergia-client") + "/local-auth",
        "LOCAL_JWT_PRIVATE_KEY_PATH": conf / "private_pkcs8.pem",
        "LOCAL_JWT_PUBLIC_KEY_PATH": conf / "public.pem",
        "INTERNAL_API_KEY": c["internal_key"],
        "API_INTEGRATIONS_REGISTRY_PATH": root / "data/api-integrations.json",
        # Registro separato: le chiavi di sinergia-client-api non aprono sinergia-api e viceversa.
        "CLIENT_API_INTEGRATIONS_REGISTRY_PATH": root / "data/client-api-integrations.json",
        "API_INTEGRATIONS_PRIVATE_KEY_PATH": conf / "private_pkcs8.pem",
        "KIE_SERVER_HOST": "http://127.0.0.1", "KIE_SERVER_PORT": p["kie"],
        "KIE_SERVER_USER": "sinergia", "KIE_SERVER_PASSWORD": c["kie_password"],
        "BUSINESS_CENTRAL_URL": url("business-central") + "/business-central",
        "CORS_URL": f"http://localhost:{p['admin-ui']},http://localhost:{p['client-ui']}",
        "SINERGIA_ENGINE_CONFIG_BPMN_MAVEN_REPOSITORY": root / "maven",
        "SPRING_LIQUIBASE_ENABLED": "false", "SPRING_SQL_INIT_MODE": "never",
        "SPRING_JPA_HIBERNATE_DDL_AUTO": "none",
    }


def setup_wildfly(root, conf, c, release):
    repo = root / "maven/it/csa/sinergia/sinergia-workflows/1.0.0"
    repo.mkdir(parents=True)
    for suffix in ("jar", "pom"):
        shutil.copy2(release / "maven" / f"sinergia-workflows-1.0.0.{suffix}", repo)
    settings = root / "maven-settings.xml"
    write(settings, f"""<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0">
<localRepository>{root}/maven</localRepository>
<mirrors><mirror><id>jboss-public</id><mirrorOf>jboss-public-repository-group</mirrorOf>
<url>https://repository.jboss.org/nexus/repository/public/</url></mirror></mirrors>
</settings>""")
    for service in ("kie", "business-central"):
        home = root / service
        extract(release / "runtime/wildfly.tar.gz", home, strip=True)
        xml = home / "standalone/configuration/standalone-full.xml"
        contents = xml.read_text()
        for original, prop in ((4712, "jboss.txn.recovery.port"), (4713, "jboss.txn.status.port")):
            old = f'port="{original}"'
            if contents.count(old) != 1:
                raise RuntimeError("Unexpected WildFly transaction socket configuration")
            contents = contents.replace(old, f'port="${{{prop}:{original}}}"')
        write(xml, contents)
        deploy = home / "standalone/deployments"
        war = "kie-server.war" if service == "kie" else "business-central.war"
        if service == "business-central":
            prepare_business_central(release / "runtime" / war, deploy / war)
        else:
            shutil.copy2(release / "runtime" / war, deploy / war)
        write(deploy / (war + ".dodeploy"), "")
        # WildFly's application realm uses this digest format; no password in argv.
        digest = hashlib.md5(f"sinergia:ApplicationRealm:{c['kie_password']}".encode()).hexdigest()
        for config in ("standalone/configuration", "domain/configuration"):
            write(home / config / "application-users.properties",
                  "#$REALM_NAME=ApplicationRealm$\nsinergia=" + digest + "\n")
            write(home / config / "application-roles.properties",
                  "sinergia=admin,kie-server,rest-all,analyst,developer,user,manager,process-admin\n")
        opts = [
            "-Xms256m", "-Xmx1536m", "-XX:ActiveProcessorCount=2",
            "-Djava.net.preferIPv4Stack=true", f"-Duser.home={root}",
            f"-Dkie.maven.settings.custom={settings}", f"-Dmaven.repo.local={root}/maven",
        ]
        if service == "kie":
            opts += [
                "-Dorg.kie.server.id=sinergia-test",
                f"-Dorg.kie.server.location=http://127.0.0.1:{c['ports']['kie']}/kie-server/services/rest/server",
                "-Dorg.kie.server.user=sinergia",
                f"-Dorg.kie.server.pwd={c['kie_password']}",
                "-Dorg.kie.server.controller.user=sinergia",
                f"-Dorg.kie.server.controller.pwd={c['kie_password']}",
                f"-Dorg.kie.server.controller=http://127.0.0.1:{c['ports']['business-central']}/business-central/rest/controller",
            ]
        else:
            opts += [
                f"-Dorg.uberfire.nio.git.dir={root}/business-data/git",
                f"-Dorg.uberfire.metadata.index.dir={root}/business-data/index",
                "-Dorg.uberfire.nio.git.daemon.host=127.0.0.1",
                f"-Dorg.uberfire.nio.git.daemon.port={c['ports']['bc-git']}",
                "-Dorg.uberfire.nio.git.ssh.host=127.0.0.1",
                f"-Dorg.uberfire.nio.git.ssh.port={c['ports']['bc-git-ssh']}",
                "-Dorg.kie.workbench.profile=FULL",
            ]
        envfile(conf / f"{service}.env", {"JAVA_HOME": root / "runtime/jdk11",
                                        "JAVA_OPTS": " ".join(opts)})


def setup_units(root, conf, c):
    env = environment(c, root, conf)
    commands = {}
    for service in SERVICES:
        local = dict(env)
        if service == "postgres":
            commands[service] = f"/usr/bin/postgres -D {root}/data/postgresql"
            local = {}
        elif service == "mongo":
            commands[service] = f"/usr/bin/mongod --config {root}/mongo.conf"
            local = {}
        elif service in ("kie", "business-central"):
            management = c["ports"]["kie-management" if service == "kie" else "bc-management"]
            commands[service] = (f"{root}/{service}/bin/standalone.sh -c standalone-full.xml"
                                 f" -b 127.0.0.1 -bmanagement 127.0.0.1"
                                 f" -Djboss.http.port={c['ports'][service]}"
                                 f" -Djboss.https.port={c['ports'][service] + 363}"
                                 f" -Djboss.management.http.port={management}")
            commands[service] += (
                f" -Djboss.txn.recovery.port={4712 + c['offset'] + (1000 if service == 'business-central' else 0)}"
                f" -Djboss.txn.status.port={4713 + c['offset'] + (1000 if service == 'business-central' else 0)}"
                f" -Djboss.ajp.port={8009 + c['offset'] + (1000 if service == 'business-central' else 0)}")
            write(Path("/etc/systemd/system") / unit_name(c, service),
                  unit(c, service, commands[service], root), 0o644)
            continue
        elif service.endswith("-ui"):
            kind = service.removesuffix("-ui")
            target = {"admin": "sinergia-engine", "client": "sinergia-client",
                      "client-doc": "sinergia-client-doc"}[kind]
            local.update({"SINERGIA_UI_HOST": "127.0.0.1", "SINERGIA_UI_PORT": c["ports"][service],
                          f"SINERGIA_{kind.upper().replace('-', '_')}_API_TARGET":
                              f"http://127.0.0.1:{c['ports'][target]}"})
            commands[service] = f"/usr/bin/node {root}/release/bin/serve-ui.js {kind} {root}/release/ui/{kind}"
        else:
            local["SERVER_PORT"] = local["PORT"] = c["ports"][service]
            java = 24 if service == "sinergia-engine" else 11
            if service in ("sinergia-client", "sinergia-client-doc"):
                local["LOCAL_JWT_ISSUER"] = env["LOCAL_CLIENT_JWT_ISSUER"]
            if service == "sinergia-client-doc":
                local["CORS_URL"] += f",http://localhost:{c['ports']['client-doc-ui']},http://127.0.0.1:{c['ports']['client-doc-ui']}"
            commands[service] = (
                f"{root}/runtime/jdk{java}/bin/java -Xms128m -Xmx768m"
                f" -XX:ActiveProcessorCount=2 -Dserver.address=127.0.0.1"
                f" -jar {root}/release/jars/{service}.jar")
        envfile(conf / f"{service}.env", local)
        write(Path("/etc/systemd/system") / unit_name(c, service),
              unit(c, service, commands[service], root), 0o644)
    target = f"sinergia-{c['name']}.target"
    write(Path("/etc/systemd/system") / target,
          f"[Unit]\nDescription=Sinergia {c['name']} independent test services\nWants="
          + " ".join(unit_name(c, x) for x in SERVICES)
          + "\n\n[Install]\nWantedBy=multi-user.target\n", 0o644)
    run("systemctl", "daemon-reload")


def initialize_databases(root, conf, c, backup=None):
    password_file = root / "data/pg-init-password"
    # Socket access remains private to the instance account. TCP never trusts.
    write(password_file, c["pg_admin_password"] + "\n", 0o600)
    run("chown", c["user"] + ":" + c["user"], password_file)
    run("runuser", "-u", c["user"], "--", "initdb", "-D", root / "data/postgresql",
        "--username=postgres", "--encoding=UTF8", "--locale=C.UTF-8",
        "--auth-local=trust", "--auth-host=scram-sha-256", f"--pwfile={password_file}")
    password_file.unlink()
    if shutil.which("restorecon"):
        run("restorecon", "-RF", root / "data/postgresql")
    with (root / "data/postgresql/postgresql.conf").open("a") as stream:
        stream.write(f"\nlisten_addresses='127.0.0.1'\nport={c['ports']['postgres']}\n"
                     f"unix_socket_directories='{root}/data/socket'\n"
                     "unix_socket_permissions=0700\npassword_encryption='scram-sha-256'\n")
    run("systemctl", "start", unit_name(c, "postgres"), unit_name(c, "mongo"))
    wait_port(c["ports"]["postgres"])
    wait_port(c["ports"]["mongo"])
    pg(root, c, input=f'CREATE DATABASE "{c["database"]}";\n', capture=True)
    if backup:
        pg(root, c, input=f"CREATE ROLE sinergia LOGIN PASSWORD '{c['pg_password']}';\n"
           f'GRANT ALL ON DATABASE "{c["database"]}" TO sinergia;\n', capture=True)
        run("pg_restore", "-h", root / "data/socket", "-p", c["ports"]["postgres"],
            "-U", "postgres", "-d", c["database"], "--role=sinergia", "--no-owner",
            "--no-acl", "--exit-on-error", "--single-transaction", backup / "postgres.dump")
        pg(root, c, input=f'REVOKE CREATE ON DATABASE "{c["database"]}" FROM sinergia;\n', capture=True)
        run("node", root / "release/bin/bootstrap-mongo.js",
            input=json.dumps({**c, "mongo_admin_uri": mongo_uri(c, True)}), text=True)
        temporary = conf / "restore-mongo.yml"
        envfile_values = "uri: " + json.dumps(mongo_uri(c, True)) + "\n"
        write(temporary, envfile_values, 0o600)
        try:
            run("mongorestore", f"--config={temporary}", "--gzip", "--stopOnError",
                f"--nsInclude={c['tenant']}.*", "--nsInclude=SinergiaEngine.*",
                backup / "mongo")
        finally:
            temporary.unlink(missing_ok=True)
        return
    pg(root, c, "-d", c["database"], "-v", f"CONFIRM_NEW_DATABASE={c['database']}",
       "-f", root / "release/sql/sinergia-infra/db/postgres/install.sql", capture=True)
    pg(root, c, input=f"ALTER ROLE sinergia PASSWORD '{c['pg_password']}';\n", capture=True)
    run("node", root / "release/bin/bootstrap-mongo.js",
        input=json.dumps({**c, "mongo_admin_uri": mongo_uri(c, True)}), text=True)
    run("node", root / "release/bin/init-sinergia-engine.js", c["tenant"],
        env={**os.environ, "MONGODB_URI": mongo_uri(c)})
    # Random first-install administrator; do not run the fixed-password dev seed.
    hashed = run("node", "-e",
                 "let s='';process.stdin.on('data',d=>s+=d);process.stdin.on('end',()=>"
                 "process.stdout.write(require('bcryptjs').hashSync(s,12)));",
                 cwd=root / "release/bin", input=c["admin_password"], text=True,
                 capture_output=True).stdout
    pg(root, c, "-d", c["database"], input=f"""
INSERT INTO sinergia_user_manager.ana_utn_tab
(ide_ppo,jcr_uuid,usd_utn,idz_eml,pwd_hash)
SELECT ide_ppo,'{uuid.uuid4()}','admin','admin@localhost','{hashed}'
FROM sinergia_user_manager.ana_ppo_tab ORDER BY ide_ppo LIMIT 1;
""", capture=True)
    pg(root, c, "-d", c["database"], "-f",
       root / "release/sql/sinergia-infra/local/seed-workplace-widgets.sql", capture=True)


def wait_deployment(home, war, timeout=600):
    until = time.monotonic() + timeout
    folder = home / "standalone/deployments"
    while time.monotonic() < until:
        if (folder / (war + ".failed")).exists():
            raise RuntimeError(f"Deployment failed: {war}; inspect the service journal")
        if (folder / (war + ".deployed")).exists():
            return
        time.sleep(3)
    raise RuntimeError(f"Deployment timeout: {war}; other services remain running")


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--release", type=Path, default=Path(__file__).resolve().parents[1])
    p.add_argument("--instance", default="test")
    p.add_argument("--offset", type=int, default=0)
    p.add_argument("--tenant", default="master")
    p.add_argument("--restore", type=Path, help="Verified backup.py directory; new instance only")
    args = p.parse_args()
    require_root()
    release = args.release.resolve()
    if platform.machine() != "x86_64":
        p.error("This release requires x86_64")
    osinfo = Path("/etc/os-release").read_text()
    if not re.search(r'^ID=\"?rocky\"?$', osinfo, re.M) or not re.search(r'^VERSION_ID=\"?10[.]1\"?$', osinfo, re.M):
        p.error("This installer requires Rocky Linux 10.1")
    if not re.fullmatch(r"[a-z][a-z0-9_]{0,40}", args.tenant) or args.tenant in ("admin", "local", "config"):
        p.error("Invalid tenant name")
    for binary in ("postgres", "initdb", "psql", "mongod", "mongodump", "mongorestore", "node", "openssl", "systemctl"):
        if not shutil.which(binary):
            p.error("Run install-os.sh first; missing " + binary)
    verify(release)
    root, conf = paths(args.instance)
    if root.exists() or conf.exists() or list(Path("/etc/systemd/system").glob(f"sinergia-{args.instance}-*.service")):
        p.error("Instance already exists; no overwrite, cleanup or implicit recovery is permitted")
    selected = ports(args.offset)
    assert_free(selected.values())
    c = {"name": args.instance, "user": "sinergia-" + args.instance,
         "offset": args.offset, "ports": selected, "tenant": args.tenant,
         "database": "sinergia_" + args.instance.replace("-", "_")}
    for key in ("pg_password", "pg_admin_password", "mongo_password", "mongo_admin_password",
                "kie_password", "admin_password", "internal_key"):
        c[key] = secrets.token_hex(24)
    backup = args.restore.resolve() if args.restore else None
    if backup:
        verify(backup)
        meta = json.loads((backup / "backup.json").read_text())
        old = json.loads((backup / "config/instance.json").read_text())
        if meta.get("scope") != "new-sinergia" or meta.get("format") != 1:
            p.error("Unsupported backup; historical backups are not accepted")
        for key in ("name", "offset", "ports", "tenant", "database"):
            if old[key] != c[key]:
                p.error("Restore requires the same instance name, offset and tenant, on a new host")
        c = old
    run("useradd", "--system", "--home-dir", root, "--shell", "/sbin/nologin", c["user"])
    root.mkdir(mode=0o750)
    conf.mkdir(parents=True, mode=0o700)
    write(conf / "instance.json", json.dumps(c, indent=2) + "\n", 0o600)
    # Do not copy source trees, snapshots, build caches or credentials.
    shutil.copytree(release, root / "release")
    for kind in ("admin", "client", "client-doc"):
        ui_config = root / f"release/ui/{kind}/assets/environment/environment.json"
        settings = json.loads(ui_config.read_text())
        settings.update({"REALM_KEYCLOAK": c["tenant"], "AUTH_MODE": "local", "production": True})
        write(ui_config, json.dumps(settings, indent=2) + "\n", 0o644)
    for directory in ("data/socket", "data/mongo", "business-data/git", "business-data/index", "runtime"):
        (root / directory).mkdir(parents=True, mode=0o700, exist_ok=True)
    # Loghi per installazione (chiavi LOGO_* di environment.json): fuori da release/, mai
    # toccata dagli aggiornamenti; un ripristino la riporta da state/branding.
    (root / "branding").mkdir(exist_ok=True)
    (root / "branding").chmod(0o755)
    for version in (11, 24):
        extract(release / f"runtime/jdk{version}.tar.gz", root / f"runtime/jdk{version}", strip=True)
    keyfile = root / "data/mongo-key"
    write(keyfile, base64.b64encode(secrets.token_bytes(512)).decode() + "\n", 0o600)
    write(root / "mongo.conf", f"""storage:
  dbPath: {root}/data/mongo
  wiredTiger:
    engineConfig:
      cacheSizeGB: 1
net:
  bindIp: 127.0.0.1
  port: {selected['mongo']}
replication:
  replSetName: sinergia
security:
  keyFile: {keyfile}
""")
    run("openssl", "genpkey", "-algorithm", "RSA", "-pkeyopt", "rsa_keygen_bits:3072",
        "-out", conf / "private_pkcs8.pem", stderr=subprocess.DEVNULL)
    run("openssl", "pkey", "-in", conf / "private_pkcs8.pem", "-pubout",
        "-out", conf / "public.pem", stderr=subprocess.DEVNULL)
    # Services need JWT key files, but not the operator's instance credentials.
    conf.chmod(0o750)
    run("chgrp", c["user"], conf)
    for key in ("private_pkcs8.pem", "public.pem"):
        if backup:
            shutil.copyfile(backup / "config" / key, conf / key)
        run("chgrp", c["user"], conf / key)
        (conf / key).chmod(0o640)
    setup_wildfly(root, conf, c, release)
    grant_runtime_access(root, c["user"])
    if backup:
        for child in (backup / "state").iterdir():
            if child.is_dir():
                shutil.copytree(child, root / child.name, dirs_exist_ok=True)
            else:
                shutil.copy2(child, root / child.name)
    # Executable release/tools remain root-owned; only runtime state is writable.
    run("chgrp", c["user"], root)
    for directory in ("data", "business-data", "maven", "kie", "business-central"):
        run("chown", "-R", c["user"] + ":" + c["user"], root / directory)
    # Use native labels without disabling SELinux. Audit denials explicitly.
    if shutil.which("restorecon"):
        for label, relative in (("postgresql_db_t", "data/postgresql"),
                                ("postgresql_var_run_t", "data/socket")):
            run("semanage", "fcontext", "-a", "-t", label, str(root / relative) + "(/.*)?")
        run("semanage", "port", "-a", "-t", "postgresql_port_t", "-p", "tcp",
            str(selected["postgres"]))
        run("restorecon", "-RF", root, conf)
    setup_units(root, conf, c)
    # From here, failures leave running independent services and partial data for
    # diagnosis. No EXIT trap shuts down the other services or erases evidence.
    initialize_databases(root, conf, c, backup)
    run("systemctl", "start", unit_name(c, "kie"), unit_name(c, "business-central"))
    wait_port(selected["kie"], 300)
    wait_deployment(root / "kie", "kie-server.war")
    wait_deployment(root / "business-central", "business-central.war")
    node_env = {**os.environ, "KIE_URL": f"http://127.0.0.1:{selected['kie']}/kie-server/services/rest/server",
                "KIE_SERVER_USER": "sinergia", "KIE_SERVER_PASSWORD": c["kie_password"],
                "MONGODB_URI": mongo_uri(c), "KIE_TENANT_ID": c["tenant"],
                "BUSINESS_CENTRAL_URL": f"http://127.0.0.1:{selected['business-central']}/business-central"}
    if not backup:
        run("node", root / "release/bin/provision-sinergia-kie.js", env=node_env)
    write(conf / "access.txt",
          "TEST ONLY - keep this file private.\nAdmin UI login: admin\nAdmin password: "
          + c["admin_password"] + "\nKIE / Business Central login: sinergia\nPassword: "
          + c["kie_password"] + "\n", 0o600)
    write(conf / "READY", "Fresh installation completed\n", 0o600)
    run("systemctl", "enable", "--now", f"sinergia-{c['name']}.target")
    print(f"Installed. Credentials are in {conf}/access.txt (root only).")
    print(f"Run: sudo python3 {root}/release/bin/manage.py --instance {c['name']} doctor")


if __name__ == "__main__":
    try:
        main()
    except subprocess.CalledProcessError as error:
        # Commands can carry secret input; never print subprocess input/output.
        raise SystemExit(f"Installation step failed (exit {error.returncode}). "
                         "Other services have not been stopped. Inspect the instance journal.") from None