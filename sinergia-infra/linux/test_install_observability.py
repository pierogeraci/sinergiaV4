#!/usr/bin/env python3
"""Prove di install-observability.py senza root e senza toccare il sistema.

Le prove di base girano ovunque. Con i binari ufficiali indicati da
OBS_LOKI_BIN e OBS_ALLOY_BIN si validano anche le configurazioni e si esegue
la pipeline reale (Alloy legge un file al posto del journal e scrive in Loki).
"""
import getpass
import grp
import importlib.util
import json
import os
from pathlib import Path
import re
import socket
import subprocess
import tempfile
import time
import unittest
import urllib.parse
import urllib.request

HERE = Path(__file__).resolve().parent


def load():
    spec = importlib.util.spec_from_file_location("install_observability",
                                                  HERE / "install-observability.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


o = load()
LOKI = os.environ.get("OBS_LOKI_BIN")
ALLOY = os.environ.get("OBS_ALLOY_BIN")


def free_port():
    with socket.socket() as probe:
        probe.bind(("127.0.0.1", 0))
        return probe.getsockname()[1]


def hcl_string(text, key):
    """Valore della prima stringa `key = "..."` di un file Alloy, senza escape HCL."""
    raw = re.search(rf'{key}\s*=\s*"((?:[^"\\]|\\.)*)"', text)[1]
    return json.loads(f'"{raw}"')


class RenderTest(unittest.TestCase):
    def setUp(self):
        self.a = o.parse(["render", "--output", "/tmp/unused", "--instance", "test"])
        self.files = o.rendered(self.a)

    def test_every_file_is_marked_and_local_only(self):
        for path, (content, *_rest) in self.files.items():
            self.assertIn(o.MARKER, content, path)
            self.assertNotIn("0.0.0.0", content, path)
        loki = self.files["/etc/loki/config.yml"][0]
        self.assertIn("http_listen_address: 127.0.0.1", loki)
        self.assertIn("grpc_listen_address: 127.0.0.1", loki)
        self.assertIn("retention_period: 720h", loki)
        self.assertIn("reporting_enabled: false", loki)
        grafana = self.files["/etc/systemd/system/grafana-server.service.d/60-sinergia.conf"][0]
        self.assertIn("GF_SERVER_HTTP_ADDR=127.0.0.1", grafana)
        self.assertIn("GF_USERS_ALLOW_SIGN_UP=false", grafana)
        self.assertNotIn("PASSWORD", grafana)

    def test_grafana_can_bind_to_the_server_lan_address(self):
        a = o.parse(["render", "--output", "/tmp/unused", "--grafana-listen-address", "192.168.2.70"])
        grafana = o.rendered(a)["/etc/systemd/system/grafana-server.service.d/60-sinergia.conf"][0]
        self.assertIn("GF_SERVER_HTTP_ADDR=192.168.2.70", grafana)
        self.assertEqual(o.grafana_health_url(a), "http://192.168.2.70:3000/api/health")

    def test_unit_relabel_selects_only_this_instance(self):
        alloy = self.files["/etc/alloy/config.alloy"][0]
        keep = hcl_string(alloy, "regex")
        capture = hcl_string(alloy.split('action        = "keep"', 1)[1], "regex")
        self.assertTrue(re.fullmatch(keep, "sinergia-test-sinergia-core.service"))
        self.assertFalse(re.fullmatch(keep, "sinergia-test2-sinergia-core.service"))
        self.assertFalse(re.fullmatch(keep, "sshd.service"))
        self.assertEqual(re.fullmatch(capture, "sinergia-test-business-central.service")[1],
                         "business-central")

    def test_multiline_and_masking_expressions(self):
        alloy = self.files["/etc/alloy/config.alloy"][0]
        first = hcl_string(alloy, "firstline")
        self.assertTrue(re.match(first, "2026-10-27 10:00:00.123  INFO 1 --- [main] x : y"))
        self.assertTrue(re.match(first, "2026-10-27T10:00:00.123+01:00  INFO 1 --- x"))
        self.assertTrue(re.match(first, "10:00:03,111 ERROR [org.kie] x"))
        self.assertFalse(re.match(first, "\tat it.csa.Foo.bar(Foo.java:10)"))
        self.assertFalse(re.match(first, "Caused by: java.lang.RuntimeException"))
        secret = hcl_string(alloy.split("stage.replace", 1)[1], "expression")
        line = 'login {"username":"u","password":"p1"} PGPASSWORD=x token: "abc"'
        self.assertEqual(re.findall(secret.replace("(?i)", ""), line, re.I), ["p1", "x", "abc"])

    def test_dashboard_and_datasource(self):
        board = json.loads(self.files["/etc/grafana/dashboards/sinergia/sinergia-log-test.json"][0])
        self.assertEqual(board["uid"], "sinergia-log-test")
        for panel in board["panels"]:
            self.assertEqual(panel["datasource"]["uid"], o.DATASOURCE_UID)
            self.assertIn('instance="test"', panel["targets"][0]["expr"])
        names = [v["name"] for v in board["templating"]["list"]]
        self.assertEqual(names, ["service", "level", "cerca"])
        self.assertIn(f"uid: {o.DATASOURCE_UID}",
                      self.files["/etc/grafana/provisioning/datasources/sinergia-loki.yaml"][0])

    def test_journald_and_repository(self):
        journal = self.files[o.JOURNALD_DROPIN][0]
        # Deve essere applicato dopo il file di install-os.sh (SystemMaxUse=1G).
        self.assertEqual(sorted(["sinergia-test.conf", Path(o.JOURNALD_DROPIN).name])[-1],
                         Path(o.JOURNALD_DROPIN).name)
        cat_config = ("# /etc/systemd/journald.conf\n[Journal]\n#SystemMaxUse=\n\n"
                      "# /etc/systemd/journald.conf.d/sinergia-test.conf\n[Journal]\n"
                      "Storage=persistent\nSystemMaxUse=1G\n\n"
                      f"# {o.JOURNALD_DROPIN}\n" + journal)
        effective = o.effective_settings(cat_config)
        self.assertEqual((effective["Storage"], effective["SystemMaxUse"]), ("persistent", "4G"))
        self.assertIn("Storage=persistent", journal)
        self.assertIn("SystemMaxUse=4G", journal)
        self.assertIn("MaxRetentionSec=30d", journal)
        repo = self.files["/etc/yum.repos.d/grafana.repo"][0]
        self.assertIn("gpgcheck=1", repo)
        self.assertIn("includepkgs=loki alloy grafana", repo)

    def test_sysconfig_keeps_package_settings(self):
        packaged = 'CONFIG_FILE="/etc/alloy/config.alloy"\nCUSTOM_ARGS=""\nRESTART_ON_UPGRADE=true\n'
        updated = o.update_sysconfig_alloy(packaged, self.a)
        self.assertIn('CUSTOM_ARGS="--server.http.listen-addr=127.0.0.1:12345 --disable-reporting"',
                      updated)
        self.assertIn("RESTART_ON_UPGRADE=true", updated)
        self.assertEqual(updated.count("CUSTOM_ARGS="), 1)
        self.assertIn("CUSTOM_ARGS=", o.update_sysconfig_alloy("RESTART_ON_UPGRADE=true\n", self.a))

    def test_invalid_arguments(self):
        for argv in (["render", "--output", "x", "--instance", "Test;rm"],
                     ["render", "--output", "x", "--journal-max-use", "4 GB"],
                     ["render", "--output", "x", "--retention-days", "0"],
                     ["render"]):
            with self.assertRaises(SystemExit):
                o.parse(argv)

    def test_write_file_backs_up_only_foreign_content(self):
        user, group = getpass.getuser(), grp.getgrgid(os.getgid()).gr_name
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "config.yml"
            path.write_text("configurazione del pacchetto\n")
            self.assertTrue(o.write_file(path, f"# {o.MARKER}\nuno\n", user, group, 0o640, "S1"))
            self.assertEqual((Path(tmp) / "config.yml.sinergia-bak-S1").read_text(),
                             "configurazione del pacchetto\n")
            self.assertFalse(o.write_file(path, f"# {o.MARKER}\nuno\n", user, group, 0o640, "S2"))
            self.assertTrue(o.write_file(path, f"# {o.MARKER}\ndue\n", user, group, 0o640, "S3"))
            self.assertEqual(sorted(p.name for p in Path(tmp).iterdir()),
                             ["config.yml", "config.yml.sinergia-bak-S1"])
            self.assertEqual(path.stat().st_mode & 0o777, 0o640)


@unittest.skipUnless(LOKI and ALLOY, "OBS_LOKI_BIN e OBS_ALLOY_BIN non impostati")
class BinaryTest(unittest.TestCase):
    def test_official_binaries_accept_configuration(self):
        a = o.parse(["render", "--output", "/tmp/unused"])
        with tempfile.TemporaryDirectory() as tmp:
            alloy = Path(tmp) / "config.alloy"
            alloy.write_text(o.alloy_config(a))
            subprocess.run([ALLOY, "validate", alloy], check=True)
            loki = Path(tmp) / "loki.yml"
            loki.write_text(o.loki_config(a).replace("/var/lib/loki", tmp))
            subprocess.run([LOKI, f"-config.file={loki}", "-verify-config", "-log.level=warn"],
                           check=True)

    def test_pipeline_end_to_end(self):
        a = o.parse(["render", "--output", "/tmp/unused", "--loki-port", str(free_port()),
                     "--loki-grpc-port", str(free_port())])
        with tempfile.TemporaryDirectory() as tmp:
            tmp = Path(tmp)
            (tmp / "core.log").write_text(
                "2026-10-27 10:00:01.456 ERROR 1 --- [http-1] it.csa.Core : errore password=Segreta1 "
                "Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ4In0.firma\n"
                "java.lang.IllegalStateException: boom\n\tat it.csa.Foo.bar(Foo.java:10)\n"
                "2026-10-27 10:00:02.000  INFO 1 --- [main] it.csa.Core : fine\n")
            (tmp / "pg.log").write_text("2026-10-27 10:00:05.000 CET [9] WARNING:  attenzione\n")
            targets = ", ".join(
                f'{{__path__ = "{tmp / name}", instance = "test", service = "{service}"}}'
                for name, service in (("core.log", "sinergia-core"), ("pg.log", "postgres"),
                                      ("core.log", "")))
            (tmp / "test.alloy").write_text(
                f'loki.source.file "t" {{\n  targets = [{targets}]\n  tail_from_end = false\n'
                f"  forward_to = [loki.process.sinergia.receiver]\n}}\n"
                + o.alloy_process_block("test") + o.alloy_write_block(a.loki_port))
            (tmp / "loki.yml").write_text(o.loki_config(a).replace("/var/lib/loki", str(tmp / "loki")))
            procs = [subprocess.Popen([LOKI, f"-config.file={tmp / 'loki.yml'}"],
                                      stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)]
            try:
                self.wait(f"http://127.0.0.1:{a.loki_port}/ready", "ready")
                procs.append(subprocess.Popen(
                    [ALLOY, "run", f"--server.http.listen-addr=127.0.0.1:{free_port()}",
                     f"--storage.path={tmp / 'alloy'}", tmp / "test.alloy"],
                    stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL))
                streams = []
                for _ in range(30):
                    streams = self.query(a.loki_port, '{instance="test"}')
                    if len(streams) >= 3:
                        break
                    time.sleep(2)
            finally:
                for proc in procs:
                    proc.terminate()
                    proc.wait(30)
        found = {(s["stream"]["service"], s["stream"].get("level")): [v[1] for v in s["values"]]
                 for s in streams}
        self.assertEqual(set(found), {("sinergia-core", "ERROR"), ("sinergia-core", "INFO"),
                                      ("postgres", "WARN")})
        error = found[("sinergia-core", "ERROR")]
        self.assertEqual(len(error), 1)
        self.assertIn("\tat it.csa.Foo.bar", error[0])
        self.assertNotIn("Segreta1", error[0])
        self.assertNotIn("eyJ", error[0])

    @staticmethod
    def wait(url, expect):
        for _ in range(60):
            try:
                with urllib.request.urlopen(url, timeout=2) as response:
                    if expect in response.read().decode():
                        return
            except OSError:
                pass
            time.sleep(1)
        raise AssertionError(f"{url} non pronto")

    @staticmethod
    def query(port, expr):
        params = urllib.parse.urlencode({"query": expr, "limit": 100,
                                         "start": int((time.time() - 3600) * 1e9)})
        url = f"http://127.0.0.1:{port}/loki/api/v1/query_range?{params}"
        with urllib.request.urlopen(url, timeout=10) as response:
            return json.loads(response.read())["data"]["result"]


if __name__ == "__main__":
    unittest.main()
