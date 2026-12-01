import hashlib
import io
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import urllib.error

import download
import prepare


DATA = b"verified bundle fixture with more than one range"
SHA = hashlib.sha256(DATA).hexdigest()
CHECKSUM = (SHA + "  " + download.FILENAME + "\n").encode()
URL = "https://download.example/file.zip"


class Response(io.BytesIO):
    def __init__(self, data, status=200, headers=None, url=URL):
        super().__init__(data)
        self.status, self.headers, self.url = status, headers or {}, url

    def geturl(self):
        return self.url


def opener(request, **_):
    if request.full_url.endswith(".sha256"):
        return Response(CHECKSUM)
    start, end = map(int, request.headers["Range"].removeprefix("bytes=").split("-"))
    return Response(DATA[start:end + 1], 206, {"Content-Range": f"bytes {start}-{end}/{len(DATA)}"})


class DownloadTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.file = Path(self.temp.name) / "bundle.zip"

    def run_download(self, custom=opener, **kwargs):
        return download.download(URL, URL + ".sha256", self.file,
                                 expected_size=len(DATA), expected_sha=SHA,
                                 chunk_size=8, opener=custom, pause=lambda _: None, **kwargs)

    def test_multiple_ranges_verified_and_no_partials(self):
        self.run_download()
        self.assertEqual(self.file.read_bytes(), DATA)
        self.assertEqual(list(self.file.parent.glob("*.part")), [])

    def test_wrong_remote_checksum_refused(self):
        with self.assertRaisesRegex(ValueError, "Checksum remoto"):
            self.run_download(lambda *_, **__: Response(b"bad"))
        self.assertFalse(self.file.exists())
        self.assertEqual(list(self.file.parent.iterdir()), [])

    def test_corrupt_archive_never_published(self):
        def corrupt(request, **kw):
            result = opener(request, **kw)
            if result.status == 206:
                result = Response(b"x" * len(result.getvalue()), 206, result.headers)
            return result
        with self.assertRaisesRegex(ValueError, "Integrità"):
            self.run_download(corrupt)
        self.assertEqual(list(self.file.parent.iterdir()), [])

    def test_existing_destination_never_overwritten(self):
        self.file.write_bytes(b"keep")
        with self.assertRaisesRegex(ValueError, "esistente"):
            self.run_download()
        self.assertEqual(self.file.read_bytes(), b"keep")

    def test_ignored_range_refused(self):
        def ignore_range(request, **kw):
            return opener(request, **kw) if request.full_url.endswith(".sha256") else Response(DATA)
        with self.assertRaisesRegex(ValueError, "Range"):
            self.run_download(ignore_range)
        self.assertEqual(list(self.file.parent.iterdir()), [])

    def test_oversize_range_refused(self):
        def oversized(request, **kw):
            result = opener(request, **kw)
            return Response(result.getvalue() + b"x", 206, result.headers) if result.status == 206 else result
        with self.assertRaisesRegex(ValueError, "intervallo"):
            self.run_download(oversized)
        self.assertFalse(self.file.exists())

    def test_interrupted_range_is_retried_without_duplicate_bytes(self):
        attempts = 0
        class Interrupted(Response):
            def read(self, size=-1):
                if self.tell():
                    raise OSError("interrupted")
                return super().read(2)
        def retry(request, **kw):
            nonlocal attempts
            result = opener(request, **kw)
            if result.status == 206:
                attempts += 1
                if attempts == 1:
                    return Interrupted(result.getvalue(), 206, result.headers)
            return result
        self.run_download(retry)
        self.assertEqual(self.file.read_bytes(), DATA)
        self.assertGreater(attempts, (len(DATA) + 7) // 8)

    def test_expired_link_fails_without_publishing(self):
        def expired(request, **kw):
            if request.full_url.endswith(".sha256"):
                return opener(request, **kw)
            raise urllib.error.HTTPError(URL, 410, "gone", {}, None)
        with self.assertRaisesRegex(ValueError, "410"):
            self.run_download(expired)
        self.assertEqual(list(self.file.parent.iterdir()), [])

    def test_persistent_interruption_removes_partial(self):
        def unavailable(request, **kw):
            if request.full_url.endswith(".sha256"):
                return opener(request, **kw)
            raise OSError("unavailable")
        with self.assertRaisesRegex(ValueError, "tre tentativi"):
            self.run_download(unavailable)
        self.assertEqual(list(self.file.parent.iterdir()), [])

    def test_no_http_or_embedded_credentials(self):
        for url in ("http://example.com/file", "https://user:password@example.com/file"):
            with self.subTest(url=url), self.assertRaises(ValueError):
                download.download(url, URL + ".sha256", self.file, opener=opener)
        self.assertFalse(self.file.exists())

    def test_https_downgrade_refused(self):
        with self.assertRaisesRegex(ValueError, "HTTPS"):
            self.run_download(lambda *_, **__: Response(CHECKSUM, url="http://example.com/sha"))
        self.assertFalse(self.file.exists())


class PrepareTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.source = self.root / "generated-artifacts/original" / download.FILENAME
        self.source.parent.mkdir(parents=True)
        self.source.write_bytes(DATA)
        self.source.with_name(self.source.name + ".sha256").write_bytes(CHECKSUM)
        self.output = self.root / "generated-artifacts/public"
        self.policy = {
            "enabled": True, "filename": download.FILENAME, "bytes": len(DATA),
            "sha256": SHA, "ttlSeconds": 86400, "routePrefix": "/transfer/fixture",
            "localArchive": str(self.source.relative_to(self.root)), "sourceUrl": URL,
        }

    def build(self):
        return prepare.prepare(self.policy, self.output, self.root, clock=lambda: 1000)

    def test_only_two_files_and_receipt_original_unchanged(self):
        receipt = self.build()
        self.assertEqual(receipt["expiresAt"], 87400)
        self.assertEqual(set(p.name for p in self.output.iterdir()),
                         {download.FILENAME, download.FILENAME + ".sha256", "receipt.json"})
        self.assertEqual(self.source.read_bytes(), DATA)
        self.assertEqual((self.output / download.FILENAME).read_bytes(), DATA)
        self.assertEqual((self.output / (download.FILENAME + ".sha256")).read_bytes(), CHECKSUM)

    def test_rebuild_does_not_renew_or_overwrite(self):
        self.build()
        old = (self.output / "receipt.json").read_bytes()
        with self.assertRaisesRegex(ValueError, "già presente"):
            self.build()
        self.assertEqual((self.output / "receipt.json").read_bytes(), old)

    def test_bad_archive_refused_and_output_cleaned(self):
        self.source.write_bytes(b"wrong")
        with self.assertRaisesRegex(ValueError, "non corrispondente"):
            self.build()
        self.assertFalse(self.output.exists())
        self.assertEqual(list(self.output.parent.glob(".public-transfer-*")), [])

    def test_symlink_source_refused(self):
        self.source.unlink()
        self.source.symlink_to(self.source.with_name(self.source.name + ".sha256"))
        with self.assertRaisesRegex(ValueError, "non regolare"):
            self.build()
        self.assertFalse(self.output.exists())

    def test_bad_checksum_refused(self):
        self.source.with_name(self.source.name + ".sha256").write_bytes(b"wrong")
        with self.assertRaisesRegex(ValueError, "Checksum originale"):
            self.build()
        self.assertFalse(self.output.exists())

    def test_disabled_build_never_copies_the_archive(self):
        self.policy["enabled"] = False
        receipt = self.build()
        self.assertEqual(receipt["files"], {})
        self.assertEqual([p.name for p in self.output.iterdir()], ["receipt.json"])

    def test_size_or_expiration_or_path_invalid(self):
        for key, bad in (("ttlSeconds", 86401), ("ttlSeconds", 0), ("bytes", -1),
                         ("localArchive", "../private/key"), ("filename", "../file.zip"),
                         ("sourceUrl", "http://example.com/file"), ("routePrefix", "/../")):
            with self.subTest(key=key, bad=bad):
                policy = {**self.policy, key: bad}
                with self.assertRaises(ValueError):
                    prepare.prepare(policy, self.output, self.root)
                self.assertFalse(self.output.exists())

    def test_remote_fallback_is_verified(self):
        self.source.unlink()
        def remote(url, size, target=None):
            body = CHECKSUM if url.endswith(".sha256") else DATA
            self.assertEqual(size, len(body))
            if target is not None:
                target.write(body)
            else:
                return body
        with patch.object(prepare, "get_remote", remote):
            self.build()
        self.assertEqual((self.output / download.FILENAME).read_bytes(), DATA)


if __name__ == "__main__":
    unittest.main()
