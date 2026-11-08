'use strict';
const assert = require('node:assert/strict');
const http = require('node:http');
async function check(uiPort, backendPort, prefix) {
  const fixture = http.createServer((req, res) => {
    if (!req.url.startsWith(prefix + '/__sinergia_proxy_probe')) {
      res.writeHead(503).end(); return;
    }
    let body = '';
    req.on('data', chunk => body += chunk);
    req.on('end', () => {
      res.setHeader('Content-Type', 'application/json');
      res.end(JSON.stringify({ method: req.method, path: req.url, body }));
    });
  });
  await new Promise((resolve, reject) => {
    fixture.once('error', reject);
    fixture.listen(backendPort, '127.0.0.1', resolve);
  });
  try {
    const route = prefix + '/__sinergia_proxy_probe?q=sinergia';
    const response = await fetch(`http://127.0.0.1:${uiPort}${route}`, { method: 'POST', body: 'contract-check' });
    assert.equal(response.status, 200);
    assert.deepEqual(await response.json(), { method: 'POST', path: route, body: 'contract-check' });
    assert.equal((await fetch(`http://127.0.0.1:${uiPort}/assets/images/sinergia-wordmark.svg`)).status, 200);
    assert.equal((await fetch(`http://127.0.0.1:${uiPort}/assets/images/missing.png`)).status, 404);
    assert.equal((await fetch(`http://127.0.0.1:${uiPort}/a-client-side-route`)).status, 200);
  } finally { await new Promise(resolve => fixture.close(resolve)); }
}
(async () => {
  // Safe, short-lived echo fixtures. No authentication, data, or real service is modified.
  await check(5000, 8085, '/api');
  await check(4200, 8083, '/sinergia-client');
  console.log('PASS: both UI proxies preserve method/path/query/body; assets and SPA routing work');
})().catch(error => { console.error(error.message); process.exitCode = 1; });