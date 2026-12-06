"""Verify the completed Rocky release and expose exactly its ZIP and checksum."""
import hashlib
import json
import os
from pathlib import Path
import subprocess
import time
import uuid
import zipfile

root = Path('/home/runner/workspace')
output = root / 'generated-artifacts/rocky-aggiornamento-20261203'
archive = output / 'sinergia-rocky-aggiornamento.zip'
checksum = archive.with_suffix('.zip.sha256')
deadline = time.monotonic() + 180
while not checksum.exists():
    if time.monotonic() > deadline:
        raise RuntimeError('Pacchetto non completato entro il tempo previsto')
    time.sleep(2)
expected = checksum.read_text().split()[0]
with zipfile.ZipFile(archive) as package:
    prefix = 'sinergia-rocky-aggiornamento/'
    manifest = json.loads(package.read(prefix + 'update.json'))
    names = package.namelist()
    jars = [n for n in names if n.startswith(prefix + 'jars/') and n.endswith('.jar')]
    assert len(jars) == 12, 'Servizi o libreria mancanti'
    for ui in ('admin', 'client', 'client-doc'):
        assert prefix + f'ui/{ui}/index.html' in names
    assert len(manifest['procedure']['schemaMigrations']) == 2
    assert not any(Path(n).name in ('.env', 'private_pkcs8.pem') for n in names)
    # Ensure that the UI in the ZIP is the current production build.
    dist = root / 'sinergia-client-ui-doc/dist/sinergia-client-ui-doc'
    for file in dist.glob('*.js'):
        assert hashlib.sha256(package.read(prefix + 'ui/client-doc/' + file.name)).digest() == hashlib.sha256(file.read_bytes()).digest()
    assert '20261107-add-entity-open-property' in package.read(prefix + 'docs/aggiornamento-rocky-build-e-schema.md').decode()

token = uuid.uuid4().hex
relative = '/_downloads/' + token
public = root / 'sinergia-client-ui-doc/dist/sinergia-client-ui-doc' / relative.lstrip('/')
public.mkdir(parents=True)
for file in (archive, checksum):
    os.link(file, public / file.name)
base = 'https://' + os.environ['REPLIT_DEV_DOMAIN']
url = base + relative + '/' + archive.name
checksum_url = base + relative + '/' + checksum.name
remote = subprocess.check_output(['curl', '--fail', '--silent', '--show-error', checksum_url], timeout=120).decode()
assert remote == checksum.read_text(), 'Checksum pubblico diverso'
process = subprocess.Popen(['curl', '--fail', '--silent', '--show-error', '--max-time', '240', url], stdout=subprocess.PIPE)
digest = hashlib.sha256()
total = 0
for block in iter(lambda: process.stdout.read(1 << 20), b''):
    digest.update(block)
    total += len(block)
assert process.wait() == 0, 'Download pubblico fallito'
assert total == archive.stat().st_size, 'Download pubblico incompleto'
assert digest.hexdigest() == expected, 'Hash del download pubblico non corrispondente'
receipt = {
    'archive': str(archive.relative_to(root)), 'url': url,
    'checksumUrl': checksum_url, 'bytes': total, 'sha256': expected,
    'javaArtifacts': len(jars), 'ui': list(manifest['ui']),
    'schemaMigrations': manifest['procedure']['schemaMigrations'],
    'fullPublicDownloadVerified': True,
    'rockyServerUpdated': False
}
(output / 'download-verificato.json').write_text(json.dumps(receipt, indent=2) + '\n')
print(json.dumps(receipt, indent=2))
