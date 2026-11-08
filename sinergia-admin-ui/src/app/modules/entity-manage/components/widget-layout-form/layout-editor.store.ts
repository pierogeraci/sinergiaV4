import {Injectable} from '@angular/core';
import {IAccordionComponent} from '../../models/interfaces';
import {LAYOUT_DEVICES} from '../../utils/layout-grid';

export type LayoutDevice = typeof LAYOUT_DEVICES[number];

/** Sezione del layout così come la modifica l'editor. */
export interface EditorSection {
  id: string | null;
  name: string;
  labelIT: string;
  labelEN: string;
  row: number;
  mobile: IAccordionComponent[];
  tablet: IAccordionComponent[];
  laptop: IAccordionComponent[];
  desktop: IAccordionComponent[];
}

/**
 * Stato dell'editor dei layout: sezioni, cronologia annulla/ripeti e modifiche non salvate.
 *
 * Lo stato è immutabile: ogni modifica passa da `commit` con un nuovo array e diventa
 * un passo della cronologia. Nessuno deve mutare gli oggetti restituiti da `sections`.
 * Il servizio va fornito a livello di componente (`providers`), mai in root.
 */
@Injectable()
export class LayoutEditorStore {

  static readonly HISTORY_LIMIT = 50;

  private current: EditorSection[] = [];
  private past: EditorSection[][] = [];
  private future: EditorSection[][] = [];
  private savedSnapshot = '[]';

  get sections(): readonly EditorSection[] {
    return this.current;
  }

  get canUndo(): boolean {
    return this.past.length > 0;
  }

  get canRedo(): boolean {
    return this.future.length > 0;
  }

  /** Vero se le sezioni differiscono dall'ultimo stato caricato o salvato. */
  get isDirty(): boolean {
    return JSON.stringify(this.current) !== this.savedSnapshot;
  }

  /** Carica un layout: azzera la cronologia e lo considera salvato. */
  load(sections: EditorSection[]): void {
    this.current = sections;
    this.past = [];
    this.future = [];
    this.markSaved();
  }

  /** Il contenuto corrente diventa il riferimento «salvato». */
  markSaved(): void {
    this.savedSnapshot = JSON.stringify(this.current);
  }

  /** Nuovo stato: un passo di cronologia; svuota il «ripeti». */
  commit(next: EditorSection[]): void {
    if (next === this.current) {
      return;
    }
    this.past.push(this.current);
    if (this.past.length > LayoutEditorStore.HISTORY_LIMIT) {
      this.past.shift();
    }
    this.future = [];
    this.current = next;
  }

  /** Sostituisce una o più sezioni (per indice) in un solo passo di cronologia. */
  updateSections(changes: { [index: number]: Partial<EditorSection> }): void {
    this.commit(this.current.map((section, i) => changes[i] ? {...section, ...changes[i]} : section));
  }

  /** Sostituisce i campi di un dispositivo in una sezione. */
  setDeviceFields(index: number, device: LayoutDevice, fields: IAccordionComponent[]): void {
    this.updateSections({[index]: {[device]: fields}});
  }

  addSection(section: EditorSection): void {
    this.commit([...this.current, section]);
  }

  removeSection(index: number): void {
    if (index < 0 || index >= this.current.length) {
      return;
    }
    this.commit(this.current.filter((_, i) => i !== index));
  }

  /** Sposta una sezione da `from` a `to`. */
  moveSection(from: number, to: number): void {
    if (from === to || from < 0 || to < 0 || from >= this.current.length || to >= this.current.length) {
      return;
    }
    const next = [...this.current];
    const [moved] = next.splice(from, 1);
    next.splice(to, 0, moved);
    this.commit(next);
  }

  undo(): boolean {
    const previous = this.past.pop();
    if (!previous) {
      return false;
    }
    this.future.push(this.current);
    this.current = previous;
    return true;
  }

  redo(): boolean {
    const next = this.future.pop();
    if (!next) {
      return false;
    }
    this.past.push(this.current);
    this.current = next;
    return true;
  }
}
