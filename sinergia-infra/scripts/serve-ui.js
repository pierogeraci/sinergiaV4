'use strict';
const http = require('node:http');
const https = require('node:https');
const fs = require('node:fs');
const path = require('node:path');
const zlib = require('node:zlib');
const kind = process.argv[2];
if (!['admin', 'client', 'client-doc'].includes(kind)) throw Error('Usage: serve-ui.js admin|client|client-doc [dist-directory]');
// client-doc: nuova UI affiancata al Client (progetto sinergia-client-ui-doc, backend sinergia-client-doc).
const uiName = kind === 'client-doc' ? 'sinergia-client-ui-doc' : `sinergia-${kind}-ui`;
const workspace = path.resolve(__dirname, '../..');
let root = path.resolve(process.argv[3] || path.join(workspace, `${uiName}/dist/${uiName}`));
if (fs.existsSync(path.join(root, 'browser/index.html'))) root = path.join(root, 'browser');
if (!fs.existsSync(path.join(root, 'index.html'))) throw Error('Build the UI before starting its server');
const target = new URL(process.env[`SINERGIA_${kind.toUpperCase().replace('-', '_')}_API_TARGET`] ||
  `http://127.0.0.1:${{ admin: 8085, client: 8083, 'client-doc': 8086 }[kind]}`);
if (!['http:', 'https:'].includes(target.protocol)) throw Error('Invalid API target protocol');
const routes = kind === 'admin' ? ['/api', '/public', '/ws-impl', '/local-auth'] : [kind === 'client-doc' ? '/sinergia-client-doc' : '/sinergia-client'];
const adminRoutes = ['/api', '/public', '/ws-impl', '/local-auth'];
let adminRoot = path.join(workspace, 'sinergia-admin-ui/dist/sinergia-admin-ui');
if (fs.existsSync(path.join(adminRoot, 'browser/index.html'))) adminRoot = path.join(adminRoot, 'browser');
const adminTarget = new URL(process.env.SINERGIA_ADMIN_API_TARGET || 'http://127.0.0.1:8085');
if (!['http:', 'https:'].includes(adminTarget.protocol)) throw Error('Invalid Admin API target protocol');
// The BPMN publication answers only when KIE has finished (engine limit 180 s by default).
const proxyTimeout = Number(process.env.SINERGIA_UI_PROXY_TIMEOUT_MS || 30000);
const publicationTimeout = Number(process.env.SINERGIA_UI_PUBLICATION_TIMEOUT_MS || 300000);
const isPublication = (method, pathname) => method === 'POST' && /^\/api\/bpmn-process\/[^/]+\/publish$/.test(pathname);
const compressible = new Set(['.js', '.css', '.json', '.svg', '.map']);
// Compressed copies kept in memory, invalidated when size or mtime change; bounded in total size.
const gzipCache = new Map();
let gzipCacheBytes = 0;
const GZIP_CACHE_LIMIT = Number(process.env.SINERGIA_UI_GZIP_CACHE_BYTES || 64 * 1024 * 1024);
function gzipped(file, stat) {
  const key = `${stat.size}:${stat.mtimeMs}`;
  const cached = gzipCache.get(file);
  if (cached && cached.key === key) return cached.promise;
  if (cached) { gzipCache.delete(file); gzipCacheBytes -= cached.bytes; }
  const entry = { key, bytes: 0 };
  entry.promise = fs.promises.readFile(file)
    .then(data => new Promise((resolve, reject) => zlib.gzip(data, { level: 6 }, (e, out) => e ? reject(e) : resolve(out))))
    .then(out => {
      if (gzipCache.get(file) !== entry) return out;
      if (gzipCacheBytes + out.length > GZIP_CACHE_LIMIT) gzipCache.delete(file);
      else { entry.bytes = out.length; gzipCacheBytes += out.length; }
      return out;
    }, error => { if (gzipCache.get(file) === entry) gzipCache.delete(file); throw error; });
  gzipCache.set(file, entry);
  return entry.promise;
}
// A static file may be cached for good only when requested with ?v= equal to the checksum
// declared by a version.json next to it (the BPMN editor bundle): a new bundle means a new URL.
function immutableVersion(file, query) {
  const v = new URLSearchParams(query).get('v');
  if (!v || v.length < 16) return false;
  try {
    const manifest = JSON.parse(fs.readFileSync(path.join(path.dirname(file), 'version.json'), 'utf8'));
    return typeof manifest.sha256 === 'string' && manifest.sha256.startsWith(v);
  } catch { return false; }
}
const mime = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.css': 'text/css',
  '.json': 'application/json', '.svg': 'image/svg+xml', '.png': 'image/png', '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg', '.webp': 'image/webp',
  '.woff': 'font/woff', '.woff2': 'font/woff2', '.ico': 'image/x-icon', '.map': 'application/json' };
// Loghi per installazione (chiavi LOGO_* di environment.json): cartella del server fuori da
// release/, che gli aggiornamenti non toccano. Su Rocky: /opt/sinergia-NOME/branding.
const brandingRoot = path.resolve(process.env.SINERGIA_BRANDING_DIR || path.join(__dirname, '../../branding'));
const brandingTypes = new Set(['.svg', '.png', '.jpg', '.jpeg', '.webp', '.ico']);
function brandingFile(relative) {
  if (!relative || !brandingTypes.has(path.extname(relative).toLowerCase())) return null;
  try {
    // realpath: nemmeno un link nella cartella puo' portare fuori da essa.
    const base = fs.realpathSync(brandingRoot);
    const file = fs.realpathSync(path.resolve(base, relative));
    return file.startsWith(base + path.sep) && fs.statSync(file).isFile() ? file : null;
  } catch { return null; }
}
function serveBranding(req, res, pathname) {
  const file = brandingFile(pathname.slice('/branding/'.length));
  let stat;
  try { stat = file && fs.statSync(file); } catch { stat = null; }
  if (!stat) { res.writeHead(404, { 'Cache-Control': 'no-store' }).end(); return; }
  res.writeHead(200, { 'Content-Type': mime[path.extname(file).toLowerCase()], 'Content-Length': stat.size,
    'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff',
    // Un SVG aperto direttamente non deve poter eseguire script nell'origine dell'applicazione.
    'Content-Security-Policy': "default-src 'none'; style-src 'unsafe-inline'; sandbox" });
  if (req.method === 'HEAD') res.end();
  else fs.createReadStream(file).on('error', () => res.destroy()).pipe(res);
}
http.createServer((req, res) => {
  let pathname;
  try { pathname = decodeURIComponent(new URL(req.url, 'http://localhost').pathname); }
  catch { res.writeHead(400).end(); return; }
  // A same-origin mount avoids depending on how preview links handle ports.
  if ((kind === 'client' || kind === 'client-doc') && pathname === '/admin') {
    const query = req.url.includes('?') ? req.url.slice(req.url.indexOf('?')) : '';
    res.writeHead(308, { Location: '/admin/' + query }).end();
    return;
  }
  const mountedAdmin = (kind === 'client' || kind === 'client-doc') && pathname.startsWith('/admin/');
  const requestPath = mountedAdmin ? req.url.replace(/^\/admin/, '') : req.url;
  if (mountedAdmin) pathname = pathname.slice('/admin'.length);
  // Admin uses root-relative API URLs. Keep these separate from /sinergia-client.
  const adminApi = (kind === 'client' || kind === 'client-doc') &&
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
    upstream.setTimeout(isPublication(req.method, pathname) ? publicationTimeout : proxyTimeout, () => upstream.destroy());
    upstream.on('error', () => {
      if (!res.headersSent) res.writeHead(502, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ message: 'Sinergia backend unavailable' }));
    });
    req.pipe(upstream);
    return;
  }
  if (!['GET', 'HEAD'].includes(req.method)) { res.writeHead(405).end(); return; }
  if (!mountedAdmin && pathname.startsWith('/branding/')) { serveBranding(req, res, pathname); return; }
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
  const headers = { 'Content-Type': mime[path.extname(file)] || 'application/octet-stream',
    'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff' };
  const query = req.url.includes('?') ? req.url.slice(req.url.indexOf('?') + 1) : '';
  if (!['.html', '.json'].includes(path.extname(file)) && immutableVersion(file, query)) {
    headers['Cache-Control'] = 'public, max-age=31536000, immutable';
  }
  if (mountedAdmin && path.extname(file) === '.html') {
    let html;
    try { html = fs.readFileSync(file, 'utf8'); } catch (e) { res.writeHead(503); res.end(); return; }
    res.writeHead(200, headers);
    if (req.method === 'HEAD') res.end();
    else res.end(html.replace(/<base\s+href=["'][^"']*["']\s*\/?>/i, '<base href="/admin/">'));
    return;
  }
  // Durante una ricostruzione della dist i file spariscono per qualche secondo: rispondere 503, mai terminare il processo.
  let stat;
  try { stat = fs.statSync(file); } catch (e) { res.writeHead(503, { 'Retry-After': '5' }); res.end(); return; }
  if (compressible.has(path.extname(file)) && stat.size > 1024 && /\bgzip\b/.test(req.headers['accept-encoding'] || '')) {
    gzipped(file, stat).then(body => {
      res.writeHead(200, { ...headers, 'Content-Encoding': 'gzip', 'Content-Length': body.length, 'Vary': 'Accept-Encoding' });
      res.end(req.method === 'HEAD' ? undefined : body);
    }, () => { if (!res.headersSent) res.writeHead(500); res.end(); });
    return;
  }
  res.writeHead(200, { ...headers, 'Content-Length': stat.size,
    ...(compressible.has(path.extname(file)) ? { 'Vary': 'Accept-Encoding' } : {}) });
  if (req.method === 'HEAD') res.end();
  else fs.createReadStream(file).on('error', () => res.destroy()).pipe(res);
}).listen(Number(process.env.SINERGIA_UI_PORT || ({ admin: 4200, client: 5001, 'client-doc': 5000 }[kind])),
  process.env.SINERGIA_UI_HOST || '0.0.0.0', () => console.log(`Sinergia ${kind} UI ready`));