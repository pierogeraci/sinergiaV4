"""Read-only browser regression: all Admin home cards stay above the footer."""
import asyncio
import json
import os
from pathlib import Path

from playwright.async_api import async_playwright, expect


async def main():
    base = os.environ.get("ADMIN_URL", "https://" + os.environ["REPLIT_DEV_DOMAIN"] + ":4200")
    output = Path("/tmp/sinergia-home-scroll")
    output.mkdir(exist_ok=True)
    results = []
    async with async_playwright() as playwright:
        browser = await playwright.chromium.launch(
            executable_path="/repl/tools/bin/chromium", args=["--no-sandbox"])
        page = await browser.new_page(viewport={"width": 1280, "height": 720})
        await page.goto(base, wait_until="networkidle")
        await expect(page.locator("#username")).to_be_visible()
        await page.locator("#username").fill(os.environ["SINERGIA_E2E_FULL_USER"])
        await page.locator("#password").fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        await page.get_by_role("button", name="Accedi", exact=True).click()
        await page.wait_for_url("**/client/home")
        await expect(page.locator(".admin-home__card").last).to_be_attached()

        for name, width, height in [
            ("desktop", 1280, 720),
            ("phone", 402, 874),
            ("short-phone", 360, 640),
            ("tablet", 768, 560),
        ]:
            await page.set_viewport_size({"width": width, "height": height})
            content = page.locator(".client-shell__content")
            await content.evaluate("(element) => element.scrollTop = 0")
            await content.hover()
            await page.mouse.wheel(0, 10000)
            await page.wait_for_timeout(400)
            geometry = await page.evaluate("""() => {
              const area = document.querySelector('.client-shell__content');
              const cards = document.querySelectorAll('.admin-home__card');
              const last = cards[cards.length - 1].getBoundingClientRect();
              const footer = document.querySelector('app-widget-footer footer').getBoundingClientRect();
              const scroll = area.getBoundingClientRect();
              return {
                cards: cards.length, scrollTop: area.scrollTop,
                scrollHeight: area.scrollHeight, clientHeight: area.clientHeight,
                lastTop: last.top, lastBottom: last.bottom,
                footerTop: footer.top, footerBottom: footer.bottom,
                scrollTopEdge: scroll.top, scrollBottom: scroll.bottom,
                viewportHeight: innerHeight
              };
            }""")
            assert geometry["cards"] == 6, f"{name}: missing home cards"
            assert geometry["lastTop"] >= geometry["scrollTopEdge"] - 1, (name, geometry)
            assert geometry["lastBottom"] <= geometry["footerTop"] + 1, (name, geometry)
            assert geometry["scrollBottom"] <= geometry["footerTop"] + 1, (name, geometry)
            assert geometry["footerBottom"] <= height + 1, (name, geometry)
            if geometry["scrollHeight"] > geometry["clientHeight"] + 1:
                assert geometry["scrollTop"] > 0, f"{name}: mouse wheel did not scroll"
            await page.screenshot(path=str(output / f"{name}.png"))
            results.append({"viewport": name, **geometry})
        await browser.close()
    print(json.dumps(results, indent=2))


if __name__ == "__main__":
    try:
        asyncio.run(main())
    except Exception as error:
        message = str(error)
        for key in ("SINERGIA_E2E_FULL_USER", "SINERGIA_E2E_FULL_PASSWORD"):
            if os.environ.get(key):
                message = message.replace(os.environ[key], "[redacted]")
        print(type(error).__name__ + ": " + message)
        raise SystemExit(1)
