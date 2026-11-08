"""Visual regression: live backend validation, red node and focus without saving a process.

Run from the workspace root with SINERGIA_E2E_FULL_USER/PASSWORD set.
Only the package listing/content is mocked; validation uses the real engine.
"""
import os
from pathlib import Path
from xml.etree import ElementTree as ET

from playwright.sync_api import sync_playwright


def semantic_content(content):
    """The editor regenerates document/collaboration IDs on every serialization."""
    root = ET.fromstring(content)
    ns = {
        "b": "http://www.omg.org/spec/BPMN/20100524/MODEL",
        "di": "http://www.omg.org/spec/BPMN/20100524/DI",
    }
    return (
        ET.tostring(root.find("b:process", ns)),
        ET.tostring(root.find("di:BPMNDiagram", ns)),
    )


def main():
    root = Path(__file__).resolve().parents[2]
    bpmn = (root / "docs/prova-editor-bpmn/fixtures/approval-process.bpmn2").read_text()
    bpmn = bpmn.replace("bpmn2:userTask", "bpmn2:receiveTask")
    base = os.environ.get("ADMIN_UI_URL", "http://127.0.0.1:4200")
    with sync_playwright() as p:
        browser = p.chromium.launch(
            executable_path="/repl/tools/bin/chromium", args=["--no-sandbox"]
        )
        try:
            page = browser.new_page(viewport={"width": 1365, "height": 850})
            errors = []
            page.on("pageerror", lambda error: errors.append(str(error)))
            page.goto(base + "/auth")
            page.locator("input[type=text],input[name=username]").fill(
                os.environ["SINERGIA_E2E_FULL_USER"]
            )
            page.locator("input[type=password]").fill(
                os.environ["SINERGIA_E2E_FULL_PASSWORD"]
            )
            page.locator("button[type=submit]").click()
            page.wait_for_url("**/client/**", timeout=30000)

            def package_api(route):
                path = route.request.url.split("?", 1)[0]
                if path.endswith("/api/bpmn-package/content"):
                    return route.fulfill(json={
                        "fileName": "unsupported.bpmn",
                        "processId": "sinergia.ApprovalProcess",
                        "name": "Processo di prova", "bpmn": bpmn,
                    })
                if path.endswith("/api/bpmn-package"):
                    return route.fulfill(json=[{
                        "fileName": "unsupported.bpmn",
                        "processId": "sinergia.ApprovalProcess",
                        "name": "Processo di prova",
                    }])
                raise AssertionError("Unexpected package request")

            # Prevent any accidental writes to the process archive during this test.
            def process_api(route):
                if route.request.url.endswith("/validate"):
                    return route.continue_()
                assert route.request.method == "GET", "Unexpected process write"
                return route.fulfill(json=[])

            page.route("**/api/bpmn-package**", package_api)
            page.route("**/api/bpmn-process**", process_api)
            page.goto(base + "/bpmn-processes")
            page.get_by_role("heading", name="Processi Workflow", exact=True).wait_for()
            page.get_by_role("button", name="Importa nell'editor", exact=True).click()
            page.get_by_text("Non implementata", exact=True).wait_for(timeout=30000)
            host = next(f for f in page.frames if "/vendor/kie-bpmn/host.html" in f.url)
            assert host.evaluate(
                "window.__editor.canvas.getBorderColor('_approve')"
            ) == "rgb(255,0,0)"
            marked = host.evaluate("window.__editor.getContent()")
            host.evaluate("window.__editor.canvas.applyState('_approve', 'none')")
            unmarked = host.evaluate("window.__editor.getContent()")
            assert semantic_content(marked) == semantic_content(unmarked)
            page.get_by_role(
                "button", name="Centra nel diagramma l'elemento non implementato"
            ).click()
            assert not errors, "Unexpected browser error"
            print("PASS: live validation, red node, Non implementata, focus, unchanged BPMN.")
        finally:
            browser.close()


if __name__ == "__main__":
    main()
