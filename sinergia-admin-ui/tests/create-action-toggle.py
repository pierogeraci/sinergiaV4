"""Verifica il toggle «Azione Crea Nuovo» nel form property (Admin UI).

Nessuna scrittura: la PUT di salvataggio viene intercettata e annullata.
Credenziali solo da env (SINERGIA_E2E_FULL_USER / _PASSWORD), mai stampate.
"""
import asyncio, json, os, sys
from playwright.async_api import async_playwright

BASE = os.environ.get("ADMIN_URL", "http://127.0.0.1:4200")
OUT = os.path.join(os.path.dirname(__file__), "screens")
ENTITY, PROP = "6ace3512cd0b4178dd55be50", "6acdedeecd0b4178dd54b752"  # project / director (weakreference)


async def main():
    os.makedirs(OUT, exist_ok=True)
    async with async_playwright() as p:
        b = await p.chromium.launch(executable_path="/repl/tools/bin/chromium", headless=True, args=["--no-sandbox"])
        pg = await b.new_page(viewport={"width": 1500, "height": 1900})
        await pg.goto(BASE + "/", wait_until="networkidle")
        ins = pg.locator("input")
        await ins.nth(0).fill(os.environ["SINERGIA_E2E_FULL_USER"])
        await ins.nth(1).fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        await pg.get_by_role("button", name="Accedi").click()
        await pg.wait_for_url("**/client/home")

        writes = []
        async def trap(route):
            req = route.request
            if req.method in ("PUT", "POST"):
                writes.append((req.method, req.url, req.post_data))
                await route.abort()
            else:
                await route.continue_()
        await pg.route("**/api/sinergiaentity/**", trap)

        await pg.goto(f"{BASE}/entity-manage/{ENTITY}/simple-property/{PROP}", wait_until="networkidle")
        crea = pg.get_by_role("switch", name="Azione Crea Nuovo")
        col = pg.get_by_role("switch", name="Colonna di tabella")
        await crea.scroll_into_view_if_needed()

        async def state():
            return (await crea.get_attribute("aria-checked"), await col.get_attribute("aria-checked"))

        async def shot(name):
            await pg.screenshot(path=f"{OUT}/{name}.png")

        res = {}
        res["1_iniziale"] = await state(); await shot("1-iniziale-entrambi-spenti")
        await crea.click(); res["2_dopo_click_crea"] = await state(); await shot("2-crea-acceso-colonna-spenta")
        await col.click(); res["3_dopo_click_colonna"] = await state(); await shot("3-entrambi-accesi")
        await crea.click(); res["4_spegni_crea"] = await state(); await shot("4-crea-spenta-colonna-accesa")
        await crea.click(); await col.click()  # crea ON, colonna OFF
        res["5_finale"] = await state()
        await pg.get_by_role("button", name="SALVA").click()
        await pg.wait_for_timeout(1500)
        await shot("5-prima-del-salvataggio-crea-acceso")
        payload = json.loads(writes[0][2]) if writes else None
        res["payload_createAction"] = payload and payload.get("createAction")
        res["payload_tableColumn"] = payload and payload.get("tableColumn")
        print(json.dumps(res, indent=1))
        ok = (res["1_iniziale"] == ("false", "false") and res["2_dopo_click_crea"] == ("true", "false")
              and res["3_dopo_click_colonna"] == ("true", "true") and res["4_spegni_crea"] == ("false", "true")
              and res["payload_createAction"] is True and res["payload_tableColumn"] is False)
        print("PASS" if ok else "FAIL")
        await b.close()
        sys.exit(0 if ok else 1)

asyncio.run(main())
