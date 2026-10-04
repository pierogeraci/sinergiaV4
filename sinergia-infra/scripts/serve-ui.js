'use strict';
const http = require('node:http');
const https = require('node:https');
const fs = require('node:fs');
const path = require('node:path');
const kind = process.argv[2];
if (!['admin', 'client'].includes(kind)) throw Error('Usage: serve-ui.js admin|client [dist-directory]');
const workspace = path.resolve(__dirname, '../..');
let root = path.resolve(process.argv[3] || path.join(workspace, `sinergia-${kind}-ui/dist/sinergia-${kind}-ui`));
if (fs.existsSync(path.join(root, 'browser/index.html'))) root = path.join(root, 'browser');
if (!fs.existsSync(path.join(root, 'index.html'))) throw Error('Build the UI before starting its server');
const target = new URL(process.env[`SINERGIA_${kind.toUpperCase()}_API_TARGET`] ||
  `http://127.0.0.1:${kind === 'admin' ? 8085 : 8083}`);
if (!['http:', 'https:'].includes(target.protocol)) throw Error('Invalid API target protocol');
const routes = kind === 'admin' ? ['/api', '/public', '/ws-impl', '/local-auth'] : ['/sinergia-client'];
const adminRoutes = ['/api', '/public', '/ws-impl', '/local-auth'];
let adminRoot = path.join(workspace, 'sinergia-admin-ui/dist/sinergia-admin-ui');
if (fs.existsSync(path.join(adminRoot, 'browser/index.html'))) adminRoot = path.join(adminRoot, 'browser');
const adminTarget = new URL(process.env.SINERGIA_ADMIN_API_TARGET || 'http://127.0.0.1:8085');
if (!['http:', 'https:'].includes(adminTarget.protocol)) throw Error('Invalid Admin API target protocol');
const mime = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.css': 'text/css',
  '.json': 'application/json', '.svg': 'image/svg+xml', '.png': 'image/png', '.jpg': 'image/jpeg',
  '.woff': 'font/woff', '.woff2': 'font/woff2', '.ico': 'image/x-icon', '.map': 'application/json' };
http.createServer((req, res) => {
  let pathname;
  try { pathname = decodeURIComponent(new URL(req.url, 'http://localhost').pathname); }
  catch { res.writeHead(400).end(); return; }
  // A same-origin mount avoids depending on how preview links handle ports.
  if (kind === 'client' && pathname === '/admin') {
    const query = req.url.includes('?') ? req.url.slice(req.url.indexOf('?')) : '';
    res.writeHead(308, { Location: '/admin/' + query }).end();
    return;
  }
  const mountedAdmin = kind === 'client' && pathname.startsWith('/admin/');
  const requestPath = mountedAdmin ? req.url.replace(/^\/admin/, '') : req.url;
  if (mountedAdmin) pathname = pathname.slice('/admin'.length);
  // Admin uses root-relative API URLs. Keep these separate from /sinergia-client.
  const adminApi = kind === 'client' &&
    adminRoutes.some(prefix => pathname === prefix || pathname.startsWith(prefix + '/'));
  const identity = pathname === '/identity' || pathname.startsWith('/identity/');
  if (identity || adminApi || routes.some(prefix => pathname === prefix || pathname.startsWith(prefix + '/'))) {
    const destination = identity ? new URL(process.env.SINERGIA_IDENTITY_TARGET || 'http://127.0.0.1:8000')
      : adminApi ? adminTarget : target;
    const upstream = (destination.protocol === 'https:' ? https : http).request({
      hostname: destination.hostname, port: destination.port || (destination.protocol === 'https:' ? 443 : 80),
      path: identity ? requestPath.replace(/^\/identity/, '') || '/' : requestPath,
      method: req.method, headers: { ...req.headers, host: destination.host }
    }, reply => { res.writeHead(reply.statusCode, reply.headers); reply.pipe(res); });
    upstream.setTimeout(30000, () => upstream.destroy());
    upstream.on('error', () => {
      if (!res.headersSent) res.writeHead(502, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ message: 'Sinergia backend unavailable' }));
    });
    req.pipe(upstream);
    return;
  }
  if (!['GET', 'HEAD'].includes(req.method)) { res.writeHead(405).end(); return; }
  const staticRoot = mountedAdmin ? adminRoot : root;
  if (mountedAdmin && !fs.existsSync(path.join(staticRoot, 'index.html'))) {
    res.writeHead(503, { 'Content-Type': 'text/plain; charset=utf-8' }).end('Admin UI non ancora disponibile');
    return;
  }
  let file = path.resolve(staticRoot, '.' + pathname);
  if (file !== staticRoot && !file.startsWith(staticRoot + path.sep)) { res.writeHead(403).end(); return; }
  if (!fs.existsSync(file) || !fs.statSync(file).isFile()) {
    if (path.extname(pathname)) { res.writeHead(404).end(); return; }
    file = path.join(staticRoot, 'index.html');
  }
  res.writeHead(200, { 'Content-Type': mime[path.extname(file)] || 'application/octet-stream',
    'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff' });
  if (req.method === 'HEAD') res.end();
  else if (mountedAdmin && path.extname(file) === '.html') {
    res.end(fs.readFileSync(file, 'utf8').replace(/<base\s+href=["'][^"']*["']\s*\/?>/i, '<base href="/admin/">'));
  }
  else fs.createReadStream(file).on('error', () => res.destroy()).pipe(res);
}).listen(Number(process.env.SINERGIA_UI_PORT || (kind === 'client' ? 5000 : 4200)),
  process.env.SINERGIA_UI_HOST || '0.0.0.0', () => console.log(`Sinergia ${kind} UI ready`));