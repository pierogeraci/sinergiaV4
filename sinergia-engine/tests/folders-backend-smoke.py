"""Verifiche HTTP di sola lettura del breadcrumb attraverso i due proxy UI.

Credenziali lette dall'ambiente, mai registrate. Nessuna modifica a item,
configurazioni o profili; l'ID cercato è deliberatamente inesistente.
"""
import asyncio
import json
import os
import sys
from pathlib import Path
from playwright.async_api import async_playwright

ADMIN = os.environ.get("ADMIN_URL", "http://127.0.0.1:4200")
DOCUMENTALE = os.environ.get("DOCUMENTALE_URL", "http://127.0.0.1:5000")
ROUTE = "/ws-impl/item/hierarchy/breadcrumb/000000000000000000000001"
OUT = Path(__file__).resolve().parents[2] / "generated-artifacts" / "cartelle-passi-5-8-http.json"
CORE_ONLY = "--only-core" in sys.argv


async def main():
    phase = "login"
    results = {}
    try:
        async with async_playwright() as p:
            browser = await p.chromium.launch(executable_path="/repl/tools/bin/chromium",
                    headless=True, args=["--no-sandbox", "--disable-dev-shm-usage"])
            context = await browser.new_context(ignore_https_errors=True)
            page = await context.new_page()
            page.set_default_timeout(30000)
            auth = {}

            def capture(request):
                if "/api/sinergiaentity" in request.url and "authorization" in request.headers:
                    auth["authorization"] = request.headers["authorization"]

            page.on("request", capture)
            await page.goto(ADMIN + "/", wait_until="networkidle")
            await page.locator("input").nth(0).fill(os.environ["SINERGIA_E2E_FULL_USER"])
            await page.locator("input").nth(1).fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
            await page.get_by_role("button", name="Accedi", exact=True).click()
            await page.wait_for_url("**/client/home")
            await page.goto(ADMIN + "/entity-manage/entity", wait_until="networkidle")
            for _ in range(100):
                if auth:
                    break
                await page.wait_for_timeout(100)
            assert auth, "Authentication was not captured"
            if CORE_ONLY:
                core = os.environ.get("CORE_URL", "http://127.0.0.1:8088/sinergia-core")
                route = "/jcr/entities/users/profiles/items/hierarchy/breadcrumb/000000000000000000000001"
                for name, headers, marker, statuses in (
                        ("core:authenticated_missing_item", dict(auth), "RESOURCE_ITEM_NOT_FOUND", (404, 500)),
                        ("core:foreign_tenant", {**auth, "x-tenant-id": "__other_tenant__"},
                         "BREADCRUMB_IDENTITY_REJECTED", (401, 403, 404, 500))):
                    phase = name
                    response = await context.request.get(core + route, headers=headers)
                    body = await response.text()
                    no_titles = '"title"' not in body and '"entityName"' not in body
                    expected_engine_result = marker in body
                    results[name] = {"status": response.status, "no_node_details": no_titles,
                                     "expected_engine_result": expected_engine_result}
                    assert response.status in statuses and no_titles and expected_engine_result, phase
            for proxy, base in ({} if CORE_ONLY else {"admin": ADMIN, "documentale": DOCUMENTALE}).items():
                cases = {
                    "anonymous": ({}, 401),
                    "forged_headers": ({
                        "x-tenant-id": "master", "x-username": "admin",
                        "x-profile-id": "000000000000000000000002",
                        "x-role-id": "000000000000000000000003",
                        "x-group-id": "000000000000000000000004"}, 401),
                    "invalid_token": ({"authorization": "Bearer invalid.token.fixture"}, 401),
                    "authenticated_missing_item": (dict(auth), 404),
                    "foreign_tenant": ({**auth, "x-tenant-id": "__other_tenant__"}, 403),
                    "unowned_profile": ({**auth, "x-profile-id": "000000000000000000000002"}, 403),
                }
                for name, (headers, expected) in cases.items():
                    phase = proxy + ":" + name
                    response = await context.request.get(base + ROUTE, headers=headers)
                    body = await response.text()
                    no_titles = '"title"' not in body and '"entityName"' not in body
                    results[phase] = {"status": response.status, "no_node_details": no_titles}
                    assert response.status == expected and no_titles, phase
            await browser.close()
        output = OUT.with_name(OUT.stem + "-core.json") if CORE_ONLY else OUT
        output.parent.mkdir(parents=True, exist_ok=True)
        output.write_text(json.dumps({"ok": True, "checks": results}, indent=2))
        print(json.dumps({"ok": True, "checks": len(results)}))
    except Exception as error:
        # Non includere messaggi Playwright, header, screenshot o dati della sessione.
        print(json.dumps({"ok": False, "phase": phase, "error_type": type(error).__name__,
                          "checks": results}))
        raise SystemExit(1)


asyncio.run(main())
