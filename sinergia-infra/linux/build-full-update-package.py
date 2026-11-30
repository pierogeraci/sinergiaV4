#!/usr/bin/env python3
"""ZIP di aggiornamento Rocky: build, backup DB, correzione schema verificata.

Parte da un pacchetto codice appena generato da build-update-package.py (che
controlla freschezza e compatibilita dei build) e aggiunge la procedura dati.
"""
import argparse
import datetime
import importlib.util
import json
from pathlib import Path
import shutil
import subprocess
import zipfile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
spec = importlib.util.spec_from_file_location("update_code", HERE / "update-code.py")
updater = importlib.util.module_from_spec(spec)
spec.loader.exec_module(updater)
NAME = "sinergia-rocky-aggiornamento"
GUIDE = ROOT / "sinergia-wiki/aggiornamento-rocky-build-e-schema.md"


def html(markdown_text, title):
    import markdown
    return ('<!doctype html><html lang="it"><head><meta charset="utf-8">'
            '<meta name="viewport" content="width=device-width,initial-scale=1">'
            f'<title>{title}</title><style>'
            'body{font:16px/1.6 system-ui,sans-serif;max-width:1000px;margin:40px auto;'
            'padding:0 24px;color:#17202a}pre{background:#eef2f6;padding:16px;overflow:auto}'
            'table{border-collapse:collapse}td,th{border:1px solid #c8d1db;padding:4px 8px}'
            'h1,h2,h3{line-height:1.3}</style></head><body>' +
            markdown.markdown(markdown_text, extensions=["fenced_code", "tables"]) +
            '</body></html>')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--code-package", required=True, type=Path,
                        help="directory sinergia-rocky-code-update appena generata")
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()
    if args.output.exists():
        parser.error("Scegliere una nuova directory output")
    source = args.code_package.resolve()
    updater.verify(source)
    package = args.output / NAME
    shutil.copytree(source, package)
    (package / "SHA256SUMS").unlink()
    for name in ("update-with-schema.py", "mongo-transfer.cjs",
                 "check-policy-history.py", "check-policy-history.cjs"):
        shutil.copy2(HERE / name, package / "bin" / name)
    (package / "bin/update-with-schema.py").chmod(0o755)
    shutil.copy2(HERE / "kie-persistence.py", package / "bin/kie-persistence.py")
    (package / "bin/kie-persistence.py").chmod(0o755)
    shutil.copy2(HERE / "kie-kjar-update.py", package / "bin/kie-kjar-update.py")
    (package / "bin/kie-kjar-update.py").chmod(0o755)
    shutil.copy2(HERE / "kie-workflow-callback.py", package / "bin/kie-workflow-callback.py")
    (package / "bin/kie-workflow-callback.py").chmod(0o755)
    shutil.copy2(HERE / "install-observability.py", package / "bin/install-observability.py")
    (package / "bin/install-observability.py").chmod(0o755)
    kjar_dir = ROOT / "sinergia-infra/kie/sinergia-kjar"
    kjar_jar = kjar_dir / "target/sinergia-workflows-1.0.0.jar"
    log = HERE / "out/update-build-sinergia-kjar.log"
    if (not kjar_jar.is_file() or not log.is_file() or "BUILD SUCCESS" not in log.read_text()
            or any(p.stat().st_mtime > kjar_jar.stat().st_mtime
                   for p in [kjar_dir / "pom.xml", *(kjar_dir / "src").rglob("*")] if p.is_file())):
        raise RuntimeError("KJAR non compilato o non aggiornato")
    kjar = package / "kjar"
    kjar.mkdir()
    shutil.copy2(kjar_jar, kjar / kjar_jar.name)
    shutil.copy2(kjar_dir / "pom.xml", kjar / "sinergia-workflows-1.0.0.pom")
    (kjar / "artifacts.json").write_text(json.dumps({
        "format": "sinergia-rocky-kjar-v1", "groupId": "it.csa.sinergia",
        "artifactId": "sinergia-workflows", "version": "1.0.0",
        "container": "sinergia-workflows_1.0.0", "process": "sinergia.ApprovalProcess",
        "files": {n: updater.digest(kjar / n) for n in
                  ("sinergia-workflows-1.0.0.jar", "sinergia-workflows-1.0.0.pom")},
    }, indent=2) + "\n")
    # Driver JDBC e schema jBPM ufficiali, con checksum fissati: nessun download sul server.
    spec_kie = importlib.util.spec_from_file_location(
        "replit_kie", ROOT / "sinergia-infra/scripts/replit_kie_persistence.py")
    replit_kie = importlib.util.module_from_spec(spec_kie)
    spec_kie.loader.exec_module(replit_kie)
    kie = package / "kie"
    kie.mkdir()
    driver = replit_kie.fetch(replit_kie.DRIVER)
    shutil.copy2(driver, kie / replit_kie.DRIVER["file"])
    with zipfile.ZipFile(replit_kie.fetch(replit_kie.DDL)) as archive:
        schema_sql = archive.read(replit_kie.DDL["entry"])
    schema_name = "postgresql-bytea-jbpm-schema-7.74.1.Final.sql"
    (kie / schema_name).write_bytes(schema_sql)
    (kie / "artifacts.json").write_text(json.dumps({
        "format": "sinergia-rocky-kie-persistence-v1",
        "driver": {"file": replit_kie.DRIVER["file"], "version": "42.7.14",
                   "sha256": updater.digest(kie / replit_kie.DRIVER["file"])},
        "schema": {"file": schema_name, "version": "7.74.1.Final",
                   "sha256": updater.digest(kie / schema_name)},
    }, indent=2) + "\n")
    schema = package / "schema"
    schema.mkdir()
    manifest_schema = json.loads((HERE / "schema-updates/migrations.json").read_text())
    shutil.copy2(HERE / "schema-updates/migrations.json", schema / "migrations.json")
    for item in manifest_schema["migrations"]:
        shutil.copy2(ROOT / "sinergia-infra/db/postgres/migrations" / item["file"], schema / item["file"])
    tools = package / "tools"
    tools.mkdir()
    for name in ("package.json", "package-lock.json"):
        shutil.copy2(HERE / name, tools / name)
    subprocess.run(["npm", "ci", "--omit=dev", "--ignore-scripts", "--no-bin-links",
                    "--no-audit", "--no-fund"], cwd=tools, check=True,
                   stdout=subprocess.DEVNULL)
    if any(p.is_symlink() for p in tools.rglob("*")) or not (tools / "node_modules/mongodb").is_dir():
        raise RuntimeError("Moduli node non validi")
    for old in (package / "docs").iterdir():
        old.unlink()  # la guida del solo codice e sostituita da quella completa
    shutil.copy2(GUIDE, package / "docs" / GUIDE.name)
    (package / "docs" / (GUIDE.stem + ".html")).write_text(
        html(GUIDE.read_text(), "Aggiornamento Sinergia su Rocky: build, schema e persistenza KIE"))
    policy_guide = ROOT / "sinergia-wiki/diagnostica-cartelle-rocky.md"
    shutil.copy2(policy_guide, package / "docs" / policy_guide.name)
    shutil.copy2(policy_guide.with_suffix(".html"),
                 package / "docs" / policy_guide.with_suffix(".html").name)
    manifest = json.loads((package / "update.json").read_text())
    manifest["preserved"] = [p for p in manifest["preserved"] if p != "database data and schema"]
    manifest["preserved"].append("database data (verified before and after the schema correction)")
    manifest["procedure"] = {
        "entrypoint": "bin/update-with-schema.py",
        "steps": ["database backup", "backup verification", "schema correction",
                  "data verification", "code update", "service restart"],
        "schemaMigrations": [item["id"] for item in manifest_schema["migrations"]],
        "databaseRestore": "bin/update-with-schema.py --restore-db BACKUP_DATI",
        "kjarUpdate": {"entrypoint": "bin/kie-kjar-update.py",
                       "steps": ["--preflight", "--apply"],
                       "rollback": "bin/kie-kjar-update.py --rollback BACKUP_KJAR"},
        "kiePersistence": {"entrypoint": "bin/kie-persistence.py",
                           "steps": ["--create-db", "--activate"],
                           "rollback": "bin/kie-persistence.py --rollback BACKUP_KIE"},
        "packagedUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
    }
    (package / "update.json").write_text(json.dumps(manifest, indent=2) + "\n")
    (package / "SHA256SUMS").write_text(updater.checksums(package))
    updater.verify(package)
    for script in ("update-code.py", "update-with-schema.py", "kie-persistence.py",
                   "kie-kjar-update.py", "kie-workflow-callback.py"):
        subprocess.run(["python3", str(package / "bin" / script), "--package", str(package),
                        "--check"], check=True)
    archive = args.output / (NAME + ".zip")
    with zipfile.ZipFile(archive, "x", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as bundle:
        for path in sorted(package.rglob("*")):
            if path.is_file():
                info = zipfile.ZipInfo.from_file(path, path.relative_to(args.output).as_posix())
                info.compress_type = zipfile.ZIP_DEFLATED
                with path.open("rb") as stream:
                    bundle.writestr(info, stream.read(), compresslevel=6)
    with zipfile.ZipFile(archive) as bundle:
        if bundle.testzip():
            raise RuntimeError("ZIP non integro")
    (args.output / (archive.name + ".sha256")).write_text(
        updater.digest(archive) + "  " + archive.name + "\n")
    shutil.rmtree(package)
    print("UPDATE_ZIP=" + str(archive))
    print("SHA256=" + updater.digest(archive))


if __name__ == "__main__":
    main()
