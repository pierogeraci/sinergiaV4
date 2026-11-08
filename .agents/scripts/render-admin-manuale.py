"""Render locali per il controllo visivo; non contiene dati applicativi."""
from pathlib import Path
import fitz
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[2]
dest = root / "docs/manuale-admin/anteprime"
dest.mkdir(exist_ok=True)
doc = fitz.open(root / "sinergia-wiki/manuale-admin-sinergia.pdf")
selected = sorted(set([0, 1, len(doc)-1] + [p-1 for _, _, p in doc.get_toc()]))
for batch in range(0, len(selected), 4):
    canvas = Image.new("RGB", (1200, 1750), "#ccd5de")
    draw = ImageDraw.Draw(canvas)
    for position, page in enumerate(selected[batch:batch+4]):
        pix = doc[page].get_pixmap(matrix=fitz.Matrix(1.15, 1.15), alpha=False)
        image = Image.frombytes("RGB", [pix.width, pix.height], pix.samples)
        image.thumbnail((575, 820))
        x, y = 12 + (position % 2)*600, 25+(position // 2)*875
        canvas.paste(image, (x, y))
        draw.text((x, y-17), f"Pagina {page+1}", fill="black")
    path = dest / f"contatto-{batch//4+1}.png"
    canvas.save(path)
    print(path.relative_to(root))