#!/usr/bin/env python3
"""Consolidate first-install SQL; never connects to any database."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
MODULES = ["log-manager", "communicator", "zoon-user-manager", "zoon-configurator", "zoon-entity"]
XML_HEADER = '''<?xml version="1.0" encoding="UTF-8"?>
<databaseChangeLog xmlns="http://www.liquibase.org/xml/ns/dbchangelog"
 xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
 xsi:schemaLocation="http://www.liquibase.org/xml/ns/dbchangelog https://www.liquibase.org/xml/ns/dbchangelog/dbchangelog-4.20.xsd">
'''

def put(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text)

def names(text):
    for old in ("zoon_user_manager", "zoon_configurator", "zoon_entity", "zoon_client"):
        text = text.replace(old, old.replace("zoon", "sinergia"))
    text = re.sub(r'(?i)(AUTHORIZATION\s+|OWNER TO\s+)"?zoon"?', r'\1"sinergia"', text)
    return text

for module in MODULES:
    base = ROOT / module
    resources = base / "src/main/resources"
    canonical = resources / "db/install/schema.sql"
    if not canonical.exists():
        sql = names((base / f"{module}.sql").read_text())
        if module == "zoon-entity":
            sql = sql.replace("CREATE TABLE sinergia_entity.ana_ent_tab (",
                              "CREATE TABLE sinergia_entity.ana_ent_tab (\n"
                              "    flg_folder char(1) NOT NULL DEFAULT '0',")
        # Fold local-auth additions into CREATE TABLE, not migrations of old data.
        if module == "zoon-user-manager":
            sql = sql[:sql.index("-- V2:")]
            sql = sql.replace("create TABLE sinergia_user_manager.ana_utn_tab\n(",
                              "create TABLE sinergia_user_manager.ana_utn_tab\n(\n"
                              "    pwd_hash varchar(72) NULL,\n"
                              "    first_name varchar(250) NULL,\n"
                              "    last_name varchar(250) NULL,")
            sql = re.sub(r"values \('Humanativa.*?;", 
                         "values ('Organizzazione da configurare', '', '', '1', '');", sql)
            sql += '''
-- The Client consumes this table; only the user-manager schema defines it.
CREATE TABLE sinergia_user_manager.user_login (
    id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL UNIQUE,
    username VARCHAR(255) NOT NULL UNIQUE,
    login_at TIMESTAMPTZ NOT NULL
);
'''
        put(canonical, "-- Canonical first-install DDL. Not an upgrade or a restore.\n" + sql)
    # Standalone paths delegate, never carry a second table definition.
    put(base / f"{module}.sql",
        "\\set ON_ERROR_STOP on\n\\ir src/main/resources/db/install/schema.sql\n")
    changelog = resources / "liquibase/changelog"
    for old in changelog.glob("*.xml"):
        if old.name != "db.changelog-master.xml":
            old.unlink()
    name = module.replace("zoon-", "sinergia-")
    put(changelog / "db.changelog-master.xml", XML_HEADER + f'''
 <!-- Documentation/tooling adapter only. Runtime Liquibase is disabled.
      The PostgreSQL first-install SQL is the sole authoritative definition. -->
 <changeSet id="{name}-first-install" author="csa" logicalFilePath="{name}/first-install">
   <sqlFile path="../../db/install/schema.sql" relativeToChangelogFile="true"
            splitStatements="false" stripComments="false"/>
 </changeSet>
</databaseChangeLog>
''')
    # Flyway is not used: retaining duplicate V1/V2/V3 DDL invites drift.
    for migration in (resources / "db/migration").glob("*.sql"):
        migration.unlink()
    win = ROOT / "zoon-infra/local-windows/sql" / f"{module}.sql"
    put(win, f"\\set ON_ERROR_STOP on\n\\ir ../../../{module}/src/main/resources/db/install/schema.sql\n")

# Client is a consumer, not the owner of user_login.
resources = ROOT / "zoon-client/src/main/resources"
for old in (resources / "liquibase/changelog").glob("*.xml"):
    old.unlink()
put(resources / "liquibase/changelog/db.changelog-master.xml",
    XML_HEADER + "<!-- No Client DDL: user_login belongs to sinergia_user_manager. -->\n</databaseChangeLog>\n")
client_stub = "-- No Client DDL. Run the PostgreSQL first-install entrypoint; user_login is owned by sinergia_user_manager.\n"
put(resources / "db/schema.sql", client_stub)
put(ROOT / "zoon-infra/local-windows/sql/zoon-client-schema.sql", client_stub)

# Explicit runtime prohibition of implicit database creation.
for module in MODULES + ["zoon-client"]:
    path = ROOT / module / "src/main/resources/application.yml"
    text = names(path.read_text())
    text = text.replace("PGUSER:zoon", "PGUSER:sinergia")
    text = re.sub(r"(  liquibase:\n(?:.*\n)*?    enabled:) true", r"\1 false", text, count=1)
    if "  jpa:\n" in text and "ddl-auto:" not in text:
        text = text.replace("  jpa:\n", "  jpa:\n    hibernate:\n      ddl-auto: none\n")
    if not re.search(r"(?m)^\s+mode: never", text):
        text = text.replace("    init:\n", "    init:\n      mode: never\n")
    text = text.replace("${PGPASSWORD:z00n}", "${PGPASSWORD}")
    text = text.replace("${POSTGRES_USER:${PGUSER}}", "${POSTGRES_USER:${PGUSER:sinergia}}")
    put(path, text)
path = ROOT / "zoon-client/src/main/java/it/csa/sinergia/client_ui/model/UserLogin.java"
put(path, names(path.read_text()))

# Seeds have no schema evolution responsibilities.
for name in ("seed-admin-user.sql", "seed-workplace-widgets.sql"):
    path = ROOT / "zoon-infra/local" / name
    text = names(path.read_text())
    text = re.sub(r"ALTER TABLE sinergia_user_manager\.ana_utn_tab\s+ADD COLUMN IF NOT EXISTS pwd_hash varchar\(72\) NULL;", "", text)
    text = re.sub(r"-- Colonna pwd_hash.*?(?=DO \$\$)", "", text, flags=re.S)
    put(path, text)
put(ROOT / "zoon-infra/local-windows/sql/seed-admin-user.sql",
    "\\set ON_ERROR_STOP on\n\\ir ../../local/seed-admin-user.sql\n")
print("Canonical PostgreSQL DDL and all consumers prepared (no database accessed).")

# Log configuration seed IDs and their Java producers are one contract.
path = ROOT / "log-manager/src/main/resources/db/install/schema.sql"
put(path, path.read_text().replace("'zoon-", "'sinergia-"))
for module in ROOT.glob("zoon-*"):
    for path in (module / "src/main/java").rglob("ConstantsParameters.java"):
        text = path.read_text()
        put(path, re.sub(r'(MS_NAME\s*=\s*")zoon-', r'\1sinergia-', text))
    application = module / "src/main/resources/application.yml"
    if application.exists():
        text = application.read_text()
        # Spring-derived log system IDs must agree with the log-manager seed.
        text = re.sub(r'(?m)^(\s{4}name: )zoon-', r'\1sinergia-', text)
        put(application, text)