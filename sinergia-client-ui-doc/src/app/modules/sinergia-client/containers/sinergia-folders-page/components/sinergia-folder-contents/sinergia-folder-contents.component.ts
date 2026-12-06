import {Component, EventEmitter, HostListener, Input, OnChanges, Output, SimpleChanges} from '@angular/core';

// services
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';

// models
import {
  folderPlacementOf,
  IFolderActionItem,
  IFolderCommonActionRequest,
  IFolderContentItem,
  IFolderNode,
  IFolderTypeTable,
  TITLE_ONLY_TABLE
} from '../../sinergia-folders.models';
import {IItemAction} from '../../../../../../models';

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

  /** Cartella aperta: serve a riconoscere le righe che vi sono solo collegate. */
  @Input() folderId: string | null = null;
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
  /** Item autorevoli restituiti dalla ricerca, inclusi gerarchia e permessi. */
  @Input() fullItems: Record<string, IFolderContentItem> | null = null;
  /** Azioni autorizzate per ciascun documento. */
  @Input() actionsById: Record<string, IItemAction[]> | null = null;
  /** Disabilita i controlli durante un'esecuzione multipla. */
  @Input() bulkActionRunning = false;

  @Output() openFolder = new EventEmitter<IFolderNode>();
  @Output() openItem = new EventEmitter<IFolderNode>();
  @Output() retry = new EventEmitter<void>();
  @Output() removeItem = new EventEmitter<IFolderNode>();
  @Output() commonAction = new EventEmitter<IFolderCommonActionRequest>();

  folders: IFolderNode[] = [];
  groups: IFolderItemGroup[] = [];

  /** Opzioni di «Righe per pagina», come nelle liste della Home. */
  readonly pageSizes = [10, 20, 50, 100];
  /** Pagina corrente e dimensione per tipo di documento. */
  private paging: Record<string, {index: number; size: number}> = {};
  /** Ricerca, ordinamento e larghezze indipendenti per ciascun tipo di tabella. */
  private searches: Record<string, string> = {};
  private sorting: Record<string, {column: string; direction: 'asc' | 'desc'}> = {};
  private columnWidths: Record<string, Record<string, number>> = {};
  private resizing: {entityName: string; column: string; startX: number; startWidth: number} | null = null;
  private selectedIds: Record<string, Set<string>> = {};

  constructor(private _zLocaleSrv: SinergiaLocaleService) {
  }

  get currentLanguage(): string {
    return this._zLocaleSrv.getCurrentLanguage();
  }

  actionLabel(action: IItemAction): string {
    return action?.labelMultilingual?.[this.currentLanguage] || action?.name || '';
  }

  ngOnChanges(changes?: SimpleChanges): void {
    if (changes?.['children']) {
      this.selectedIds = {};
    }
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

  searchValue(group: IFolderItemGroup): string {
    return this.searches[group.entityName] || '';
  }

  search(group: IFolderItemGroup, value: string): void {
    this.searches[group.entityName] = value;
    this.paging[group.entityName] = {...this.pageOf(group), index: 0};
  }

  isSelected(group: IFolderItemGroup, item: IFolderNode): boolean {
    return !!this.selectedIds[group.entityName]?.has(item.id);
  }

  toggleSelected(group: IFolderItemGroup, item: IFolderNode, selected: boolean): void {
    const selection = this.selectedIds[group.entityName] || (this.selectedIds[group.entityName] = new Set<string>());
    if (selected) {
      selection.add(item.id);
    } else {
      selection.delete(item.id);
    }
  }

  togglePageSelection(group: IFolderItemGroup, selected: boolean): void {
    for (const item of this.pagedItems(group)) {
      this.toggleSelected(group, item, selected);
    }
  }

  pageSelectionState(group: IFolderItemGroup): {checked: boolean; indeterminate: boolean} {
    const page = this.pagedItems(group);
    const selected = page.filter(item => this.isSelected(group, item)).length;
    return {checked: page.length > 0 && selected === page.length, indeterminate: selected > 0 && selected < page.length};
  }

  selectedCount(group: IFolderItemGroup): number {
    return group.items.filter(item => this.isSelected(group, item)).length;
  }

  /** Azioni autorizzate comuni alle righe selezionate; Salva e altri tipi sono esclusi. */
  commonActions(group: IFolderItemGroup): IItemAction[] {
    const selected = group.items
      .filter(item => this.isSelected(group, item))
      .map(item => this.actionsById?.[item.id] || []);
    if (selected.length === 0 || selected.some(actions => actions.length === 0)) {
      return [];
    }
    return selected[0].filter(action => {
      const type = String(action?.actionType || '').trim().toUpperCase();
      return (type === 'CUSTOM' || type === 'ELIMINA') &&
        !action.hidden && !action.disabled &&
        selected.every(actions => actions.some(candidate =>
          candidate.name === action.name &&
          String(candidate.actionType || '').trim().toUpperCase() === type &&
          !candidate.hidden && !candidate.disabled
        ));
    });
  }

  runCommonAction(group: IFolderItemGroup, event: Event): void {
    const select = event.target as HTMLSelectElement;
    const action = this.commonActions(group).find(option => option.name === select.value);
    select.value = '';
    if (!action || this.bulkActionRunning) {
      return;
    }
    const items: IFolderActionItem[] = group.items
      .filter(item => this.isSelected(group, item))
      .map(item => {
        const data = this.rows?.[item.id] || {};
        const itemId = typeof data['itemId'] === 'string' ? data['itemId'] as string : item.id;
        const jcrUUID = typeof data['jcrUUID'] === 'string' ? data['jcrUUID'] as string : item.id;
        return {
          data: {...data, itemId, jcrUUID},
          actions: this.actionsById?.[item.id] || []
        };
      });
    if (items.length) {
      this.commonAction.emit({entityName: group.entityName, action, items});
    }
  }

  /** Filtra e ordina l'intero gruppo prima di applicare la paginazione. */
  filteredItems(group: IFolderItemGroup): IFolderNode[] {
    const table = this.tableOf(group.entityName);
    const query = this.searchValue(group).trim().toLocaleLowerCase();
    let items = query
      ? group.items.filter(item => [item.title, ...table.columns.map(column => this.searchText(item, column))]
        .some(value => String(value ?? '').toLocaleLowerCase().includes(query)))
      : [...group.items];

    const sort = this.sorting[group.entityName];
    if (sort) {
      const direction = sort.direction === 'asc' ? 1 : -1;
      items = items.map((item, index) => ({item, index}))
        .sort((a, b) => {
          const left = this.valueOf(a.item, sort.column);
          const right = this.valueOf(b.item, sort.column);
          const leftEmpty = left === null || left === undefined || left === '';
          const rightEmpty = right === null || right === undefined || right === '';
          const order = leftEmpty || rightEmpty
            ? leftEmpty === rightEmpty ? 0 : leftEmpty ? 1 : -1
            : direction * this.compareValues(left, right, table.tableConfig[sort.column]?.type);
          return order || a.index - b.index;
        })
        .map(entry => entry.item);
    }
    return items;
  }

  toggleSort(group: IFolderItemGroup, column: string): void {
    if (this.tableOf(group.entityName).tableConfig[column]?.sortable !== '1') {
      return;
    }
    const current = this.sorting[group.entityName];
    this.sorting[group.entityName] = {
      column,
      direction: current?.column === column && current.direction === 'desc' ? 'asc' : 'desc'
    };
    this.paging[group.entityName] = {...this.pageOf(group), index: 0};
  }

  sortDirection(group: IFolderItemGroup, column: string): 'ascending' | 'descending' | 'none' {
    const sort = this.sorting[group.entityName];
    return sort?.column === column ? (sort.direction === 'asc' ? 'ascending' : 'descending') : 'none';
  }

  sortIcon(group: IFolderItemGroup, column: string): string {
    const direction = this.sortDirection(group, column);
    return direction === 'ascending' ? 'arrow_upward' : direction === 'descending' ? 'arrow_downward' : 'unfold_more';
  }

  columnWidth(group: IFolderItemGroup, column: string): number | null {
    return this.columnWidths[group.entityName]?.[column] || null;
  }

  beginResize(event: PointerEvent, group: IFolderItemGroup, column: string): void {
    if (event.button !== 0) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    const header = (event.currentTarget as HTMLElement).parentElement;
    this.resizing = {
      entityName: group.entityName,
      column,
      startX: event.clientX,
      startWidth: header?.getBoundingClientRect().width || 120
    };
  }

  resizeByKeyboard(event: KeyboardEvent, group: IFolderItemGroup, column: string): void {
    if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') {
      return;
    }
    event.preventDefault();
    const current = this.columnWidth(group, column) || 140;
    this.setColumnWidth(group.entityName, column, current + (event.key === 'ArrowRight' ? 16 : -16));
  }

  @HostListener('document:pointermove', ['$event'])
  onResizeMove(event: PointerEvent): void {
    if (!this.resizing) {
      return;
    }
    this.setColumnWidth(this.resizing.entityName, this.resizing.column,
      this.resizing.startWidth + event.clientX - this.resizing.startX);
  }

  @HostListener('document:pointerup')
  @HostListener('document:pointercancel')
  endResize(): void {
    this.resizing = null;
  }

  /** Righe della pagina corrente del gruppo. */
  pagedItems(group: IFolderItemGroup): IFolderNode[] {
    const {index, size} = this.pageOf(group);
    return this.filteredItems(group).slice(index * size, (index + 1) * size);
  }

  rangeStart(group: IFolderItemGroup): number {
    return this.filteredItems(group).length === 0 ? 0 : this.pageOf(group).index * this.pageOf(group).size + 1;
  }

  rangeEnd(group: IFolderItemGroup): number {
    const {index, size} = this.pageOf(group);
    return Math.min(this.filteredItems(group).length, (index + 1) * size);
  }

  hasNextPage(group: IFolderItemGroup): boolean {
    return this.rangeEnd(group) < this.filteredItems(group).length;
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
    const last = Math.max(0, Math.ceil(this.filteredItems(group).length / current.size) - 1);
    return current.index > last ? {...current, index: last} : current;
  }

  private setColumnWidth(entityName: string, column: string, width: number): void {
    const widths = this.columnWidths[entityName] || (this.columnWidths[entityName] = {});
    widths[column] = Math.max(72, Math.min(900, width));
  }

  private searchText(item: IFolderNode, column: string): string {
    return this.toSearchableText(this.valueOf(item, column));
  }

  private toSearchableText(value: unknown): string {
    if (value === null || value === undefined) {
      return '';
    }
    if (Array.isArray(value)) {
      return value.map(item => this.toSearchableText(item)).join(' ');
    }
    if (typeof value === 'object') {
      return Object.values(value as Record<string, unknown>).map(item => this.toSearchableText(item)).join(' ');
    }
    return String(value).replace(/<[^>]*>/g, ' ');
  }

  private compareValues(left: unknown, right: unknown, type?: string): number {
    if (left === null || left === undefined || left === '') {
      return right === null || right === undefined || right === '' ? 0 : 1;
    }
    if (right === null || right === undefined || right === '') {
      return -1;
    }
    if (type === 'datetime') {
      const a = new Date(left as string | number).getTime();
      const b = new Date(right as string | number).getTime();
      if (Number.isFinite(a) && Number.isFinite(b)) {
        return a - b;
      }
    }
    if (typeof left === 'number' && typeof right === 'number') {
      return left - right;
    }
    if (typeof left === 'boolean' && typeof right === 'boolean') {
      return Number(left) - Number(right);
    }
    const a = this.toSearchableText(left).trim();
    const b = this.toSearchableText(right).trim();
    return a.localeCompare(b, this._zLocaleSrv.getCurrentLanguage(), {numeric: true, sensitivity: 'base'});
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
    let value = this.rows?.[item.id]?.[column];
    const relatedName = this.tableOf(item.entityName).tableConfig[column]?.componentRelatedName;
    if (relatedName && value && typeof value === 'object') {
      value = (value as Record<string, unknown>)[relatedName];
    }
    return value === undefined && column === 'title' ? item.title : value;
  }

  /** «Togli» solo con il permesso esplicito sul tipo; il server lo ricontrolla. */
  canRemove(item: IFolderNode): boolean {
    return !!this.removableTypes?.includes(item.entityName);
  }

  /** La riga è nella cartella come collegamento: la sua cartella principale è un'altra. */
  isLinked(item: IFolderNode): boolean {
    const full = this.fullItems?.[item.id];
    return !!this.folderId && !!full && folderPlacementOf(full, this.folderId) === 'LINK';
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
