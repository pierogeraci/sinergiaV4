"""Real browser navigation and retry; no forced clicks or authentication bypass."""
from playwright.sync_api import sync_playwright

with sync_playwright() as p:
    browser = p.chromium.launch(executable_path="/repl/tools/bin/chromium", headless=True, args=["--no-sandbox"])
    page = browser.new_page()
    failures = []
    page.on("pageerror", lambda e: failures.append(str(e)))
    page.route("**/sinergia-client/clients/apps/", lambda route: route.fulfill(
        status=503, content_type="application/json", body='{"message":"Regression: service unavailable"}'))
    page.goto("http://127.0.0.1:4200")
    page.locator("input[type=text]").first.fill("admin")
    page.locator("input[type=password]").first.fill("Test1234!")
    page.locator("#sinergiaForm button").first.click()
    page.get_by_role("button", name="Riprova", exact=True).wait_for(timeout=30000)
    page.locator("sinergia-client > .position-relative > div > .zs-bg-overlay").wait_for(state="hidden", timeout=30000)
    page.unroute("**/sinergia-client/clients/apps/")
    with page.expect_response(lambda r: "/clients/apps/" in r.url and r.status == 200):
        page.get_by_role("button", name="Riprova", exact=True).click()
    page.get_by_role("button", name="Riprova", exact=True).wait_for(state="hidden")
    page.locator("sinergia-client > .position-relative > div > .zs-bg-overlay").wait_for(state="hidden")
    page.locator("button").filter(has=page.locator("mat-icon", has_text="notifications")).first.click()
    page.get_by_role("dialog", name="Notifications").get_by_text("Notifiche", exact=True).wait_for()
    page.keyboard.press("Escape")
    tab = page.get_by_role("tab").filter(has_text="DOCUMENTI VERIFICA").first
    if tab.count():
        tab.click()
        page.wait_for_timeout(1500)
    assert not failures, failures
    page.screenshot(path="/tmp/catalog-browser-verified.jpg")
    print("PASS: error visible, spinner stopped, retry restored apps, normal navigation and notification opening; no JS exceptions")
    browser.close()