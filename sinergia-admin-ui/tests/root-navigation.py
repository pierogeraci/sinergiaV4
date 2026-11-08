"""Browser regression test for the mounted Admin entry URL.

Run with Python Playwright installed:
  python tests/root-navigation.py --base-url https://HOST/admin/ --browser /path/to/chrome

The saved-session case uses a synthetic token and intercepts every API call.
It verifies client routing, not authentication or real signed-in data.
"""
import argparse
import asyncio
import base64
import json
import time
from urllib.parse import urljoin, urlparse

from playwright.async_api import async_playwright


async def check(args):
    async with async_playwright() as playwright:
        options = {"headless": True, "args": ["--no-sandbox"]}
        if args.browser:
            options["executable_path"] = args.browser
        browser = await playwright.chromium.launch(**options)
        try:
            for case, expiry, destination in [
                ("anonymous", None, "auth"),
                ("expired session", int(time.time()) - 3600, "auth"),
                ("saved session", int(time.time()) + 3600, "client/home"),
            ]:
                context = await browser.new_context()
                try:
                    page = await context.new_page()
                    if expiry is not None:
                        payload = base64.b64encode(
                            json.dumps({"exp": expiry}).encode()
                        ).decode()
                        token = f"test.{payload}.test"
                        await context.add_init_script(
                            f"localStorage.setItem('local_auth_token', {json.dumps(token)});"
                            "sessionStorage.setItem('hasLoggedIn', 'true');"
                        )
                    # Never send the synthetic token to the real backend.
                    await page.route(
                        "**/api/**",
                        lambda route: route.fulfill(
                            status=200, content_type="application/json", body="{}"
                        ),
                    )
                    await page.goto(args.base_url, wait_until="networkidle")
                    expected = urlparse(urljoin(args.base_url, destination)).path
                    assert urlparse(page.url).path == expected, (case, page.url)
                    assert (await page.locator("body").inner_text()).strip(), case
                    if destination == "auth":
                        assert await page.locator("input[type=password]").is_visible()
                    print(f"PASS: {case}")
                finally:
                    await context.close()
        finally:
            await browser.close()


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", required=True)
    parser.add_argument("--browser")
    args = parser.parse_args()
    if not args.base_url.endswith("/"):
        parser.error("--base-url must end with /")
    asyncio.run(check(args))