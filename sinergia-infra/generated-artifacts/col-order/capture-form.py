"""Read-only extraction of the rendered Admin form and its actual styles."""
import asyncio
import json
import os
from pathlib import Path
from playwright.async_api import async_playwright


async def main():
    async with async_playwright() as p:
        browser = await p.chromium.launch(
            executable_path="/repl/tools/bin/chromium",
            headless=True, args=["--no-sandbox"],
        )
        page = await browser.new_page(viewport={"width": 1440, "height": 1000})
        await page.goto("http://127.0.0.1:4200/", wait_until="networkidle")
        await page.locator("input").nth(0).fill(os.environ["SINERGIA_E2E_FULL_USER"])
        await page.locator("input").nth(1).fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        await page.get_by_role("button", name="Accedi").click()
        await page.wait_for_url("**/client/home")

        async def block_writes(route):
            if route.request.method in ("PUT", "DELETE", "PATCH"):
                await route.abort()
            else:
                await route.continue_()

        await page.route("**/api/**", block_writes)
        await page.goto(
            "http://127.0.0.1:4200/entity-manage/entity/6b114a35f578d9562f7e2b39",
            wait_until="networkidle",
        )
        await page.locator('[formcontrolname="entityName"]').wait_for()
        await page.wait_for_timeout(1800)
        snapshot = await page.evaluate("""() => {
            const root = document.querySelector('.entity-management-form-page');
            const host = root.cloneNode(true);
            root.querySelectorAll('input,textarea').forEach((input, i) => {
                const el = host.querySelectorAll('input,textarea')[i];
                el.setAttribute('value', input.value);
                if (input.checked) el.setAttribute('checked', '');
                if (el.tagName === 'TEXTAREA') el.textContent = input.value;
            });
            // Use the actual surrounding body hierarchy so ancestor selectors retain their meaning.
            const body = document.body.cloneNode(true);
            body.querySelector('.entity-management-form-page').replaceWith(host);
            body.querySelectorAll('script, link, iframe, .cdk-overlay-container').forEach(e=>e.remove());
            body.querySelectorAll('[src]').forEach(el => {
                const src = el.getAttribute('src');
                if (!src.startsWith('data:')) {
                    const original = [...document.querySelectorAll('img')].find(img => img.getAttribute('src') === src);
                    if (original && original.complete && original.naturalWidth) {
                        try {
                            const canvas = document.createElement('canvas');
                            canvas.width=original.naturalWidth; canvas.height=original.naturalHeight;
                            canvas.getContext('2d').drawImage(original,0,0);
                            el.setAttribute('src', canvas.toDataURL());
                        } catch { el.remove(); }
                    } else el.remove();
                }
            });
            const collect = rules => [...rules].map(rule => {
                if (rule.selectorText) {
                    const selectors = rule.selectorText
                        .replace(/::[a-zA-Z-]+(?:\\([^)]*\\))?/g, '')
                        .replace(/:(?:hover|focus-visible|focus-within|focus|active|checked|disabled|enabled|placeholder-shown)/g, '');
                    try { return document.querySelector(selectors) ? rule.cssText : ''; }
                    catch { return ''; }
                }
                if (rule.cssRules) {
                    const inside = collect(rule.cssRules);
                    return inside ? rule.cssText.slice(0, rule.cssText.indexOf('{')+1) + inside + '}' : '';
                }
                return rule.cssText.startsWith('@keyframes') ? rule.cssText : '';
            }).join('\\n');
            let css = '';
            for (const sheet of document.styleSheets) {
                try { css += collect(sheet.cssRules) + '\\n'; } catch {}
            }
            return {html: body.innerHTML, css};
        }""")
        out = Path("artifacts/mockup-sandbox/src/components/mockups/entity-form-redesign")
        out.mkdir(parents=True, exist_ok=True)
        (out / "_current-snapshot.json").write_text(json.dumps(snapshot), encoding="utf-8")
        print("Extracted actual rendered form and matching styles:", len(snapshot["html"]), len(snapshot["css"]))
        await browser.close()


asyncio.run(main())
