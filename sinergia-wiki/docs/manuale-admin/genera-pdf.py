#!/usr/bin/env python3
"""PDF completo dal solo Markdown mantenuto: no backend, rete o DB."""
from pathlib import Path
import hashlib
import html
import re
import importlib.util
import argparse
import textwrap

import markdown
from bs4 import BeautifulSoup, NavigableString
from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (
    BaseDocTemplate, PageTemplate, Frame, Paragraph, Spacer, PageBreak,
    Table, TableStyle, Preformatted,
)
from reportlab.platypus.tableofcontents import TableOfContents
from svglib.svglib import svg2rlg

ROOT = Path(__file__).resolve().parents[2]
WIKI = ROOT / "sinergia-wiki"
SOURCE = WIKI / "manuale-admin-sinergia.md"
OUTPUT = WIKI / "manuale-admin-sinergia.pdf"
COVER = {"title": "Manuale completo<br/>Admin Sinergia",
         "subtitle": "Configurazione applicativa · SinergiaSDK · Regole · Workflow",
         "edition": "Edizione 1 · 4 ottobre 2026",
         "footer": "Sinergia / CSA · Manuale Admin · Edizione 1"}
WIDTH, HEIGHT = A4
MARGIN = 48
CONTENT_WIDTH = WIDTH - 2 * MARGIN
INK = colors.HexColor("#20344a")
ACCENT = colors.HexColor("#24618b")
LIGHT = colors.HexColor("#edf3f8")


def fonts(directory):
    for name, filename in {
        "ManualSans": "DejaVuSans.ttf",
        "ManualBold": "DejaVuSans-Bold.ttf",
        "ManualItalic": "DejaVuSans.ttf",
        "ManualMono": "DejaVuSansMono.ttf",
        "DejaVu Sans": "DejaVuSans.ttf",
    }.items():
        path = directory / filename
        if not path.is_file():
            raise FileNotFoundError(f"Font richiesto: {path}")
        pdfmetrics.registerFont(TTFont(name, str(path)))
    pdfmetrics.registerFontFamily("ManualSans", normal="ManualSans",
                                 bold="ManualBold", italic="ManualItalic",
                                 boldItalic="ManualBold")


STYLES = {
    "body": ParagraphStyle("body", fontName="ManualSans", fontSize=9.6,
                           leading=15, spaceAfter=9, textColor=INK,
                           splitLongWords=True, allowWidows=0, allowOrphans=0),
    "table": ParagraphStyle("table", fontName="ManualSans", fontSize=8.0,
                            leading=11.5, textColor=INK, splitLongWords=True),
    "code": ParagraphStyle("code", fontName="ManualMono", fontSize=7.1,
                           leading=10, spaceAfter=0, textColor=INK,
                           backColor=LIGHT, borderPadding=6),
    "h1": ParagraphStyle("h1", fontName="ManualBold", fontSize=29, leading=37,
                         textColor=INK, spaceAfter=20),
    "h2": ParagraphStyle("h2", fontName="ManualBold", fontSize=21, leading=28,
                         textColor=ACCENT, spaceBefore=15, spaceAfter=16,
                         keepWithNext=True),
    "h3": ParagraphStyle("h3", fontName="ManualBold", fontSize=16, leading=22,
                         textColor=ACCENT, spaceBefore=20, spaceAfter=12,
                         keepWithNext=True),
    "h4": ParagraphStyle("h4", fontName="ManualBold", fontSize=11.5, leading=17,
                         textColor=INK, spaceBefore=12, spaceAfter=7,
                         keepWithNext=True),
}


class ManualDocument(BaseDocTemplate):
    def __init__(self, filename):
        super().__init__(filename, pagesize=A4, leftMargin=MARGIN,
                         rightMargin=MARGIN, topMargin=50, bottomMargin=48,
                         title="Manuale completo Admin Sinergia",
                         author="CSA", subject="Edizione 1 · 4 ottobre 2026",
                         keywords="source-sha256:" + hashlib.sha256(
                             SOURCE.read_bytes()).hexdigest(),
                         pageCompression=1)
        frame = Frame(MARGIN, 48, CONTENT_WIDTH, HEIGHT - 98,
                      leftPadding=0, rightPadding=0, topPadding=0, bottomPadding=0)
        self.addPageTemplates(PageTemplate("manual", [frame], onPage=self.footer))

    def footer(self, canvas, doc):
        canvas.saveState()
        if doc.page > 1:
            canvas.setStrokeColor(colors.HexColor("#dce5ec"))
            canvas.line(MARGIN, 35, WIDTH - MARGIN, 35)
            canvas.setFont("ManualSans", 7.3)
            canvas.setFillColor(INK)
            canvas.drawString(MARGIN, 23, COVER["footer"])
            canvas.drawRightString(WIDTH - MARGIN, 23, str(doc.page))
        canvas.restoreState()

    def afterFlowable(self, flowable):
        if not isinstance(flowable, Paragraph) or not hasattr(flowable, "heading_level"):
            return
        key = flowable.anchor
        self.canv.bookmarkPage(key)
        level = flowable.heading_level
        # Copertina, indice e premessa non sono capitoli concorrenti.
        if level in (2, 3):
            self.canv.addOutlineEntry(flowable.getPlainText(), key, level=level-2,
                                      closed=False)
            self.notify("TOCEntry", (level-2, flowable.getPlainText(),
                                    self.page, key))


def inline(node):
    if isinstance(node, NavigableString):
        return html.escape(str(node))
    tag = node.name
    if tag == "img":
        return ""
    content = "".join(inline(child) for child in node.children)
    if tag == "code":
        return f'<font name="ManualMono">{content}</font>'
    if tag in ("strong", "b"):
        return f"<b>{content}</b>"
    if tag in ("em", "i"):
        return f"<i>{content}</i>"
    if tag == "br":
        return "<br/>"
    if tag == "a":
        href = node.get("href", "")
        if not href and node.get("id"):
            # Ancora esplicita del Markdown (<a id="x"></a>): destinazione dei link interni.
            return f'<a name="{html.escape(node["id"], quote=True)}"/>'
        if href.startswith("#"):
            return f'<link href="{html.escape(href, quote=True)}" color="#24618b">{content}</link>'
        # Il PDF è autonomo; non contiene collegamenti relativi che si rompano
        # spostando il file. Gli approfondimenti restano leggibili come titoli.
        if href.startswith(("https://", "http://")):
            return f'<link href="{html.escape(href, quote=True)}" color="#24618b">{content}</link>'
    return content


def flowables(node, anchors):
    tag = node.name
    if tag in ("h2", "h3", "h4", "h5", "h6"):
        level = int(tag[1])
        result = []
        if level == 2:
            result.append(PageBreak())
        p = Paragraph(inline(node), STYLES[f"h{min(level, 4)}"])
        p.heading_level, p.anchor = level, anchors.pop(0)
        result.append(p)
        return result
    if tag == "p" and node.find("img"):
        result = []
        for img in node.find_all("img"):
            asset = (WIKI / img["src"]).resolve()
            if not asset.is_relative_to(WIKI / "assets") or asset.suffix != ".svg":
                raise ValueError("Diagramma locale SVG richiesto")
            drawing = svg2rlg(str(asset))
            if drawing is None:
                raise ValueError(f"SVG non convertito: {asset.name}")
            scale = min(CONTENT_WIDTH / drawing.width, 290 / drawing.height)
            drawing.scale(scale, scale)
            drawing.width *= scale
            drawing.height *= scale
            result += [drawing, Spacer(1, 8),
                       Paragraph(html.escape(img.get("alt", "")), STYLES["table"]),
                       Spacer(1, 12)]
        return result
    if tag == "p":
        return [Paragraph(inline(node), STYLES["body"])]
    if tag == "pre":
        code = node.get_text().rstrip("\n")
        if node.find("code") and "language-mermaid" in node.code.get("class", []):
            raise ValueError("Diagramma Mermaid non reso")
        lines = []
        for line in code.splitlines():
            wrapped = textwrap.wrap(line, width=108, replace_whitespace=False,
                                    drop_whitespace=False, break_long_words=True,
                                    break_on_hyphens=False) or [""]
            lines.extend(wrapped)
        for line in lines:
            if pdfmetrics.stringWidth(line, "ManualMono", 7.1) > CONTENT_WIDTH - 12:
                raise ValueError("Linea codice troppo lunga")
        return [Preformatted("\n".join(lines), STYLES["code"]),
                Spacer(1, 12)]
    if tag in ("ul", "ol"):
        result = []
        for index, li in enumerate(node.find_all("li", recursive=False), 1):
            marker = f"{index}." if tag == "ol" else "•"
            result.append(Paragraph(f"{marker} {inline(li)}", STYLES["body"]))
        return result
    if tag == "table":
        rows = []
        for tr in node.find_all("tr"):
            rows.append([Paragraph(inline(cell), STYLES["table"])
                         for cell in tr.find_all(["th", "td"], recursive=False)])
        count = len(rows[0])
        ratios = [0.28, 0.72] if count == 2 else (
            [0.18, 0.32, 0.50] if count == 3 else [1/count] * count)
        table = Table(rows, colWidths=[CONTENT_WIDTH*r for r in ratios],
                      repeatRows=1, hAlign="LEFT", splitByRow=True)
        table.setStyle(TableStyle([
            ("BACKGROUND", (0, 0), (-1, 0), LIGHT),
            ("VALIGN", (0, 0), (-1, -1), "TOP"),
            ("GRID", (0, 0), (-1, -1), 0.4, colors.HexColor("#dce5ec")),
            ("LEFTPADDING", (0, 0), (-1, -1), 7),
            ("RIGHTPADDING", (0, 0), (-1, -1), 7),
            ("TOPPADDING", (0, 0), (-1, -1), 6),
            ("BOTTOMPADDING", (0, 0), (-1, -1), 6),
        ]))
        return [table, Spacer(1, 12)]
    if tag == "blockquote":
        return [Paragraph(inline(node), STYLES["body"])]
    if tag in ("hr",):
        return [Spacer(1, 10)]
    raise ValueError(f"Elemento Markdown non gestito: {tag}")


def build(font_dir):
    fonts(font_dir)
    source = SOURCE.read_text(encoding="utf-8")
    spec = importlib.util.spec_from_file_location(
        "wiki_structure", ROOT / "docs/wiki-riscrittura/verifica-wiki.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    _, _, headings, unclosed = module.markdown(source)
    if unclosed:
        raise ValueError("Codice Markdown non chiuso")
    anchors = [entry[2] for entry in headings[1:]]
    soup = BeautifulSoup(markdown.markdown(
        source, extensions=["tables", "fenced_code", "sane_lists"]), "html.parser")
    story = [Spacer(1, 95),
             Paragraph("SINERGIA / CSA", STYLES["h3"]),
             Spacer(1, 25), Paragraph(COVER["title"], STYLES["h1"]),
             Paragraph(COVER["subtitle"], STYLES["body"]),
             Spacer(1, 35),
             Paragraph(COVER["edition"], STYLES["body"]),
             Paragraph("Guida operativa e riferimento tecnico in italiano",
                       STYLES["body"]),
             Spacer(1, 70),
             Paragraph("Verifica statica sui sorgenti correnti.<br/>"
                       "Esempi fittizi; nessun test mutativo o invio reale.",
                       STYLES["body"]), PageBreak(),
             Paragraph("Indice", STYLES["h2"])]
    toc = TableOfContents()
    toc.levelStyles = [
        ParagraphStyle("toc0", fontName="ManualBold", fontSize=10,
                       leading=16, spaceBefore=9, textColor=INK),
        ParagraphStyle("toc1", fontName="ManualSans", fontSize=9,
                       leading=15, leftIndent=18, textColor=INK)]
    story += [toc, PageBreak()]
    for node in soup.children:
        if isinstance(node, NavigableString) or node.name == "h1":
            continue
        # Il link al download serve in HTML/Markdown; nel PDF sostituirlo con
        # la dichiarazione del formato, evitando un falso link al file stesso.
        if node.name == "p" and node.find("a", href="manuale-admin-sinergia.pdf"):
            story.append(Paragraph("Contenuto identico al Markdown e all'HTML del wiki.",
                                   STYLES["body"]))
            continue
        story.extend(flowables(node, anchors))
    if anchors:
        raise ValueError("Intestazioni non convertite")
    # invariant rende il risultato riproducibile a input/font/librerie uguali.
    ManualDocument(str(OUTPUT)).multiBuild(story, maxPasses=6,
                                           canvasmaker=invariant_canvas)
    print(f"PDF: {OUTPUT} · {OUTPUT.stat().st_size} byte")
    print(f"Markdown SHA-256: {hashlib.sha256(SOURCE.read_bytes()).hexdigest()}")


def invariant_canvas(*args, **kwargs):
    from reportlab.pdfgen.canvas import Canvas
    kwargs["invariant"] = True
    return Canvas(*args, **kwargs)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--font-dir", type=Path,
                        default=Path("/usr/share/fonts/truetype/dejavu"))
    parser.add_argument("--source", type=Path, help="Markdown da convertire (default: manuale Admin)")
    parser.add_argument("--output", type=Path, help="PDF di destinazione")
    parser.add_argument("--title", help="Titolo di copertina (<br/> per andare a capo)")
    parser.add_argument("--subtitle", default="")
    parser.add_argument("--edition", default=COVER["edition"])
    args = parser.parse_args()
    if args.source:
        if not (args.output and args.title):
            parser.error("--source richiede --output e --title")
        SOURCE, OUTPUT = args.source.resolve(), args.output.resolve()
        plain = re.sub(r"<br/>", " ", args.title)
        COVER.update(title=args.title, subtitle=args.subtitle, edition=args.edition,
                     footer=f"Sinergia / CSA · {plain} · {args.edition.split(' · ')[0]}")
    build(args.font_dir)