"""Relocate existing test tooling without changing its negative legacy-name assertions."""
from pathlib import Path
import subprocess
ROOT = Path(__file__).resolve().parents[1]
modules = [p.name for p in ROOT.glob('sinergia-*') if p.is_dir()]
for name in ('check-backend-contracts.py', 'check-java-foundations.py',
             'check-postgresql-mappings.py', 'test-mongodb-install.js',
             'test-kie-provision.js', 'test-postgresql-install.sql'):
    p = ROOT/'scripts'/name
    text = subprocess.check_output(['git', 'show', f'HEAD:scripts/{name}'], cwd=ROOT, text=True)
    for module in modules:
        old = module.replace('sinergia-', 'zoon-', 1)
        text = text.replace(old + '/', module + '/')
        text = text.replace('"' + old + '"', '"' + module + '"')
    if name == 'check-backend-contracts.py':
        text = text.replace('for p in contracts.files():',
            '''sources = (p for module in contracts.BACKENDS + ["sinergia-admin-ui", "sinergia-client-ui"]
           for p in (root / module.replace("zoon-", "sinergia-") / "src").rglob("*"))
for p in sources:''')
    p.write_text(text)
for name in ('installazione-postgresql-sinergia.md', 'inizializzazione-mongodb-sinergia.md', 'kie-sinergia.md'):
    p = ROOT/'docs'/name
    if p.exists():
        s = p.read_text()
        for module in modules:
            s = s.replace(module.replace('sinergia-', 'zoon-', 1) + '/', module + '/')
        p.write_text(s)