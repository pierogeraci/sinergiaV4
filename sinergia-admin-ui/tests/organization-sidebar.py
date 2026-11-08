"""Sidebar organigramma: navigazione reale e azioni catturate senza scritture.

Eseguire dopo npm run build -- --configuration development.
Login da variabili SINERGIA_E2E_FULL_*, screenshot solo in /tmp.
"""
import asyncio
import json
import os
import re

from playwright.async_api import async_playwright, expect

BASE = os.environ.get("ADMIN_URL", "https://" + os.environ["REPLIT_DEV_DOMAIN"] + ":4200")
COMPONENT = "ng.getComponent(document.querySelector('app-organization-chart-menu'))"


async def main():
    async with async_playwright() as p:
        browser = await p.chromium.launch(
            executable_path="/repl/tools/bin/chromium", args=["--no-sandbox"])
        page = await browser.new_page(viewport={"width": 1440, "height": 1000})
        errors = []
        page.on("pageerror", lambda error: errors.append(str(error)))
        await page.goto(BASE + "/auth", wait_until="networkidle")
        await page.locator("input").nth(0).fill(os.environ["SINERGIA_E2E_FULL_USER"])
        await page.locator("input").nth(1).fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        await page.get_by_role("button", name="Accedi", exact=True).click()
        await page.wait_for_url("**/client/home", wait_until="domcontentloaded")
        await page.goto(BASE + "/organization-chart/home", wait_until="networkidle")
        sidebar = page.locator(".org-chart-sidebar")
        await expect(sidebar).to_be_visible()
        await expect(sidebar.locator("input")).to_have_count(0)
        await expect(sidebar.locator(".sidebar-row").first).to_be_visible()

        def row(node_id):
            return sidebar.locator(".sidebar-row").filter(
                has=page.locator(f'.sidebar-node[data-test-node="{node_id}"]'))

        async def identify_rows():
            return await page.evaluate(f"""() => {{
              const c = {COMPONENT};
              const rows = [...document.querySelectorAll('.org-tree .sidebar-row')];
              const nodes = c.treeControl.dataNodes.filter(d => {{
                let level = d.level;
                let index = c.treeControl.dataNodes.indexOf(d);
                while (level > 0 && index > 0) {{
                  index--;
                  const parent = c.treeControl.dataNodes[index];
                  if (parent.level === level - 1) {{
                    if (!c.treeControl.isExpanded(parent)) return false;
                    level--;
                  }}
                }}
                return true;
              }});
              rows.forEach((r, i) => r.querySelector('.sidebar-node')
                .setAttribute('data-test-node', nodes[i].node.id));
              return nodes.map(d => ({{id:d.node.id, type:d.node.type,
                level:d.level, parentId:d.node.parentId, groupId:d.node.groupId}}));
            }}""")

        nodes = await identify_rows()
        group = next(n for n in nodes if n["type"] == "group")
        await row(group["id"]).locator(".sidebar-node").focus()
        await page.keyboard.press("Enter")
        await page.wait_for_url("**/group/" + group["id"], wait_until="domcontentloaded")
        await expect(row(group["id"])).to_have_class(re.compile("is-selected"))
        await row(group["id"]).locator(".sidebar-button").first.click()
        await expect(sidebar.get_by_role("button", name="Crea nuovo ruolo", exact=True)).to_be_visible()
        nodes = await identify_rows()
        role_list = next(n for n in nodes if n["id"].startswith("roles_"))
        await row(role_list["id"]).locator(".sidebar-button").first.click()
        await expect(sidebar.get_by_role("button", name="Crea nuovo profilo", exact=True).first).to_be_visible()
        nodes = await identify_rows()
        role = next(n for n in nodes if n["type"] == "role" and not n["id"].startswith("roles_"))
        await row(role["id"]).locator(".sidebar-node").click()
        await page.wait_for_url("**/role/" + role["id"], wait_until="domcontentloaded")
        await expect(row(role["id"]).locator(".sidebar-node")).to_have_attribute("aria-current", "page")
        await page.go_back(wait_until="domcontentloaded")
        await expect(row(group["id"]).locator(".sidebar-node")).to_have_attribute("aria-current", "page")
        await page.go_forward(wait_until="domcontentloaded")
        await expect(row(role["id"]).locator(".sidebar-node")).to_have_attribute("aria-current", "page")
        await row(role["id"]).locator(".sidebar-button").first.click()
        await expect(sidebar.locator(".leaf-row").first).to_be_visible()
        nodes = await identify_rows()
        profile = next(n for n in nodes if n["type"] == "profile")
        await row(profile["id"]).locator(".sidebar-node").click()
        await page.wait_for_url("**/profile/" + profile["id"], wait_until="domcontentloaded")
        await expect(row(profile["id"]).locator(".sidebar-node")).to_have_attribute("aria-current", "page")
        await page.wait_for_load_state("networkidle")
        await page.screenshot(path="/tmp/organization-sidebar-desktop.png")

        # Capture only navigation commands for create actions; never submit a form.
        await page.evaluate(f"""() => {{
          const c = {COMPONENT}; window.sidebarRoutes = [];
          c._router.navigate = commands => {{
            window.sidebarRoutes.push(commands); return Promise.resolve(true);
          }};
        }}""")
        await sidebar.get_by_role("button", name="Crea nuovo ruolo", exact=True).first.click()
        assert await page.evaluate("window.sidebarRoutes.at(-1)") == [
            "organization-chart/" + group["id"] + "/role"]
        await row(role["id"]).get_by_role("button", name="Crea nuovo profilo", exact=True).focus()
        await page.keyboard.press("Enter")
        assert await page.evaluate("window.sidebarRoutes.at(-1)") == [
            "organization-chart", group["id"], role["id"], "profile"]
        await sidebar.locator(".sidebar-create-group").focus()
        await page.keyboard.press("Enter")
        assert await page.evaluate("window.sidebarRoutes.at(-1)") == ["organization-chart/group"]
        assert await sidebar.locator(".sidebar-create-group").evaluate(
            "b => getComputedStyle(b).backgroundColor") == "rgb(35, 68, 92)"

        # Long tree is browser-local test state, not data persisted on the server.
        await page.evaluate(f"""() => {{
          const c = {COMPONENT}, root = c.menu[0];
          c.menu = Array.from({{length: 80}}, (_, i) => ({{
            ...root, id:'test-group-'+i, name:'Gruppo di prova '+i, children:[]
          }}));
          c.setMatTreeDataSource(); ng.applyChanges(c);
        }}""")
        await expect(sidebar.locator(".sidebar-row")).to_have_count(80)
        await sidebar.locator(".sidebar-row").last.scroll_into_view_if_needed()
        assert await sidebar.locator(".sidebar-scroll").evaluate("s => s.scrollTop > 0")
        await expect(sidebar.locator(".sidebar-create-group")).to_be_in_viewport()

        await page.set_viewport_size({"width": 390, "height": 844})
        await expect(sidebar.locator(".sidebar-close")).to_be_visible()
        await expect(sidebar.locator(".sidebar-create-group")).to_be_in_viewport()
        assert await sidebar.evaluate("s => s.getBoundingClientRect().width") <= 358
        await page.screenshot(path="/tmp/organization-sidebar-mobile.png")
        await sidebar.locator(".sidebar-close").click()
        await expect(page.locator('app-organization-chart-menu .is-collapsed')).to_have_count(1)
        await page.locator("app-organization-chart mat-drawer-content > .zs-width--24").click()
        await expect(sidebar.locator(".sidebar-header")).to_be_visible()
        await page.evaluate(f"""() => {{
          const c = {COMPONENT}; c.menu = []; c.setMatTreeDataSource(); ng.applyChanges(c);
        }}""")
        await expect(sidebar.locator(".sidebar-empty")).to_be_visible()
        await expect(sidebar.locator(".sidebar-create-group")).to_be_visible()
        assert not errors, errors
        print(json.dumps({"navigation": "group/role/profile", "keyboard": True,
                          "historySelection": True, "createActions": 3,
                          "scroll": True, "mobileCloseReopen": True,
                          "emptyState": True, "pageErrors": errors}))
        await browser.close()


asyncio.run(main())
