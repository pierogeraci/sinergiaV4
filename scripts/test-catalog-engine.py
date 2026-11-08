"""New-installation catalog + application regression, with isolated SQL fixtures."""
import importlib.util
import os
import subprocess
import uuid

spec = importlib.util.spec_from_file_location("api", "scripts/test-notification-identity.py")
api = importlib.util.module_from_spec(spec)
spec.loader.exec_module(api)
assert os.environ.get("PGDATABASE") == "sinergia_acceptance", "Only the new acceptance database is allowed"

def sql(query):
    return subprocess.check_output(["psql", "-X", "-Atq", "-v", "ON_ERROR_STOP=1", "-c", query], text=True).strip()

base = "http://127.0.0.1:4200/sinergia-client"
status, login = api.request("POST", base + "/authenticate/login/", {"username": "admin", "password": "Test1234!"})
assert status == 200
auth = {"Authorization": "Bearer " + login["data"]}
status, identity = api.request("GET", "http://127.0.0.1:8085/internal/notification-identity", headers=auth)
assert status == 200
headers = {**auth, "x-profile-id": identity["profileId"]}
checks = 0

def call(method, path, data=None, extra=None):
    global checks
    status, body = api.request(method, base + path, data, {**headers, **(extra or {})})
    assert status == 200, (path, status)
    checks += 1
    return body["data"]

catalog = call("GET", "/clients/users/profiles/entities/")
search = call("GET", "/clients/users/profiles/entities/searchable/")
call("GET", "/clients/apps/")
for path in ["/ws-impl/entitiesCustomList/profile", "/ws-impl/entities/searchable/profile"]:
    for override in [{}, {"Authorization": "Bearer invalid"}, {**auth, "x-tenant-id": "other-tenant"},
                     {**auth, "x-profile-id": "000000000000000000000001"}]:
        status, _ = api.request("GET", "http://127.0.0.1:8085" + path, headers=override)
        assert status in (401, 403), (path, status)
        checks += 1
    # Browser role/group headers cannot broaden access.
    status, forged = api.request("GET", "http://127.0.0.1:8085" + path,
        headers={**auth, "x-role-id": "000000000000000000000001", "x-group-id": "000000000000000000000001"})
    status2, original = api.request("GET", "http://127.0.0.1:8085" + path, headers=auth)
    assert status == status2 == 200 and forged == original
    checks += 1

role = None
apps = []
prefix = "regression-" + uuid.uuid4().hex[:10]
try:
    role = int(sql("insert into sinergia_user_manager.ana_rol_tab(ide_ppo,jcr_uuid) values(1,'"
                   + identity["roleId"] + "') returning ide_rol"))
    for suffix in ["a", "b"]:
        code = prefix + suffix
        app = int(sql("insert into sinergia_user_manager.app_tab(ide_ppo,nom_app_mul_lng,des_app_mul_lng,cod) "
                  + "values(1,'{\"it\":\"" + code + "\",\"en\":\"" + code + "\"}','{}','" + code + "') returning ide_app"))
        apps.append(app)
        sql(f"insert into sinergia_user_manager.app_rol_tab(ide_app,ide_rol) values({app},{role})")
    result = call("GET", "/clients/apps/")
    assert {prefix+"a", prefix+"b"}.issubset({a["code"] for a in result})
    for suffix in ["a", "b"]:
        call("PUT", "/clients/users/profiles/apps/last/open/", extra={"code": prefix+suffix})
        result = call("GET", "/clients/apps/")
        assert next(a for a in result if a["code"] == prefix+suffix)["flagOpen"]
    names = [catalog[0]["key"]] if catalog else []
    call("PUT", "/clients/users/profiles/apps/", {"flagDefault": True, "entityList": names + ["nonexistent-regression-entity"]},
         {"code": prefix+"a"})
    result = call("GET", "/clients/apps/")
    selected = next(a for a in result if a["code"] == prefix+"a")
    assert selected["flagDefault"] and selected["flagOpen"]
    assert all(e["key"] != "nonexistent-regression-entity" for e in selected["entityList"])
    assert sql(f"select count(*) from sinergia_user_manager.client_app_preference where app_id in ({','.join(map(str, apps))})") == "2"
    status, _ = api.request("PUT", base + "/clients/users/profiles/apps/last/open/",
                            headers={**headers, "code": prefix+"a", "x-profile-id": "000000000000000000000001"})
    assert status >= 400
    checks += 1
    print("PASS:", checks, "catalog/application checks; role/tenant/profile isolation, app switching, preferences, filtered custom tabs")
finally:
    if apps:
        ids = ",".join(map(str, apps))
        sql(f"delete from sinergia_user_manager.app_rol_tab where ide_app in ({ids}); delete from sinergia_user_manager.app_tab where ide_app in ({ids})")
    if role:
        sql(f"delete from sinergia_user_manager.ana_rol_tab where ide_rol={role}")