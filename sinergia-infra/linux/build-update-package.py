#!/usr/bin/env python3
"""Package freshly built JARs and UI without shipping runtime or database state."""
import argparse
import datetime
import hashlib
import json
from pathlib import Path
import shutil
import struct
import subprocess
import zipfile
import importlib.util

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
spec = importlib.util.spec_from_file_location("update_code", HERE / "update-code.py")
updater = importlib.util.module_from_spec(spec)
spec.loader.exec_module(updater)


def ui_dir(kind):
    return "sinergia-client-ui-doc" if kind == "client-doc" else f"sinergia-{kind}-ui"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()
    if args.output.exists():
        parser.error("Scegliere una nuova directory output")
    package = args.output / "sinergia-rocky-code-update"
    package.mkdir(parents=True)
    (package / "jars").mkdir()
    (package / "bin").mkdir()
    (package / "ui").mkdir()
    (package / "docs").mkdir()
    (package / "checks").mkdir()
    built = datetime.datetime.now(datetime.timezone.utc)
    services = [s for s in updater.SERVICES if not s.endswith("-ui")]
    jars_manifest = {}
    for service in [*services, "sinergia-utils"]:
        jars = [p for p in (ROOT / service / "target").glob("*.jar")
                if not any(word in p.name for word in ("sources", "javadoc", "original"))]
        log = HERE / "out" / ("update-build-" + service + ".log")
        if len(jars) != 1 or not log.is_file() or "BUILD SUCCESS" not in log.read_text():
            raise RuntimeError("Compilazione non verificata: " + service)
        jar = jars[0]
        if (built.timestamp() - jar.stat().st_mtime > 3600
                or any(p.stat().st_mtime > jar.stat().st_mtime
                       for p in (ROOT / service / "src").rglob("*") if p.is_file())
                or (ROOT / service / "pom.xml").stat().st_mtime > jar.stat().st_mtime):
            raise RuntimeError("JAR non aggiornato: " + service)
        with zipfile.ZipFile(jar) as archive:
            if archive.testzip():
                raise RuntimeError("JAR corrotto")
            if service != "sinergia-utils" and b"Main-Class:" not in archive.read("META-INF/MANIFEST.MF"):
                raise RuntimeError("JAR non eseguibile: " + service)
            prefix = "BOOT-INF/classes/" if service != "sinergia-utils" else ""
            classes = [entry for entry in archive.namelist()
                       if entry.startswith(prefix) and entry.endswith(".class")]
            if not classes:
                raise RuntimeError("Classi applicative assenti")
            maximum = max(struct.unpack(">H", archive.read(entry)[6:8])[0] for entry in classes)
            expected = 68 if service == "sinergia-engine" else 55
            if maximum > expected:
                raise RuntimeError("Bytecode incompatibile con runtime: " + service)
        shutil.copy2(jar, package / "jars" / (service + ".jar"))
        jars_manifest[service] = {"sourceArtifact": jar.name, "maxClassMajor": maximum,
                                  "java": 24 if service == "sinergia-engine" else 11}
    for kind in ("admin", "client", "client-doc"):
        indexes = list((ROOT / ui_dir(kind) / "dist").rglob("index.html"))
        if len(indexes) != 1 or built.timestamp() - indexes[0].stat().st_mtime > 3600:
            raise RuntimeError("Build UI assente o non aggiornata: " + kind)
        shutil.copytree(indexes[0].parent, package / "ui" / kind)
        settings = package / f"ui/{kind}/assets/environment/environment.json"
        if kind == "client-doc" and json.loads(settings.read_text()).get("BASE_PATH_BE") != "/sinergia-client-doc":
            raise RuntimeError("UI Documentale con BASE_PATH_BE inatteso")
        # Destination runtime settings are always preserved by the updater.
        data = json.loads(settings.read_text())
        data.update({"production": True, "AUTH_MODE": "local"})
        settings.write_text(json.dumps(data, indent=2) + "\n")
        if not (package / f"ui/{kind}/assets/ico/sinergia-icon.ico").is_file():
            raise RuntimeError("Favicon Sinergia assente: " + kind)
    for name in ("update-code.py", "repair-code-update.py", "backup-databases-for-comparison.py",
                 "install-client-doc.py", "install-client-api.py"):
        shutil.copy2(HERE / name, package / "bin" / name)
    shutil.copy2(ROOT / "sinergia-infra/scripts/serve-ui.js", package / "bin/serve-ui.js")
    # Emissione delle chiavi di sinergia-client-api sul server (registro distinto da sinergia-api).
    shutil.copy2(ROOT / "sinergia-client-api/scripts/integration-keys.py",
                 package / "bin/client-api-integration-keys.py")
    shutil.copy2(ROOT / "scripts/test-search-results-widget.sql",
                 package / "checks/test-search-results-widget.sql")
    guide = ROOT / "sinergia-wiki/aggiornamento-codice-rocky.md"
    shutil.copy2(guide, package / "docs" / guide.name)
    import markdown
    html = ('<!doctype html><html lang="it"><head><meta charset="utf-8">'
            '<meta name="viewport" content="width=device-width,initial-scale=1">'
            '<title>Aggiornamento Sinergia su Rocky</title><style>'
            'body{font:16px/1.6 system-ui,sans-serif;max-width:1000px;margin:40px auto;'
            'padding:0 24px;color:#17202a}pre{background:#eef2f6;padding:16px;overflow:auto}'
            'h1,h2,h3{line-height:1.3}</style></head><body>' +
            markdown.markdown(guide.read_text(), extensions=["fenced_code", "tables"]) +
            '</body></html>')
    (package / "docs/aggiornamento-codice-rocky.html").write_text(html)
    manifest = {
        "format": updater.FORMAT, "target": "Rocky Linux 10.1 x86_64",
        "builtUtc": built.isoformat(), "services": list(updater.SERVICES),
        "library": "sinergia-utils", "jars": jars_manifest,
        "ui": {kind: json.loads((ROOT / ui_dir(kind) / "package.json").read_text())["version"]
               for kind in ("admin", "client", "client-doc")},
        "preserved": ["Destination UI environment.json", "instance and env configuration",
                      "systemd units", "database data and schema", "JWT keys", "KIE and Business Central",
                      "SELinux configuration", "LAN/proxy/firewall configuration", "runtime JDKs"],
        "restartPolicy": "Only application services previously active, unless explicitly overridden",
        "javaTests": "Full suite not run during release build",
        "rockyUpdateExecuted": False,
    }
    (package / "update.json").write_text(json.dumps(manifest, indent=2) + "\n")
    (package / "SHA256SUMS").write_text(updater.checksums(package))
    updater.verify(package)
    subprocess.run(["python3", str(package / "bin/update-code.py"),
                    "--package", str(package), "--check"], check=True)
    archive = args.output / "sinergia-rocky-code-update.zip"
    with zipfile.ZipFile(archive, "x", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as bundle:
        for path in sorted(package.rglob("*")):
            if path.is_file():
                bundle.write(path, path.relative_to(args.output).as_posix())
    with zipfile.ZipFile(archive) as bundle:
        if bundle.testzip():
            raise RuntimeError("ZIP non integro")
    (args.output / (archive.name + ".sha256")).write_text(
        updater.digest(archive) + "  " + archive.name + "\n")
    print("UPDATE_ZIP=" + str(archive))
    print("SHA256=" + updater.digest(archive))


if __name__ == "__main__":
    main()