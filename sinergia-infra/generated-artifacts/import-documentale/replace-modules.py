from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path, PurePosixPath
import shutil
import stat
import zipfile

root = Path("/home/runner/workspace")
output = root / "generated-artifacts/import-documentale" / datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ")
stage = output / "staging"
backup = output / "backup"
stage.mkdir(parents=True)
backup.mkdir()
excluded = {".angular", "dist", "target", "node_modules", ".git", "__pycache__", "__MACOSX"}
modules = ("sinergia-client-doc", "sinergia-client-ui-doc")
report = {"backup": str(backup), "modules": {}}
for module in modules:
    archive = root / "attached_assets" / (module + "_1796247144277.zip")
    expected = {}
    skipped = 0
    with zipfile.ZipFile(archive) as bundle:
        seen = set()
        for entry in bundle.infolist():
            path = PurePosixPath(entry.filename)
            if (path.is_absolute() or ".." in path.parts or "\\" in entry.filename
                    or not path.parts or path.parts[0] != module
                    or stat.S_ISLNK(entry.external_attr >> 16)):
                raise ValueError("Unsafe archive member")
            if entry.is_dir():
                continue
            if path.as_posix() in seen:
                raise ValueError("Duplicate archive member")
            seen.add(path.as_posix())
            if any(part in excluded for part in path.parts[1:]):
                skipped += 1
                continue
            target = stage.joinpath(*path.parts)
            target.parent.mkdir(parents=True, exist_ok=True)
            with bundle.open(entry) as source, target.open("xb") as sink:
                shutil.copyfileobj(source, sink)
            digest = hashlib.sha256(target.read_bytes()).hexdigest()
            expected[str(path.relative_to(module))] = digest
        required = "pom.xml" if module == "sinergia-client-doc" else "package.json"
        assert required in expected
    report["modules"][module] = {"files": expected, "generatedFilesExcluded": skipped}

moved = []
try:
    for module in modules:
        (root / module).rename(backup / module)
        moved.append(module)
        (stage / module).rename(root / module)
    for module, data in report["modules"].items():
        for relative, digest in data["files"].items():
            assert hashlib.sha256((root / module / relative).read_bytes()).hexdigest() == digest
except BaseException:
    for module in reversed(moved):
        if (root / module).exists():
            shutil.rmtree(root / module)
        (backup / module).rename(root / module)
    raise
(output / "import-report.json").write_text(json.dumps(report, indent=2) + "\n")
(output.parent / "latest-import.json").write_text(json.dumps({"directory": str(output)}, indent=2) + "\n")
print(json.dumps({"backup": str(backup), "verifiedSourceFiles": {
    module: len(data["files"]) for module, data in report["modules"].items()}}, indent=2))
