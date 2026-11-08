"""Coordinated source/path rename. Excludes dependencies, binaries and archived data."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
SKIP = {'.git', 'node_modules', 'target', 'dist', '.angular', 'builds',
        'db-backup', 'db-dumps', 'data-snapshot', 'snapshots', 'backup', '__pycache__'}
TEXT = {'.ts', '.js', '.json', '.html', '.scss', '.css', '.svg', '.xml',
        '.sh', '.bat', '.cmd', '.ps1', '.conf', '.yml', '.yaml', '.properties',
        '.md', '.toml', '.sql'}

def renamed(s):
    for old, new in [('ZOON', 'SINERGIA'), ('Zoon', 'Sinergia'), ('zoon', 'sinergia'),
                     ('HNDIGEE', 'CSA'), ('Hndigee', 'Csa'), ('hndigee', 'csa')]:
        s = s.replace(old, new)
    return s

def transform(text):
    # External domains and legal attribution have no approved replacement.
    protected = []
    def hold(m):
        protected.append(m[0])
        return f'__EXTERNAL_REFERENCE_{len(protected)-1}__'
    text = re.sub(r'(?:https?://|mailto:)[^\s"\'<>]*', lambda m:
        hold(m) if re.search(r'zoon|hndigee', m[0].split('/')[2] if '://' in m[0] else m[0], re.I) else m[0], text)
    text = re.sub(r'^.*(?:copyright|©).*$' , hold, text, flags=re.I | re.M)
    text = renamed(text)
    for i, value in enumerate(protected):
        text = text.replace(f'__EXTERNAL_REFERENCE_{i}__', value)
    return text

roots = [ROOT / n for n in ('zoon-admin-ui', 'zoon-client-ui', 'zoon-infra')]
files = [p for base in roots for p in base.rglob('*')
         if p.is_file() and not SKIP.intersection(p.relative_to(ROOT).parts)
         and p.suffix in TEXT and not p.name.startswith('.env') and p.name != 'env.conf']
files += [ROOT / '.replit', ROOT / '.gitignore']
if (ROOT / 'replit.md').exists():
    files.append(ROOT / 'replit.md')
# Update active validation/helper paths, not the historical rename specifications.
files += [p for p in (ROOT / 'scripts').glob('*') if p.suffix in ('.js', '.sh', '.py')
          and not p.name.startswith(('rename-', 'generate_', 'prepare-', 'disable-'))]
for p in files:
    original = p.read_text()
    result = transform(original)
    if p.name == '.replit':
        result = re.sub(r'(?m)^args = "(?=(?:cd |AUTH_MODE=))',
                        'args = "bash /home/runner/workspace/sinergia-infra/scripts/require-new-runtime.sh && ', result)
    if result != original:
        p.write_text(result)
print(f'Updated references in {len(files)} inspected source files')
# Rename children only AFTER all their consumers have been rewritten.
for base in roots:
    for p in sorted(base.rglob('*'), key=lambda p: len(p.parts), reverse=True):
        if SKIP.intersection(p.relative_to(ROOT).parts):
            continue
        new = renamed(p.name)
        if new != p.name:
            destination = p.with_name(new)
            if destination.exists():
                raise RuntimeError(f'Name collision: {destination}')
            p.rename(destination)
for p in sorted(ROOT.glob('zoon-*')):
    if p.is_dir():
        destination = p.with_name(renamed(p.name))
        if destination.exists():
            raise RuntimeError(f'Root collision: {destination}')
        p.rename(destination)
print('Renamed module roots and UI/infrastructure paths')