"""Exercise Cancel with invalid edits; mock APIs and never use real credentials."""
import argparse
import asyncio
import base64
import json
import time
from playwright.async_api import async_playwright


async def check(args):
    async with async_playwright() as p:
        browser = await p.chromium.launch(
            executable_path=args.browser, headless=True, args=["--no-sandbox"]
        )
        try:
            context = await browser.new_context()
            payload = base64.b64encode(json.dumps({"exp": int(time.time()) + 3600}).encode()).decode()
            await context.add_init_script(
                "localStorage.setItem('local_auth_token', "
                + json.dumps("test." + payload + ".test")
                + ");sessionStorage.setItem('hasLoggedIn','true');"
            )
            page = await context.new_page()
            writes = []

            async def mock(route):
                request = route.request
                path = request.url.split("?")[0]
                if request.method not in ("GET", "HEAD") and "search" not in path:
                    writes.append((request.method, path))
                data = {
                    "id": "test-id", "firstName": "Test", "lastName": "Test",
                    "username": "test", "enabled": True, "profileList": [],
                    "roleName": "Test", "description": "Test", "sinergiaJobs": [],
                } if path.endswith("/test-id") else []
                await route.fulfill(status=200, content_type="application/json", body=json.dumps(data))

            await page.route("**/api/**", mock)
            for source, destination, field in [
                ("user/test-id", "users", "firstName"),
                ("application-role/test-id", "application-role-list", "description"),
            ]:
                await page.goto(
                    args.base_url.rstrip("/") + "/organization-chart/" + source,
                    wait_until="networkidle",
                )
                await page.locator(f'[formControlName="{field}"]').fill("")
                await page.get_by_role("button", name="ANNULLA", exact=True).click()
                await page.wait_for_url("**/organization-chart/" + destination)
                assert await page.locator("app-organization-chart-menu").count() == 0
                print(f"PASS: Cancel {source} -> {destination}, including invalid edits")
            assert not writes, writes
            print("PASS: no save or delete requests")
        finally:
            await browser.close()


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", required=True)
    parser.add_argument("--browser", required=True)
    asyncio.run(check(parser.parse_args()))