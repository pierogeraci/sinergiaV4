import importlib.util
import json
import pathlib
import tempfile
import unittest

SCRIPT = pathlib.Path(__file__).with_name("replit_kie_persistence.py")
spec = importlib.util.spec_from_file_location("kie_persistence", SCRIPT)
kie = importlib.util.module_from_spec(spec)
spec.loader.exec_module(kie)

BASE = """<server>
        <subsystem xmlns="urn:jboss:domain:datasources:7.0">
            <datasources>
                <datasource jndi-name="java:jboss/datasources/ExampleDS" pool-name="ExampleDS">
                    <connection-url>jdbc:h2:mem:test</connection-url>
                </datasource>
                <drivers>
                    <driver name="h2" module="com.h2database.h2">
                        <xa-datasource-class>org.h2.jdbcx.JdbcDataSource</xa-datasource-class>
                    </driver>
                </drivers>
            </datasources>
        </subsystem>
</server>
"""


class ConfigureDatasourceTest(unittest.TestCase):
    def test_inserts_once_and_is_idempotent(self):
        once = kie.configure_datasource(BASE)
        self.assertEqual(once.count('pool-name="SinergiaJbpmDS"'), 1)
        self.assertEqual(once.count('<driver name="postgresql"'), 1)
        self.assertIn("ExampleDS", once)  # default bindings keep the H2 datasource
        self.assertEqual(kie.configure_datasource(once), once)

    def test_rewrites_a_drifted_block(self):
        drifted = kie.configure_datasource(BASE).replace("<max-pool-size>10", "<max-pool-size>99")
        self.assertEqual(kie.configure_datasource(drifted), kie.configure_datasource(BASE))

    def test_rejects_unknown_layout(self):
        with self.assertRaises(kie.Failure):
            kie.configure_datasource("<server/>")


class QuarantineTest(unittest.TestCase):
    def test_moves_state_of_another_database_once(self):
        with tempfile.TemporaryDirectory() as tmp:
            data = pathlib.Path(tmp)
            (data / "c_1.0.0-jbpmSessionId.ser").write_bytes(b"1")
            timers = data / "timer-service-data/kie-server.kie-server.EJBTimerScheduler"
            timers.mkdir(parents=True)
            (timers / "t.xml").write_text("<timers/>")
            moved = kie.quarantine_foreign_state(data, "id-1", "S1")
            self.assertEqual(moved, data / "quarantena-kie-S1")
            self.assertTrue((moved / "c_1.0.0-jbpmSessionId.ser").is_file())
            self.assertTrue((moved / "kie-server.kie-server.EJBTimerScheduler/t.xml").is_file())
            marker = json.loads((data / "sinergia-kie-persistence.json").read_text())
            self.assertEqual(marker["installId"], "id-1")
            # State written for the same database is kept on the next start.
            (data / "c_1.0.0-jbpmSessionId.ser").write_bytes(b"2")
            self.assertIsNone(kie.quarantine_foreign_state(data, "id-1", "S2"))
            self.assertTrue((data / "c_1.0.0-jbpmSessionId.ser").is_file())
            # A reinstalled database invalidates it again.
            self.assertIsNotNone(kie.quarantine_foreign_state(data, "id-2", "S3"))


if __name__ == "__main__":
    unittest.main()
