/**
 * Utilities for the login error payload.
 *
 * Il backend può rispondere all'endpoint di login con corpi molto diversi fra loro:
 * - `ResultResponse` strutturato ({code, messageMultilingual, data, timestamp});
 * - un 401 con corpo vuoto/null (nessun body, oppure body non JSON);
 * - un 401 con un corpo tecnico (dump dell'eccezione, testo libero).
 *
 * Accedere direttamente a `err.error.messageMultilingual[lingua]` genera un TypeError
 * in tutti i casi diversi dal primo: l'utente non vede alcun messaggio e il flusso di
 * login si interrompe con un errore JavaScript. Queste funzioni normalizzano l'errore
 * in una forma sempre utilizzabile dalla UI, senza mai mostrare dettagli tecnici.
 */

// models
import {IMultilingual} from '../../../models';

// consts
import {ERROR_CODE} from '../../sinergia-common/config/config';

/**
 * Errore di login normalizzato: `code` e `messageMultilingual` sono sempre valorizzati.
 */
export interface ILoginError {
  code: number;
  messageMultilingual: IMultilingual;

  [key: string]: any;
}

/** Lingua usata quando quella corrente non è disponibile nei messaggi di fallback */
const FALLBACK_LANGUAGE = 'en';

/** Messaggio mostrato quando le credenziali non sono valide (HTTP 401) */
export const LOGIN_INVALID_CREDENTIALS_MESSAGE: IMultilingual = {
  it: 'Username o password non corretti',
  en: 'Incorrect username or password'
};

/** Messaggio mostrato per gli altri errori di login non descritti dal backend */
export const LOGIN_GENERIC_ERROR_MESSAGE: IMultilingual = {
  it: 'Login non riuscito, riprova più tardi',
  en: 'Login failed, please try again later'
};

/**
 * Verifica che il valore sia un oggetto multilingua utilizzabile per la lingua richiesta.
 * @param {any} value valore da verificare
 * @param {string} language lingua corrente (es. 'it')
 * @return {boolean} true se contiene un testo non vuoto per la lingua richiesta
 */
export function hasMultilingualText(value: any, language: string): boolean {
  if (!value || typeof value !== 'object' || Array.isArray(value)) {
    return false;
  }
  const text = value[language];
  return typeof text === 'string' && text.trim().length > 0;
}

/**
 * Estrae il corpo dell'errore HTTP in forma di oggetto.
 * Le risposte vuote, non JSON o non strutturate restituiscono null: il loro contenuto
 * è tecnico e non deve essere mostrato all'utente.
 * @param {any} err errore HTTP (HttpErrorResponse o simile)
 * @return {any} corpo dell'errore come oggetto, null se non disponibile/utilizzabile
 */
export function extractErrorBody(err: any): any {
  const body = err ? err.error : null;

  if (!body) {
    return null;
  }
  if (typeof body === 'string') {
    try {
      const parsed = JSON.parse(body);
      return !!parsed && typeof parsed === 'object' && !Array.isArray(parsed) ? parsed : null;
    } catch (e) {
      // corpo non JSON (testo tecnico o pagina di errore): ignorato
      return null;
    }
  }
  return typeof body === 'object' && !Array.isArray(body) ? body : null;
}

/**
 * Ricava il codice di errore: quello dichiarato dal backend, altrimenti lo status HTTP.
 * @param {any} err errore HTTP
 * @param {any} body corpo dell'errore già estratto
 * @return {number} codice di errore
 */
function resolveCode(err: any, body: any): number {
  const bodyCode = body ? body.code : null;
  if (typeof bodyCode === 'number' && !isNaN(bodyCode)) {
    return bodyCode;
  }
  const status = err ? err.status : null;
  if (typeof status === 'number' && status > 0) {
    return status;
  }
  return ERROR_CODE.code500;
}

/**
 * Restituisce il messaggio di fallback tradotto anche nella lingua corrente.
 * @param {IMultilingual} message messaggio di base (it/en)
 * @param {string} language lingua corrente
 * @return {IMultilingual} messaggio utilizzabile dallo snackbar
 */
function localizeFallback(message: IMultilingual, language: string): IMultilingual {
  if (!language || !!message[language]) {
    return message;
  }
  // lingua non prevista dal messaggio di fallback: si usa il testo inglese
  return {...message, [language]: message[FALLBACK_LANGUAGE]};
}

/**
 * Normalizza l'errore restituito dal login in un payload sempre utilizzabile dalla UI.
 * @param {any} err errore HTTP ricevuto dal servizio di login
 * @param {string} language lingua corrente (es. 'it')
 * @return {ILoginError} errore normalizzato con `code` e `messageMultilingual` valorizzati
 */
export function normalizeLoginError(err: any, language: string): ILoginError {
  const body = extractErrorBody(err);
  const code = resolveCode(err, body);

  let messageMultilingual: IMultilingual;
  if (body && hasMultilingualText(body.messageMultilingual, language)) {
    messageMultilingual = body.messageMultilingual;
  } else {
    const fallback = code === ERROR_CODE.code401 ? LOGIN_INVALID_CREDENTIALS_MESSAGE : LOGIN_GENERIC_ERROR_MESSAGE;
    messageMultilingual = localizeFallback(fallback, language);
  }

  return {...(body || {}), code, messageMultilingual};
}
