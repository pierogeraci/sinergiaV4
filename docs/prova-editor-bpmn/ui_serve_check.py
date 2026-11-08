#!/usr/bin/env python3
"""Prova Fase 0: l'editor caricato da una pagina servita da un server UI reale.

Registra tempo di apertura, risorse richieste dall'iframe dell'editor (con
esito HTTP e Content-Type) e risultato di setContent/getContent/getPreview.
"""
import json
import sys
import time
from pathlib import Path
from playwright.sync_api import sync_playwright

url, fixture = sys.argv[1], Path(sys.argv[2])
report = {"url": url, "requests": []}
with sync_playwright() as p:
    browser = p.chromium.launch(executable_path="/repl/tools/bin/chromium", args=["--no-sandbox"])
    page = browser.new_page()
    page.on("response", lambda r: report["requests"].append(
        [r.status, r.url.split("//", 1)[-1].split("/", 1)[-1][:90], r.headers.get("content-type", "")]))
    console = []
    page.on("console", lambda m: console.append(m.type + ": " + m.text[:160]))
    started = time.monotonic()
    page.goto(url)
    page.wait_for_function("window.__harness && (window.__harness.ready || window.__harness.error)", timeout=120000)
    deadline = time.monotonic() + 120
    while True:
        try:
            page.evaluate("window.__editor.getContent()")
            break
        except Exception:
            if time.monotonic() > deadline:
                raise
            time.sleep(1)
    report["openSeconds"] = round(time.monotonic() - started, 1)
    page.evaluate("([p, c]) => window.__editor.setContent(p, c)", [fixture.name, fixture.read_text()])
    time.sleep(3)
    content = page.evaluate("window.__editor.getContent()")
    report["roundTripBytes"] = len(content)
    report["previewBytes"] = len(page.evaluate("window.__editor.getPreview()") or "")
    report["harnessError"] = page.evaluate("window.__harness.error")
    report["consoleErrors"] = sorted({c for c in console if c.startswith("error") and "Failed to load" not in c})[:10]
    browser.close()
js = [r for r in report["requests"] if r[1].endswith("index.js")]
report["editorAsset"] = js
report["notFound"] = sorted({r[1] for r in report["requests"] if r[0] >= 400})
report["htmlServedAsAsset"] = sorted({r[1] for r in report["requests"]
                                      if "text/html" in r[2] and "." in r[1].split("/")[-1].split("?")[0]
                                      and not r[1].split("?")[0].endswith(".html")})
del report["requests"]
print(json.dumps(report, indent=2, ensure_ascii=False))
