import {Component, EventEmitter, Input, OnChanges, Output} from '@angular/core';

// services
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';

// models
import {IFolderNode, IFolderTypeTable, TITLE_ONLY_TABLE} from '../../sinergia-folders.models';

/** Documenti di uno stesso tipo contenuti nella cartella. */
export interface IFolderItemGroup {
  entityName: string;
  label: string;
  items: IFolderNode[];
}

/**
 * Scheda «Documenti e collegamenti» della pagina Cartelle: sottocartelle dirette con i loro
 * conteggi e documenti diretti raggruppati per tipo. Componente di sola presentazione:
 * i figli sono letti dalla pagina.
 */
@Component({
  selector: 'sinergia-folder-contents',
  templateUrl: './sinergia-folder-contents.component.html',
  styleUrls: ['./sinergia-folder-contents.component.scss']
})
export class SinergiaFolderContentsComponent implements OnChanges {

  /** Figli diretti della cartella; null finché non sono letti. */
  @Input() children: IFolderNode[] | null = null;
  @Input() loading = false;
  @Input() error = false;
  /** Il server non ha letto tutti i figli: gli elenchi non sono completi. */
  @Input() truncated = false;
  /** La cartella è di primo livello (per i testi); null se non è noto. */
  @Input() isRoot: boolean | null = null;
  /** Etichette leggibili dei tipi di documento, per nome dell'entità. */
  @Input() typeLabels: Record<string, string> = {};
  /** Tipi che il profilo può togliere dalla cartella; null se i permessi non sono noti. */
  @Input() removableTypes: string[] | null = null;
  /** Colonne di ciascun tipo di documento, come nella lista risultati. */
  @Input() typeTables: Record<string, IFolderTypeTable> = {};
  /** Campi dei documenti per id; null se non è stato possibile leggerli. */
  @Input() rows: Record<string, Record<string, unknown>> | null = null;

  @Output() openFolder = new EventEmitter<IFolderNode>();
  @Output() openItem = new EventEmitter<IFolderNode>();
  @Output() retry = new EventEmitter<void>();
  @Output() removeItem = new EventEmitter<IFolderNode>();

  folders: IFolderNode[] = [];
  groups: IFolderItemGroup[] = [];

  /** Opzioni di «Righe per pagina», come nelle liste della Home. */
  readonly pageSizes = [10, 20, 50, 100];
  /** Pagina corrente e dimensione per tipo di documento. */
  private paging: Record<string, {index: number; size: number}> = {};

  constructor(private _zLocaleSrv: SinergiaLocaleService) {
  }

  ngOnChanges(): void {
    const children = (this.children || []).filter(child => !!child?.id);
    this.folders = children
      .filter(child => child.sinergiaFolder === true)
      .sort(SinergiaFolderContentsComponent.byTitle);
    const byEntity = new Map<string, IFolderNode[]>();
    for (const child of children) {
      if (child.sinergiaFolder !== true) {
        byEntity.set(child.entityName, [...(byEntity.get(child.entityName) || []), child]);
      }
    }
    this.groups = [...byEntity.entries()]
      .map(([entityName, items]) => ({
        entityName,
        label: this.typeLabels?.[entityName] || entityName,
        items: items.sort(SinergiaFolderContentsComponent.byTitle)
      }))
      .sort((a, b) => a.label.localeCompare(b.label, 'it'));
  }

  pageIndex(group: IFolderItemGroup): number {
    return this.pageOf(group).index;
  }

  pageSize(group: IFolderItemGroup): number {
    return this.pageOf(group).size;
  }

  /** Righe della pagina corrente del gruppo. */
  pagedItems(group: IFolderItemGroup): IFolderNode[] {
    const {index, size} = this.pageOf(group);
    return group.items.slice(index * size, (index + 1) * size);
  }

  rangeStart(group: IFolderItemGroup): number {
    return group.items.length === 0 ? 0 : this.pageOf(group).index * this.pageOf(group).size + 1;
  }

  rangeEnd(group: IFolderItemGroup): number {
    const {index, size} = this.pageOf(group);
    return Math.min(group.items.length, (index + 1) * size);
  }

  hasNextPage(group: IFolderItemGroup): boolean {
    return this.rangeEnd(group) < group.items.length;
  }

  goToPage(group: IFolderItemGroup, index: number): void {
    this.paging[group.entityName] = {...this.pageOf(group), index: Math.max(0, index)};
  }

  changePageSize(group: IFolderItemGroup, event: Event): void {
    this.paging[group.entityName] = {index: 0, size: Number((event.target as HTMLSelectElement).value) || 10};
  }

  /** Pagina valida anche quando l'elenco si accorcia (cancellazioni, «Togli»). */
  private pageOf(group: IFolderItemGroup): {index: number; size: number} {
    const current = this.paging[group.entityName] || {index: 0, size: 10};
    const last = Math.max(0, Math.ceil(group.items.length / current.size) - 1);
    return current.index > last ? {...current, index: last} : current;
  }

  /** Colonne del tipo di documento; senza configurazione nota, solo il titolo. */
  tableOf(entityName: string): IFolderTypeTable {
    return this.typeTables?.[entityName] || TITLE_ONLY_TABLE;
  }

  /** Intestazione della colonna nella lingua corrente. */
  columnLabel(table: IFolderTypeTable, column: string): string {
    const labels = table.tableConfig[column]?.labelMultilingual;
    const english = this._zLocaleSrv.getCurrentLanguage() === 'en';
    return (english ? labels?.en : labels?.it) || labels?.it || labels?.en || column;
  }

  /** Valore del campo letto dalla ricerca; il titolo è noto anche senza i campi. */
  valueOf(item: IFolderNode, column: string): unknown {
    const value = this.rows?.[item.id]?.[column];
    return value === undefined && column === 'title' ? item.title : value;
  }

  /** «Togli» solo con il permesso esplicito sul tipo; il server lo ricontrolla. */
  canRemove(item: IFolderNode): boolean {
    return !!this.removableTypes?.includes(item.entityName);
  }

  /** Conteggio mostrato solo se noto. */
  count(value: number | null | undefined): number | null {
    return typeof value === 'number' ? value : null;
  }

  /** Chiave di traduzione per cartella o sottocartella, secondo il livello della cartella aperta. */
  ckey(base: string): string {
    return base + (this.isRoot === false ? '.sub' : '.root');
  }

  trackNode(_: number, node: IFolderNode): string {
    return node.id;
  }

  trackGroup(_: number, group: IFolderItemGroup): string {
    return group.entityName;
  }

  private static byTitle(a: IFolderNode, b: IFolderNode): number {
    return (a.title || '').localeCompare(b.title || '', 'it', {numeric: true});
  }
}
