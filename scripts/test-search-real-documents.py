"""Real-login date/TAG/ASSET search regression (local seeded installation only).

Run from workspace root with the existing workflows running:
    python scripts/test-search-real-documents.py
Optional SEARCH_TEST_USER/PASSWORD select the account; SEARCH_TEST_CASES selects
case names by regex. No injected session or mocked responses. Enriches only twelve
existing 'Collaudo scorrimento - protocol -' fixtures with a persistent tag and one
uploaded file, idempotently. Does not change entities, publication, policies or ACLs.
Reports and screenshots are written to ignored generated-artifacts.
"""
import json
import os
import re
from datetime import datetime
from pathlib import Path
from playwright.sync_api import sync_playwright

OUT = Path("generated-artifacts/search-real-documents")
OUT.mkdir(parents=True, exist_ok=True)
ITEMS = "/sinergia-client-doc/clients/users/profiles/items/"
TOKEN = "ricercacollaudo20261107"


def api(page, path, method="GET", headers=None, body=None, upload=False):
    result = page.evaluate("""async a => {
      const auth=JSON.parse(sessionStorage.getItem('sinergia_auth'));
      const headers={Authorization:auth.access_token,...a.headers};
      let body;
      if(a.upload) {
        body=new FormData();
        body.append('file',new Blob(['Persistent search regression fixture\\n'],{type:'text/plain'}),a.body);
      } else if(a.body!==null) {
        headers['Content-Type']='application/json'; body=JSON.stringify(a.body);
      }
      const r=await fetch(a.path,{method:a.method,headers,body});
      return {status:r.status, data:await r.json()};
    }""", dict(path=path, method=method, headers=headers or {}, body=body, upload=upload))
    assert result["status"] == 200, f"{method} {path}: HTTP {result['status']}"
    return result["data"]["data"]


def select(page, label, value):
    page.locator("mat-form-field").filter(has=page.locator("mat-label", has_text=re.compile("^"+label+"$"))).locator("mat-select").click()
    page.get_by_role("listbox", name=label, exact=True).get_by_role("option", name=value, exact=True).click()


def wait_results(page):
    page.wait_for_function("""() => {
      const e=document.querySelector('.search-results__count');
      return e && /^\\d+$/.test(e.textContent.trim()) &&
        !document.querySelector('sinergia-widget-entity .zs-bg-overlay');
    }""", timeout=60000)
    page.wait_for_timeout(250)


def collect(page, responses):
    wait_results(page)
    count = int(page.locator(".search-results__count").first.inner_text())
    rows, sizes = {}, []
    while True:
        current = [r for r in responses if isinstance(r["data"].get("data"), list)]
        assert current, "Missing actual paged response"
        for response in current:
            assert response["status"] == 200
            for row in response["data"]["data"]:
                rows[row["data"]["itemId"]] = row
        # Visible DOM pages are checked, not just the HTTP list.
        visible = page.locator("table:visible tbody tr.mat-mdc-row").count()
        sizes.append(visible)
        assert visible <= 10
        next_page = page.get_by_role("button", name="Pagina successiva", exact=True)
        if not next_page.count() or next_page.is_disabled():
            break
        assert len(sizes) < 100, "Pagination did not terminate"
        next_page.click()
        page.wait_for_timeout(1200)
    counts = [r for r in responses if r["body"].get("countOnly")]
    assert len(counts) == 1 and counts[0]["body"]["countScope"] == "SEARCH"
    assert counts[0]["data"]["data"]["protocol"] == count
    assert sum(sizes) == len(rows) == count, (sizes, len(rows), count)
    return rows, {"total": count, "pages": sizes,
                  "filters": counts[0]["body"]["filters"],
                  "ids": sorted(rows)}


def open_search(page):
    page.get_by_role("button", name="Ricerca", exact=True).first.click()
    page.get_by_role("button", name="Azzera", exact=True).click()
    select(page, "Entità", "Protocolli")
    page.wait_for_timeout(300)


def main():
    with sync_playwright() as p:
        browser = p.chromium.launch(executable_path="/repl/tools/bin/chromium",
                                    headless=True, args=["--no-sandbox"])
        page = browser.new_page(timezone_id="Europe/Rome", viewport={"width":1440,"height":1000})
        responses = []
        errors = []
        identities = set()
        page.on("pageerror", lambda error: errors.append(str(error)))
        def capture(response):
            if "/clients/" in response.url and "/search" in response.url and response.request.method == "POST":
                headers = response.request.all_headers()
                # Compare identity in memory only: never persist bearer tokens.
                identities.add(tuple(headers.get(k) for k in (
                    "authorization", "x-profile-id", "profileid", "x-tenant-id", "realm")))
                responses.append({"url": response.url, "body": response.request.post_data_json,
                                  "headers": {k:v for k,v in response.request.all_headers().items()
                                              if k.lower() in ("collectionname", "profileid", "realm")},
                                  "status": response.status, "data": response.json()})
        page.on("response", capture)
        page.goto("https://" + os.environ["REPLIT_DEV_DOMAIN"])
        page.locator("input[type=text]").first.fill(os.environ.get("SEARCH_TEST_USER", "admin"))
        page.locator("input[type=password]").first.fill(os.environ.get("SEARCH_TEST_PASSWORD", "Test1234!"))
        with page.expect_response(lambda r: "/clients/config/researches/filters/" in r.url and r.status == 200,
                                  timeout=60000):
            page.locator("#sinergiaForm button").first.click()
        page.get_by_text("Ricerca", exact=True).first.wait_for(timeout=60000)
        page.locator("sinergia-client > .position-relative > div > .zs-bg-overlay").wait_for(
            state="hidden", timeout=60000)
        page.get_by_text("Ricerca", exact=True).first.click()
        page.wait_for_timeout(6000)
        page.locator("#sp-entity").click()
        page.get_by_role("option", name="Protocolli", exact=True).click()
        page.wait_for_timeout(1500)
        responses.clear()
        page.get_by_role("button", name="Cerca", exact=True).click()
        page.wait_for_timeout(5000)
        baseline, initial = collect(page, responses)
        report = {"baseline": initial, "cases": []}
        (OUT / "baseline.json").write_text(json.dumps(list(baseline.values()), indent=2))
        # Only dedicated, previously seeded test documents may be enriched.
        fixtures = [r for r in baseline.values() if r["data"]["title"].startswith("Collaudo scorrimento - protocol -")][:12]
        assert len(fixtures) == 12
        for row in fixtures:
            identity = row["data"]["itemId"]
            tags = api(page, ITEMS+"tags/all/", headers={"itemId": identity})
            if not any(t.get("name") == TOKEN+"tag" for t in tags):
                api(page, ITEMS+"tags/", "POST", {"itemId": identity, "collectionName": "protocol", "tag": TOKEN+"tag"})
        print("Persisted TAG fixtures:", len(fixtures), flush=True)
        # Exercise an uploaded, persisted embedded asset using the normal Save action.
        row = fixtures[0]
        data = row["data"]
        asset_entry = data["sinergiaFileAsset"]["AssetDocument"]
        owned = next((a for a in asset_entry["assetList"] if TOKEN+"asset" in json.dumps(a)), None)
        if owned and "upload" in owned:
            owned["modifyForServer"] = {"upload": owned.pop("upload")}
            api(page, ITEMS+"actions/", "POST", {"actionName":"acSave"}, row)
        elif not owned:
            uploaded = api(page, ITEMS+"assets/upload/", "POST", body=TOKEN+"asset.txt", upload=True)
            asset_entry["assetList"].append({"resources":uploaded["resources"],
                                            "modifyForServer":{"upload":uploaded["upload"]}})
            api(page, ITEMS+"actions/", "POST", {"actionName":"acSave"}, row)
        assets = api(page, ITEMS+"assets/all/", headers={
            "itemId":fixtures[0]["data"]["itemId"], "collectionName":"protocol"})
        assert TOKEN+"asset" in json.dumps(assets), "Uploaded asset must be persisted and readable"
        def run_case(name, setup, expected):
            if not re.search(os.environ.get("SEARCH_TEST_CASES", ".*"), name):
                return {}
            open_search(page)
            setup()
            responses.clear()
            page.get_by_role("button", name="Cerca", exact=True).click()
            rows, case = collect(page, responses)
            case["name"] = name
            case["expectedIds"] = sorted(expected)
            case["passed"] = set(rows) == set(expected)
            report["cases"].append(case)
            (OUT / "report.json").write_text(json.dumps(report, indent=2))
            print(name, case["total"], case["pages"], case["passed"], flush=True)
            assert case["passed"], name
            return rows
        # Presets use real browser calendar boundaries, including its time zone.
        for label, field in (("Data creazione","creationDate"),("Data aggiornamento","modificationDate")):
            for preset in ("In qualsiasi momento", "Oggi", "Ieri", "Ultimi 7 giorni"):
                bounds = page.evaluate("""p => {
                  const today=new Date(); today.setHours(0,0,0,0);
                  const from=new Date(today);
                  if(p==='Ieri')from.setDate(from.getDate()-1);
                  if(p==='Ultimi 7 giorni')from.setDate(from.getDate()-7);
                  return {from:from.getTime(),to:today.getTime()};
                }""", preset)
                expected = {k for k,r in baseline.items()
                            if preset == "In qualsiasi momento" or
                            (datetime.fromisoformat(r["data"][field]).timestamp()*1000 >= bounds["from"] and
                             (preset != "Ieri" or datetime.fromisoformat(r["data"][field]).timestamp()*1000 < bounds["to"]))}
                run_case(label+" / "+preset, lambda l=label,p=preset: select(page,l,p), expected)
        for suffix, include, expected in (
                ("tag", False, set()), ("tag", True, {r["data"]["itemId"] for r in fixtures}),
                ("asset", False, set()), ("asset", True, {fixtures[0]["data"]["itemId"]}),
                ("assente", True, set())):
            def setup(s=suffix, enabled=include):
                page.locator("input[formcontrolname=searchText]").fill(TOKEN+s)
                page.get_by_role("checkbox", name="Tag", exact=True).set_checked(enabled and s != "asset")
                page.get_by_role("checkbox", name="Asset", exact=True).set_checked(enabled and s != "tag")
            run_case(suffix+" / include="+str(include), setup, expected)
        today = page.evaluate("() => new Date().toLocaleDateString('it-IT',{day:'2-digit',month:'2-digit',year:'numeric'})")
        for label in ("Data creazione", "Data aggiornamento"):
            field = "creationDate" if label == "Data creazione" else "modificationDate"
            for start, end in ((today,today),("01/01/2000","01/01/2000"),("01/01/2000",today)):
                def custom(l=label, a=start, b=end):
                    select(page,l,"Personalizzato")
                    inputs=page.locator(".sp-grid").first.locator("input.mat-datepicker-input:visible")
                    assert inputs.count()==2, "Custom range must expose both date controls"
                    inputs.nth(0).fill(a)
                    inputs.nth(0).press("Tab")
                    inputs.nth(1).fill(b)
                    inputs.nth(1).press("Tab")
                lower = datetime.strptime(start,"%d/%m/%Y").strftime("%Y-%m-%d")
                upper = datetime.strptime(end,"%d/%m/%Y").strftime("%Y-%m-%d")
                expected={k for k,r in baseline.items() if lower<=r["data"][field][:10]<=upper}
                run_case(label+" / custom "+start+"-"+end,custom,expected)
        for suffix in ("tag","asset"):
            def combined(s=suffix):
                page.locator("#sp-text").fill(TOKEN+s)
                page.get_by_role("checkbox",name="Tag",exact=True).check()
                page.get_by_role("checkbox",name="Asset",exact=True).check()
                select(page,"Data creazione","Oggi")
                select(page,"Data aggiornamento","Oggi")
                select(page,"Item","Miei Items")
            expected = {r["data"]["itemId"] for r in fixtures} if suffix=="tag" else {fixtures[0]["data"]["itemId"]}
            run_case("Combinati TAG+ASSET+date+Miei Items / "+suffix,combined,expected)
        assert len(identities)==1, "Count and list must retain the same authenticated profile/tenant"
        assert not errors, errors
        report["sameAuthenticatedIdentity"] = True
        report["javascriptErrors"] = errors
        report["persistentTagDocuments"] = len(fixtures)
        report["persistentAssetDocuments"] = 1
        report["completed"] = True
        (OUT / "report.json").write_text(json.dumps(report, indent=2))
        page.screenshot(path=str(OUT / "verified.jpg"))
        print("PASS:",len(report["cases"]),"cases; count-only = all visible pages; unchanged authenticated profile",flush=True)
        browser.close()


if __name__ == "__main__":
    main()
