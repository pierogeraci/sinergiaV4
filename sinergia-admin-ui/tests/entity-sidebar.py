"""Regressioni del menu entità A: dati reali + casi limite con risposte HTTP controllate.

Eseguire dopo ng build --configuration development. Login da env, nessuna credenziale
stampata o salvata. Nessuna scrittura: i comandi di aggiunta/modifica sono verificati
sul Router reale con navigazione catturata nel browser di test. Screenshot in /tmp.
"""
import asyncio
import json
import os
from pathlib import Path
from urllib.parse import urlparse

from playwright.async_api import async_playwright, expect

BASE = os.environ.get("ADMIN_URL", "https://" + os.environ["REPLIT_DEV_DOMAIN"] + ":4200")
OUT = Path("/tmp/sinergia-sidebar-tests")
CATEGORIES = {
    "property": ("properties", "simple-property"),
    "contained": ("contents", "content"),
    "permission": ("permissions", "permission"),
    "action": ("actions", "action"),
    "job": ("jobs", "job"),
    "policy": ("policies", "policy"),
    "workflow": ("workflows", "workflow"),
    "layout": ("layouts", "layout"),
}
NORMAL, SYSTEM, DOCUMENT = "f" * 24, "e" * 24, "d" * 24


def root(eid, **extra):
    return dict(id=eid, entityName="technicalOnly" + eid[0], labelSingleIT="Descrizione " + eid[0],
                labelSingleEN="Description " + eid[0], systemEntity=False,
                deliveryStatus=1, sinergiaDoc=False, **extra)


def detail(eid):
    data = root(eid)
    for category, (field, _) in CATEGORIES.items():
        data[field] = [dict(id=category + "-leaf", name="Voce " + category,
                            propertyName="Proprietà semplice", jobName="Job esempio",
                            labelIT="Contenuto esempio", labelEN="Example content")]
    data["properties"].extend([
        dict(id="system-property", propertyName="Proprietà di sistema", systemProperty=True),
        dict(id="nested", propertyName="Figlia", structuredId="structured"),
    ])
    data["structuredProperties"] = [
        dict(id="structured", name="Indirizzo", properties=[
            dict(id="nested", propertyName="Figlia", structuredId="structured")])
    ]
    return data


async def router_spy(page):
    await page.evaluate("""() => {
      const c = ng.getComponent(document.querySelector('app-entities-menu'));
      window.sidebarRoutes = [];
      c._router.navigate = commands => { window.sidebarRoutes.push(commands[0]); return Promise.resolve(true); };
    }""")


async def assert_route(page, path):
    await page.wait_for_function("(path) => window.sidebarRoutes.at(-1) === path", arg=path)
    actual = await page.evaluate("window.sidebarRoutes.at(-1)")
    assert actual == path, f"Route mismatch: {actual} != {path}"


async def open_sidebar(page):
    toggle = page.get_by_role("button", name="Apri o riduci menu entità", exact=True)
    if await toggle.get_attribute("aria-expanded") != "true":
        await toggle.click()
    await expect(page.locator(".sidebar-search")).to_be_visible()
    # Material's transform animation can still be running after the content becomes visible.
    await page.wait_for_function("""() => {
      const box = document.querySelector('.entities-sidebar').getBoundingClientRect();
      return box.x >= -0.1 && box.right <= innerWidth + 0.1;
    }""")


def category_row(page, eid, category):
    return page.locator(f'.category-row[data-parent-id="{eid}"][data-entity-type="{category}"]')


async def expand_category(page, eid, category):
    row = category_row(page, eid, category)
    await row.locator(".sidebar-node").click()
    await expect(row).to_have_attribute("aria-busy", "false")
    await expect(row).to_have_attribute("aria-expanded", "true")
    return row


async def main():
    OUT.mkdir(exist_ok=True)
    report, errors, blocked_writes = [], [], []
    async with async_playwright() as p:
        browser = await p.chromium.launch(executable_path="/repl/tools/bin/chromium", args=["--no-sandbox"])
        page = await browser.new_page(viewport=dict(width=1500, height=1000))
        page.on("pageerror", lambda e: errors.append(str(e)))
        await page.goto(BASE, wait_until="networkidle")
        await page.locator("input").nth(0).fill(os.environ["SINERGIA_E2E_FULL_USER"])
        await page.locator("input").nth(1).fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        await page.get_by_role("button", name="Accedi", exact=True).click()
        await page.wait_for_url("**/client/home")

        async def read_only(route):
            r = route.request
            if r.method in ("PUT", "PATCH", "DELETE") or (r.method == "POST" and "/search" not in r.url):
                blocked_writes.append(r.method)
                await route.abort()
            else:
                await route.continue_()
        await page.route("**/api/**", read_only)
        async with page.expect_response(lambda r: "/api/sinergiaentity/?" in r.url) as response:
            await page.goto(BASE + "/entity-manage/entities", wait_until="networkidle")
        catalogue = await (await response.value).json()
        await open_sidebar(page)
        await expect(page.locator(".root-row")).to_have_count(len(catalogue))
        colors = await page.locator(".entities-sidebar mat-icon").evaluate_all("""icons =>
          icons.filter(icon => !icon.closest('.sidebar-mark'))
               .map(icon => getComputedStyle(icon).color)""")
        assert colors and all(color == "rgb(35, 68, 92)" for color in colors), "Non-brand icon color"
        search = page.locator("#entity-description-search")
        await search.fill("AssetDocument")
        await expect(page.locator(".root-row")).to_have_count(0)
        await search.fill("aSSet Documento")
        await expect(page.locator(".root-row")).to_have_count(1)
        await page.get_by_role("button", name="Cancella ricerca", exact=True).click()
        await expect(page.locator(".root-row")).to_have_count(len(catalogue))
        report.append("Dati reali: catalogo completo; ricerca solo descrizione, case-insensitive; reset")

        target = next(e for e in catalogue if e["entityName"] == "project")
        eid = target["id"]
        entity_row = page.locator(f'.root-row[data-node-id="{eid}"]')
        await entity_row.locator(".sidebar-node").click()
        await page.wait_for_url(f"**/entity-manage/entity/{eid}")
        await expect(page.locator("app-widget-entity-form")).to_be_visible()
        await entity_row.locator(".sidebar-toggle").click()
        async with page.expect_response(lambda r: r.url.split("?")[0].endswith("/api/sinergiaentity/" + eid)) as response:
            await expand_category(page, eid, "property")
        real_detail = await (await response.value).json()
        simple = next(prop for prop in real_detail["properties"] if not prop.get("structuredId"))
        await page.locator(f'.leaf-row[data-node-id="{simple["id"]}"] .sidebar-node').click()
        suffix = "system-simple-property" if simple.get("systemProperty") else "simple-property"
        await page.wait_for_url(f'**/entity-manage/{eid}/{suffix}/{simple["id"]}')
        await expect(page.locator("app-widget-property-form")).to_be_visible()
        report.append("Dati reali: apertura form entità e form modifica proprietà")

        await router_spy(page)
        real_counts = {}
        for category, (field, _) in CATEGORIES.items():
            await expand_category(page, eid, category)
            values = real_detail.get(field) or []
            if category == "property":
                values = [v for v in values if not v.get("structuredId")] + (real_detail.get("structuredProperties") or [])
            for value in values:
                await expect(page.locator(f'.leaf-row[data-node-id="{value["id"]}"]').first).to_be_visible()
            real_counts[category] = len(values)
        report.append({"Dati reali: tutte le foglie confrontate con API": real_counts})
        await page.screenshot(path=str(OUT / "real-desktop.png"))

        # Controlled responses cover missing/rare data without modifying a database.
        normal = root(NORMAL)
        system = root(SYSTEM); system["systemEntity"] = True; system["syncStatus"] = "ERROR"
        document = root(DOCUMENT); document["sinergiaDoc"] = True; document["deliveryStatus"] = 0
        details = {eid: detail(eid) for eid in (NORMAL, SYSTEM, DOCUMENT)}
        state = dict(catalogue=[normal, system, document], fail_list=False, fail_detail=False)

        async def fixture(route):
            req = route.request
            path = urlparse(req.url).path
            if req.method != "GET":
                await route.fallback()
            elif path == "/api/sinergiaentity/":
                await route.fulfill(status=500 if state["fail_list"] else 200,
                                    json={"message": "Test failure"} if state["fail_list"] else state["catalogue"])
            elif path.rsplit("/", 1)[-1] in details:
                await route.fulfill(status=500 if state["fail_detail"] else 200,
                                    json={"message": "Test failure"} if state["fail_detail"] else details[path.rsplit("/", 1)[-1]])
            else:
                await route.fallback()
        await page.route("**/api/sinergiaentity/**", fixture)
        await page.goto(BASE + "/entity-manage/entities", wait_until="networkidle")
        await open_sidebar(page)
        await router_spy(page)
        await page.locator(f'.root-row[data-node-id="{NORMAL}"] .sidebar-toggle').click()

        for category, (_, suffix) in CATEGORIES.items():
            row = await expand_category(page, NORMAL, category)
            await row.locator(".sidebar-add").click()
            if category == "property":
                await page.locator("mat-dialog-content button").first.click()
                await assert_route(page, f"entity-manage/{NORMAL}/simple-property")
                await row.locator(".sidebar-add").click()
                await page.locator("mat-dialog-content button").nth(1).click()
                await assert_route(page, f"entity-manage/{NORMAL}/structured-property")
            else:
                await assert_route(page, f"entity-manage/{NORMAL}/{suffix}")
            await page.locator(f'.leaf-row[data-node-id="{category}-leaf"] .sidebar-node').click()
            await assert_route(page, f"entity-manage/{NORMAL}/{suffix}/{category}-leaf")
            # Both directions, repeatedly: the DOM must update, not only component state.
            await row.locator(".sidebar-toggle").click()
            await expect(row).to_have_attribute("aria-expanded", "false")
            await row.locator(".sidebar-toggle").click()
            await expect(row).to_have_attribute("aria-expanded", "true")
        report.append("Risposte controllate: aggiunta e modifica per tutte le 8 categorie; espansione e chiusura ripetute")

        structured = page.locator('.leaf-row[data-node-id="structured"]')
        await structured.locator(".sidebar-node").click()
        await assert_route(page, f"entity-manage/{NORMAL}/structured-property/structured")
        await page.locator('.leaf-row[data-node-id="nested"] .sidebar-node').click()
        await assert_route(page, f"entity-manage/{NORMAL}/simple-property/nested")
        await structured.locator(".sidebar-add").click()
        await assert_route(page, f"entity-manage/{NORMAL}/structured/simple-property")
        await page.locator('.leaf-row[data-node-id="system-property"] .sidebar-node').click()
        await assert_route(page, f"entity-manage/{NORMAL}/system-simple-property/system-property")
        report.append("Proprietà strutturate, foglie annidate, + nella struttura, proprietà di sistema")

        # Filtering must preserve branch state; a refresh must fetch new leaves for open branches.
        await search.fill("Descrizione f")
        await search.fill("inesistente")
        await expect(page.locator(".root-row")).to_have_count(0)
        await search.fill("")
        await expect(category_row(page, NORMAL, "layout")).to_have_attribute("aria-expanded", "true")
        details[NORMAL]["layouts"].append(dict(id="fresh-layout", name="Layout aggiornato"))
        await page.evaluate("ng.getComponent(document.querySelector('app-entities-menu')).executeActionMenu({action:'refresh'})")
        await expect(page.locator('.leaf-row[data-node-id="fresh-layout"]')).to_be_visible()
        report.append("Stato preservato dopo filtro e refresh; nuove foglie visibili dopo aggiornamento")

        await page.locator(f'.root-row[data-node-id="{SYSTEM}"] .sidebar-toggle').click()
        await expect(page.locator(f'.category-row[data-parent-id="{SYSTEM}"] .sidebar-add')).to_have_count(0)
        for category, (_, suffix) in CATEGORIES.items():
            await expand_category(page, SYSTEM, category)
            await expect(page.locator(".category-row.is-selected")).to_have_count(1)
            leaf = page.locator(f'.leaf-row[data-parent-id="{SYSTEM}"][data-node-id="{category}-leaf"] .sidebar-node')
            await leaf.click()
            await assert_route(page, f"entity-manage/{SYSTEM}/system-{suffix}/{category}-leaf")
        sys_struct = page.locator(f'.leaf-row[data-parent-id="{SYSTEM}"][data-node-id="structured"]')
        await sys_struct.locator(".sidebar-node").click()
        await assert_route(page, f"entity-manage/{SYSTEM}/system-structured-property/structured")
        await expect(sys_struct.locator(".sidebar-add")).to_have_count(0)
        await page.locator(f'.leaf-row[data-parent-id="{SYSTEM}"][data-node-id="nested"] .sidebar-node').click()
        await assert_route(page, f"entity-manage/{SYSTEM}/system-simple-property/nested")
        await expect(page.locator(".sync-indicator.sync-error")).to_have_count(1)
        await page.locator(f'.root-row[data-node-id="{DOCUMENT}"] .sidebar-toggle').click()
        await expect(category_row(page, DOCUMENT, "contained")).to_have_count(0)
        await expect(page.locator(f'.root-row[data-node-id="{DOCUMENT}"]')).to_have_class(__import__("re").compile(".*is-draft.*"))
        report.append("Entità di sistema: nessun +, tutte le route system; asset/documento senza Contenuti; indicatori bozza/sync")

        state["fail_detail"] = True
        await category_row(page, DOCUMENT, "property").locator(".sidebar-node").click()
        await expect(page.locator(".sidebar-scroll [role=alert]")).to_be_visible()
        state["fail_detail"] = False
        details[DOCUMENT] = {**document, **{field: None for field, _ in CATEGORIES.values()}, "structuredProperties": None}
        await expand_category(page, DOCUMENT, "property")
        await expect(page.locator(".sidebar-scroll [role=alert]")).to_have_count(0)
        report.append("Errore caricamento foglie e retry; liste null senza crash")

        for width in (390, 320):
            await page.set_viewport_size(dict(width=width, height=844))
            await page.goto(BASE + "/entity-manage/entities", wait_until="networkidle")
            await open_sidebar(page)
            box = await page.locator(".entities-sidebar").bounding_box()
            assert box["width"] <= width and box["x"] >= -1, "Drawer outside viewport"
            overflow = await page.locator(".entities-sidebar").evaluate("(e)=>e.scrollWidth>e.clientWidth")
            assert not overflow, "Sidebar horizontal overflow"
            await page.get_by_role("button", name="Chiudi menu entità", exact=True).click()
            await expect(page.locator(".sidebar-search")).to_be_hidden()
            await open_sidebar(page)
            await page.screenshot(path=str(OUT / f"mobile-{width}.png"))
        report.append("Mobile 390/320: dimensioni, assenza overflow, chiusura e riapertura")

        state["catalogue"] = []
        await page.goto(BASE + "/entity-manage/entities", wait_until="networkidle")
        await open_sidebar(page)
        await expect(page.locator(".root-row")).to_have_count(0)
        await expect(page.locator(".sidebar-scroll [role=status]")).to_be_visible()
        state["fail_list"] = True
        await page.reload(wait_until="networkidle")
        await open_sidebar(page)
        await expect(page.locator(".sidebar-retry")).to_be_visible()
        state["fail_list"] = False
        state["catalogue"] = [normal]
        await page.locator(".sidebar-retry").click()
        await expect(page.locator(".root-row")).to_have_count(1)
        report.append("Catalogo vuoto; errore catalogo e retry riuscito")
        assert not blocked_writes, "Unexpected mutation attempted"
        assert not errors, "Browser errors: " + "; ".join(errors)
        await browser.close()
    print(json.dumps(dict(result="PASS", checks=report, writes=0, pageErrors=errors), ensure_ascii=False, indent=2))


asyncio.run(main())
