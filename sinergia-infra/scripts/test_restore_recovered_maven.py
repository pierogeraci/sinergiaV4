import importlib.util
from pathlib import Path
import tempfile
import unittest
import zipfile

spec = importlib.util.spec_from_file_location(
    "restore_recovered", Path(__file__).with_name("restore-recovered-maven.py"))
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)


class RestoreRecoveredTest(unittest.TestCase):
    def test_valid_idempotent_and_conflict_safe(self):
        with tempfile.TemporaryDirectory() as directory:
            source, target = Path(directory) / "cache", Path(directory) / "repository"
            pom = source / "it/test/demo/1.0/demo-1.0.pom"
            pom.parent.mkdir(parents=True)
            pom.write_text(
                '<project xmlns="http://maven.apache.org/POM/4.0.0">'
                '<groupId>it.test</groupId><artifactId>demo</artifactId>'
                '<version>1.0</version></project>')
            with zipfile.ZipFile(pom.with_suffix(".jar"), "w") as archive:
                archive.writestr("META-INF/kmodule.xml", "<kmodule/>")
            self.assertEqual(module.restore(source, target), 2)
            self.assertEqual(module.restore(source, target), 0)
            installed = target / pom.relative_to(source)
            installed.write_text("Different existing artifact")
            with self.assertRaises(ValueError):
                module.restore(source, target)
            self.assertEqual(installed.read_text(), "Different existing artifact")

    def test_incorrect_coordinates_are_rejected_without_writes(self):
        with tempfile.TemporaryDirectory() as directory:
            source, target = Path(directory) / "cache", Path(directory) / "repository"
            source.mkdir()
            (source / "wrong.pom").write_text(
                '<project xmlns="http://maven.apache.org/POM/4.0.0">'
                '<groupId>it.test</groupId><artifactId>demo</artifactId>'
                '<version>1.0</version></project>')
            with self.assertRaises(ValueError):
                module.restore(source, target)
            self.assertFalse(target.exists())


if __name__ == "__main__":
    unittest.main()
