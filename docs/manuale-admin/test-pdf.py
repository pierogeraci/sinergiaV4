#!/usr/bin/env python3
"""Test documentali su artefatto completo; nessun servizio applicativo."""
import hashlib
import importlib.util
import json
from pathlib import Path
import unittest
import zipfile
import pymupdf

WORK = Path(__file__).resolve().parent
ROOT = WORK.parents[1]
spec = importlib.util.spec_from_file_location("manual_pdf_check", WORK / "verifica-manuale.py")
check = importlib.util.module_from_spec(spec)
spec.loader.exec_module(check)


class ManualPDFTests(unittest.TestCase):
    def test_complete_pdf_matches_markdown(self):
        result = check.pdf_check(check.SOURCE.read_text())
        self.assertFalse(result["failures"])
        self.assertEqual(len(result["bookmarks"]), 17)

    def test_complete_source_inventory(self):
        rows, sources, missing, methods = check.inventory(check.SOURCE.read_text())
        self.assertFalse(missing)
        self.assertEqual(len(methods), 31)
        self.assertGreater(len(sources), 100)

    def test_pdf_contains_no_unembedded_text_font(self):
        doc = pymupdf.open(check.PDF)
        used = set()
        for page in doc:
            for block in page.get_text("dict")["blocks"]:
                for line in block.get("lines", []):
                    for span in line["spans"]:
                        used.add(span["font"])
        self.assertTrue(used)
        self.assertTrue(all(font.startswith("DejaVu") for font in used), used)

    def test_archive_contains_exact_pdf_and_formats(self):
        with zipfile.ZipFile(ROOT / "docs/wiki-riscrittura/sinergia-wiki-pubblicabile.zip") as z:
            names = z.namelist()
            for suffix in ("md", "html", "pdf"):
                self.assertIn(f"manuale-admin-sinergia.{suffix}", names)
            self.assertEqual(z.read("manuale-admin-sinergia.pdf"), check.PDF.read_bytes())
            self.assertFalse(any("OLD" in Path(name).parts for name in names))
            self.assertNotIn("genera-manuale-rest.py", names)

    def test_compilation_report_is_current_and_non_executing(self):
        report = json.loads((WORK / "esito-esempi.json").read_text())
        self.assertEqual(report["markdown_sha256"],
                         hashlib.sha256(check.SOURCE.read_bytes()).hexdigest())
        self.assertEqual(len(report["compiled"]), 8)
        self.assertEqual(report["executed"], [])


if __name__ == "__main__":
    unittest.main()