"""History regression on the new acceptance DB. Only test rows are removed."""
import importlib.util, json, os, subprocess, time, uuid, socket
from playwright.sync_api import sync_playwright

assert os.environ.get("PGDATABASE") == "sinergia_acceptance"
spec=importlib.util.spec_from_file_location("api","scripts/test-notification-identity.py")
api=importlib.util.module_from_spec(spec);spec.loader.exec_module(api)
def sql(query):
    return subprocess.check_output(["psql","-X","-Atq","-v","ON_ERROR_STOP=1","-c",query],text=True).strip()
for port in [8080,8088,4200]:
    for attempt in range(90):
        try:
            with socket.create_connection(("127.0.0.1",port),1): break
        except OSError: time.sleep(2)
base="http://127.0.0.1:4200/sinergia-client"
status,login=api.request("POST",base+"/authenticate/login/",{"username":"admin","password":"Test1234!"})
assert status==200
auth={"Authorization":"Bearer "+login["data"]}
status,scope=api.request("GET","http://127.0.0.1:8085/internal/notification-identity",headers=auth)
assert status==200
logs="http://127.0.0.1:8080/log-manager/logs/users/"
headers={**auth,"limit":"1","offset":"0","orderBy":"creationDate","type":"DESC"}
ids=[]
title="Storico verifica "+uuid.uuid4().hex[:8]
def read(extra=None):
    status,page=api.request("GET",logs+"profiles/paged/",headers={**headers,**(extra or {})})
    assert status==200,(status,page)
    return page
try:
    initial=read()["totalElements"]
    for i in range(2):
        status,row=api.request("POST",logs,{
            "system":"sinergia-entity","idOwner":1,"idUserProfile":987654,"username":"not-trusted",
            "level":"INFO","activityMultilingual":json.dumps({"it":"Test","en":"Test"}),
            "descriptionMultilingual":json.dumps({"it":"Verifica storico","en":"History check"}),
            "idDataAssociated":str(uuid.uuid4()),
            "additionalData":json.dumps({"title":title+" "+str(i),"entityJcrName":"documento"}),
            "additionalDataMultilingual":"{}","additionalUserData":"{}","additionalUserDataMultilingual":"{}"
        },auth)
        assert status==200 and row.get("id"),(status,row)
        ids.append(row["id"])
        assert row["engineProfileId"]==scope["profileId"] and row["tenantId"]==scope["tenantId"]
        assert row["idUserProfile"] is None
        assert isinstance(row["creationDate"],str) and "T" in row["creationDate"]
    first=read();second=read({"offset":"1"})
    assert first["totalElements"]==initial+2 and first["content"][0]["id"]!=second["content"][0]["id"]
    for column,value in [("tenant_id","foreign-tenant"),("engine_profile_id","000000000000000000000001"),("flg_eli","1")]:
        original={"tenant_id":scope["tenantId"],"engine_profile_id":scope["profileId"],"flg_eli":"0"}[column]
        sql(f"update log_manager.ana_log_utn_tab set {column}='{value}' where ide_log_utn={ids[0]}")
        assert read()["totalElements"]==initial+1
        sql(f"update log_manager.ana_log_utn_tab set {column}='{original}' where ide_log_utn={ids[0]}")
    for extra in [{"x-tenant-id":"foreign"},{"x-profile-id":"000000000000000000000001"},
                  {"Authorization":"Bearer invalid"},{"Authorization":""},{"offset":"-1"},{"limit":"0"}]:
        status,_=api.request("GET",logs+"profiles/paged/",headers={**headers,**extra})
        assert 400<=status<500,(extra.keys(),status)
    status,page=api.request("GET",base+"/clients/users/profiles/histories/paged/",headers=headers)
    assert status==200 and page["data"]["totalElements"]==initial+2
    with sync_playwright() as p:
        browser=p.chromium.launch(executable_path="/repl/tools/bin/chromium",headless=True,args=["--no-sandbox"])
        page=browser.new_page();errors=[];page.on("pageerror",lambda e:errors.append(str(e)))
        pattern="**/clients/users/profiles/histories/paged/"
        page.route(pattern,lambda r:r.fulfill(status=503,body=""))
        page.goto("http://127.0.0.1:4200")
        page.locator("input[type=text]").first.fill("admin")
        page.locator("input[type=password]").first.fill("Test1234!")
        page.locator("#sinergiaForm button").first.click()
        widget=page.locator("sinergia-widget-history-my-activities")
        retry=widget.get_by_role("button",name="Riprova",exact=True)
        retry.wait_for(timeout=30000)
        assert widget.locator("mat-progress-spinner").count()==0
        page.unroute(pattern)
        with page.expect_response(lambda r:"histories/paged/" in r.url and r.status==200):
            retry.click()
        widget.get_by_text(title+" 1",exact=True).wait_for()
        import re
        assert re.search(r"\d{1,2}/\d{1,2}/\d{2,4}",widget.inner_text()),"History date not rendered"
        assert not errors,errors
        widget.screenshot(path="/tmp/history-widget-verified.png")
        browser.close()
    print("PASS: authenticated writes, tenant/profile isolation, deletion filter, paging, full Client chain, browser failure/retry and rendered activity")
finally:
    if ids: sql("delete from log_manager.ana_log_utn_tab where ide_log_utn in ("+",".join(map(str,ids))+")")