"""Passo 4 Cartelle: Admin reale, login da env e nessuna scrittura.

I salvataggi create/update sono intercettati prima di raggiungere l'Engine.
Le varianti legacy/system/configurazione usano risposte GET controllate.
Credenziali, header e dati delle entità non sono inclusi nel rapporto.
"""
import asyncio
import json
import os
import re
import traceback
from pathlib import Path

from playwright.async_api import async_playwright, expect

BASE = os.environ.get("ADMIN_URL", "http://127.0.0.1:4200")
OUT = Path(__file__).resolve().parents[2] / "generated-artifacts" / "cartelle-passo-4"
FOLDERS_ID = "5f5e100000000000000000a5"
phase = "avvio"


async def main():
    global phase
    OUT.mkdir(parents=True, exist_ok=True)
    results, writes, auth = {}, [], {}
    async with async_playwright() as p:
        browser = await p.chromium.launch(
            executable_path="/repl/tools/bin/chromium", headless=True,
            args=["--no-sandbox", "--disable-dev-shm-usage"])
        page = await browser.new_page(viewport={"width": 1440, "height": 1100})
        page.set_default_timeout(20000)

        def remember_auth(req):
            if "/api/sinergiaentity" in req.url and "authorization" in req.headers:
                auth.update(req.headers)
        page.on("request", remember_auth)
        phase = "login"
        await page.goto(BASE + "/", wait_until="networkidle")
        await page.locator("input").nth(0).fill(os.environ["SINERGIA_E2E_FULL_USER"])
        await page.locator("input").nth(1).fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        await page.get_by_role("button", name="Accedi", exact=True).click()
        await page.wait_for_url("**/client/home")

        async def prevent_writes(route):
            req = route.request
            if req.method in ("PUT", "DELETE") or (
                req.method == "POST" and re.search(r"/api/sinergiaentity/?$", req.url)
            ):
                payload = req.post_data_json or {}
                writes.append({"method": req.method, "config": payload.get("foldersColumnConfig")})
                await route.fulfill(status=409, json={"message": "Verifica senza scrittura"})
            else:
                await route.continue_()
        await page.route("**/api/sinergiaentity/**", prevent_writes)

        visible = page.get_by_role("switch", name="Mostra la colonna Cartelle", exact=True)
        hideable = page.get_by_role("switch", name="Consenti di nascondere la colonna", exact=True)
        save = page.get_by_role("button", name="SALVA", exact=True)

        async def state(v, h):
            await expect(visible).to_have_attribute("aria-checked", str(v).lower())
            await expect(hideable).to_have_attribute("aria-checked", str(h).lower())

        phase = "creazione_e_validazione"
        await page.goto(BASE + "/entity-manage/entity", wait_until="networkidle")
        await state(False, True)
        await hideable.click()
        await expect(page.get_by_role("alert").filter(has_text="Cartelle")).to_be_visible()
        await expect(save).to_be_disabled()
        results["default_e_blocco_combinazione_invalida"] = True
        await visible.click()
        await state(True, False)
        # Entrambi i versi e clic ripetuti devono aggiornare anche il DOM.
        await hideable.click()
        await state(True, True)
        await visible.click()
        await state(False, True)
        await visible.click()
        await hideable.click()
        await state(True, False)
        for field in ("entityName", "labelSingleIT", "labelSingleEN", "labelMultiIT", "labelMultiEN"):
            await page.locator(f"input[formcontrolname='{field}']").fill("FoldersStep4Check")
        await expect(save).to_be_enabled()
        async with page.expect_response(lambda r: r.request.method == "POST"
                                        and "/api/sinergiaentity/" in r.url and r.status == 409):
            await save.click()
        assert writes[-1] == {"method": "POST", "config": {"visible": True, "hidden": False}}
        results["payload_creazione_false_preservato"] = True

        phase = "lettura_entita_esistente"
        response = await page.request.get(
            BASE + "/api/sinergiaentity/?deliveryStatus=0&deliveryStatus=1", headers=auth)
        assert response.status == 200
        candidates = await response.json()
        entity = None
        for candidate in candidates:
            detail = await page.request.get(BASE + "/api/sinergiaentity/" + candidate["id"], headers=auth)
            if detail.status != 200:
                continue
            data = await detail.json()
            if not data.get("systemEntity") and data.get("openPropertyName"):
                entity = data
                break
        assert entity, "Nessuna entità modificabile adatta al collaudo"
        entity_id = entity["id"]
        # Attenzione: /{id}/ è la LISTA dei tipi base, /{id} è il DETTAGLIO.
        detail_pattern = re.compile(r"/api/sinergiaentity/" + re.escape(entity_id) + r"(?:\?.*)?$")
        variant = {}
        applied = []

        async def entity_variant(route):
            if route.request.method != "GET":
                return await prevent_writes(route)
            payload = dict(entity)
            payload.update(variant)
            if variant.get("foldersColumnConfig") == "legacy":
                payload.pop("foldersColumnConfig", None)
            applied.append(True)
            await route.fulfill(status=200, json=payload)
        await page.route(detail_pattern, entity_variant)
        entity_url = BASE + "/entity-manage/entity/" + entity_id

        phase = "modifica_e_conservazione_opzioni"
        variant.update({"foldersColumnConfig": {"visible": True, "hidden": False}})
        await page.goto(entity_url, wait_until="networkidle")
        assert applied, "Risposta controllata non applicata al dettaglio"
        phase = "modifica_stato_caricato"
        await state(True, False)
        await page.locator("input[formcontrolname='labelSingleEN']").fill("Folders configuration check")
        await expect(save).to_be_enabled()
        phase = "modifica_salvataggio"
        async with page.expect_response(lambda r: r.request.method == "PUT"
                                        and "/api/sinergiaentity/" in r.url and r.status == 409):
            await save.click()
        phase = "modifica_payload"
        assert writes[-1] == {"method": "PUT", "config": {"visible": True, "hidden": False}}
        results["modifica_altri_campi_preserva_impostazioni"] = True

        phase = "configurazione_legacy"
        variant.update({"foldersColumnConfig": "legacy"})
        await page.goto(entity_url, wait_until="networkidle")
        await state(False, True)
        await visible.click()
        await expect(save).to_be_enabled()
        await visible.scroll_into_view_if_needed()
        await page.locator("[formgroupname='foldersColumnConfig']").locator("..").screenshot(
            path=str(OUT / "impostazioni-cartelle.png"))
        async with page.expect_response(lambda r: r.request.method == "PUT"
                                        and "/api/sinergiaentity/" in r.url and r.status == 409):
            await save.click()
        assert writes[-1] == {"method": "PUT", "config": {"visible": True, "hidden": True}}
        results["legacy_e_modifica_configurazione"] = True

        phase = "entita_di_sistema"
        variant.update({"systemEntity": True, "foldersColumnConfig": {"visible": False, "hidden": True}})
        await page.goto(entity_url, wait_until="networkidle")
        await expect(visible).to_be_disabled()
        await expect(hideable).to_be_disabled()
        assert len(writes) == 3
        results["entita_di_sistema_sola_lettura"] = True
        await page.unroute(detail_pattern, entity_variant)

        phase = "cataloghi_backend_reali"
        # Questi due cataloghi sono risposte reali del backend, non intercettate.
        for suffix, expected in (
            ("?includeSystem=true", False),
            ("?includeSystem=true&includeTableSystem=true", True),
        ):
            result = await page.request.get(
                BASE + "/api/sinergiaentity/" + entity_id + "/components" + suffix, headers=auth)
            assert result.status == 200
            found = [x for x in await result.json() if x["id"] == FOLDERS_ID]
            assert bool(found) is expected
            if found:
                assert len(found) == 1 and found[0]["systemProperty"] is True
        results["cataloghi_reali_permessi_distinti_da_layout"] = True

        phase = "selettori_permessi"
        await page.goto(BASE + "/entity-manage/" + entity_id + "/permission", wait_until="networkidle")
        inputs = page.locator("input[aria-autocomplete='list']")
        await inputs.nth(0).fill("Cartelle")
        option = page.get_by_role("option", name="Cartelle", exact=True)
        await expect(option).to_be_visible()
        await option.click()
        await inputs.nth(1).fill("Cartelle")
        await expect(option).to_have_count(0)
        results["cartelle_selezionabile_in_lettura_non_in_scrittura"] = True
        results["richieste_di_scrittura_intercettate"] = len(writes)
        (OUT / "risultati.json").write_text(json.dumps(results, indent=2))
        print(json.dumps(results, indent=2))
        await browser.close()


if __name__ == "__main__":
    try:
        asyncio.run(main())
    except Exception as exc:
        # Non stampare traceback o risposte HTTP che potrebbero contenere dati privati.
        own_frames = [f.lineno for f in traceback.extract_tb(exc.__traceback__) if f.filename == __file__]
        print("Verifica browser fallita:", phase, type(exc).__name__, "linee", own_frames)
        raise SystemExit(1)
