import {Component, Inject} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

// models
import {IFolderNode} from '../../../sinergia-folders-page/sinergia-folders.models';

/** Numero massimo di cartelle di un ambito di ricerca: lo stesso limite applicato dal motore. */
export const FOLDER_SCOPE_MAX = 50;

/** Cartella scelta per l'ambito della ricerca: quanto serve per inviarla e mostrarla. */
export interface IFolderScopeEntry {
  id: string;
  entityName: string;
  title: string;
}

export interface IFolderScopeDialogData {
  /** Cartelle già scelte, mostrate spuntate all'apertura. */
  selected: IFolderScopeEntry[];
}

/**
 * Scelta delle cartelle in cui cercare. Riusa l'albero e la ricerca per nome della pagina
 * Cartelle in modalità a scelta multipla; restituisce le cartelle spuntate nell'ordine in cui
 * sono state scelte, oppure undefined se l'utente annulla. Non restituisce mai una lista vuota:
 * «nessuna cartella» si esprime con l'opzione «Tutti» della pagina, non con un ambito vuoto.
 */
@Component({
  selector: 'sinergia-folder-scope-dialog',
  templateUrl: './sinergia-folder-scope-dialog.component.html',
  styleUrls: ['./sinergia-folder-scope-dialog.component.scss']
})
export class SinergiaFolderScopeDialogComponent {

  readonly max = FOLDER_SCOPE_MAX;
  selected: IFolderScopeEntry[];
  /** Copia degli id per l'albero: un nuovo Set a ogni modifica fa ridisegnare le caselle. */
  checkedIds: ReadonlySet<string>;

  constructor(@Inject(MAT_DIALOG_DATA) data: IFolderScopeDialogData,
              private _dialogRef: MatDialogRef<SinergiaFolderScopeDialogComponent, IFolderScopeEntry[]>) {
    const unique = new Map<string, IFolderScopeEntry>();
    for (const entry of data?.selected || []) {
      if (entry?.id && !unique.has(entry.id) && unique.size < FOLDER_SCOPE_MAX) {
        unique.set(entry.id, {id: entry.id, entityName: entry.entityName, title: entry.title});
      }
    }
    this.selected = [...unique.values()];
    this.checkedIds = new Set(unique.keys());
  }

  get limitReached(): boolean {
    return this.selected.length >= FOLDER_SCOPE_MAX;
  }

  /** Spunta o toglie una cartella dall'albero o dalla ricerca. */
  toggle(node: IFolderNode): void {
    if (this.checkedIds.has(node.id)) {
      this.remove(node.id);
    } else if (!this.limitReached) {
      this.selected = [...this.selected, {id: node.id, entityName: node.entityName, title: node.title}];
      this.checkedIds = new Set(this.selected.map(entry => entry.id));
    }
  }

  remove(id: string): void {
    this.selected = this.selected.filter(entry => entry.id !== id);
    this.checkedIds = new Set(this.selected.map(entry => entry.id));
  }

  clear(): void {
    this.selected = [];
    this.checkedIds = new Set();
  }

  apply(): void {
    if (this.selected.length > 0) {
      this._dialogRef.close(this.selected);
    }
  }

  close(): void {
    this._dialogRef.close(undefined);
  }

  trackEntry(_: number, entry: IFolderScopeEntry): string {
    return entry.id;
  }
}
