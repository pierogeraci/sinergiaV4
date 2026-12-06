'use strict';
// Authenticated streaming encryption. The transfer password is read only from
// Replit Secrets; it is never accepted in argv, written to disk or printed.
const fs = require('node:fs');
const crypto = require('node:crypto');
const { pipeline } = require('node:stream/promises');

const MAGIC = Buffer.from('SINWSP01');
const HEADER_SIZE = MAGIC.length + 16 + 12;
const TAG_SIZE = 16;

async function transfer(action, source, destination) {
  if (!['encrypt', 'decrypt'].includes(action)) throw Error('Operazione non valida');
  const password = process.env.SINERGIA_TRANSFER_KEY;
  if (!password || password.length < 24) {
    throw Error('Impostare SINERGIA_TRANSFER_KEY nei Secrets, con almeno 24 caratteri');
  }
  if (fs.existsSync(destination) || fs.existsSync(destination + '.partial')) {
    throw Error('La destinazione esiste già: nessuna sovrascrittura');
  }
  const temporary = destination + '.partial';
  let output;
  try {
    output = fs.openSync(temporary, 'wx', 0o600);
    let header;
    let tag;
    let inputOptions = {};
    if (action === 'encrypt') {
      header = Buffer.concat([MAGIC, crypto.randomBytes(16), crypto.randomBytes(12)]);
    } else {
      const size = fs.statSync(source).size;
      if (size < HEADER_SIZE + TAG_SIZE) throw Error('Archivio cifrato troncato');
      const fd = fs.openSync(source, 'r');
      try {
        header = Buffer.alloc(HEADER_SIZE);
        if (fs.readSync(fd, header, 0, header.length, 0) !== header.length ||
            !header.subarray(0, MAGIC.length).equals(MAGIC)) {
          throw Error('Formato archivio non riconosciuto');
        }
        tag = Buffer.alloc(TAG_SIZE);
        if (fs.readSync(fd, tag, 0, TAG_SIZE, size - TAG_SIZE) !== TAG_SIZE) {
          throw Error('Archivio cifrato troncato');
        }
      } finally { fs.closeSync(fd); }
      inputOptions = { start: HEADER_SIZE, end: size - TAG_SIZE - 1 };
    }
    const salt = header.subarray(MAGIC.length, MAGIC.length + 16);
    const iv = header.subarray(MAGIC.length + 16);
    const key = crypto.scryptSync(password, salt, 32, {
      N: 32768, r: 8, p: 1, maxmem: 64 * 1024 * 1024,
    });
    const cipher = action === 'encrypt'
      ? crypto.createCipheriv('aes-256-gcm', key, iv)
      : crypto.createDecipheriv('aes-256-gcm', key, iv);
    key.fill(0);
    cipher.setAAD(header);
    if (tag) cipher.setAuthTag(tag);
    if (action === 'encrypt') fs.writeSync(output, header);
    const sink = fs.createWriteStream(temporary, { fd: output, autoClose: false });
    await pipeline(fs.createReadStream(source, inputOptions), cipher, sink);
    if (action === 'encrypt') fs.writeSync(output, cipher.getAuthTag());
    fs.fsyncSync(output);
    fs.closeSync(output);
    output = undefined;
    // Decryption is not published until authentication has succeeded.
    fs.renameSync(temporary, destination);
  } catch (error) {
    if (output !== undefined) {
      // pipeline may already have closed the descriptor after a GCM failure.
      try { fs.closeSync(output); } catch (ignored) { /* already closed */ }
    }
    fs.rmSync(temporary, { force: true });
    throw error;
  }
}

if (require.main === module) {
  const [action, source, destination, ...extra] = process.argv.slice(2);
  if (!source || !destination || extra.length) {
    console.error('Uso: node transfer.cjs encrypt|decrypt SORGENTE DESTINAZIONE');
    process.exitCode = 1;
  } else {
    transfer(action, source, destination).catch(() => {
      console.error('Trasferimento non riuscito: verificare chiave, integrità e destinazione.');
      process.exitCode = 1;
    });
  }
}
module.exports = { transfer };
