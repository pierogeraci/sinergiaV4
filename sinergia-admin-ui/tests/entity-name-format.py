"""Verifica il formato del nome tecnico dell'entità (Admin UI + engine).

- UI: lo spazio digitato viene ignorato; un nome incollato non conforme mostra l'errore e disabilita SALVA.
- Server: POST con nomi non conformi rifiutati con INVALID_ENTITY_NAME (nessuna entità creata:
  vengono inviati solo nomi non validi).
Credenziali solo da env (SINERGIA_E2E_FULL_USER / _PASSWORD), mai stampate.
"""
import asyncio, json, os, sys
from playwright.async_api import async_playwright

BASE = os.environ.get("ADMIN_URL", "http://127.0.0.1:4200")


async def main():
    res = {}
    async with async_playwright() as p:
        b = await p.chromium.launch(executable_path="/repl/tools/bin/chromium", headless=True, args=["--no-sandbox"])
        pg = await b.new_page(viewport={"width": 1500, "height": 1200})
        await pg.goto(BASE + "/", wait_until="networkidle")
        ins = pg.locator("input")
        await ins.nth(0).fill(os.environ["SINERGIA_E2E_FULL_USER"])
        await ins.nth(1).fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        await pg.get_by_role("button", name="Accedi").click()
        await pg.wait_for_url("**/client/home")

        auth = {}
        def capture(req):
            if "/api/" in req.url and "authorization" in req.headers and not auth:
                auth.update({k: v for k, v in req.headers.items()
                             if k in ("authorization", "x-tenant-id", "tenantid", "x-username")})
                auth["_url"] = req.url
        pg.on("request", capture)

        await pg.goto(f"{BASE}/entity-manage/entity", wait_until="networkidle")
        name = pg.locator("input[formcontrolname='entityName']")
        await name.focus()
        await name.press_sequentially("ab c")
        res["digitato 'ab c'"] = await name.input_value()

        await name.fill(" deliveryReceipt")
        await name.blur()
        await pg.wait_for_timeout(300)
        err = pg.locator("mat-error")
        res["errore con spazio iniziale"] = (await err.all_inner_texts())
        save = pg.get_by_role("button", name="SALVA")
        res["SALVA disabilitato"] = await save.is_disabled() if await save.count() else None

        await name.fill("deliveryReceipt")
        await pg.wait_for_timeout(300)
        res["errore con nome valido"] = (await err.all_inner_texts())

        # Server: base URL dell'engine come la usa l'Admin.
        api = auth.pop("_url", "")
        root = api[:api.index("/api/") + len("/api/")] if "/api/" in api else None
        server = {}
        if root:
            for bad in [" deliveryReceipt", "delivery Receipt", "deliveryReceipt ", "1doc", "docu-mento"]:
                r = await pg.request.post(root + "sinergiaentity/", headers={**auth, "content-type": "application/json"},
                                          data=json.dumps({"entityName": bad, "deliveryStatus": 0,
                                                           "labelSingleIT": "x", "labelSingleEN": "x",
                                                           "labelMultiIT": "x", "labelMultiEN": "x"}))
                server[repr(bad)] = (r.status, (await r.text())[:60])
        res["server"] = server
        await b.close()

    print(json.dumps(res, indent=1, ensure_ascii=False))
    ok = (res["digitato 'ab c'"] == "abc"
          and any("senza spazi" in t or "no spaces" in t for t in res["errore con spazio iniziale"])
          and res["SALVA disabilitato"] is True
          and not res["errore con nome valido"]
          and server and all(v[1] == "INVALID_ENTITY_NAME" for v in server.values()))
    print("PASS" if ok else "FAIL")
    sys.exit(0 if ok else 1)

asyncio.run(main())
