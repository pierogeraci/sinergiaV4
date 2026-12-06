#!/usr/bin/env python3
"""Test offline della conversione e dei controlli di sincronizzazione."""
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch
import importlib.util
import unittest
from bs4 import BeautifulSoup

spec = importlib.util.spec_from_file_location(
    "sinergia_html_test", Path(__file__).with_name("genera-html.py"))
builder = importlib.util.module_from_spec(spec)
spec.loader.exec_module(builder)


class HtmlDocumentationTests(unittest.TestCase):
    def setUp(self):
        self.temp = TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.override = patch.object(builder, "WIKI", self.root)
        self.override.start()
        (self.root / "README.md").write_text("# Indice\n\n[Pagina](pagina.md#dettaglio)\n")
        (self.root / "pagina.md").write_text(
            '# Pagina\n\n[Indice](README.md#indice)\n\n'
            '<a id="salva"></a>\n\n## Dettaglio\n\n'
            '| Campo | Valore |\n| --- | --- |\n| Nome | Sinergia |\n\n'
            '```java\nList<String> url = "pagina.md";\n```\n\n'
            '## Dettaglio\n\nUltima sezione.\n')

    def tearDown(self):
        self.override.stop()
        self.temp.cleanup()

    def test_content_links_tables_code_and_anchors(self):
        count, errors = builder.build()
        self.assertEqual((count, errors), (2, []))
        page = BeautifulSoup((self.root / "pagina.html").read_text(), "html.parser")
        self.assertEqual(page.article.pre.code.get_text(), 'List<String> url = "pagina.md";\n')
        self.assertEqual(page.article.table.td.get_text(), "Nome")
        self.assertEqual(page.article.a["href"], "index.html#indice")
        self.assertIsNotNone(page.find(id="salva"))
        self.assertIsNotNone(page.find(id="dettaglio"))
        self.assertIsNotNone(page.find(id="dettaglio-1"))
        self.assertEqual(builder.build(check=True), (2, []))

    def test_missing_html_is_rejected(self):
        _, errors = builder.build(check=True)
        self.assertEqual(set(errors), {"index.html", "pagina.html"})

    def test_markdown_only_update_is_rejected(self):
        builder.build()
        (self.root / "pagina.md").write_text("# Pagina\n\nContenuto aggiornato.\n")
        self.assertIn("pagina.html", builder.build(check=True)[1])
        builder.build()
        self.assertFalse(builder.build(check=True)[1])

    def test_html_only_update_is_rejected(self):
        builder.build()
        target = self.root / "pagina.html"
        target.write_text(target.read_text().replace("Ultima sezione.", "Testo solo HTML."))
        self.assertIn("pagina.html", builder.build(check=True)[1])

    def test_archive_is_not_converted_and_orphans_not_deleted(self):
        archive = self.root / "OLD"
        archive.mkdir()
        (archive / "pagina.md").write_text("# Fonte archivio\n")
        orphan = self.root / "manuale-extra.html"
        orphan.write_text("<h1>Non cancellare</h1>")
        count, errors = builder.build()
        self.assertEqual(count, 2)
        self.assertEqual(errors, ["manuale-extra.html (senza sorgente Markdown)"])
        self.assertTrue(orphan.is_file())
        self.assertFalse((archive / "pagina.html").exists())


if __name__ == "__main__":
    unittest.main()