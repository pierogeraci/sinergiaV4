#!/usr/bin/env python3
"""Server statico/proxy delle UI: compressione, cache del bundle BPMN versionato, timeout della pubblicazione."""
import gzip
import hashlib
import http.client
import http.server
import json
import os
import shutil
import socket
import subprocess
import tempfile
import threading
import time
import unittest
from pathlib import Path

SCRIPT = Path(os.environ.get("SINERGIA_SOURCE", Path(__file__).resolve().parents[2])) / "sinergia-infra/scripts/serve-ui.js"


def free_port():
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


class SlowBackend(http.server.BaseHTTPRequestHandler):
    def _reply(self):
        time.sleep(1.0)
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        try:
            self.wfile.write(b'{"status":"PUBLISHED"}')
        except BrokenPipeError:
            pass  # il proxy ha già chiuso per timeout: è l'esito atteso

    do_GET = do_POST = _reply

    def log_message(self, *args):
        pass


class ServeUiTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = tempfile.TemporaryDirectory()
        root = Path(cls.tmp.name)
        (root / "index.html").write_text("<html></html>")
        vendor = root / "assets/vendor/kie-bpmn"
        vendor.mkdir(parents=True)
        cls.bundle = b"console.log('editor');\n" * 2000
        (vendor / "index.js").write_bytes(cls.bundle)
        cls.sha = hashlib.sha256(cls.bundle).hexdigest()
        (vendor / "version.json").write_text(json.dumps({"editorVersion": "t", "sha256": cls.sha}))
        (root / "small.js").write_text("x")
        branding = Path(cls.tmp.name + "-branding")
        cls.branding = branding
        branding.mkdir()
        (branding / "cliente-logo.svg").write_text("<svg xmlns='http://www.w3.org/2000/svg'/>")
        (branding / "note.txt").write_text("non servito")
        (Path(cls.tmp.name).parent / (Path(cls.tmp.name).name + "-segreto.svg")).write_text("segreto")
        (branding / "link.svg").symlink_to(Path(cls.tmp.name).parent / (Path(cls.tmp.name).name + "-segreto.svg"))
        cls.backend = http.server.ThreadingHTTPServer(("127.0.0.1", 0), SlowBackend)
        threading.Thread(target=cls.backend.serve_forever, daemon=True).start()
        cls.port = free_port()
        env = {**os.environ, "SINERGIA_UI_PORT": str(cls.port), "SINERGIA_UI_HOST": "127.0.0.1",
               "SINERGIA_ADMIN_API_TARGET": f"http://127.0.0.1:{cls.backend.server_port}",
               "SINERGIA_UI_PROXY_TIMEOUT_MS": "300", "SINERGIA_UI_PUBLICATION_TIMEOUT_MS": "5000",
               "SINERGIA_BRANDING_DIR": str(branding)}
        cls.proc = subprocess.Popen(["node", str(SCRIPT), "admin", str(root)], env=env,
                                    stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
        assert "ready" in cls.proc.stdout.readline()

    @classmethod
    def tearDownClass(cls):
        cls.proc.terminate()
        cls.proc.wait()
        cls.backend.shutdown()
        shutil.rmtree(cls.branding)
        (Path(cls.tmp.name).parent / (Path(cls.tmp.name).name + "-segreto.svg")).unlink()
        cls.tmp.cleanup()

    def request(self, method, path, headers=None):
        conn = http.client.HTTPConnection("127.0.0.1", self.port, timeout=10)
        conn.request(method, path, headers=headers or {})
        r = conn.getresponse()
        body = r.read()
        conn.close()
        return r, body

    def test_gzip_when_accepted_and_plain_otherwise(self):
        r, body = self.request("GET", "/assets/vendor/kie-bpmn/index.js", {"Accept-Encoding": "gzip, br"})
        self.assertEqual(r.getheader("Content-Encoding"), "gzip")
        self.assertEqual(r.getheader("Vary"), "Accept-Encoding")
        self.assertEqual(gzip.decompress(body), self.bundle)
        self.assertLess(len(body), len(self.bundle) // 10)
        r, body = self.request("GET", "/assets/vendor/kie-bpmn/index.js")
        self.assertIsNone(r.getheader("Content-Encoding"))
        self.assertEqual(body, self.bundle)
        r, _ = self.request("GET", "/small.js", {"Accept-Encoding": "gzip"})
        self.assertIsNone(r.getheader("Content-Encoding"))

    def test_permanent_cache_only_for_matching_version(self):
        path = "/assets/vendor/kie-bpmn/index.js"
        r, _ = self.request("GET", f"{path}?v={self.sha[:16]}")
        self.assertEqual(r.getheader("Cache-Control"), "public, max-age=31536000, immutable")
        for query in ("", "?v=0000000000000000", f"?v={self.sha[:8]}"):
            r, _ = self.request("GET", path + query)
            self.assertEqual(r.getheader("Cache-Control"), "no-store", query)
        r, _ = self.request("GET", f"/assets/vendor/kie-bpmn/version.json?v={self.sha[:16]}")
        self.assertEqual(r.getheader("Cache-Control"), "no-store")

    def test_publication_waits_longer_than_other_api_calls(self):
        r, _ = self.request("GET", "/api/bpmn-process")
        self.assertEqual(r.status, 502)
        r, body = self.request("POST", "/api/bpmn-process/abc/publish")
        self.assertEqual((r.status, json.loads(body)["status"]), (200, "PUBLISHED"))
        r, _ = self.request("POST", "/api/bpmn-process/abc/other")
        self.assertEqual(r.status, 502)

    def test_branding_serves_only_images_inside_the_folder(self):
        r, body = self.request("GET", "/branding/cliente-logo.svg")
        self.assertEqual((r.status, r.getheader("Content-Type")), (200, "image/svg+xml"))
        self.assertIn("sandbox", r.getheader("Content-Security-Policy"))
        self.assertEqual(r.getheader("Cache-Control"), "no-store")
        self.assertTrue(body.startswith(b"<svg"))
        for path in ("/branding/assente.svg", "/branding/note.txt", "/branding/..%2fsmall.js",
                     "/branding/..%2f" + Path(self.tmp.name).name + "-segreto.svg",
                     "/branding/link.svg", "/branding/"):
            r, body = self.request("GET", path)
            self.assertEqual(r.status, 404, path)
            self.assertNotIn(b"segreto", body)
        r, _ = self.request("POST", "/branding/cliente-logo.svg")
        self.assertEqual(r.status, 405)


if __name__ == "__main__":
    unittest.main()
