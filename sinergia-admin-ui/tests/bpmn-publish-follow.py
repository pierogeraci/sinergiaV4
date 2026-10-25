#!/usr/bin/env python3
"""Pubblicazione con risposta persa: l'Admin segue lo stato invece di segnalare un errore.

Tutte le chiamate di scrittura (creazione, salvataggio, pubblicazione, stato) sono simulate nel
browser di test: nessun processo viene salvato o pubblicato. Le credenziali si leggono solo dalle
variabili SINERGIA_E2E_FULL_USER/PASSWORD.
"""
import argparse
import json
import os
import re

from playwright.sync_api import sync_playwright

DRAFT = {"id": "fake-follow", "processKey": "project.follow", "name": "Prova", "status": "DRAFT",
         "revision": 1, "validationIssues": []}


def version(status, **extra):
    return {**DRAFT, "status": status, "version": 7, **extra}


def open_new_editor(page, base, key):
    page.goto(base + "/bpmn-processes")
    page.get_by_role("heading", name="Processi BPMN", exact=True).wait_for()
    page.get_by_role("button", name="Nuovo processo", exact=True).click()
    page.locator("input[name=key]").fill(key)
    page.locator("input[name=name]").fill("Prova")
    page.get_by_role("button", name="Crea e apri editor", exact=True).click()
    page.wait_for_function("""() => {
      const button = document.querySelector('.bpmn-page__actions .bpmn-btn--primary');
      return button && !button.disabled;
    }""", timeout=180000)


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

            state = {"scenario": "lost", "status_calls": 0, "writes": []}

            def api(route):
                request = route.request
                path = re.sub(r"^.*?/api/bpmn-process", "", request.url.split("?")[0])
                if request.method == "GET" and path in ("", "/"):
                    return route.continue_()  # elenco reale, sola lettura
                state["writes"].append(f"{request.method} {path}")
                if request.method == "POST" and path == "":
                    return route.fulfill(json=DRAFT)
                if request.method == "PUT" and path == "/fake-follow":
                    return route.fulfill(json={**DRAFT, "revision": 2})
                if path == "/fake-follow/publish":
                    if state["scenario"] == "lost":
                        return route.fulfill(status=502, json={"message": "Sinergia backend unavailable"})
                    return route.fulfill(status=409, content_type="text/plain", body="BPMN_PROCESS_INVALID_STATE")
                if path == "/fake-follow/status":
                    state["status_calls"] += 1
                    if state["scenario"] == "rejected":
                        return route.fulfill(json=version("DRAFT"))
                    if state["status_calls"] < 3:
                        return route.fulfill(json=version("PUBLISHING"))
                    return route.fulfill(json=version("PUBLISHED", containerId="t.project.follow_1.0.7"))
                raise AssertionError(f"chiamata non prevista: {request.method} {path}")

            page.route(re.compile(r".*/api/bpmn-process.*"), api)

            open_new_editor(page, base, "project.follow")
            page.get_by_role("button", name="Pubblica", exact=True).click()
            page.get_by_text("Risposta del server non ricevuta", exact=False).wait_for(timeout=15000)
            page.get_by_text("Pubblicata la versione 7", exact=False).wait_for(timeout=30000)
            assert page.get_by_text("t.project.follow_1.0.7", exact=True).count() == 1
            assert page.get_by_text("Errore interno", exact=False).count() == 0
            assert state["status_calls"] >= 3
            print("risposta persa: stato seguito fino a PUBLISHED, nessun errore mostrato")

            state.update(scenario="rejected", status_calls=0)
            open_new_editor(page, base, "project.follow")
            page.get_by_role("button", name="Pubblica", exact=True).click()
            page.wait_for_function("""() => {
              const button = document.querySelector('.bpmn-page__actions .bpmn-btn--primary');
              return button && !button.disabled && !document.querySelector('.bpmn-panel--progress');
            }""", timeout=30000)
            assert page.get_by_text("Pubblicata la versione", exact=False).count() == 0
            assert page.get_by_text("Risposta del server non ricevuta", exact=False).count() == 0
            assert state["status_calls"] >= 1
            print("codice dell'engine: mostrato, nessun inseguimento oltre lo stato bozza")
            print("chiamate simulate:", json.dumps(sorted(set(state["writes"]))))
        finally:
            browser.close()


if __name__ == "__main__":
    main()
