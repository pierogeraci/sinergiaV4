"""Finish references after root renames, retaining archived data and legal URLs."""
from pathlib import Path
import re
ROOT = Path(__file__).resolve().parents[1]
skip = {'node_modules', 'target', 'dist', '.angular', 'db-backup', 'snapshots', 'data-snapshot', 'db-dumps', 'builds'}
for root in [*ROOT.glob('sinergia-*/src/main/resources'), ROOT / 'communicator/src/main/resources',
             ROOT / 'log-manager/src/main/resources']:
    for p in root.rglob('*'):
        if p.is_file() and p.suffix in ('.yml', '.yaml', '.properties', '.xml'):
            s = p.read_text()
            t = re.sub(r'(?<=/)zoon-', 'sinergia-', s)
            t = re.sub(r'(name:\s*)zoon-', r'\1sinergia-', t)
            t = t.replace('default-domain: zoon-', 'default-domain: sinergia-')
            t = t.replace('ZOON_ENGINE_WSIMPL_URL', 'SINERGIA_ENGINE_WSIMPL_URL')
            if s != t:
                p.write_text(t)
p = ROOT / '.replit'
s = p.read_text().replace('bash /home/runner/workspace/sinergia-infra/scripts/require-new-runtime.sh &&',
                         'source /home/runner/workspace/sinergia-infra/scripts/require-new-runtime.sh &&')
s = s.replace('source /home/runner/workspace/sinergia-infra/scripts/require-new-runtime.sh && AUTH_MODE=local START_KEYCLOAK=false bash',
              'bash')
s = re.sub(r" KIE_SERVER_USER=\S+ KIE_SERVER_PASSWORD='[^']*'", '', s)
s = s.replace('cd /home/runner/workspace/sinergia-engine && mvn',
              'cd /home/runner/workspace/sinergia-engine && export JAVA_HOME=${JAVA_HOME_JDK24:?} && export PATH=$JAVA_HOME/bin:$PATH && mvn')
p.write_text(s)
p = ROOT / 'sinergia-infra/local/start-local.sh'
s = p.read_text()
if 'source "$SCRIPT_DIR/../scripts/require-new-runtime.sh"' not in s:
    s = s.replace('source "$SCRIPT_DIR/env.local.sh"',
        'source "$SCRIPT_DIR/env.local.sh"\nsource "$SCRIPT_DIR/../scripts/require-new-runtime.sh"')
start = s.index('start_infra() {')
end = s.index('\n}\n', start) + 3
s = s[:start] + '''start_infra() {
  : "${SINERGIA_INFRA_START_SCRIPT:?Provide a launcher for the new infrastructure, or use --no-infra}"
  bash "$SINERGIA_INFRA_START_SCRIPT"
}
''' + s[end:]
p.write_text(s)
for ui in ('sinergia-admin-ui', 'sinergia-client-ui'):
    for p in (ROOT/ui/'src').rglob('*'):
        if not p.is_file() or p.suffix not in ('.ts', '.html', '.scss'):
            continue
        s = p.read_text()
        t = re.sub(r'(?:assets/images/)(?:LogoSinergia\.svg|sinergia-logo(?:-admin)?\.(?:jpg|png)|sinergia-welcome-title\.png)',
                   'assets/images/sinergia-wordmark.svg', s)
        t = t.replace('assets/ico/sinergia-icon.ico', 'assets/images/sinergia-wordmark.svg')
        t = t.replace('zoon-authentication.copyright', 'sinergia-authentication.copyright')
        t = re.sub(r"background-image:\s*url\([^;]*sinergia-welcome\.jpg[^;]*\);",
                   'background-image: linear-gradient(135deg, #f1f5f9, #dbeafe);', t)
        if p.name == 'index.html':
            t = re.sub(r'<title>[^<]*</title>', '<title>Sinergia</title>', t)
            t = t.replace('type="image/x-icon"', 'type="image/svg+xml"')
        if t != s:
            p.write_text(t)
    # Branded binary assets are not renamed artwork: exclude them and archives from builds.
    p = ROOT/ui/'angular.json'
    import json
    data = json.loads(p.read_text())
    for project in data['projects'].values():
        for target in project.get('architect', {}).values():
            options = target.get('options', {})
            if 'assets' in options:
                options['assets'] = [
                    {'glob': '**/*', 'input': 'src/assets', 'output': 'assets',
                     'ignore': ['**/backup/**', '**/sinergia-logo*', '**/sinergia-welcome*',
                                '**/LogoSinergia.svg', '**/sinergia-icon.ico']}
                    if a == 'src/assets' else a for a in options['assets']]
    p.write_text(json.dumps(data, indent=2) + '\n')
    for p in (ROOT/ui/'src/assets/i18n').glob('*.json'):
        s = p.read_text()
        p.write_text(s.replace('zoon-authentication.copyright', 'sinergia-authentication.copyright'))