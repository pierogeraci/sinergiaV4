'use strict';
const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const http = require('node:http');
const crypto = require('node:crypto');
const { createServer, rangeOf } = require('./server.cjs');

function fixture() {
  const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'sinergia-transfer-'));
  const data = Buffer.from('test archive bytes for bounded ranges');
  const sha = crypto.createHash('sha256').update(data).digest('hex');
  const policy = {
    enabled: true, filename: 'bundle.zip', bytes: data.length,
    sha256: sha, ttlSeconds: 86400, routePrefix: '/transfer/fixture',
  };
  const receipt = {
    format: 'sinergia-public-transfer-v1', enabled: true,
    issuedAt: 1000, expiresAt: 87400, files: {},
  };
  for (const [name, bytes] of [['bundle.zip', data], ['bundle.zip.sha256', Buffer.from(`${sha}  bundle.zip\n`)]]) {
    const file = path.join(directory, name);
    fs.writeFileSync(file, bytes);
    receipt.files[name] = {
      bytes: bytes.length, sha256: crypto.createHash('sha256').update(bytes).digest('hex'),
      mtimeNs: fs.statSync(file, { bigint: true }).mtimeNs.toString(),
    };
  }
  const save = () => fs.writeFileSync(path.join(directory, 'receipt.json'), JSON.stringify(receipt));
  save();
  return { directory, data, policy, receipt, save };
}

function request(server, url, { method = 'GET', headers = {} } = {}) {
  return new Promise((resolve, reject) => {
    const req = http.request({
      host: '127.0.0.1', port: server.address().port, path: url, method, headers,
    }, res => {
      const parts = [];
      res.on('data', b => parts.push(b));
      res.on('end', () => resolve({ status: res.statusCode, headers: res.headers, data: Buffer.concat(parts) }));
      res.on('error', reject);
    });
    req.on('error', reject);
    req.end();
  });
}

async function setup(t, edit) {
  const f = fixture();
  t.after(() => fs.rmSync(f.directory, { recursive: true, force: true }));
  if (edit) edit(f);
  let now = 1001000;
  const server = createServer({ policy: f.policy, directory: f.directory, now: () => now });
  await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
  t.after(() => new Promise(resolve => server.close(resolve)));
  return { ...f, server, at: seconds => { now = seconds * 1000; },
    get: (name = 'bundle.zip', options) => request(server, `${f.policy.routePrefix}/${name}`, options) };
}

test('serves only the archive and canonical checksum, without caching', async t => {
  const f = await setup(t);
  const archive = await f.get();
  assert.equal(archive.status, 200);
  assert.deepEqual(archive.data, f.data);
  assert.match(archive.headers['cache-control'], /no-store/);
  assert.equal(archive.headers['transfer-encoding'], 'chunked');
  assert.match(archive.headers['content-disposition'], /attachment/);
  const checksum = await f.get('bundle.zip.sha256');
  assert.equal(checksum.status, 200);
  assert.equal(checksum.data.toString(), `${f.policy.sha256}  bundle.zip\n`);
});

test('HEAD advertises exact length and expiration without a body', async t => {
  const f = await setup(t);
  const response = await f.get('bundle.zip', { method: 'HEAD' });
  assert.equal(response.status, 200);
  assert.equal(Number(response.headers['content-length']), f.data.length);
  assert.equal(Date.parse(response.headers['x-download-expires-at']), f.receipt.expiresAt * 1000);
  assert.equal(response.data.length, 0);
});

test('ranges allow bounded, resumable downloads', async t => {
  const f = await setup(t);
  const response = await f.get('bundle.zip', { headers: { Range: 'bytes=3-10' } });
  assert.equal(response.status, 206);
  assert.deepEqual(response.data, f.data.subarray(3, 11));
  assert.equal(response.headers['content-range'], `bytes 3-10/${f.data.length}`);
});

test('suffixes, open ended and oversized ranges are bounded', () => {
  assert.deepEqual(rangeOf('bytes=-4', 10), { start: 6, end: 9 });
  assert.deepEqual(rangeOf('bytes=-40', 10), { start: 0, end: 9 });
  assert.deepEqual(rangeOf('bytes=4-', 10), { start: 4, end: 9 });
  assert.deepEqual(rangeOf('bytes=4-100', 10), { start: 4, end: 9 });
});

test('bad, multiple and unsatisfiable ranges are rejected', async t => {
  const f = await setup(t);
  for (const range of ['bytes=999-', 'bytes=3-1', 'bytes=-0', 'bytes=-',
    'bytes=0-1,4-5', 'nonsense', 'bytes=99999999999999999999-']) {
    const result = await f.get('bundle.zip', { headers: { Range: range } });
    assert.equal(result.status, 416, range);
    assert.equal(result.headers['content-range'], `bytes */${f.data.length}`);
  }
});

test('If-Range mismatch returns the full verified file', async t => {
  const f = await setup(t);
  const result = await f.get('bundle.zip', { headers: { Range: 'bytes=0-1', 'If-Range': '"wrong"' } });
  assert.equal(result.status, 200);
  assert.deepEqual(result.data, f.data);
});

test('private paths, listing, receipt, query strings and traversal stay inaccessible', async t => {
  const f = await setup(t);
  for (const url of ['/authentication/login', '/ws-impl', '/.replit', '/receipt.json',
    '/.env', '/transfer/', '/transfer/fixture/', '/transfer/fixture/receipt.json',
    '/transfer/fixture/../bundle.zip', '/transfer/fixture/%2e%2e/.env',
    '/transfer/fixture/bundle.zip?anything=1', '/transfer/fixture/bundle.zip/extra']) {
    const result = await request(f.server, url);
    assert.equal(result.status, 404, url);
    assert.equal(result.data.length, 0);
  }
});

test('only GET and HEAD are allowed; health returns no content', async t => {
  const f = await setup(t);
  for (const method of ['POST', 'PUT', 'DELETE', 'OPTIONS']) {
    assert.equal((await f.get('bundle.zip', { method })).status, 405);
  }
  const health = await request(f.server, '/');
  assert.equal(health.status, 200);
  assert.equal(health.data.length, 0);
});

test('expiry denies both files and does not reset on cold start', async t => {
  const f = await setup(t);
  f.at(f.receipt.expiresAt);
  assert.equal((await f.get()).status, 410);
  assert.equal((await f.get('bundle.zip.sha256', { method: 'HEAD' })).status, 410);
  const restarted = createServer({
    policy: f.policy, directory: f.directory, now: () => (f.receipt.expiresAt + 1) * 1000,
  });
  await new Promise(resolve => restarted.listen(0, '127.0.0.1', resolve));
  try { assert.equal((await request(restarted, '/transfer/fixture/bundle.zip')).status, 410); }
  finally { await new Promise(resolve => restarted.close(resolve)); }
});

test('revocation denies files without needing archive contents', async t => {
  const f = await setup(t, f => {
    f.policy.enabled = false;
    f.receipt.enabled = false;
    f.receipt.files = {};
    f.save();
  });
  assert.equal((await f.get()).status, 410);
});

test('modified file and symbolic links are rejected before serving', t => {
  const f = fixture();
  t.after(() => fs.rmSync(f.directory, { recursive: true, force: true }));
  fs.unlinkSync(path.join(f.directory, 'bundle.zip'));
  fs.symlinkSync('bundle.zip.sha256', path.join(f.directory, 'bundle.zip'));
  assert.throws(() => createServer({ policy: f.policy, directory: f.directory }));
});

test('changed receipt hashes and overlong expiration are refused', t => {
  const f = fixture();
  t.after(() => fs.rmSync(f.directory, { recursive: true, force: true }));
  f.receipt.files['bundle.zip'].sha256 = '0'.repeat(64);
  f.save();
  assert.throws(() => createServer({ policy: f.policy, directory: f.directory }));
  assert.throws(() => createServer({ policy: { ...f.policy, ttlSeconds: 86401 }, directory: f.directory }));
});

test('normalized image timestamps do not invalidate the build receipt', async t => {
  const f = await setup(t, f => {
    for (const record of Object.values(f.receipt.files)) record.mtimeNs = '0';
    f.save();
  });
  assert.equal((await f.get()).status, 200);
});

test('a file changed after startup is denied even at the same length', async t => {
  const f = await setup(t);
  const archive = path.join(f.directory, 'bundle.zip');
  fs.writeFileSync(archive, Buffer.alloc(f.data.length));
  fs.utimesSync(archive, new Date(), new Date(Date.now() + 10000));
  assert.equal((await f.get()).status, 503);
});
