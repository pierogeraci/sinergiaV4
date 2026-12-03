/**
 * Normalizza il contenuto di un avviso.
 *
 * I servizi possono rispondere con un codice (`ENTITY_NOT_FOUND`), con un testo libero, con un
 * oggetto (`{code, message}`, `{errorCode, message}`, errore Spring) o con JSON annidato come
 * stringa nel campo `message`. L'avviso usa il codice come chiave di traduzione (`outcome.<code>`)
 * e, se la traduzione manca, mostra il testo leggibile invece di `outcome.[object Object]`.
 */
export interface ISnackbarMessage {
  /** Chiave da tradurre sotto `outcome.` */
  message: string;
  /** Testo da mostrare se la chiave non ha traduzione */
  text?: string;
}

const GENERIC_ERROR = 'INTERNAL_SERVER_ERROR';
const MAX_DEPTH = 12;

export function resolveSnackbarMessage(raw: unknown): ISnackbarMessage {
  const resolved = resolve(raw, 0);
  if (resolved.code) {
    return { message: resolved.code, text: resolved.text };
  }
  if (resolved.text) {
    return { message: resolved.text, text: resolved.text };
  }
  return { message: GENERIC_ERROR };
}

interface IResolved {
  code?: string;
  text?: string;
}

function resolve(raw: unknown, depth: number): IResolved {
  if (raw == null || depth > MAX_DEPTH) {
    return {};
  }
  if (typeof raw === 'string') {
    const value = raw.trim();
    if (!value) {
      return {};
    }
    const parsed = parseJsonObject(value);
    if (parsed) {
      return resolve(parsed, depth + 1);
    }
    // Una stringa semplice è già una chiave o un testo: resta invariata come in passato.
    return { code: value, text: value };
  }
  if (typeof raw !== 'object') {
    return { code: String(raw), text: String(raw) };
  }
  const body = raw as Record<string, unknown>;
  const code = codeOf(body['errorCode']) ?? codeOf(body['code']);
  let text: string | undefined;
  let nestedCode: string | undefined;
  for (const field of ['message', 'error']) {
    const value = body[field];
    if (value == null) {
      continue;
    }
    const nested = typeof value === 'object' || (typeof value === 'string' && parseJsonObject(value.trim()))
      ? resolve(value, depth + 1)
      : undefined;
    if (nested) {
      nestedCode ??= nested.code;
      text ??= nested.text;
    } else if (typeof value === 'string' && value.trim()) {
      text ??= value.trim();
    }
  }
  return { code: code ?? nestedCode, text };
}

function codeOf(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim() ? value.trim() : undefined;
}

function parseJsonObject(value: string): object | null {
  if (!value.startsWith('{')) {
    return null;
  }
  try {
    const parsed = JSON.parse(value);
    return parsed && typeof parsed === 'object' ? parsed : null;
  } catch {
    return null;
  }
}
