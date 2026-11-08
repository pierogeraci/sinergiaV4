#!/usr/bin/env python3
"""Anteprima obbligatoria: nessuna scrittura se getPreview manca/fallisce; SVG reale nel save.

Le scritture BPMN sono intercettate e simulate. Nessun container viene pubblicato.
"""
import argparse
import os
import re
from xml.etree import ElementTree

from playwright.sync_api import sync_playwright

DRAFT = {"id": "fake-preview", "processKey": "project.preview", "name": "Prova", "status": "DRAFT",
         "revision": 1, "validationIssues": []}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://127.0.0.1:4200")
    base = parser.parse_args().base_url.rstrip("/")
    with sync_playwright() as p:
        browser = p.chromium.launch(executable_path="/repl/tools/bin/chromium", args=["--no-sandbox"])
        try:
            page = browser.new_page(viewport={"width": 1365, "height": 850})
            page.on("dialog", lambda dialog: dialog.accept())
            page.goto(base + "/auth")
            page.locator("input[type=text],input[name=username]").fill(os.environ["SINERGIA_E2E_FULL_USER"])
            page.locator("input[type=password]").fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
            page.locator("button[type=submit]").click()
            page.wait_for_url("**/client/**", timeout=30000)
            writes = []

            def api(route):
                req = route.request
                if req.method == "GET":
                    return route.continue_()
                if req.url.split("?")[0].endswith("/validate"):
                    return route.fulfill(json=[])
                writes.append((req.method, req.post_data_json))
                assert "/publish" not in req.url, "Non pubblicare nulla nel test browser"
                return route.fulfill(json={**DRAFT, "revision": 2})

            page.route(re.compile(r".*/api/bpmn-process(?:/.*)?(?:\?.*)?$"), api)
            page.goto(base + "/bpmn-processes")
            page.get_by_role("heading", name="Processi Workflow", exact=True).wait_for()
            page.get_by_role("button", name="Nuovo processo", exact=True).click()
            page.locator("input[name=key]").fill("project.preview")
            page.locator("input[name=name]").fill("Prova")
            page.get_by_role("button", name="Crea e apri editor", exact=True).click()
            page.wait_for_function("""() => {
              const button = document.querySelector('.bpmn-page__actions .bpmn-btn--primary');
              return button && !button.disabled;
            }""", timeout=180000)
            frame = next(f for f in page.frames if "/kie-bpmn/host.html" in f.url)
            frame.evaluate("window.originalPreview = window.__editor.getPreview.bind(window.__editor)")
            for mode in ("missing", "throws"):
                frame.evaluate("""mode => {
                  window.__editor.getPreview = async () => {
                    if (mode === 'throws') throw new Error('preview unavailable');
                    return undefined;
                  };
                }""", mode)
                page.get_by_role("button", name="Pubblica", exact=True).click()
                page.get_by_text("Anteprima SVG non disponibile.", exact=False).wait_for()
                assert not writes, "Anteprima assente: niente creazione, salvataggio o pubblicazione"
                page.wait_for_function("""() => {
                  const button = document.querySelector('.bpmn-page__actions .bpmn-btn--primary');
                  return button && !button.disabled;
                }""")
                page.get_by_text("Anteprima SVG non disponibile.", exact=False).wait_for(state="hidden")
            frame.evaluate("window.__editor.getPreview = window.originalPreview")
            with page.expect_response(lambda r: r.request.method == "PUT" and "/api/bpmn-process/" in r.url):
                page.get_by_role("button", name="Salva bozza", exact=True).click()
            page.wait_for_function("() => document.querySelector('.bpmn-page__dirty') === null")
            saved = [body for method, body in writes if method == "PUT"]
            assert len(saved) == 1
            assert saved[0]["bpmn"]
            root = ElementTree.fromstring(saved[0]["svg"])
            assert root.tag == "{http://www.w3.org/2000/svg}svg"
            assert len(list(root.iter())) > 1
            print("OK: preview assente/eccezione blocca Pubblica; preview reale inclusa nel salvataggio")
        finally:
            browser.close()


if __name__ == "__main__":
    main()
