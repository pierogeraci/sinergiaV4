#!/usr/bin/env python3
"""Genera tutta la versione HTML dal Markdown; check offline contro i drift."""
from pathlib import Path
from urllib.parse import urlsplit, urlunsplit
import argparse
import base64
import html
import importlib.util
import re

try:
    import markdown
    from bs4 import BeautifulSoup
except ImportError as exc:
    raise SystemExit("Dipendenza documentale assente: installare le dipendenze di pyproject.toml") from exc

_spec = importlib.util.spec_from_file_location(
    "sinergia_wiki_verifier", Path(__file__).with_name("verifica-wiki.py"))
_verifier = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(_verifier)
WIKI, source_structure = _verifier.WIKI, _verifier.markdown

STYLE = """
:root{color-scheme:light;--ink:#20344a;--accent:#24618b;--line:#dce5ec}
*{box-sizing:border-box}html{scroll-behavior:smooth;scroll-padding-top:24px}
body{margin:0;background:#f3f6f9;color:var(--ink);font:16px/1.7 system-ui,sans-serif}
a{color:var(--accent);text-decoration-thickness:1px;text-underline-offset:3px}
a:focus-visible,summary:focus-visible{outline:3px solid #267ba8;outline-offset:4px}
.skip{position:absolute;left:12px;top:-70px;background:white;padding:8px}.skip:focus{top:8px}
header{background:#17364f;color:white;padding:22px 32px}header a{color:white}
.brand{font-size:22px;font-weight:700;text-decoration:none}
.edition{font-size:13px;opacity:.85;margin-left:16px}
.layout{display:grid;grid-template-columns:280px minmax(0,1fr);max-width:1500px;margin:auto}
aside{padding:28px 22px;border-right:1px solid var(--line)}
aside details{position:sticky;top:24px}aside summary{cursor:pointer;font-weight:700}
aside ul{padding:0;list-style:none;margin:12px 0}aside a{display:block;padding:7px 10px;
line-height:1.4;font-size:14px;text-decoration:none;border-radius:5px}
aside a[aria-current=page]{background:#e0ebf4;font-weight:700}
main{min-width:0;background:white;margin:24px;padding:36px 44px;border-radius:8px}
.format{font-size:13px;border-bottom:1px solid var(--line);padding-bottom:14px;color:#526a7d}
.toc{background:#f3f7fb;padding:18px 24px;border-radius:6px;margin:24px 0}
.toc summary{font-weight:700;cursor:pointer}.toc ul{margin:8px 0;padding-left:20px}
h1{font-size:34px;line-height:1.25;margin:28px 0}h2{font-size:25px;line-height:1.4;
margin-top:42px;border-top:1px solid var(--line);padding-top:24px}
h3{font-size:20px;margin-top:30px}h4{font-size:17px}
img{max-width:100%;height:auto}p,li,td,th{overflow-wrap:anywhere}
table{border-collapse:collapse;width:100%;font-size:14px;margin:20px 0}
th,td{border:1px solid var(--line);padding:10px 12px;text-align:left;vertical-align:top}
th{background:#edf3f8}tr:nth-child(even){background:#fafcfe}
.table-wrap{overflow-x:auto;margin:20px 0}.table-wrap table{margin:0;min-width:540px}
code{font: .9em ui-monospace,Consolas,monospace;background:#edf2f6;padding:2px 5px}
pre{background:#172c40;color:#eef4fa;padding:20px;border-radius:6px;overflow:auto;
font-size:13px;line-height:1.6}pre code{background:none;padding:0;font-size:inherit}
blockquote{border-left:4px solid var(--accent);margin:24px 0;padding:4px 20px;background:#f3f7fb}
.diagram-source{font-size:13px;color:#526a7d;margin-bottom:-12px}
footer{font-size:13px;color:#526a7d;border-top:1px solid var(--line);padding-top:20px;margin-top:40px}
@media(max-width:850px){.layout{display:block}aside{border-right:0;border-bottom:1px solid var(--line)}
aside details{position:static}main{margin:0;padding:24px}header{padding:18px 24px}
.edition{display:block;margin:4px 0 0}h1{font-size:28px}.toc{padding:14px}}
@media print{header,aside,.format,.toc,.skip{display:none}.layout{display:block}
body,main{background:white;margin:0;padding:0}a{color:inherit}h2,h3{break-after:avoid}
pre{white-space:pre-wrap;overflow-wrap:anywhere;background:#f3f3f3;color:black}
tr,img{break-inside:avoid}.table-wrap{overflow:visible}.table-wrap table{min-width:0}}
"""


def html_name(name):
    return "index.html" if name == "README.md" else str(Path(name).with_suffix(".html"))


def rewrite_link(target):
    url = urlsplit(target)
    if not url.scheme and not url.netloc and url.path.endswith(".md"):
        path = Path(url.path)
        new_path = str(path.with_name(html_name(path.name)))
        return urlunsplit(("", "", new_path, url.query, url.fragment))
    return target


def documents():
    # Archivio e rapporti di lavoro non diventano pagine pubblicate.
    return sorted(WIKI.glob("*.md"), key=lambda p: (p.name != "README.md", p.name))


def title_of(path):
    _, _, headings, _ = source_structure(path.read_text())
    if not headings:
        raise ValueError("Documento senza titolo: " + path.name)
    return re.sub(r"[`*_]", "", headings[0][1])


def render(path, docs):
    source = path.read_text(encoding="utf-8")
    _, _, headings, unclosed = source_structure(source)
    if unclosed:
        raise ValueError("Blocco di codice non chiuso: " + path.name)
    fragment = markdown.markdown(source, extensions=["tables", "fenced_code", "sane_lists"])
    soup = BeautifulSoup(fragment, "html.parser")
    rendered_headings = soup.find_all(re.compile(r"^h[1-6]$"))
    if len(headings) != len(rendered_headings):
        raise ValueError("Intestazioni perse: " + path.name)
    # Stesse ancore del Markdown, inclusi titoli duplicati e accenti.
    for heading, (_, _, anchor) in zip(rendered_headings, headings):
        heading["id"] = anchor
    for link in soup.find_all("a", href=True):
        link["href"] = rewrite_link(link["href"])
    # Diagramma SVG inline come data URI: nessun CDN o immagine esterna.
    for image in soup.find_all("img", src=True):
        target = urlsplit(image["src"])
        if not target.scheme and not target.netloc:
            asset = (path.parent / target.path).resolve()
            if not asset.is_relative_to(WIKI / "assets") or asset.suffix != ".svg":
                raise ValueError("Asset non supportato: " + image["src"])
            image["src"] = "data:image/svg+xml;base64," + base64.b64encode(asset.read_bytes()).decode()
    for table in list(soup.find_all("table")):
        wrapper = soup.new_tag("div", attrs={"class": "table-wrap"})
        table.wrap(wrapper)
    for code in soup.select("pre > code.language-mermaid"):
        # Mantiene integralmente il diagramma dichiarativo senza dipendere
        # da script/CDN che fallirebbero aprendo la documentazione offline.
        label = soup.new_tag("p", attrs={"class": "diagram-source"})
        label.string = "Diagramma Mermaid — sorgente dichiarativo conservato integralmente"
        code.parent.insert_before(label)
    title = title_of(path)
    nav = "\n".join(
        f'<li><a href="{html.escape(html_name(p.name))}"'
        + (' aria-current="page"' if p == path else "")
        + f'>{html.escape(title_of(p))}</a></li>'
        for p in docs)
    toc_items = "\n".join(
        f'<li><a href="#{html.escape(anchor)}">{html.escape(re.sub(r"[`*_]", "", name))}</a></li>'
        for _, name, anchor in headings[1:])
    toc = f'<details class="toc"><summary>In questa pagina</summary><ul>{toc_items}</ul></details>' if toc_items else ""
    return f"""<!doctype html>
<html lang="it">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="generator" content="Sinergia — generazione documentale da Markdown">
<title>{html.escape(title)} · Wiki Sinergia</title>
<link rel="icon" href="data:,">
<style>{STYLE}</style>
</head>
<body>
<a class="skip" href="#document-content">Salta al contenuto</a>
<header><a class="brand" href="index.html">Sinergia · documentazione</a>
<span class="edition">Edizione HTML · disponibile offline</span></header>
<div class="layout">
<aside><details open><summary>Capitoli e manuali</summary><nav aria-label="Documentazione"><ul>{nav}</ul></nav></details></aside>
<main id="document-content">
<p class="format">Stesso contenuto della <a href="{html.escape(path.name)}">versione Markdown</a>.
HTML generato: aggiornare il Markdown e rigenerare entrambi i formati prima di pubblicare.</p>
{toc}
<article>{soup}</article>
<footer><a href="index.html">Indice del wiki</a> · Nessun servizio applicativo necessario per consultare questi documenti.</footer>
</main></div>
</body></html>
"""


def expected_pages():
    docs = documents()
    return {WIKI / html_name(p.name): render(p, docs) for p in docs}


def build(check=False):
    pages = expected_pages()
    mismatches = []
    for path, content in pages.items():
        if check:
            if not path.is_file() or path.read_text(encoding="utf-8") != content:
                mismatches.append(path.name)
        else:
            path.write_text(content, encoding="utf-8")
    # Non cancellare mai automaticamente HTML sconosciuti o manuali.
    unexpected = set(WIKI.glob("*.html")) - set(pages)
    mismatches += [p.name + " (senza sorgente Markdown)" for p in sorted(unexpected)]
    return len(pages), mismatches


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true", help="Non scrive; fallisce se i formati divergono")
    args = parser.parse_args()
    count, errors = build(args.check)
    if errors:
        raise SystemExit("HTML non sincronizzato: " + ", ".join(errors))
    print(f"{count} pagine HTML " + ("allineate al Markdown" if args.check else "generate dal Markdown"))