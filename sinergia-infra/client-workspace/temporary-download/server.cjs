'use strict';
// No dependencies, application routes, directory browsing, secrets or databases.
const fs = require('node:fs');
const path = require('node:path');
const http = require('node:http');
const crypto = require('node:crypto');
const { pipeline } = require('node:stream');

const ROOT = path.resolve(__dirname, '../../..');
const OUTPUT = path.join(ROOT, 'generated-artifacts/sinergia-public-transfer');

function load(policy, directory) {
  if (typeof policy.enabled !== 'boolean' ||
      !/^[a-zA-Z0-9_-]+\.zip$/.test(policy.filename) ||
      !/^[0-9a-f]{64}$/.test(policy.sha256) ||
      !Number.isSafeInteger(policy.bytes) || policy.bytes <= 0 ||
      !Number.isSafeInteger(policy.ttlSeconds) ||
      policy.ttlSeconds < 1 || policy.ttlSeconds > 86400 ||
      !/^\/transfer\/[a-zA-Z0-9_-]+$/.test(policy.routePrefix)) {
    throw Error('Invalid transfer policy');
  }
  const receiptFile = path.join(directory, 'receipt.json');
  if (fs.lstatSync(receiptFile).isSymbolicLink() || fs.statSync(receiptFile).size > 16384) {
    throw Error('Invalid build receipt');
  }
  const receipt = JSON.parse(fs.readFileSync(receiptFile, 'utf8'));
  if (receipt.format !== 'sinergia-public-transfer-v1' ||
      receipt.enabled !== policy.enabled ||
      !Number.isSafeInteger(receipt.issuedAt) ||
      receipt.issuedAt < 0 || !Number.isSafeInteger(receipt.expiresAt) ||
      receipt.expiresAt !== receipt.issuedAt + policy.ttlSeconds) {
    throw Error('Invalid transfer expiration');
  }
  const names = [policy.filename, `${policy.filename}.sha256`];
  if (JSON.stringify(Object.keys(receipt.files).sort()) !==
      JSON.stringify((policy.enabled ? names : []).sort())) {
    throw Error('Invalid file inventory');
  }
  const assets = new Map();
  for (const name of policy.enabled ? names : []) {
    const file = path.join(directory, name);
    const record = receipt.files[name];
    const info = fs.lstatSync(file, { bigint: true });
    if (!info.isFile() || info.isSymbolicLink() ||
        info.size !== BigInt(record.bytes) ||
        !/^[0-9a-f]{64}$/.test(record.sha256)) {
      throw Error('File differs from verified build');
    }
    if (name === policy.filename &&
        (record.bytes !== policy.bytes || record.sha256 !== policy.sha256)) {
      throw Error('Unexpected archive');
    }
    if (name.endsWith('.sha256')) {
      const expected = `${policy.sha256}  ${policy.filename}\n`;
      if (fs.readFileSync(file, 'utf8') !== expected ||
          crypto.createHash('sha256').update(expected).digest('hex') !== record.sha256) {
        throw Error('Unexpected checksum file');
      }
    }
    // Image creation may normalize source timestamps. Bind subsequent opens
    // to this runtime's identity; the entire SHA256 was verified in the build.
    const identity = [info.dev, info.ino, info.mtimeNs].join(':');
    assets.set(`${policy.routePrefix}/${name}`, { file, name, ...record, identity });
  }
  return { receipt, assets };
}

function rangeOf(value, size) {
  const match = /^bytes=(\d*)-(\d*)$/.exec(value);
  if (!match || (!match[1] && !match[2])) throw Error('Invalid range');
  let start, end;
  if (!match[1]) {
    const suffix = Number(match[2]);
    if (!Number.isSafeInteger(suffix) || suffix <= 0) throw Error('Invalid suffix');
    start = Math.max(0, size - suffix);
    end = size - 1;
  } else {
    start = Number(match[1]);
    end = match[2] ? Number(match[2]) : size - 1;
    if (!Number.isSafeInteger(start) || !Number.isSafeInteger(end) ||
        start >= size || end < start) throw Error('Unsatisfiable range');
    end = Math.min(end, size - 1);
  }
  return { start, end };
}

function createServer({ policy, directory, now = Date.now, maxDownloads = 4 }) {
  const { receipt, assets } = load(policy, directory);
  let active = 0;
  return http.createServer((req, res) => {
    const headers = {
      'Cache-Control': 'private, no-store, no-cache, max-age=0, must-revalidate',
      'Pragma': 'no-cache', 'X-Content-Type-Options': 'nosniff',
      'Referrer-Policy': 'no-referrer',
    };
    const stop = (status, extra = {}) => {
      res.writeHead(status, { ...headers, 'Content-Length': '0', ...extra });
      res.end();
    };
    if (!['GET', 'HEAD'].includes(req.method)) {
      req.resume();
      return stop(405, { Allow: 'GET, HEAD' });
    }
    // Empty liveness response only; never a web page or a file listing.
    if (req.url === '/') return stop(200);
    const asset = assets.get(req.url);
    const knownPath = [
      `${policy.routePrefix}/${policy.filename}`,
      `${policy.routePrefix}/${policy.filename}.sha256`,
    ].includes(req.url);
    if (!knownPath) return stop(404);
    if (!policy.enabled || now() >= receipt.expiresAt * 1000) return stop(410);
    if (!asset) return stop(503);
    if (active >= maxDownloads && req.method === 'GET') {
      return stop(503, { 'Retry-After': '5' });
    }
    const etag = `"${asset.sha256}"`;
    const fileHeaders = {
      ...headers,
      'Content-Type': asset.name.endsWith('.zip') ? 'application/zip' : 'text/plain; charset=utf-8',
      'Content-Disposition': `attachment; filename="${asset.name}"`,
      'Accept-Ranges': 'bytes', 'ETag': etag,
      'Expires': new Date(receipt.expiresAt * 1000).toUTCString(),
      'X-Download-Expires-At': new Date(receipt.expiresAt * 1000).toISOString(),
    };
    if (req.method === 'HEAD') {
      res.writeHead(200, { ...fileHeaders, 'Content-Length': String(asset.bytes) });
      return res.end();
    }
    let bounds = { start: 0, end: asset.bytes - 1 };
    let status = 200;
    if (req.headers.range && (!req.headers['if-range'] || req.headers['if-range'] === etag)) {
      try { bounds = rangeOf(req.headers.range, asset.bytes); status = 206; }
      catch { return stop(416, { 'Content-Range': `bytes */${asset.bytes}` }); }
    }
    let fd;
    try {
      fd = fs.openSync(asset.file, fs.constants.O_RDONLY | fs.constants.O_NOFOLLOW);
      const info = fs.fstatSync(fd, { bigint: true });
      if (!info.isFile() || info.size !== BigInt(asset.bytes) ||
          [info.dev, info.ino, info.mtimeNs].join(':') !== asset.identity) throw Error('Changed asset');
    } catch {
      if (fd !== undefined) fs.closeSync(fd);
      return stop(503);
    }
    if (status === 206) fileHeaders['Content-Range'] = `bytes ${bounds.start}-${bounds.end}/${asset.bytes}`;
    // Stream GET responses in chunks, never buffer the archive in RAM.
    res.writeHead(status, fileHeaders);
    active++;
    const deadline = setTimeout(() => res.destroy(), Math.max(1, receipt.expiresAt * 1000 - now()));
    deadline.unref();
    const stream = fs.createReadStream(asset.file, { fd, autoClose: true, ...bounds });
    pipeline(stream, res, () => { clearTimeout(deadline); active--; });
  });
}

if (require.main === module) {
  try {
    const policy = JSON.parse(fs.readFileSync(path.join(__dirname, 'policy.json'), 'utf8'));
    const server = createServer({ policy, directory: OUTPUT });
    server.requestTimeout = 60000;
    server.headersTimeout = 30000;
    server.setTimeout(120000);
    const port = Number(process.env.PORT || 5000);
    if (!Number.isInteger(port) || port < 1 || port > 65535) throw Error('Invalid port');
    server.listen(port, '0.0.0.0', () => console.log('Temporary two-file download endpoint ready'));
  } catch {
    console.error('Download endpoint refused to start: missing or invalid verified build');
    process.exitCode = 1;
  }
}

module.exports = { createServer, rangeOf };
