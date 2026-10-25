#!/usr/bin/env python3
"""Regression checks for the graduated login, without real credentials or login calls."""
import argparse
import asyncio
from urllib.parse import urljoin

from playwright.async_api import async_playwright, expect


async def check(args):
    async with async_playwright() as playwright:
        browser = await playwright.chromium.launch(
            headless=True, executable_path=args.browser, args=["--no-sandbox"]
        )
        try:
            page = await browser.new_page(viewport={"width": 1392, "height": 886})
            errors = []
            page.on("pageerror", lambda error: errors.append(str(error)))
            submitted = asyncio.Event()
            respond = asyncio.Event()
            requests = []

            async def reject_login(route):
                requests.append(route.request.post_data_json)
                submitted.set()
                await respond.wait()
                await route.fulfill(
                    status=401 if len(requests) == 1 else 200,
                    content_type="application/json",
                    body='{"success":false,"message":"Credenziali non valide."}',
                )

            await page.route("**/public/local-auth/login", reject_login)
            await page.goto(urljoin(args.base_url.rstrip("/") + "/", "auth"))
            await expect(page.get_by_role("heading", name="Accedi")).to_be_visible()
            logo = page.locator(".sg-workspace-wordmark img")
            await expect(logo).to_be_visible()
            await expect(logo).to_have_js_property("complete", True)
            assert await logo.evaluate("(img) => img.naturalWidth > 0")
            assert await page.locator("#password").get_attribute("type") == "password"

            # Validation must not send an empty login to the backend.
            await page.get_by_role("button", name="Accedi", exact=True).click()
            await expect(page.get_by_role("alert")).to_contain_text("Inserire username")
            assert not requests

            await page.get_by_label("Username", exact=True).fill("login-ui-demo")
            await page.get_by_label("Password", exact=True).fill("demo-only-not-a-secret")
            await page.get_by_role("button", name="Mostra password").click()
            await expect(page.locator("#password")).to_have_attribute("type", "text")
            await page.get_by_role("button", name="Nascondi password").click()
            await expect(page.locator("#password")).to_have_attribute("type", "password")
            await page.get_by_role("button", name="Accedi", exact=True).click()
            await asyncio.wait_for(submitted.wait(), timeout=10)
            await expect(page.get_by_role("button", name="Accesso in corso")).to_be_disabled()
            await expect(page.locator("#username")).to_be_disabled()
            await expect(page.locator("#password")).to_be_disabled()
            assert requests == [{
                "username": "login-ui-demo",
                "password": "demo-only-not-a-secret",
                "realm": "master",
            }]
            respond.set()
            await expect(page.get_by_role("alert")).to_contain_text("Credenziali non valide.")
            await expect(page.get_by_role("button", name="Accedi", exact=True)).to_be_enabled()
            await page.get_by_label("Username", exact=True).fill("login-ui-corrected")
            await expect(page.get_by_role("alert")).to_have_count(0)
            await page.locator("#password").press("Enter")
            await expect(page.get_by_role("alert")).to_contain_text("Credenziali non valide.")
            assert len(requests) == 2

            for width, height in [(1392, 886), (768, 1024), (390, 844), (320, 568)]:
                await page.set_viewport_size({"width": width, "height": height})
                await expect(page.get_by_role("button", name="Accedi", exact=True)).to_be_visible()
                assert await page.evaluate(
                    "document.documentElement.scrollWidth <= window.innerWidth"
                ), f"Horizontal overflow at {width}px"
                if width <= 760:
                    mobile_logo = page.locator(".sg-workspace-mobile-wordmark")
                    await expect(mobile_logo).to_be_visible()
                    assert await mobile_logo.evaluate("(img) => img.complete && img.naturalWidth > 0")
            assert not errors, errors
            print("PASS: logo, responsive layout, validation, password toggle, login payload, loading, error and retry.")
        finally:
            await browser.close()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://127.0.0.1:5000/admin/")
    parser.add_argument("--browser", default="/repl/tools/bin/chromium")
    asyncio.run(check(parser.parse_args()))
