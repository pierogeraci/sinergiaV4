import {Injectable} from '@angular/core';

/** Riga di un elenco da cui è stato aperto un record. */
export interface IRecordNavigationRow {
  id: string;
  entityName: string;
}

/** Elenco di provenienza del record aperto, usato da «Precedente» e «Successivo». */
export interface IRecordNavigationContext {
  label: string;
  rows: IRecordNavigationRow[];
}

const STORAGE_KEY = 'sinergia.recordNavigation';

/**
 * Conserva l'elenco (righe visibili, già ordinate e filtrate) da cui l'utente ha aperto
 * un record, così la pagina del record può mostrare la posizione e scorrere i record
 * vicini senza nuove ricerche. Il contesto vive nella sessione della scheda del browser.
 */
@Injectable({providedIn: 'root'})
export class SinergiaRecordNavigationService {

  setContext(label: string, rows: IRecordNavigationRow[]): void {
    const cleanRows = (rows || []).filter(row => !!row?.id && !!row?.entityName);
    try {
      if (cleanRows.length === 0) {
        sessionStorage.removeItem(STORAGE_KEY);
        return;
      }
      sessionStorage.setItem(STORAGE_KEY, JSON.stringify({label: label || '', rows: cleanRows}));
    } catch (error) {
      // sessionStorage non disponibile: la navigazione fra record resta semplicemente nascosta
    }
  }

  getContext(): IRecordNavigationContext | null {
    try {
      const raw = sessionStorage.getItem(STORAGE_KEY);
      if (!raw) {
        return null;
      }
      const context = JSON.parse(raw) as IRecordNavigationContext;
      return Array.isArray(context?.rows) ? context : null;
    } catch (error) {
      return null;
    }
  }
}
