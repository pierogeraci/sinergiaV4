#!/usr/bin/env python3
"""Riusa il renderer editoriale Admin, senza alterare il manuale Admin."""
import argparse
import importlib.util
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
loader = importlib.util.spec_from_file_location("renderer", ROOT / "docs/manuale-admin/genera-pdf.py")
renderer = importlib.util.module_from_spec(loader)
loader.loader.exec_module(renderer)
renderer.SOURCE = ROOT / "sinergia-wiki/manuale-api-esterna-sinergia.md"
renderer.OUTPUT = ROOT / "sinergia-wiki/manuale-api-esterna-sinergia.pdf"

# Il renderer condiviso contiene testi editoriali Admin. Personalizzarli nel
# singolo oggetto Paragraph, senza copiare e divergere il motore di impaginazione.
class ApiParagraph(renderer.Paragraph):
    def __init__(self, text, *args, **kwargs):
        if isinstance(text, str):
            text = text.replace("Manuale completo<br/>Admin Sinergia",
                                "Manuale API esterna<br/>Sinergia")
            text = text.replace("Configurazione applicativa · SinergiaSDK · Regole · Workflow",
                                "Integrazione sistemi esterni · REST · JWT · API key · HL7")
            text = text.replace("Guida operativa e riferimento tecnico in italiano",
                                "Guida operativa in italiano · sinergia-api 1.9.0 · contratto /v1/api")
        super().__init__(text, *args, **kwargs)
renderer.Paragraph = ApiParagraph

# Le schede REST hanno cinque colonne: dare spazio alle descrizioni evita
# colonne strette con identificatori spezzati e molte righe poco leggibili.
class ApiTable(renderer.Table):
    def __init__(self, data, *args, **kwargs):
        if data and len(data[0]) == 5:
            kwargs["colWidths"] = [
                renderer.CONTENT_WIDTH * ratio for ratio in (0.20, 0.09, 0.11, 0.12, 0.48)]
        super().__init__(data, *args, **kwargs)
renderer.Table = ApiTable

BaseDocument = renderer.ManualDocument
class ApiDocument(BaseDocument):
    def __init__(self, filename):
        super().__init__(filename)
        self.title = "Manuale API esterna Sinergia / CSA"
        self.subject = "Edizione 1 · 4 ottobre 2026 · sinergia-api 1.9.0"

    def footer(self, canvas, doc):
        canvas.saveState()
        if doc.page > 1:
            canvas.setStrokeColor(renderer.colors.HexColor("#dce5ec"))
            canvas.line(renderer.MARGIN, 35, renderer.WIDTH - renderer.MARGIN, 35)
            canvas.setFont("ManualSans", 7.3)
            canvas.setFillColor(renderer.INK)
            canvas.drawString(renderer.MARGIN, 23, "Sinergia / CSA · API esterna 1.9.0 · Edizione 1")
            canvas.drawRightString(renderer.WIDTH - renderer.MARGIN, 23, str(doc.page))
        canvas.restoreState()
renderer.ManualDocument = ApiDocument

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--font-dir", type=Path, default=Path("/usr/share/fonts/truetype/dejavu"))
    renderer.build(parser.parse_args().font_dir)