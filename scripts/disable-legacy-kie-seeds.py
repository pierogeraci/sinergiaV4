"""Remove automatic hard-coded legacy KIE provisioning, without touching databases."""
from pathlib import Path
import re
base = Path("zoon-engine/src/main/java/it/csa/sinergia/engine/infrastructure/changelog")
for name in ("BusinessCentralTenantConfig", "KieServerTenantConfig", "KieServerTenantConfigV2", "KieServerTenantConfigV3"):
    p = base / (name + ".java")
    text = p.read_text()
    text = re.sub(r'@ChangeUnit\([^)]*\)', '// Legacy migration: not registered for new installations. KIE provisioning is explicit.', text)
    p.write_text(text)