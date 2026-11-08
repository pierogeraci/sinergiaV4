"""Real-login lookup regression. No intercepted responses or injected tokens.

Run from the workspace root:
python sinergia-client-ui/tests/browser/weakreferences.py
Configuration and credentials are read only from environment variables.
"""
import json
import os
import re
import sys
import uuid
from pathlib import Path
from urllib.parse import urljoin, urlparse

from playwright.sync_api import sync_playwright, expect

PREFIX = "sinergia-e2e-weakref-"
ACTORS = ("FULL", "RESTRICTED")
OUTPUT = Path(__file__).resolve().parents[3] / "generated-artifacts" / "weakreferences"


def require_env(name):
    value = os.environ.get(name)
    if not value:
        raise ValueError(f"Missing environment variable: {name}")
    return value


def validate_manifest(manifest):
    """Reject incomplete matrices before login or writes."""
    cases = manifest["cases"]
    if len(cases) != 4 or {
        (case["multiple"], case["columns"]) for case in cases
    } != {(False, "none"), (True, "none"), (False, "dedicated"), (True, "dedicated")}:
        raise ValueError("Exactly four single/multiple x none/dedicated cases are required")
    for case in cases:
        if not isinstance(case["multiple"], bool):
            raise ValueError("multiple must be a boolean")
        for key in ("name", "tab", "titleLabel", "lookupLabel", "search", "visible", "preexisting", "hidden",
                    "privateFields", "privateValues", "expectedHeaders"):
            if not case.get(key):
                raise ValueError(f"Missing fixture field: {key}")
        for key in ("privateFields", "privateValues"):
            if not isinstance(case[key], list) or not all(isinstance(value, str) and value for value in case[key]):
                raise ValueError("Private fixture fields and values must be nonempty string lists")
        for key in ("visible", "preexisting", "hidden"):
            if not case[key].get("id") or not case[key].get("label"):
                raise ValueError("Each target fixture requires id and label")
            if not re.fullmatch(r"[0-9a-f]{24}", case[key]["id"]):
                raise ValueError("Target fixture identifiers must be full ObjectId hex strings")
        if len({case[key]["id"] for key in ("visible", "preexisting", "hidden")}) != 3:
            raise ValueError("Target fixtures must be distinct")
        if len({case[key]["label"] for key in ("visible", "preexisting", "hidden")}) != 3:
            raise ValueError("Target fixture labels must be unambiguous")
        for actor in ACTORS:
            if actor not in case["expectedHeaders"]:
                raise ValueError("Column expectations are required for both actors")
        if case["columns"] == "none" and case["multiple"]:
            if any(case["expectedHeaders"][actor] != ["Riferimento"] for actor in ACTORS):
                raise ValueError("Unconfigured multiple lookup must show only Riferimento")
        if case["columns"] == "dedicated" and case["multiple"] and not case["expectedHeaders"]["FULL"]:
            raise ValueError("Dedicated lookup columns need positive header expectations")
    return cases


def records(value):
    """Walk response envelopes without depending on their nesting depth."""
    if isinstance(value, dict):
        yield value
        for child in value.values():
            yield from records(child)
    elif isinstance(value, list):
        for child in value:
            yield from records(child)


def owned_record(payload, marker):
    """Accept only a response proving this exact run-created item identity."""
    identities = set()
    for row in records(payload):
        data = row.get("data", row)
        if isinstance(data, dict) and marker in json.dumps(data):
            identity = data.get("itemId") or data.get("jcrUUID")
            if isinstance(identity, str) and re.fullmatch(r"[0-9a-f]{24}", identity):
                identities.add(identity)
    if len(identities) != 1:
        raise AssertionError("Creation response did not prove a unique owned item")
    return identities.pop()


def restricted_payload(payload, case):
    for row in records(payload):
        leaked = set(case["privateFields"]).intersection(row)
        assert not leaked, f"Unauthorized property in response: {sorted(leaked)}"
    serialized = json.dumps(payload, ensure_ascii=False)
    for forbidden in [case["hidden"]["id"], case["hidden"]["label"], *case["privateValues"]]:
        assert forbidden not in serialized, "Unauthorized target/value in response"


class Regression:
    def __init__(self, page, base, manifest, actor, journal):
        self.page, self.base, self.manifest = page, base, manifest
        self.actor, self.journal = actor, journal
        self.owned = []
        self.js_errors = []
        self.read_payloads = []
        self.authenticated = False
        # Store only error categories, never console text (may contain credentials).
        page.on("pageerror", lambda error: self.js_errors.append("pageerror"))
        page.on("console", lambda message: self.js_errors.append("console.error")
                if message.type == "error" else None)
        page.on("response", self.observe_response)

    def observe_response(self, response):
        if re.search(self.manifest["readResponsePattern"], response.url) and response.request.method == "GET":
            try:
                if response.ok:
                    self.read_payloads.append(response.json())
            except Exception:
                self.js_errors.append("invalid-item-response")

    def path(self, path):
        result = urljoin(self.base + "/", path)
        if urlparse(result).netloc != urlparse(self.base).netloc:
            raise ValueError("Fixture paths must stay on the test origin")
        return result

    def login(self):
        self.page.goto(self.path(self.manifest.get("loginPath", "/")))
        self.page.locator("sinergia-widget-login input").first.fill(
            require_env(f"SINERGIA_E2E_{self.actor}_USER"))
        self.page.locator('sinergia-widget-login input[type="password"]').fill(
            require_env(f"SINERGIA_E2E_{self.actor}_PASSWORD"))
        # The password wrapper may also contain a visibility-toggle button.
        self.page.locator("sinergia-widget-login button[mat-flat-button]").click()
        expect(self.page.locator("sinergia-widget-login")).to_have_count(0, timeout=30000)
        self.authenticated = True

    def logout(self):
        if not self.authenticated:
            return
        # Close the fixture account's real application session, not only Chromium.
        self.page.locator('button[aria-label="Profilo"]').click()
        self.page.locator("sinergia-widget-profile button[mat-flat-button]").click()
        expect(self.page.locator("sinergia-widget-login")).to_be_visible(timeout=30000)
        self.authenticated = False

    def debug_error(self, where, error):
        if os.environ.get("SINERGIA_E2E_DEBUG"):
            # Opt-in diagnostics: location and first message line only, never call logs.
            import traceback
            frame = [f for f in traceback.extract_tb(error.__traceback__) if f.filename == __file__][-1]
            message = str(error).splitlines()[0][:200] if str(error) else ""
            if where in ("scenario", "cleanup"):
                self.page.screenshot(path=str(OUTPUT / "debug-failure.png"))
            print(f"DEBUG {where} {type(error).__name__} line {frame.lineno}: {message}", file=sys.stderr)

    def open_tab(self, case):
        # Navigation is state driven: tabs may be clipped, so the click is dispatched on the element.
        self.page.get_by_role("tab", name=case["tab"]).first.evaluate("e => e.click()")
        expect(self.page.get_by_role("button", name="Nuovo", exact=True).first).to_be_visible(timeout=30000)

    def lookup(self, case):
        tag = "sinergia-lookup-extended" if case["multiple"] else "sinergia-lookup"
        return self.page.locator(tag).first

    def search(self, case, select=None):
        lookup = self.lookup(case)
        # A multiple lookup is a table with a search box; a single one is a labelled chip input.
        field = (self.page.get_by_label(self.manifest.get("multipleSearchLabel", "Ricerca in questa entity")).first
                 if case["multiple"] else self.page.get_by_label(case["lookupLabel"]).first)
        expect(field).to_be_visible()
        with self.page.expect_response(
            lambda response: self.manifest["searchResponsePattern"] in response.url
            and response.request.method == "POST", timeout=30000
        ) as pending:
            field.fill(case["search"])
        response = pending.value
        assert response.ok, "Lookup search failed"
        payload = response.json()
        serialized = json.dumps(payload, ensure_ascii=False)
        assert case["visible"]["id"] in serialized, "Visible positive-control fixture missing"
        overlay = self.page.locator(".cdk-overlay-container")
        expect(overlay.get_by_text(case["visible"]["label"], exact=True).first).to_be_visible()
        if self.actor == "RESTRICTED":
            restricted_payload(payload, case)
            expect(overlay.get_by_text(case["hidden"]["label"], exact=True)).to_have_count(0)
        else:
            if case.get("hiddenSearchable", True):
                assert case["hidden"]["id"] in serialized, "Full user cannot see private positive control"
            for private in case["privateValues"]:
                assert private in serialized, "Private positive-control fixture missing"
        if select:
            assert select["id"] in serialized, "Selected fixture absent from the real response"
            overlay.get_by_text(select["label"], exact=True).first.click()
            self.page.wait_for_timeout(500)
        else:
            field.press("Escape")
        return payload

    def action(self, label):
        self.page.get_by_role("button", name="Azioni", exact=True).click()
        self.page.locator(".cdk-overlay-container").get_by_text(label, exact=True).click()

    def save(self):
        with self.page.expect_response(
            lambda response: self.manifest["saveResponsePattern"] in response.url
            and response.request.method in ("POST", "PUT"), timeout=30000
        ) as pending:
            self.action(self.manifest.get("saveButton", "Salva"))
        response = pending.value
        assert response.ok, "Item save failed"
        body = response.json()
        # The form reloads the saved item after the action; wait before interacting again.
        self.page.wait_for_load_state("networkidle")
        self.page.wait_for_timeout(1500)
        return body

    def persist_journal(self):
        self.journal.parent.mkdir(parents=True, exist_ok=True)
        self.journal.write_text(json.dumps([
            {"id": item["id"], "marker": item["marker"], "tab": item["case"].get("tab")}
            for item in self.owned
        ], indent=2))

    def reopen(self, case, marker):
        """Back to the list through the UI, then open the row owned by this run."""
        back = self.page.locator("button:visible", has_text="Indietro")
        if back.count():
            back.first.click()
            # A multiple lookup keeps the form dirty after saving: confirm leaving the saved item.
            confirm = self.page.locator("mat-dialog-container").get_by_role("button", name="Conferma")
            try:
                confirm.wait_for(state="visible", timeout=3000)
                confirm.click()
            except Exception:
                pass
        self.open_tab(case)
        # The list is paged: filter by the exact marker so the row is always on the first page.
        self.page.wait_for_load_state("networkidle")
        box = self.page.get_by_placeholder(self.manifest.get("listSearchPlaceholder", "Ricerca per..."))
        row = self.page.get_by_role("link", name=marker, exact=True)
        for attempt in range(5):
            # Indexing of the free-text search can lag right after a save: repeat the query.
            box.fill(marker)
            box.press("Enter")
            try:
                expect(row).to_have_count(1, timeout=10000)
                break
            except AssertionError:
                if attempt == 4:
                    raise
                self.page.wait_for_timeout(4000)
        self.read_payloads.clear()
        with self.page.expect_response(
            lambda response: bool(re.search(self.manifest["readResponsePattern"], response.url))
            and response.request.method == "GET", timeout=30000
        ):
            row.click()
        self.page.wait_for_timeout(500)
        expect(self.page.get_by_label(case["titleLabel"], exact=True)).to_have_value(marker, timeout=30000)

    def scenario(self, case, preexisting):
        marker = PREFIX + uuid.uuid4().hex
        if os.environ.get("SINERGIA_E2E_DEBUG"):
            print(f"DEBUG scenario {case['name']} preexisting={preexisting}", file=sys.stderr)
        self.open_tab(case)
        self.page.get_by_role("button", name="Nuovo", exact=True).first.click()
        self.page.get_by_label(case["titleLabel"], exact=True).fill(marker)
        if preexisting:
            self.search(case, case["preexisting"])
        # Create a dedicated test source; never edit an existing business record.
        item = {"id": None, "marker": marker, "case": case}
        self.owned.append(item)
        self.persist_journal()
        creation = self.save()
        identity = owned_record(creation, marker)
        item["id"] = identity
        self.persist_journal()
        lookup = self.lookup(case)
        if preexisting:
            expect(lookup).to_contain_text(case["preexisting"].get("display", case["preexisting"]["label"]))
        self.search(case, case["visible"])
        persisted = self.save()
        serialized = json.dumps(persisted)
        assert case["visible"]["id"] in serialized, "Save did not return the selected reference"
        if preexisting and case["multiple"]:
            assert case["preexisting"]["id"] in serialized, "Save lost the preexisting reference"
        self.reopen(case, marker)
        assert self.read_payloads, "No real item-read response observed on reopening"
        reopened_payload = json.dumps(self.read_payloads)
        assert identity in reopened_payload, "Reopened a different item"
        assert case["visible"]["id"] in reopened_payload, "Reopened item lost reference identity"
        lookup = self.lookup(case)
        expect(lookup).to_contain_text(case["visible"].get("display", case["visible"]["label"]))
        if preexisting:
            if case["multiple"]:
                expect(lookup).to_contain_text(case["preexisting"].get("display", case["preexisting"]["label"]))
            else:
                expect(lookup).not_to_contain_text(case["preexisting"].get("display", case["preexisting"]["label"]))
        headers = lookup.locator("th")
        expected_headers = case["expectedHeaders"][self.actor]
        if expected_headers:
            expect(headers).to_have_count(len(expected_headers) + (1 if case.get("actionColumn", case["multiple"]) else 0))
            for header in expected_headers:
                expect(headers.filter(has_text=header)).to_have_count(1)
        else:
            expect(headers).to_have_count(0)
        if self.actor == "RESTRICTED":
            for payload in self.read_payloads:
                restricted_payload(payload, case)
            body = self.page.locator("body").inner_text()
            for forbidden in [case["hidden"]["label"], *case["privateValues"]]:
                assert forbidden not in body, "Unauthorized value rendered after reopen"
        assert not self.js_errors, "JavaScript errors during browser scenario"

    def cleanup(self):
        failures = 0
        for item in list(reversed(self.owned)):
            try:
                case, marker = item["case"], item["marker"]
                if not marker.startswith(PREFIX):
                    raise AssertionError("Refusing non-test deletion")
                if not isinstance(item["id"], str) or not re.fullmatch(r"[0-9a-f]{24}", item["id"]):
                    raise AssertionError("Creation identity unconfirmed; refusing to guess a deletion")
                # Start every deletion from a clean application state of the same real session.
                self.page.wait_for_load_state("networkidle")
                self.page.reload(wait_until="domcontentloaded")
                self.page.wait_for_load_state("networkidle")
                self.reopen(case, marker)
                # Identity comes from the creation response; exact marker and id are checked again.
                expect(self.page.get_by_label(case["titleLabel"], exact=True)).to_have_value(marker, timeout=30000)
                assert item["id"] in json.dumps(self.read_payloads), "Opened item identity differs from the created one"
                with self.page.expect_response(
                    lambda response: self.manifest["saveResponsePattern"] in response.url
                    and response.request.method in ("DELETE", "POST"), timeout=30000
                ) as pending:
                    self.action(self.manifest.get("deleteButton", "Elimina"))
                    self.page.locator(".cdk-overlay-container").get_by_role("button", name="Conferma").click()
                assert pending.value.ok, "Test item deletion failed"
                self.owned.remove(item)
                self.persist_journal()
            except Exception as error:
                self.debug_error("cleanup", error)
                failures += 1
        if failures:
            raise AssertionError("Cleanup incomplete; owned-record journal preserved")
        assert not self.js_errors, "JavaScript errors during cleanup"


def main():
    stage = "preflight"
    try:
        base = require_env("SINERGIA_E2E_BASE_URL").rstrip("/")
        manifest = json.loads(Path(require_env("SINERGIA_E2E_FIXTURES")).read_text())
        cases = validate_manifest(manifest)
        for name in ("saveResponsePattern", "readResponsePattern", "searchResponsePattern"):
            if not manifest.get(name):
                raise ValueError(f"Missing manifest field: {name}")
        for actor in ACTORS:
            for suffix in ("USER", "PASSWORD"):
                require_env(f"SINERGIA_E2E_{actor}_{suffix}")
        with sync_playwright() as playwright:
            options = {"headless": True}
            if os.environ.get("SINERGIA_E2E_CHROMIUM"):
                options["executable_path"] = os.environ["SINERGIA_E2E_CHROMIUM"]
            browser = playwright.chromium.launch(**options)
            try:
                for actor in [a for a in ACTORS if a in os.environ.get("SINERGIA_E2E_ACTORS", "FULL,RESTRICTED").split(",")]:
                    stage = f"browser-{actor}"
                    context = browser.new_context()  # No shared session between profiles.
                    runner = Regression(context.new_page(), base, manifest, actor,
                                        OUTPUT / f"{actor.lower()}-{uuid.uuid4().hex}.json")
                    try:
                        runner.login()
                        for case in cases:
                            for preexisting in (False, True):
                                try:
                                    runner.scenario(case, preexisting)
                                except Exception as error:
                                    runner.debug_error("scenario", error)
                                    raise
                        print(f"PASS {actor}: 8 lookup scenarios")
                    finally:
                        try:
                            runner.cleanup()
                        finally:
                            try:
                                runner.logout()
                            finally:
                                context.close()
            finally:
                browser.close()
        return 0
    except Exception as error:
        if os.environ.get("SINERGIA_E2E_DEBUG") and stage != "preflight":
            # Opt-in diagnostics: location and first message line only, never call logs.
            import traceback
            frame = [f for f in traceback.extract_tb(error.__traceback__) if f.filename == __file__][-1]
            print(f"DEBUG {type(error).__name__} at line {frame.lineno}: {str(error).splitlines()[0][:200] if str(error) else ''}",
                  file=sys.stderr)
        # Do not expose Playwright call logs, filled passwords or raw HTTP bodies.
        print(f"FAIL {stage}: check fixture setup, browser assertions and owned-record journal", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
