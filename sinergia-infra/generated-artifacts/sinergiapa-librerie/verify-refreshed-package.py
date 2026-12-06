"""Verify the refreshed package against the current compiled artifacts."""
import hashlib
import json
from pathlib import Path
import xml.etree.ElementTree as ET
import zipfile

root = Path("/home/runner/workspace")
base = root / "generated-artifacts/sinergiapa-librerie"
package = base / "pacchetto/sinergiapa-librerie"
manifest = json.loads((package / "update.json").read_text())
ns = {"m": "http://maven.apache.org/POM/4.0.0"}


def digest(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


checked = 0
for section, subdir in (("files", "payload"), ("referenceFiles", "reference")):
    for relative, metadata in manifest[section].items():
        target = package / subdir / relative
        assert target.stat().st_size == metadata["bytes"], relative
        assert digest(target) == metadata["sha256"], relative
        if relative.endswith(".jar") and "/jars/" in relative or relative.startswith("compiled-client-reference/"):
            module = Path(relative).stem
            xml = ET.parse(root / module / "pom.xml").getroot()
            version = xml.findtext("m:version", namespaces=ns)
            compiled = root / module / "target" / f"{module}-{version}.jar"
            assert digest(compiled) == metadata["sha256"], module
            checked += 1
assert checked == 12, checked
admin_prefix = "runtime/ui/admin/"
assert manifest.get("adminUiIncluded") is True
assert admin_prefix + "index.html" in manifest["files"]
admin_files = [n for n in manifest["files"] if n.startswith(admin_prefix)]
assert admin_files
for name in admin_files:
    assert not name.startswith(admin_prefix + "assets/environment/"), name
    assert Path(name).suffix not in {".map", ".ts", ".java", ".key", ".pem"}, name
    compiled = base / "admin-build" / name.removeprefix(admin_prefix)
    assert digest(compiled) == manifest["files"][name]["sha256"], name
assert any(b"foldersColumnConfig" in p.read_bytes()
           for p in (package / "payload/runtime/ui/admin").rglob("*.js"))

markers = {
    "sinergia-engine": {
        "EntityFormPayload.class": b"buildForSync",
        "SystemFieldPermissions.class": b"folders",
        "CatalogIdentityFilter.class": b"BREADCRUMB_IDENTITY_REJECTED",
        "BreadcrumbEntryDTO.class": b"gapBefore",
    },
    "sinergia-entity": {"FoldersColumnSync.class": b"tableOnly"},
}
for module, classes in markers.items():
    with zipfile.ZipFile(package / f"payload/runtime/jars/{module}.jar") as jar:
        for classname, marker in classes.items():
            matches = [n for n in jar.namelist() if n.endswith("/" + classname)]
            assert len(matches) == 1, classname
            assert marker in jar.read(matches[0]), classname

print(json.dumps({
    "currentCompiledModulesVerified": checked,
    "foldersBackendMarkersVerified": sum(map(len, markers.values())),
    "payloadFiles": len(manifest["files"]),
    "referenceFiles": len(manifest["referenceFiles"]),
    "adminUiFilesVerified": len(admin_files),
    "createdAt": manifest["createdAt"],
}, indent=2))
