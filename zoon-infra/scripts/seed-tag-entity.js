/**
 * Seed dell'entità interna "tag" tramite le API amministrative di zoon-engine.
 *
 * Non scrivere direttamente ZoonEntityModel: le API creano anche gerarchie e
 * relazioni necessarie al motore. Il seed è idempotente e può essere eseguito
 * dopo ogni reset, anche mentre gli altri microservizi stanno ancora partendo.
 *
 * Uso:
 *   node seed-tag-entity.js
 *
 * Variabili opzionali:
 *   TAG_SEED_ENGINE_URL       URL engine (default http://localhost:8085)
 *   TAG_SEED_TENANT           tenant JWT (default master)
 *   TAG_SEED_USERNAME         utente locale (default admin)
 *   TAG_SEED_PASSWORD         password locale (default Test1234!)
 *   TAG_SEED_TOKEN            JWT già ottenuto (utile in auth.mode=keycloak)
 *   TAG_SEED_MAX_ATTEMPTS     tentativi di attesa (default 60)
 *   TAG_SEED_RETRY_MS         intervallo tra tentativi (default 5000)
 */

const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');

const ENGINE_URL = (process.env.TAG_SEED_ENGINE_URL || 'http://localhost:8085').replace(/\/+$/, '');
const TENANT = process.env.TAG_SEED_TENANT || 'master';
const USERNAME = process.env.TAG_SEED_USERNAME || 'admin';
const PASSWORD = process.env.TAG_SEED_PASSWORD || 'Test1234!';
const MAX_ATTEMPTS = Number(process.env.TAG_SEED_MAX_ATTEMPTS || 60);
const RETRY_MS = Number(process.env.TAG_SEED_RETRY_MS || 5000);
const LOCK_PATH = path.join(os.tmpdir(), 'zoon-tag-entity-seed.lock');
let ownsLock = false;

const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));

function acquireLock() {
  try {
    fs.mkdirSync(LOCK_PATH);
    fs.writeFileSync(path.join(LOCK_PATH, 'pid'), String(process.pid));
    ownsLock = true;
    return true;
  } catch (error) {
    if (error.code !== 'EEXIST') throw error;

    let running = false;
    try {
      const pid = Number(fs.readFileSync(path.join(LOCK_PATH, 'pid'), 'utf8'));
      if (pid > 0) {
        process.kill(pid, 0);
        running = true;
      }
    } catch {
      // Lock lasciato da un processo terminato: può essere recuperato.
    }
    if (!running) {
      fs.rmSync(LOCK_PATH, { recursive: true, force: true });
      return acquireLock();
    }
    return false;
  }
}

function releaseLock() {
  if (ownsLock) {
    fs.rmSync(LOCK_PATH, { recursive: true, force: true });
    ownsLock = false;
  }
}

async function request(method, path, token, body) {
  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;

  const response = await fetch(`${ENGINE_URL}${path}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  let parsed;
  try {
    parsed = text ? JSON.parse(text) : undefined;
  } catch {
    parsed = text;
  }

  if (!response.ok) {
    const detail = typeof parsed === 'string' ? parsed : JSON.stringify(parsed);
    throw new Error(`${method} ${path} → HTTP ${response.status}: ${detail}`);
  }
  return parsed;
}

async function obtainToken() {
  if (process.env.TAG_SEED_TOKEN) return process.env.TAG_SEED_TOKEN;
  if ((process.env.AUTH_MODE || 'local').toLowerCase() !== 'local') {
    throw new Error(
      'AUTH_MODE non-local: impostare TAG_SEED_TOKEN con un JWT amministrativo ' +
      'prima di eseguire il seed'
    );
  }

  const login = await request('POST', '/public/local-auth/login', undefined, {
    username: USERNAME,
    password: PASSWORD,
    realm: TENANT,
  });
  if (!login || !login.success || !login.accessToken) {
    throw new Error('login locale fallito: verificare TAG_SEED_USERNAME/TAG_SEED_PASSWORD');
  }
  return login.accessToken;
}

function propertyPayload(name, type, widget, references = []) {
  return {
    propertyName: name,
    labelIT: name,
    labelEN: name,
    placeholderIT: name,
    placeholderEN: name,
    type,
    widget,
    option: 'NONE',
    entityReferenceList: references,
    multipleLookup: type === 'WEAKREFERENCE' ? false : null,
    createAction: type === 'WEAKREFERENCE' ? false : null,
    includeDescendant: type === 'WEAKREFERENCE' ? false : null,
    multiple: type === 'WEAKREFERENCE' ? false : null,
    filters: type === 'WEAKREFERENCE' ? '' : null,
    datePattern: type === 'DATE' ? 'dd/MM/yyyy HH:mm' : '',
    stringValue: null,
    ruleValueId: null,
    ruleValueDisplayName: null,
    validator: '',
    listener: '',
    searchable: false,
    sortable: false,
    tableColumn: false,
    lookupTableColumn: false,
  };
}

function entityPayload() {
  return {
    entityName: 'tag',
    parentId: null,
    custom: false,
    labelSingleIT: 'Tag',
    labelSingleEN: 'Tag',
    labelMultiIT: 'Tag',
    labelMultiEN: 'Tags',
    icon: 'label',
    color: '#607D8B',
    searchable: true,
    creatable: false,
    templateHtml: 'ENTITY',
    jsScript: '',
    validationRuleId: null,
    securityRuleId: null,
    titleRuleId: null,
    defaultLayoutId: null,
    defaultWorkflowId: null,
    properties: [],
    structuredProperties: [],
    jobs: [],
    contents: [],
    permissions: [],
    actions: [],
    tasks: [],
    policies: [],
    workflows: [],
    layouts: [],
    deliveryStatus: 0,
    zoonEntity: true,
    zoonNote: false,
    zoonAttachment: false,
    zoonDoc: false,
    systemEntity: true,
  };
}

function entriesPayload(entityId) {
  return {
    name: 'entries',
    labelIT: 'Entries',
    labelEN: 'Entries',
    placeholderIT: 'Entries',
    placeholderEN: 'Entries',
    entityId,
    addRowListener: '',
    removeRowListener: '',
    properties: [],
  };
}

function workflowPayload(entityId) {
  return {
    name: 'tag-internal',
    label: 'Tag internal',
    entityId,
    process: {
      jbpmId: 'tag-internal',
      container: 'tag-internal',
      nodes: [],
    },
  };
}

function referencesForEntities(entities, excludedName) {
  return entities
    .filter(entity => entity && entity.entityName && entity.entityName !== excludedName && entity.id)
    .map(entity => ({
      id: entity.id,
      name: entity.entityName,
      labelIT: entity.labelSingleIT || entity.entityName,
      labelEN: entity.labelSingleEN || entity.entityName,
      includeDescendants: false,
    }));
}

async function getEntity(token, id) {
  return request('GET', `/api/zoonentity/${id}`, token);
}

async function updateDraftEntity(token, entity, changes) {
  const payload = { ...entity, ...changes, deliveryStatus: 0 };
  return request('PUT', `/api/zoonentity/${entity.id}`, token, payload);
}

async function seedOnce() {
  const token = await obtainToken();
  const listed = await request('GET', '/api/zoonentity/', token);
  const entities = Array.isArray(listed) ? listed : (listed?.items || []);
  let tag = entities.find(entity => entity.entityName === 'tag');

  if (!tag) {
    tag = await request('POST', '/api/zoonentity/', token, entityPayload());
    console.log(`[tag-seed] entità tag creata in DRAFT (${tag.id})`);
  } else {
    console.log(`[tag-seed] entità tag già presente (${tag.id})`);
  }

  let current = await getEntity(token, tag.id);
  const references = referencesForEntities(entities, 'tag');

  const simpleProperties = current.properties || [];
  if (!simpleProperties.some(property => property.propertyName === 'name')) {
    await request(
      'POST',
      `/api/zoonentity/${current.id}/property`,
      token,
      propertyPayload('name', 'STRING', 'TEXTBOX')
    );
    current = await getEntity(token, current.id);
    console.log('[tag-seed] proprietà name aggiunta');
  }

  let entries = (current.structuredProperties || []).find(property => property.name === 'entries');
  if (!entries) {
    entries = await request(
      'POST',
      `/api/zoonentity/${current.id}/structuredproperty`,
      token,
      entriesPayload(current.id)
    );
    current = await getEntity(token, current.id);
    entries = (current.structuredProperties || []).find(property => property.name === 'entries') || entries;
    console.log('[tag-seed] proprietà strutturata entries aggiunta');
  }

  const subProperties = entries.properties || [];
  const definitions = [
    ['taggedEntity', 'WEAKREFERENCE', 'AUTOCOMPLETE', references],
    ['addingDate', 'DATE', 'DATETIME', []],
    // ProfileCollection non è una ZoonEntity e quindi non può essere inserita
    // nella lista delle entità referenziabili; la lista vuota è accettata dal
    // dominio e il valore runtime conserva comunque la weak reference al profilo.
    ['profile', 'WEAKREFERENCE', 'AUTOCOMPLETE', []],
  ];
  for (const [name, type, widget, refs] of definitions) {
    if (subProperties.some(property => property.propertyName === name)) continue;
    await request(
      'POST',
      `/api/zoonentity/${current.id}/structuredproperty/${entries.id}/assign`,
      token,
      propertyPayload(name, type, widget, refs)
    );
    current = await getEntity(token, current.id);
    entries = (current.structuredProperties || []).find(property => property.name === 'entries') || entries;
    console.log(`[tag-seed] sotto-proprietà ${name} aggiunta`);
  }

  if (current.deliveryStatus !== 1) {
    current = await getEntity(token, current.id);
    let workflows = current.workflows || [];
    let workflow = workflows.find(item => item.name === 'tag-internal');
    if (!workflow) {
      workflow = await request(
        'POST',
        `/api/zoonworkflow/${current.id}/workflow`,
        token,
        workflowPayload(current.id)
      );
      current = await getEntity(token, workflow.entityId || current.id);
      workflows = current.workflows || [];
      workflow = workflows.find(item => item.name === 'tag-internal') || workflow;
      console.log('[tag-seed] workflow tecnico aggiunto');
    }

    if (!workflow.id) throw new Error('workflow tecnico creato senza id');
    if (current.defaultWorkflowId !== workflow.id) {
      current = await updateDraftEntity(token, current, {
        defaultWorkflowId: workflow.id,
      });
    }
    await request(
      'PUT',
      `/api/zoonentity/${current.id}/deliverystatus/1`,
      token
    );
    console.log('[tag-seed] entità tag pubblicata');
  }

  console.log('[tag-seed] OK: entità tag pronta');
}

async function main() {
  if (!acquireLock()) {
    console.log('[tag-seed] un altro seed è già in esecuzione: nessuna azione necessaria');
    return;
  }

  let lastError;
  try {
    for (let attempt = 1; attempt <= MAX_ATTEMPTS; attempt += 1) {
      try {
        await seedOnce();
        return;
      } catch (error) {
        lastError = error;
        if (attempt === MAX_ATTEMPTS) break;
        console.log(`[tag-seed] tentativo ${attempt}/${MAX_ATTEMPTS} non pronto: ${error.message}`);
        await sleep(RETRY_MS);
      }
    }
    throw lastError;
  } finally {
    releaseLock();
  }
}

main().catch(error => {
  console.error(`[tag-seed] ERRORE: ${error.message}`);
  process.exitCode = 1;
});