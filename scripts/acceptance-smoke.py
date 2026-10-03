"""Run against the explicitly provisioned, isolated acceptance stack, never production."""
import base64
import hashlib
import importlib
import json
import pathlib
import urllib.request
m = importlib.import_module('acceptance-api')
root = pathlib.Path('/tmp/sinergia-acceptance-20261003')
m.login()
profile = json.loads((root/'identity.json').read_text())['profile']
group = next(g for g in m.call('GET', '/api/groups/') if g['name'] == 'Collaudo')
h = {'x-tenant-id': 'master', 'x-group-id': group['id'], 'x-role-id': profile['roleId'],
     'x-profile-id': profile['id'], 'x-username': 'verifica'}
document = json.loads((root/'document-saved.json').read_text())['itemId']
folder = json.loads((root/'folder.json').read_text())['itemId']
q = '?itemId='+document+'&collectionName=documentoVerifica'
results = []
def test(name, fn):
    try:
        fn()
        results.append({'test': name, 'status': 'PASS'})
    except Exception as exc:
        results.append({'test': name, 'status': 'FAIL', 'error': str(exc)[:1000]})
    print(results[-1])
def check(condition, message):
    assert condition, message
def request(method, path, data=None):
    return m.call(method, path, data, h)
test('Admin login', lambda: m.login())
def client_login():
    r = m.call('POST', '/authenticate/login/',
               {'username': 'verifica', 'password': 'Acceptance-test-only1!', 'tenant': 'master', 'language': 'it'},
               base='http://127.0.0.1:8083/sinergia-client')
    check(bool(r.get('data')) and bool(r.get('refreshToken')), 'Missing login data')
test('Client login', client_login)
def rejected_login():
    try:
        m.call('POST', '/public/local-auth/login', {'username':'verifica','password':'incorrect','realm':'master'})
    except RuntimeError as exc:
        check('HTTP 401' in str(exc), 'Expected 401'); return
    raise AssertionError('Invalid password accepted')
test('Wrong password rejected', rejected_login)
test('Document reread', lambda: check(request('GET','/ws-impl/entitiesCustom/'+document+'?collectionName=documentoVerifica')['data']['titolo']=='Documento collaudo pulito','Title mismatch'))
test('Tag association reread', lambda: check(any(t['name']=='collaudo' for t in request('GET','/ws-impl/tag/item'+q)), 'Tag missing'))
def notes_and_attachments():
    note = request('POST','/ws-impl/note'+q,{'title':'Nota finale','text':'Verifica persistita','description':'Verifica persistita'})
    check(isinstance(note['itemId'],str) and len(note['itemId'])==24, 'Note ID is not hex')
    check(request('POST','/ws-impl/attachment'+q,{'name':'verifica.txt','extension':'txt','fileContent':base64.b64encode(b'attachment acceptance').decode()}) is True,'Attachment rejected')
    listing = request('GET','/ws-impl/notesAndAttachments'+q+'&note=true&attachment=true')
    check(any(x['entityName']=='sinergiaNote' and x['itemId']==note['itemId'] for x in listing),'Note not linked')
    check(any(x['entityName']=='sinergiaAttachment' for x in listing),'Attachment not linked')
test('Notes and attachments persisted and linked', notes_and_attachments)
def file_roundtrip():
    payload = b'New isolated Sinergia binary asset\n'
    result = request('POST','/ws-impl/upload',{'name':'binary.txt','extension':'txt','fileContent':base64.b64encode(payload).decode()})
    (root/'upload-result.json').write_text(json.dumps(result))
    check(bool(result),'Upload returned no identifier')
    asset_id = result['resources']['Id']
    req = urllib.request.Request(m.BASE+'/ws-impl/download?entityId='+asset_id+'&version=',
                                 headers={'Authorization':'Bearer '+m.TOKEN,'x-tenant-id':'master'})
    with urllib.request.urlopen(req) as response:
        check(base64.b64decode(json.load(response)['fileContent']) == payload, 'Downloaded bytes differ')
test('Binary asset upload', file_roundtrip)
def search():
    items=request('POST','/ws-impl/item/search/paged?collectionName=documentoVerifica',
                  {'filters':[{'fieldName':'data.titolo','operationType':'CONTAINS','logicalCondition':'AND','value':'collaudo'}],
                   'pageNumber':0,'pageSize':10,'entityList':['documentoVerifica']})
    check(any(i['data']['itemId']==document for i in items),'Search missed document')
test('Filtered search', search)
def hierarchy():
    request('POST','/ws-impl/item/hierarchy/move/'+document)
    children=request('GET','/ws-impl/item/hierarchy/children/'+folder)
    check(bool(children),'No child')
    breadcrumb=request('GET','/ws-impl/item/hierarchy/breadcrumb/'+children[0]['id'])
    check(breadcrumb[0]['id']==folder,'Wrong ancestor')
    request('POST','/ws-impl/item/hierarchy/move/'+document+'?newParentId='+folder)
    check(any(c['id']==document for c in request('GET','/ws-impl/item/hierarchy/children/'+folder)), 'Move missing')
    request('POST','/ws-impl/item/hierarchy/move/'+document)
    check(not any(c['id']==document for c in request('GET','/ws-impl/item/hierarchy/children/'+folder)), 'Move to root failed')
test('Hierarchy creation, children, breadcrumb and move', hierarchy)
def sync():
    for e in m.call('GET','/api/sinergiaentity/'):
        check(m.call('GET','/api/sinergiaentity/'+e['id']+'/sync-status')['status']=='PROCESSED','Sync failed for '+e['entityName'])
test('Entity synchronization', sync)
test('Engine KIE catalog', lambda: check('sinergia-workflows_1.0.0' in json.dumps(m.call('GET','/api/workflow/containers')), 'KIE container missing'))
(root/'smoke-results.json').write_text(json.dumps(results, indent=2))
raise SystemExit(1 if any(r['status']=='FAIL' for r in results) else 0)