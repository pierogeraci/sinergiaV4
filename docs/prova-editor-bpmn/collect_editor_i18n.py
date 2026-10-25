#!/usr/bin/env python3
"""Raccoglie le etichette fisse dell'editor distribuito e controlla i dizionari.

Riusa il server e Chromium della prova di compatibilità. Non richiede login,
non chiama KIE e non scrive processi nel database.
"""
import argparse
import hashlib
import json
import time
import xml.etree.ElementTree as ET
from pathlib import Path

from editor_driver import HERE, serve

ASSETS = HERE.parents[1] / "sinergia-admin-ui/src/assets"
LANGUAGES = ("en", "it-IT")


def check_dictionaries(assets=ASSETS, expected_version=None):
    manifest = json.loads((assets / "vendor/kie-bpmn/version.json").read_text())
    version = manifest["editorVersion"]
    errors = []
    digest = hashlib.sha256((assets / "vendor/kie-bpmn/index.js").read_bytes()).hexdigest()
    if manifest.get("sha256") != digest:
        errors.append("L'asset dell'editor è cambiato: aggiornare versione, checksum e raccolta delle traduzioni.")
    # Il bundle è servito con cache permanente solo se richiesto con ?v= uguale al checksum:
    # host.html deve puntare alla versione dichiarata, altrimenti il browser terrebbe quella vecchia.
    host = (assets / "vendor/kie-bpmn/host.html").read_text()
    if f'src="index.js?v={digest[:16]}"' not in host:
        errors.append("host.html non carica index.js?v=<primi 16 caratteri del checksum>: aggiornare il riferimento.")
    if expected_version and expected_version != version:
        errors.append(f"Versione richiesta {expected_version}, asset distribuito {version}: rivedere i dizionari.")
    dictionaries = {}
    for language in LANGUAGES:
        data = json.loads((assets / f"bpmn-editor/i18n/{language}.json").read_text())
        if data.get("editorVersion") != version:
            errors.append(f"{language}: editorVersion non corrisponde a {version}.")
        translations = data.get("translations", {})
        dictionaries[language] = translations
        if not translations or any(not isinstance(v, str) or not v.strip() for v in translations.values()):
            errors.append(f"{language}: traduzioni vuote o non valide.")
    if dictionaries["en"].keys() != dictionaries["it-IT"].keys():
        for language in LANGUAGES:
            missing = set().union(*(d.keys() for d in dictionaries.values())) - dictionaries[language].keys()
            if missing:
                errors.append(f"{language}: chiavi mancanti: {', '.join(sorted(missing))}")
    return version, dictionaries, errors


def wait_content(page):
    deadline = time.monotonic() + 180
    while time.monotonic() < deadline:
        try:
            content = page.evaluate("""async () => await Promise.race([
                window.__editor.getContent(),
                new Promise((_, reject) => setTimeout(() => reject(Error('not ready')), 3000))
            ])""")
            if content and "<" in content:
                return content
        except Exception:
            pass
        page.wait_for_timeout(500)
    raise RuntimeError("L'editor non ha completato l'inizializzazione.")


def open_editor(page, base_url, fixture, language):
    page.goto(base_url + "/vendor/kie-bpmn/host.html")
    page.evaluate("""async ([content, language]) => {
        await window.openEditor(content, language, () => {});
    }""", [fixture, language])
    wait_content(page)
    return next(f for f in page.frames if f.locator(".kie-palette").count())


def open_properties(page, frame, position):
    page.mouse.click(*position)
    button = frame.locator('button[data-title="Properties"]')
    if button.count() and "active" not in (button.get_attribute("class") or ""):
        button.click()
    frame.locator('label[data-field="fieldLabel"]').first.wait_for(state="attached", timeout=10000)
    panels = frame.locator(".kie-wb-common-forms-groups-collapse-panel-anchor")
    for index in range(panels.count()):
        anchor = panels.nth(index).locator("..")
        if anchor.get_attribute("aria-expanded") == "false":
            anchor.click()
            page.wait_for_timeout(100)
    page.wait_for_timeout(250)


def discover(page, base_url, fixture):
    frame = open_editor(page, base_url, fixture, "en")
    categories = frame.locator(".kie-palette-category-widget-button")
    count = categories.count()
    for index in range(count):
        categories.nth(index).click()
        page.wait_for_timeout(100)
    # User task, process, start and end event: properties use different forms.
    for position in ((296, 128), (700, 450), (128, 128), (468, 128)):
        open_properties(page, frame, position)
    frame.locator(".zoom-selector-menu").evaluate("""menu => {
        const button = menu.parentElement.parentElement.querySelector('button');
        if (!button) throw Error('Il menu zoom è cambiato: aggiornare il driver');
        button.click();
    }""")
    page.wait_for_timeout(150)
    explorer = frame.locator('button[data-title="Explore Diagram"]')
    if explorer.count():
        explorer.click()
        page.wait_for_timeout(250)
    sources = page.evaluate("Array.from(window.__bpmnUiSources).sort()")
    if count < 8 or len(sources) < 50:
        raise RuntimeError("Raccolta incompleta: palette o pannelli non caricati.")
    return sources, count


def verify_italian(page, base_url, fixture, dictionaries):
    frame = open_editor(page, base_url, fixture, "it-IT")
    frame.locator('.kie-palette-category-widget-button[title="Eventi iniziali"]').wait_for()
    frame.locator('.kie-palette-category-widget-button[title="Attività"]').click()
    page.wait_for_timeout(200)
    assert frame.locator(".kie-palette-item-anchor-spacer").filter(has_text="Utente").count() > 0
    page.mouse.click(296, 128)
    frame.locator('button[data-title="Proprietà"]').click()
    frame.locator('label[data-field="fieldLabel"] [data-field="labelText"]').filter(has_text="Nome").first.wait_for()
    frame.locator(".zoom-selector-menu").get_by_text("Adatta", exact=True).wait_for(state="attached", timeout=10000)
    # Collisioni intenzionali: questi nomi sono anche chiavi di traduzione.
    content = wait_content(page)
    process = ET.fromstring(content).find("{http://www.omg.org/spec/BPMN/20100524/MODEL}process")
    assert process.get("name") == "Properties", "Il nome del processo è stato tradotto!"
    task = process.find("{http://www.omg.org/spec/BPMN/20100524/MODEL}userTask")
    assert task.get("name") == "Name", "Il nome del task è stato tradotto!"
    assert frame.locator('textarea[name$=".general.name"]').input_value() == "Name"
    # Mutazioni successive: testi e placeholder fissi sì; valori e nomi liberi no.
    frame.evaluate("""() => {
      const probe = document.createElement('div');
      probe.id = 'i18n-probe';
      probe.innerHTML = '<label data-field="fieldLabel"><span data-field="labelText">Name</span></label>'
        + '<input placeholder="Name" value="Name"><div class="user-name">Name</div>'
        + '<button class="user-button">Name</button><svg><text>Name</text></svg>'
        + '<div contenteditable="true">Name</div>';
      document.body.appendChild(probe);
    }""")
    frame.locator("#i18n-probe input[placeholder='Nome']").wait_for(state="attached")
    assert frame.locator("#i18n-probe label").inner_text() == "Nome"
    assert frame.locator("#i18n-probe input").input_value() == "Name"
    for selector in (".user-name", ".user-button", "svg text", "[contenteditable]"):
        assert frame.locator("#i18n-probe " + selector).text_content() == "Name"
    frame.locator("#i18n-probe").evaluate("e => e.remove()")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--version", help="Versione prevista dopo un aggiornamento dell'editor")
    parser.add_argument("--chromium", default="/repl/tools/bin/chromium")
    parser.add_argument("--check", action="store_true", help="Esito non zero per nuove etichette senza traduzione")
    parser.add_argument("--static-only", action="store_true", help="Controlla solo versione e parità dei dizionari")
    parser.add_argument("--output", type=Path, help="Rapporto JSON della raccolta")
    args = parser.parse_args()
    version, dictionaries, errors = check_dictionaries(expected_version=args.version)
    report = {"editorVersion": version, "errors": errors}
    if not args.static_only and not errors:
        from playwright.sync_api import sync_playwright
        fixture = (HERE / "fixtures/approval-process.bpmn2").read_text()
        fixture = fixture.replace('name="ApprovalProcess"', 'name="Properties"').replace('name="Approve"', 'name="Name"')
        server = serve(ASSETS)
        try:
            with sync_playwright() as p:
                browser = p.chromium.launch(executable_path=args.chromium, args=["--no-sandbox"])
                try:
                    page = browser.new_page(viewport={"width": 1365, "height": 850})
                    base_url = f"http://127.0.0.1:{server.server_port}"
                    sources, panels = discover(page, base_url, fixture)
                    report.update(sources=sources, palettePanels=panels)
                    for language, translations in dictionaries.items():
                        missing = sorted(set(sources) - translations.keys())
                        if missing:
                            errors.append(f"{language}: etichette senza chiave: {json.dumps(missing, ensure_ascii=False)}")
                    if not errors:
                        verify_italian(page, base_url, fixture, dictionaries)
                        report["userContentPreserved"] = True
                finally:
                    browser.close()
        finally:
            server.shutdown()
    if args.output:
        args.output.write_text(json.dumps(report, indent=2, ensure_ascii=False) + "\n")
    print(json.dumps(report, indent=2, ensure_ascii=False))
    if errors and args.check:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
