#!/usr/bin/env python3
"""Controlli rapidi sui contratti di traduzione Admin/editor, senza browser."""
import hashlib
import json
import re
import tempfile
import unittest
from pathlib import Path

from collect_editor_i18n import ASSETS, check_dictionaries


def leaves(value, prefix=""):
    result = set()
    for key, child in value.items():
        path = f"{prefix}.{key}" if prefix else key
        result.update(leaves(child, path) if isinstance(child, dict) else {path})
    return result


class EditorI18nTest(unittest.TestCase):
    def test_bundled_version_and_catalogues(self):
        self.assertEqual([], check_dictionaries()[2])

    def test_new_version_requires_review(self):
        self.assertTrue(check_dictionaries(expected_version="next-version")[2])

    def test_admin_keys_and_interpolation_parameters_match(self):
        en = json.loads((ASSETS / "i18n/en.json").read_text())
        it = json.loads((ASSETS / "i18n/it-IT.json").read_text())
        self.assertEqual(leaves(en["bpmn"]), leaves(it["bpmn"]))

        def compare(a, b):
            for key in a:
                if isinstance(a[key], dict):
                    compare(a[key], b[key])
                else:
                    self.assertEqual(set(re.findall(r"{{(.*?)}}", a[key])),
                                     set(re.findall(r"{{(.*?)}}", b[key])), key)
        compare(en["bpmn"], it["bpmn"])
        component = ASSETS.parents[0] / "app/modules/bpmn-editor"
        for path in (component / "bpmn-editor.component.ts", component / "bpmn-editor.component.html"):
            for key in re.findall(r"'(bpmn\.ui\.[A-Za-z.]*[A-Za-z])'", path.read_text()):
                self.assertIn(key.removeprefix("bpmn."), leaves(en["bpmn"]), key)

    def test_backend_bpmn_error_codes_have_both_translations(self):
        codes_file = ASSETS.parents[2] / (
            "sinergia-engine/src/main/java/it/csa/sinergia/engine/domain/exception/BusinessExceptionErrorCode.java")
        codes = set(re.findall(r'"(BPMN_[A-Z_]+)"', codes_file.read_text()))
        for language in ("en", "it-IT"):
            outcomes = json.loads((ASSETS / f"i18n/{language}.json").read_text())["outcome"]
            self.assertFalse(codes - outcomes.keys(), f"{language}: {codes - outcomes.keys()}")

    def test_guard_rejects_missing_keys_version_and_modified_asset(self):
        with tempfile.TemporaryDirectory() as directory:
            assets = Path(directory)
            vendor = assets / "vendor/kie-bpmn"
            catalogues = assets / "bpmn-editor/i18n"
            vendor.mkdir(parents=True)
            catalogues.mkdir(parents=True)
            (vendor / "index.js").write_bytes(b"editor")
            (vendor / "host.html").write_text(
                f'<script src="index.js?v={hashlib.sha256(b"editor").hexdigest()[:16]}"></script>')
            (vendor / "version.json").write_text(json.dumps({
                "editorVersion": "test", "sha256": hashlib.sha256(b"editor").hexdigest()}))
            for language in ("en", "it-IT"):
                (catalogues / f"{language}.json").write_text(json.dumps({
                    "editorVersion": "test", "translations": {"Name": language}}))
            self.assertEqual([], check_dictionaries(assets)[2])
            (catalogues / "it-IT.json").write_text(json.dumps({
                "editorVersion": "old", "translations": {}}))
            errors = check_dictionaries(assets)[2]
            self.assertTrue(any("editorVersion" in error for error in errors))
            self.assertTrue(any("chiavi mancanti" in error for error in errors))
            (vendor / "index.js").write_bytes(b"new-editor")
            errors = check_dictionaries(assets)[2]
            self.assertTrue(any("asset" in error for error in errors))
            self.assertTrue(any("host.html" in error for error in errors))


if __name__ == "__main__":
    unittest.main()
