#!/usr/bin/env python3
"""Pilota l'editor BPMN standalone in Chromium headless (solo prova di compatibilità).

Per ogni BPMN in ingresso: setContent → getContent/getPreview/validate, salvando
il BPMN riscritto dall'editor, l'SVG e le notifiche in out/<versione>/.
"""
import argparse
import functools
import http.server
import json
from pathlib import Path
import threading
import time

from playwright.sync_api import sync_playwright

HERE = Path(__file__).resolve().parent


def serve(directory=HERE):
    class QuietHandler(http.server.SimpleHTTPRequestHandler):
        def log_message(self, *args):
            pass
    handler = functools.partial(QuietHandler, directory=str(directory))
    server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), handler)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    return server


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--version", default="10.1.0")
    parser.add_argument("--chromium", default="/repl/tools/bin/chromium")
    parser.add_argument("--screenshot", action="store_true")
    parser.add_argument("bpmn", nargs="*", type=Path)
    args = parser.parse_args()
    out = HERE / "out" / args.version
    out.mkdir(parents=True, exist_ok=True)
    server = serve()
    url = f"http://127.0.0.1:{server.server_port}/harness.html?v={args.version}"
    report = {"version": args.version, "files": {}}
    with sync_playwright() as p:
        browser = p.chromium.launch(executable_path=args.chromium, args=["--no-sandbox"])
        page = browser.new_page(viewport={"width": 1600, "height": 1000})
        console = []
        page.on("console", lambda m: console.append(f"{m.type}: {m.text}"[:300]))
        started = time.monotonic()
        page.goto(url)
        page.wait_for_function("window.__harness && (window.__harness.ready || window.__harness.error)",
                               timeout=120000)
        # L'editor è pronto quando accetta un contenuto vuoto (envelope inizializzato).
        deadline = time.monotonic() + 180
        while True:
            try:
                page.evaluate("window.__editor.getContent()")
                break
            except Exception:
                if time.monotonic() > deadline:
                    raise
                time.sleep(2)
        report["openSeconds"] = round(time.monotonic() - started, 1)
        report["harnessError"] = page.evaluate("window.__harness.error")
        if args.screenshot:
            page.screenshot(path=str(out / "editor-vuoto.png"))
        for source in args.bpmn:
            text = source.read_text(encoding="utf-8")
            entry = {}
            try:
                page.evaluate("([p, c]) => window.__editor.setContent(p, c)", [source.name, text])
                time.sleep(4)
                content = page.evaluate("window.__editor.getContent()")
                preview = page.evaluate("window.__editor.getPreview()")
                notes = page.evaluate("window.__editor.validate()")
                (out / source.name).write_text(content, encoding="utf-8")
                if preview:
                    (out / (source.stem + ".svg")).write_text(preview, encoding="utf-8")
                entry.update(ok=True, bytes=len(content), svgBytes=len(preview or ""),
                             notifications=notes)
                if args.screenshot:
                    page.screenshot(path=str(out / (source.stem + ".png")))
            except Exception as error:  # registrato nel rapporto, la prova continua
                entry.update(ok=False, error=str(error)[:500])
            report["files"][source.name] = entry
        report["console"] = [c for c in console if c.startswith(("error", "warning"))][:40]
        browser.close()
    server.shutdown()
    (out / "rapporto-editor.json").write_text(json.dumps(report, indent=2, ensure_ascii=False))
    print(json.dumps({k: v for k, v in report.items() if k != "console"}, indent=2, ensure_ascii=False))
    print("console errors/warnings:", len(report["console"]))


if __name__ == "__main__":
    main()
