"""Authenticated notification rendering smoke. Does not change existing notifications."""
import importlib.util
from playwright.sync_api import sync_playwright

spec = importlib.util.spec_from_file_location("notifications", "scripts/test-notification-identity.py")
api = importlib.util.module_from_spec(spec)
spec.loader.exec_module(api)
status, login = api.request("POST", "http://127.0.0.1:4200/sinergia-client/authenticate/login/",
                           {"username": "admin", "password": "Test1234!"})
assert status == 200
headers = {"Authorization": "Bearer " + login["data"]}
status, identity = api.request("GET", "http://127.0.0.1:8085/internal/notification-identity", headers=headers)
assert status == 200
base = "http://127.0.0.1:8082/sinergia-user-manager/users/profiles/notifications"
status, notification = api.request("POST", base + "/", {
    "userJcrUUIDNotificationSender": identity["userId"],
    "userProfileJcrUUID": identity["profileId"],
    "message": "Verifica nuova identità notifiche"}, headers)
assert status == 200
try:
    with sync_playwright() as p:
        browser = p.chromium.launch(executable_path="/repl/tools/bin/chromium", headless=True,
                                   args=["--no-sandbox"])
        page = browser.new_page()
        responses = []
        page.on("response", lambda r: responses.append((r.url.split("?")[0], r.status))
                if "notifications" in r.url else None)
        page.goto("http://127.0.0.1:4200")
        page.locator("input[type=text]").first.fill("admin")
        page.locator("input[type=password]").first.fill("Test1234!")
        page.locator("#sinergiaForm button").first.click()
        button = page.locator("button").filter(has=page.locator("mat-icon", has_text="notifications")).first
        button.wait_for(timeout=20000)
        page.locator("sinergia-client > .position-relative > div > .zs-bg-overlay").wait_for(state="hidden", timeout=30000)
        button.click()
        page.get_by_text("Verifica nuova identità notifiche", exact=True).wait_for(timeout=20000)
        assert all(status == 200 for _, status in responses), responses
        page.screenshot(path="/tmp/notification-browser.png")
        print("PASS: authenticated notification renders with no SQL sender/profile; notification APIs HTTP 200")
        browser.close()
finally:
    status, _ = api.request("DELETE", base + "/" + str(notification["id"]), headers=headers)
    assert status == 200, "Could not remove test notification"