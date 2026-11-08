#!/usr/bin/env python3
"""Explicit integration check; only newly created temporary databases are written."""
import argparse
import gzip
import importlib.util
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import uuid

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
spec = importlib.util.spec_from_file_location("migration", HERE / "migrate-replit-rocky.py")
m = importlib.util.module_from_spec(spec)
spec.loader.exec_module(m)


def command(args, data=None, env=None):
    result = subprocess.run([str(a) for a in args], input=data, env=env,
                            stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    if result.returncode:
        states = re.findall(rb"ERROR:\s+([0-9A-Z]{5})", result.stderr)
        raise RuntimeError("Test command failed: " + Path(args[0]).name +
                           " SQLSTATE=" + ",".join(s.decode() for s in states))
    return result.stdout


class Local:
    def pg(self, sql, database="postgres"):
        return command(["psql", "-w", "-X", "-qAt", "-v", "VERBOSITY=sqlstate", "-v", "ON_ERROR_STOP=1",
                        "-d", database], data=sql.encode()).decode()

    def dump(self, database, file):
        file.write_bytes(command(["pg_dump", "-w", "-d", database, "-Fc",
                                  "--no-owner", "--no-acl"]))

    def restore(self, database, file):
        self.pg(f"CREATE DATABASE {m.identifier(database)};")
        command(["pg_restore", "-w", "-d", database, "--no-owner", "--no-acl",
                 "--exit-on-error", "--single-transaction"], data=file.read_bytes())


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("package", type=Path)
    parser.add_argument("--frozen-snapshot", action="store_true")
    args = parser.parse_args()
    m.verify_package(args.package)
    os.umask(0o077)
    stamp = uuid.uuid4().hex[:12]
    prefix = "sinergia_mig_" + stamp
    pg_names = [prefix, prefix + "_verify"]
    mongo_names = [prefix + "_master", prefix + "_engine"]
    local = Local()
    report = {}

    def mongo(action, **options):
        return command(["node", HERE / "mongo-transfer.cjs"], data=json.dumps(dict(
            action=action, uri=os.environ["SPRING_DATA_MONGODB_URI"],
            modules=str(ROOT / "sinergia-infra"), **options)).encode())

    try:
        with tempfile.TemporaryDirectory(prefix="migration-live-", dir=ROOT / ".local") as temp:
            work = Path(temp)
            source = args.package / "data"
            shutil.copytree(source / "mongo", work / "mongo")
            local.restore(pg_names[0], source / "postgres.dump")
            expected = m.audit_pg(local, pg_names[0] if args.frozen_snapshot else os.environ["PGDATABASE"])
            assert m.audit_pg(local, pg_names[0]) == expected
            if args.frozen_snapshot:
                local.dump(pg_names[0], work / "baseline.dump")
                local.restore(pg_names[1], work / "baseline.dump")
                assert m.audit_pg(local, pg_names[1]) == expected
                local.pg(f"DROP DATABASE {m.identifier(pg_names[1])};")
            report["postgresSourceContentSchemaIndexesConstraintsSequences"] = "PASS"
            technical = {}
            for table in m.TECHNICAL_TABLES:
                technical[table] = json.loads(local.pg(
                    f"SELECT coalesce(json_agg(t),'[]') FROM {table} t;", pg_names[0]))
            # Fixture differs from source: verify targeted destination overlay.
            technical[m.TECHNICAL_TABLES[0]][0]["idz_nom_srv"] = "http://127.0.0.1"
            m.corrections(local, pg_names[0], technical, "https://rocky-test.example/sinergia/")
            assert local.pg("SELECT count(*) FROM sinergia_configurator.cfz_ser_eml_tab "
                            "WHERE flg_att='1';", pg_names[0]).strip() == "0"
            assert local.pg("SELECT count(*) FROM sinergia_configurator.ana_tmt_tab "
                            "WHERE tmt LIKE '%http://localhost/zoon/%';", pg_names[0]).strip() == "0"
            assert local.pg("SELECT count(*) FROM sinergia_configurator.ana_tmt_tab "
                            "WHERE tmt LIKE '%https://rocky-test.example/sinergia/%';",
                            pg_names[0]).strip() == "4"
            assert local.pg("SELECT idz_nom_srv FROM sinergia_configurator.cfz_sis_fwk_tab;",
                            pg_names[0]).strip() == "http://127.0.0.1"
            prepared = m.audit_pg(local, pg_names[0])
            for table, value in expected["tables"].items():
                if table not in (*m.TECHNICAL_TABLES, "sinergia_configurator.ana_tmt_tab"):
                    assert prepared["tables"][table] == value
            assert prepared["sequences"] == expected["sequences"]
            report["postgresTargetedCorrectionsOnlyAndFourTemplateLinks"] = "PASS"
            local.dump(pg_names[0], work / "corrected.dump")
            local.restore(pg_names[1], work / "corrected.dump")
            assert m.audit_pg(local, pg_names[1]) == prepared
            report["postgresCorrectedDumpSecondRestore"] = "PASS"
            mapping = dict(zip(["master", "SinergiaEngine"], mongo_names))
            mongo("restore", directory=str(source / "mongo"), mapping=mapping)
            mongo("verify", directory=str(source / "mongo"), mapping=mapping)
            report["mongoContentTypesIdsIndexesOptions"] = "PASS"
            # Load original Rocky technical config into isolated engine DB only.
            mongo("restore", directory=str(ROOT / ".local/backup-confronto/rocky/mongo"),
                  mapping={"SinergiaEngine": mongo_names[1]})
            before_kie = gzip.decompress((work / "mongo/SinergiaEngine/KieServerConfig.bson.gz").read_bytes())
            mongo("overlay", directory=str(work / "mongo"), targetDatabase=mongo_names[1], tenant="master")
            after_kie = gzip.decompress((work / "mongo/SinergiaEngine/KieServerConfig.bson.gz").read_bytes())
            assert before_kie != after_kie
            bc = gzip.decompress((work / "mongo/SinergiaEngine/BusinessCentralServerConfig.bson.gz").read_bytes())
            assert len(bc) > 0
            for file in (source / "mongo").rglob("*.bson.gz"):
                if file.name not in ("KieServerConfig.bson.gz", "BusinessCentralServerConfig.bson.gz"):
                    assert file.read_bytes() == (work / "mongo" / file.relative_to(source / "mongo")).read_bytes()
            mongo("restore", directory=str(work / "mongo"), mapping=mapping)
            mongo("verify", directory=str(work / "mongo"), mapping=mapping)
            report["mongoRockyCredentialsAndBusinessCentralOnly"] = "PASS"
            # An altered source document must be detected, not silently accepted.
            bad = work / "mongo/SinergiaEngine/BusinessCentralServerConfig.bson.gz"
            good = bad.read_bytes()
            bad.write_bytes(gzip.compress(b""))
            try:
                mongo("verify", directory=str(work / "mongo"), mapping=mapping)
            except RuntimeError:
                report["mongoUnexpectedDifferenceRejected"] = "PASS"
            else:
                raise AssertionError("Unexpected difference accepted")
            finally:
                bad.write_bytes(good)
    finally:
        for name in pg_names:
            local.pg(f"DROP DATABASE IF EXISTS {m.identifier(name)};")
        mongo("drop-stage", databases=mongo_names)
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()