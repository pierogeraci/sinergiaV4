"""Create a fresh, minimal functional document through the Admin API."""
import importlib
import json
import sys
m = importlib.import_module('acceptance-api')
m.login()
folder = '--folder' in sys.argv
name = 'cartellaVerifica' if folder else 'documentoVerifica'
e = m.call('POST', '/api/sinergiaentity/', {
    'entityName': name, 'custom': True, 'searchable': True, 'creatable': True,
    'deliveryStatus': 0, 'sinergiaDoc': not folder, 'sinergiaFolder': folder, 'sinergiaTag': True,
    'labelSingleIT': 'Documento verifica', 'labelSingleEN': 'Test document',
    'labelMultiIT': 'Documenti verifica', 'labelMultiEN': 'Test documents',
    'icon': 'description', 'color': '#334155', 'properties': [], 'contents': [],
    'permissions': [], 'actions': [], 'policies': [], 'workflows': [], 'jobs': [],
    'structuredProperties': []})
id = e['id']
contents = []
if folder:
    child = next(x for x in m.call('GET', '/api/sinergiaentity/') if x['entityName'] == 'documentoVerifica')
    content = m.call('POST', f'/api/content/{id}/content', {
        'entity': {'id': id, 'name': name}, 'content': {'id': child['id'], 'name': child['entityName']},
        'labelIT': 'Documenti', 'labelEN': 'Documents', 'multiple': True, 'byReference': True})
    contents = [{'id': content['id'], 'entityId': id, 'name': 'documentoVerifica',
                 'content': True, 'properties': False, 'structuredProperties': False}]
prop = m.call('POST', f'/api/sinergiaentity/{id}/property', {
    'entityId': id, 'propertyName': 'titolo', 'labelIT': 'Titolo', 'labelEN': 'Title',
    'type': 'STRING', 'widget': 'textbox', 'option': 'NONE', 'searchable': True,
    'sortable': True, 'tableColumn': True, 'lookupTableColumn': False})
component = {'id': prop['id'], 'entityId': id, 'name': 'titolo', 'properties': True,
             'content': False, 'structuredProperties': False}
permission = m.call('POST', f'/api/sinergiaentity/{id}/permission', {
    'name': name+'Edit', 'label': 'Modifica', 'entityId': id,
    'readableComponent': [component]+contents, 'writableComponent': [component]+contents,
    'addableComponent': contents, 'removableComponent': contents, 'tagAddable': True, 'tagRemovable': True})
action = m.call('POST', f'/api/sinergiaentity/{id}/action', {
    'name': 'salvaCartella' if folder else 'salvaVerifica', 'entityId': id, 'type': 'SALVA', 'labelIT': 'Salva',
    'labelEN': 'Save', 'components': []})
job = m.call('POST', f'/api/sinergiajob/{id}/', {
    'jobName': name+'Job', 'label': 'Collaudo', 'entityId': id,
    'permissions': [permission], 'actions': [action]})
policy = m.call('POST', f'/api/sinergiapolicy/{id}/policy', {
    'entityId': id, 'name': name+'Policy', 'label': 'Collaudo',
    'aces': [{'principalType': 'EVERYONE', 'jobs': [job]}]})
w = m.call('POST', f'/api/sinergiaworkflow/{id}/workflow', {
    'entityId': id, 'name': name+'Workflow', 'label': 'Approvazione',
    'process': {'jbpmId': 'sinergia.ApprovalProcess', 'container': 'sinergia-workflows_1.0.0',
                'nodes': [{'jbpmId': n, 'type': typ, 'policyId': policy['id']}
                          for n, typ in [(1, 'StartNode'), (2, 'HumanTaskNode'), (3, 'EndNode')]]}})
e = m.call('GET', f'/api/sinergiaentity/{id}')
e['defaultWorkflowId'] = w['id']
m.call('PUT', f'/api/sinergiaentity/{id}', e)
m.call('PUT', f'/api/sinergiaentity/{id}/deliverystatus/1')
print('PASS: document, property, permission, action, job, policy, workflow configured through API')