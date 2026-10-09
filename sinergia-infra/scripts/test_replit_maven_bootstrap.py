"""Check cold-cache bootstrap without modifying the real Maven repository."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest


SCRIPT = Path(__file__).with_name("ensure-replit-maven-artifacts.sh")
MOCK_MAVEN = """#!/usr/bin/env bash
set -eu
[[ "${BOOTSTRAP_TEST_FAIL:-0}" != 1 ]] || exit 42
case "$PWD" in
  */sinergia-utils) path=it/csa/sinergia/utils/sinergia-utils/1.0.0; name=sinergia-utils ;;
  */sinergia-kjar) path=it/csa/sinergia/sinergia-workflows/1.0.0; name=sinergia-workflows ;;
  *) exit 43 ;;
esac
echo "$name" >> "$HOME/builds"
sleep 0.1
mkdir -p "$HOME/.m2/repository/$path"
echo fixture > "$HOME/.m2/repository/$path/$name-1.0.0.jar"
echo fixture > "$HOME/.m2/repository/$path/$name-1.0.0.pom"
"""


class MavenBootstrapTest(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        self.home = Path(self.directory.name)
        binary = self.home / "bin"
        binary.mkdir()
        maven = binary / "mvn"
        maven.write_text(MOCK_MAVEN)
        maven.chmod(0o755)
        self.env = dict(os.environ, HOME=str(self.home),
                        PATH=f"{binary}:{os.environ['PATH']}")

    def launch(self):
        return subprocess.Popen(["bash", str(SCRIPT)], env=self.env,
                                stdout=subprocess.PIPE, stderr=subprocess.PIPE)

    def test_cold_cache_and_warm_cache(self):
        process = self.launch()
        process.communicate(timeout=30)
        self.assertEqual(process.returncode, 0)
        self.assertEqual((self.home / "builds").read_text().splitlines(),
                         ["sinergia-utils", "sinergia-workflows"])
        process = self.launch()
        process.communicate(timeout=30)
        self.assertEqual(process.returncode, 0)
        self.assertEqual(len((self.home / "builds").read_text().splitlines()), 2)

    def test_parallel_consumers_build_only_once(self):
        processes = [self.launch() for _ in range(4)]
        for process in processes:
            process.communicate(timeout=30)
            self.assertEqual(process.returncode, 0)
        self.assertEqual(len((self.home / "builds").read_text().splitlines()), 2)

    def test_install_failure_blocks_startup(self):
        self.env["BOOTSTRAP_TEST_FAIL"] = "1"
        process = self.launch()
        process.communicate(timeout=30)
        self.assertEqual(process.returncode, 42)
        self.assertFalse((self.home / "builds").exists())


if __name__ == "__main__":
    unittest.main()
