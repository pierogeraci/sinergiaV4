#!/usr/bin/env python3
"""Rapporto di verifica scaricabile, distinto dal manuale centrale."""
from pathlib import Path
import importlib.util
import markdown
from bs4 import BeautifulSoup, NavigableString
from reportlab.platypus import SimpleDocTemplate, Paragraph, PageBreak

WORK = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("manual_report_styles", WORK / "genera-pdf.py")
render = importlib.util.module_from_spec(spec)
spec.loader.exec_module(render)
render.fonts(Path("/usr/share/fonts/truetype/dejavu"))
text = (WORK / "rapporto-verifica.md").read_text()
soup = BeautifulSoup(markdown.markdown(text, extensions=["tables", "fenced_code"]),
                     "html.parser")
story = []
for node in soup.children:
    if isinstance(node, NavigableString):
        continue
    if node.name == "h1":
        story.append(Paragraph(render.inline(node), render.STYLES["h2"]))
    else:
        story += [f for f in render.flowables(node, ["report"])
                  if not isinstance(f, PageBreak)]
output = WORK / "rapporto-verifica.pdf"
doc = SimpleDocTemplate(str(output), pagesize=render.A4,
                        leftMargin=48, rightMargin=48, topMargin=48,
                        bottomMargin=48, title="Rapporto di verifica manuale Admin Sinergia",
                        author="CSA", pageCompression=1)


def footer(canvas, doc):
    canvas.saveState()
    canvas.setFont("ManualSans", 7.3)
    canvas.drawString(48, 23, "Sinergia / CSA · Rapporto di verifica · 4 ottobre 2026")
    canvas.drawRightString(render.WIDTH-48, 23, str(doc.page))
    canvas.restoreState()


doc.build(story, onFirstPage=footer, onLaterPages=footer,
          canvasmaker=render.invariant_canvas)
print(output)