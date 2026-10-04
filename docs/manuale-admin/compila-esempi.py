#!/usr/bin/env python3
"""Compila offline otto classi intere; non invoca run e non avvia Spring."""
from pathlib import Path
import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[2]
WORK = Path(__file__).resolve().parent
SOURCE = ROOT / "sinergia-wiki/manuale-admin-sinergia.md"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--java-home", type=Path)
    parser.add_argument("--engine-jar", type=Path)
    args = parser.parse_args()
    javac = str(args.java_home / "bin/javac") if args.java_home else shutil.which("javac")
    java = str(args.java_home / "bin/java") if args.java_home else shutil.which("java")
    jars = sorted((ROOT / "sinergia-engine/target").glob("sinergia-engine-*.jar"))
    engine = args.engine_jar or (jars[-1] if jars else None)
    if not engine or not engine.is_file() or not java or not javac:
        raise SystemExit("Occorrono JDK e JAR engine già compilato; non viene "
                         "avviato né ricompilato lo stack.")
    examples = []
    for code in re.findall(r"```java\n(.*?)```", SOURCE.read_text(), re.S):
        match = re.search(r"public class (\w+)", code)
        if match:
            examples.append((match[1], code))
    if len(examples) != 8:
        raise SystemExit(f"Attese otto classi complete, trovate {len(examples)}")
    with tempfile.TemporaryDirectory(prefix="manuale-janino-") as directory:
        temp = Path(directory)
        libs = temp / "libs"
        libs.mkdir()
        classes = temp / "classes"
        classes.mkdir()
        with zipfile.ZipFile(engine) as archive:
            for member in archive.infolist():
                if member.filename.startswith("BOOT-INF/lib/") and member.filename.endswith(".jar"):
                    (libs / Path(member.filename).name).write_bytes(archive.read(member))
                elif member.filename.startswith("BOOT-INF/classes/") and not member.is_dir():
                    relative = Path(member.filename).relative_to("BOOT-INF/classes")
                    dest = classes / relative
                    dest.parent.mkdir(parents=True, exist_ok=True)
                    dest.write_bytes(archive.read(member))
        paths = []
        for name, code in examples:
            path = temp / f"{name}.java"
            path.write_text(code)
            paths.append(str(path))
        cp = os.pathsep.join([str(classes), str(libs / "*"), str(temp)])
        flags = ["-J-XX:ActiveProcessorCount=1", "-J-XX:+UseSerialGC"]
        subprocess.run([javac, *flags, "-proc:none", "-cp", cp, "-d", str(temp),
                        str(WORK / "CompileRules.java")], check=True)
        result = subprocess.run([java, "-XX:ActiveProcessorCount=1", "-XX:+UseSerialGC",
                                 "-cp", cp, "CompileRules", *paths],
                                text=True, capture_output=True)
        print(result.stdout)
        if result.returncode:
            print(result.stderr)
            raise SystemExit(result.returncode)
        version = subprocess.run([java, "-version"], text=True,
                                 capture_output=True, check=True).stderr.splitlines()[0]
        report = {
            "markdown_sha256": hashlib.sha256(SOURCE.read_bytes()).hexdigest(),
            "engine_artifact_sha256": hashlib.sha256(engine.read_bytes()).hexdigest(),
            "engine_artifact": str(engine.relative_to(ROOT)),
            "java": version,
            "compiled": [name for name, _ in examples],
            "method_verified": "run(java.util.Map), costruttore senza argomenti",
            "executed": [],
            "verification": "Janino cook offline su classpath dell'artefatto locale "
                            "esistente; non è un test degli endpoint, dei dati o "
                            "dell'autorizzazione. Nessuna invocazione delle regole.",
        }
        (WORK / "esito-esempi.json").write_text(json.dumps(report, ensure_ascii=False,
                                                        indent=2)+"\n")


if __name__ == "__main__":
    main()