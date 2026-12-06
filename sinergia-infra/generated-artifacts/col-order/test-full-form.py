"""Local-only checks of the isolated entity-form mockup; no authentication or API."""
import asyncio
import json
from playwright.async_api import async_playwright

URL = "http://127.0.0.1:80/__mockup/preview/entity-form-redesign/EntityForm"


async def main():
    async with async_playwright() as p:
        browser = await p.chromium.launch(
            executable_path="/repl/tools/bin/chromium", headless=True, args=["--no-sandbox"])
        page = await browser.new_page(viewport={"width": 1440, "height": 1000})
        errors = []
        page.on("pageerror", lambda e: errors.append(str(e)))
        await page.goto(URL, wait_until="networkidle")
        fields = ["entityName", "parentId", "labelSingleIT", "labelSingleEN",
                  "labelMultiIT", "labelMultiEN", "icon", "color", "openPropertyName",
                  "defaultLayoutId", "validationRuleId", "securityRuleId",
                  "titleRuleId", "templateHtml", "defaultWorkflowId", "jsScript"]
        for field in fields:
            assert await page.locator("#" + field).count() == 1, field
        assert await page.get_by_role("switch").count() == 11
        assert await page.locator("table").count() == 0

        async def names():
            return await page.locator(".ef-order-row code").all_text_contents()

        assert (await names())[0] == "title"
        await page.get_by_role("button", name="Porta Sigla (acronym) in cima", exact=True).click()
        assert (await names())[:2] == ["title", "acronym"]
        await page.locator("#openPropertyName").select_option("orderCode")
        assert (await names())[0] == "orderCode"
        assert (await names()).count("orderCode") == 1
        assert "title" in await names()
        await page.get_by_role("switch", name="Colonne di audit", exact=False).click()
        assert "creationDate" in await names()
        await page.get_by_role("button", name="Porta Creato il (creationDate) in cima", exact=True).click()
        assert (await names())[1] == "creationDate"
        await page.get_by_role("switch", name="Colonne di audit", exact=False).click()
        assert (await names())[1] == "acronym"
        await page.get_by_role("button", name="Porta CIG (cig) in cima", exact=True).click()
        assert (await names())[1] == "cig"
        await page.get_by_role("switch", name="Mostra la colonna Cartelle", exact=False).click()
        assert (await names())[:3] == ["orderCode", "folders", "cig"]
        await page.get_by_role("button", name="Ripristina ordine iniziale", exact=True).click()
        assert (await names())[:3] == ["orderCode", "folders", "eutCode"]

        await page.get_by_role("button", name="ANNULLA", exact=True).click()
        assert await page.locator("#openPropertyName").input_value() == "title"
        await page.get_by_role("button", name="Prova stato di errore").click()
        await page.get_by_role("button", name="Riprova", exact=True).click()
        await page.wait_for_timeout(1100)
        assert "Completata" in await page.locator(".ef-sync").inner_text()
        await page.get_by_role("button", name="SALVA", exact=True).click()
        assert "Simulazione" in await page.locator(".ef-save-feedback").inner_text()
        await page.get_by_role("button", name="PUBBLICA", exact=True).click()
        assert await page.get_by_role("button", name="PUBBLICA", exact=True).count() == 0

        for width, height in [(1440, 1000), (768, 1024), (390, 844)]:
            await page.set_viewport_size({"width": width, "height": height})
            await page.wait_for_timeout(300)
            assert await page.evaluate("document.documentElement.scrollWidth <= innerWidth"), width
        assert not errors, errors
        print(json.dumps({"fields_present": len(fields), "switches": 11,
                          "order_change": "passed", "open_column_change": "passed",
                          "audit_toggle_and_reorder": "passed", "folders": "passed",
                          "cancel_sync_save_publish": "passed",
                          "responsive_widths": [1440, 768, 390], "browser_errors": errors}))
        await browser.close()


asyncio.run(main())
