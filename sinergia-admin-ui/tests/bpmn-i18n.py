#!/usr/bin/env python3
"""Verifica B4/B5 sull'Admin reale, senza salvare o pubblicare processi.

Credenziali solo dalle variabili SINERGIA_E2E_FULL_USER/PASSWORD.
L'Admin parte sempre in italiano: per provare il locale inglese già supportato,
la sola risposta JS del browser di test seleziona en-GB al bootstrap.
Nessun file, configurazione o dato del server viene modificato.
"""
import argparse
import os

from playwright.sync_api import sync_playwright


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://127.0.0.1:4200")
    args = parser.parse_args()
    base = args.base_url.rstrip("/")
    labels = {
        "it-IT": ("Processi BPMN", "Nuovo processo", "Crea e apri editor", "Salva bozza", "Pubblica", "Eventi iniziali"),
        "en": ("BPMN processes", "New process", "Create and open editor", "Save draft", "Publish", "Start Events"),
    }
    with sync_playwright() as p:
        browser = p.chromium.launch(executable_path="/repl/tools/bin/chromium", args=["--no-sandbox"])
        try:
            page = browser.new_page(viewport={"width": 1365, "height": 850})
            page.goto(base + "/auth")
            page.locator("input[type=text],input[name=username]").fill(os.environ["SINERGIA_E2E_FULL_USER"])
            page.locator("input[type=password]").fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
            page.locator("button[type=submit]").click()
            page.wait_for_url("**/client/**", timeout=30000)
            for language, (title, new, create, save, publish, palette_title) in labels.items():
                if language == "en":
                    def english_bootstrap(route):
                        response = route.fetch()
                        source = response.text()
                        original = '.setLocale("it-IT")'
                        assert original in source, "Bootstrap cambiato: aggiornare il driver del locale."
                        route.fulfill(response=response, body=source.replace(original, '.setLocale("en-GB")', 1))
                    page.route("**/main*.js", english_bootstrap)
                page.goto(base + "/bpmn-processes")
                page.get_by_role("heading", name=title, exact=True).wait_for()
                page.get_by_role("button", name=new, exact=True).click()
                page.locator("input[name=key]").fill("project.i18n")
                page.locator("input[name=name]").fill("Name")
                placeholder = page.locator("input[name=name]").get_attribute("placeholder")
                assert placeholder == ("Nome mostrato nell’elenco" if language == "it-IT" else "Name shown in the list")
                page.get_by_role("button", name=create, exact=True).click()
                page.wait_for_function("""() => {
                  const button = document.querySelector('.bpmn-page__actions .bpmn-btn--primary');
                  return button && !button.disabled;
                }""", timeout=180000)
                page.get_by_role("button", name=save, exact=True).wait_for()
                page.get_by_role("button", name=publish, exact=True).wait_for()
                host = next(f for f in page.frames if "/vendor/kie-bpmn/host.html" in f.url)
                frame = next(f for f in page.frames if f.locator(".kie-palette").count())
                frame.locator(f'.kie-palette-category-widget-button[title="{palette_title}"]').wait_for()
                assert page.locator(".bpmn-page__name").input_value() == "Name"
                assert "bpmn.ui." not in page.locator(".bpmn-page").inner_text()
                assert host.evaluate("window.__editor !== undefined")
                page.screenshot(path=f"/tmp/bpmn-admin-{language}.png")
                print(f"{language}: Admin, pulsanti, placeholder e palette verificati; nessun processo salvato.")
        finally:
            browser.close()


if __name__ == "__main__":
    main()
