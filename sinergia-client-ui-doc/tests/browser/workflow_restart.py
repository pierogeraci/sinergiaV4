"""Restart only the local WildFly JVM; never invoke database/bootstrap scripts."""
import json
import os
from pathlib import Path
import subprocess
import time
import urllib.error

class KieRestart:
    def __init__(self, home, controller, timeout=300):
        self.home = Path(home).resolve()
        self.controller = controller
        self.timeout = timeout

    def operation(self, command):
        env = dict(os.environ, JAVA_HOME=str(self.home.parent / "jdk11"))
        try:
            result = subprocess.run(
                ["bash", str(self.home / "bin/jboss-cli.sh"), "--connect",
                 "--controller=" + self.controller, "--output-json", "--command=" + command],
                env=env, capture_output=True, text=True, timeout=30, check=False)
            # CLI output is intentionally never printed or included in exceptions/reports.
            payload = json.loads(result.stdout)
            if result.returncode or payload.get("outcome") != "success":
                raise ValueError()
            return payload.get("result")
        except (OSError, ValueError, subprocess.TimeoutExpired):
            raise AssertionError("KIE management operation failed") from None

    def started_at(self):
        result = self.operation("/core-service=platform-mbean/type=runtime:read-attribute(name=start-time)")
        assert type(result) is int and result > 0, "Invalid KIE JVM start time"
        return result

    def restart(self, kie, containers):
        previous = self.started_at()
        # standalone.sh handles WildFly's restart exit code and starts a NEW JVM.
        # The infrastructure workflow, PostgreSQL and MongoDB remain running.
        self.operation(":shutdown(restart=true)")
        deadline = time.monotonic() + self.timeout
        while time.monotonic() < deadline:
            try:
                current = self.started_at()
                if current > previous:
                    ready = True
                    for container in containers:
                        result = kie.call("GET", f"/containers/{container}")
                        ready = ready and result["result"]["kie-container"]["status"] == "STARTED"
                    if ready:
                        return {"previousJvmStart": previous, "currentJvmStart": current,
                                "containers": list(containers), "databaseRestore": False}
            except (AssertionError, urllib.error.URLError, KeyError, TypeError):
                # CLI and REST can be reachable before deployments have finished loading.
                pass
            time.sleep(2)
        raise AssertionError("KIE did not restart with both original containers ready")
