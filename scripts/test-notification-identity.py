"""Live regression for the new-installation stack. Never logs credentials/tokens.
Creates isolated notifications and deletes only the IDs created by this test.
"""
import json
import urllib.request
import urllib.error
import time
import subprocess
import os


def request(method, url, data=None, headers=None):
    req = urllib.request.Request(url, method=method,
        data=json.dumps(data).encode() if data is not None else None,
        headers={"Content-Type": "application/json", **(headers or {})})
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            body = r.read()
            return r.status, json.loads(body) if body else None
    except urllib.error.HTTPError as e:
        return e.code, None


def run():
    client = "http://127.0.0.1:4200/sinergia-client"
    engine = "http://127.0.0.1:8085"
    manager = "http://127.0.0.1:8082/sinergia-user-manager/users/profiles/notifications"
    for _ in range(40):
        try:
            status, login = request("POST", client + "/authenticate/login/",
                                   {"username": "admin", "password": "Test1234!"})
            if status == 200:
                break
        except (OSError, ValueError):
            pass
        time.sleep(2)
    assert status == 200
    auth = {"Authorization": "Bearer " + login["data"]}
    status, identity = request("GET", engine + "/internal/notification-identity", headers=auth)
    assert status == 200, ("identity", status)
    scope = {**auth, "x-profile-id": identity["profileId"], "x-tenant-id": identity["tenantId"]}
    ids = []
    fixtures = []
    checks = 0

    def check(method, path, expected, data=None, headers=None):
        nonlocal checks
        status, body = request(method, manager + path, data, scope if headers is None else headers)
        assert status == expected, (method, path, status, expected)
        checks += 1
        return body

    try:
        initial = check("GET", "/unreads/count/", 200)
        # Exercise the real producer hop as well, not just the storage endpoint.
        status, created = request("POST", "http://127.0.0.1:8088/sinergia-core/core/notifications/",
            {"userJcrUUIDNotificationSender": identity["userId"],
             "userProfileJcrUUID": identity["profileId"],
             "message": "notification-regression-core-producer"}, scope)
        assert status == 200 and created is True, ("core-producer", status)
        produced = check("GET", "/search/", 200, headers={**scope, "search": "message==notification-regression-core-producer"})
        assert len(produced) == 1
        ids.append(produced[0]["id"])
        check("DELETE", "/" + str(ids.pop()), 200)
        # Extra mailboxes exist only as isolated regression rows, never as real user data.
        if os.environ.get("PGDATABASE") == "sinergia_acceptance":
            sql = """INSERT INTO sinergia_user_manager.ana_ntf_tab
              (tenant_id,recipient_profile_id,sender_engine_user_id,msg_ntf,jcr_uuid_ite)
              VALUES ('notification-regression-tenant','000000000000000000000001','regression','foreign tenant','notification-regression-item'),
              ('master','000000000000000000000001','regression','foreign profile','notification-regression-item')
              RETURNING ide_ntf"""
            fixtures = [int(n) for n in subprocess.check_output(["psql", "-X", "-Atq", "-c", sql], text=True).splitlines()]
        for text in ["first", "second"]:
            bean = check("POST", "/", 200, {
                "userJcrUUIDNotificationSender": identity["userId"],
                "userProfileJcrUUID": identity["profileId"],
                "message": "notification-regression-" + text,
                "itemJcrUUID": "notification-regression-item",
                "itemTitle": "Regression item"})
            ids.append(bean["id"])
            assert bean["recipientProfileId"] == identity["profileId"]
            assert bean["tenantId"] == identity["tenantId"] and "idUserProfile" not in bean
        assert check("GET", "/unreads/count/", 200) == initial + 2
        check("PUT", "/reads/" + str(ids[0]), 200)
        assert check("GET", "/unreads/count/", 200) == initial + 1
        check("PUT", "/unreads/" + str(ids[0]), 200)
        check("GET", "/" + str(ids[0]), 200)
        check("GET", "/paged/", 200)
        check("GET", "/search/paged/", 200)
        check("GET", "/search/", 200)
        for foreign_id in fixtures:
            check("GET", "/" + str(foreign_id), 404)
            check("PUT", "/reads/" + str(foreign_id), 404)
            check("PUT", "/unreads/" + str(foreign_id), 404)
            check("DELETE", "/" + str(foreign_id), 404)
        results = check("GET", "/search/", 200, headers={**scope, "search": "id>0,id==0"})
        assert all(n["id"] not in fixtures for n in results), "OR escaped ownership scope"
        if initial == 0:
            check("PUT", "/reads/all/", 200)
            assert check("GET", "/unreads/count/", 200) == 0
            check("PUT", "/unreads/" + str(ids[0]), 200)
        check("GET", "/unreads/count/", 401, headers={})
        check("GET", "/unreads/count/", 401, headers={"Authorization": "Bearer invalid-token"})
        check("GET", "/search/", 403, headers={**scope, "x-tenant-id": "foreign-tenant"})
        foreign = {**scope, "x-profile-id": "6ac0cbb75e77d576bdee0ae0"}
        check("GET", "/" + str(ids[0]), 403, headers=foreign)
        check("PUT", "/reads/" + str(ids[0]), 403, headers=foreign)
        check("DELETE", "/" + str(ids[0]), 403, headers=foreign)
        check("GET", "/search/", 403, headers=foreign)
        check("POST", "/", 403, {
            "userJcrUUIDNotificationSender": "forged-sender",
            "userProfileJcrUUID": identity["profileId"], "message": "forged"})
        check("POST", "/", 403, {
            "userJcrUUIDNotificationSender": identity["userId"],
            "userProfileJcrUUID": "000000000000000000000000", "message": "missing recipient"})
        check("PUT", "/items/", 200, {"itemJcrUUID": "notification-regression-item", "itemTitle": "Updated"})
        assert check("GET", "/" + str(ids[0]), 200)["itemTitle"] == "Updated"
        if fixtures:
            states = subprocess.check_output(["psql", "-X", "-Atq", "-c",
                "SELECT flg_ltt FROM sinergia_user_manager.ana_ntf_tab WHERE ide_ntf IN (" +
                ",".join(map(str, fixtures)) + ")"], text=True).splitlines()
            assert states == ["0", "0"], "Foreign mailboxes mutated by read-all"
        # Avoid read-all here: it would alter notifications not owned by this regression.
        check("DELETE", "/" + str(ids[0]), 200)
        check("DELETE", "/items/", 200, headers={**scope, "itemJcrUUID": "notification-regression-item"})
        for n in ids:
            check("GET", "/" + str(n), 404)
        if fixtures:
            remaining = subprocess.check_output(["psql", "-X", "-Atq", "-c",
                "SELECT count(*) FROM sinergia_user_manager.ana_ntf_tab WHERE ide_ntf IN (" +
                ",".join(map(str, fixtures)) + ")"], text=True).strip()
            assert remaining == "2", "Deleting by item affected other mailboxes"
        ids.clear()
        status, _ = request("GET", client + "/clients/users/profiles/notifications/unreads/count/", headers=scope)
        assert status == 200, ("full-chain-count", status)
        print("PASS", checks + 1, "live notification checks, including full Client → Core → UserManager → Engine chain")
    finally:
        for n in ids:
            request("DELETE", manager + "/" + str(n), headers=scope)
        if fixtures:
            subprocess.check_call(["psql", "-X", "-q", "-c",
                "DELETE FROM sinergia_user_manager.ana_ntf_tab WHERE ide_ntf IN (" + ",".join(map(str, fixtures)) + ")"],
                stdout=subprocess.DEVNULL)


if __name__ == "__main__":
    run()