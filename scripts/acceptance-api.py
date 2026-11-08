"""HTTP acceptance helpers for the isolated Sinergia test stack. Never log tokens."""
import json
import urllib.request
import urllib.error

BASE = 'http://127.0.0.1:8085'
TOKEN = None
def call(method, path, data=None, headers=None, base=BASE):
    hdr = {'Content-Type': 'application/json'}
    if TOKEN:
        hdr['Authorization'] = 'Bearer ' + TOKEN
    hdr.update(headers or {})
    req = urllib.request.Request(base + path, headers=hdr, method=method,
        data=json.dumps(data).encode() if data is not None else None)
    try:
        with urllib.request.urlopen(req, timeout=90) as response:
            body = response.read()
            return json.loads(body) if body else None
    except urllib.error.HTTPError as error:
        body = error.read().decode()
        raise RuntimeError(f'{method} {path}: HTTP {error.code}: {body[:1800]}') from None

def login():
    global TOKEN
    result = call('POST', '/public/local-auth/login',
                  {'username': 'admin', 'password': 'Test1234!', 'realm': 'master'})
    assert result['success'] and result['accessToken']
    TOKEN = result['accessToken']

if __name__ == '__main__':
    login()
    print('PASS: local Admin authentication')