import {Component, ElementRef, EventEmitter, Input, OnDestroy, OnInit, Output} from '@angular/core';
import {firstValueFrom, forkJoin, of, Subject} from 'rxjs';
import {catchError, debounceTime, distinctUntilChanged, finalize, map, switchMap, takeUntil, tap} from 'rxjs/operators';

// services
import {SinergiaClientHttpService} from '../../../../services';
import {SinergiaStoreService} from '../../../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';

// models
import {IEntity} from '../../../../../../models';
import {IFolderNode, IFolderRootsResponse, IFolderSearchHit, IFolderSearchResponse} from '../../sinergia-folders.models';

/** Lunghezza minima e massima del testo accettata dalla ricerca del server. */
export const FOLDER_SEARCH_MIN = 2;
export const FOLDER_SEARCH_MAX = 100;

/** Cartella mostrata nell'albero, con lo stato del caricamento dei suoi figli. */
export interface IFolderTreeEntry {
  node: IFolderNode;
  expanded: boolean;
  loading: boolean;
  loaded: boolean;
  loadError: boolean;
  /** Il server ha interrotto la lettura dei figli: l'elenco non è completo. */
  truncated: boolean;
  children: IFolderTreeEntry[];
}

/** Gruppo di radici della stessa entità cartella. */
export interface IFolderTreeGroup {
  entityName: string;
  label: string;
  expanded: boolean;
  /** Il server ha interrotto la lettura delle radici di questa entità. */
  truncated: boolean;
  roots: IFolderTreeEntry[];
}

/**
 * Albero della pagina Cartelle: radici di tutte le entità cartella visibili nel Client,
 * raggruppate per entità, con caricamento su richiesta delle sottocartelle.
 * I numeri sono i figli diretti visibili al profilo (cartelle ed elementi); un conteggio
 * non disponibile non viene mostrato. Gli elementi non cartella non compaiono nell'albero.
 */
@Component({
  selector: 'sinergia-folders-tree',
  templateUrl: './sinergia-folders-tree.component.html',
  styleUrls: ['./sinergia-folders-tree.component.scss']
})
export class SinergiaFoldersTreeComponent implements OnInit, OnDestroy {

  /** Cartella evidenziata come selezionata. */
  @Input() selectedId: string | null = null;

  /** Cartella scelta dall'utente. */
  @Output() folderSelected = new EventEmitter<IFolderNode>();

  /**
   * Scelta multipla (ambito della pagina Ricerca): ogni cartella ha una casella e il clic sul
   * nome la spunta o la toglie invece di aprirla. La selezione appartiene al chiamante, che la
   * passa in {@link checkedIds} e la aggiorna a ogni {@link folderToggled}.
   */
  @Input() multiSelect = false;

  /** Cartelle spuntate in scelta multipla. */
  @Input() checkedIds: ReadonlySet<string> = new Set<string>();

  /** Limite raggiunto: le cartelle non spuntate non si possono aggiungere. */
  @Input() checkLimitReached = false;

  /** Richiesta di spuntare o togliere una cartella in scelta multipla. */
  @Output() folderToggled = new EventEmitter<IFolderNode>();

  groups: IFolderTreeGroup[] = [];
  loading = false;
  loadError = false;
  truncated = false;

  // ricerca nelle cartelle
  readonly searchMax = FOLDER_SEARCH_MAX;
  searchText = '';
  searchLoading = false;
  searchError = false;
  searchTruncated = false;
  /** null = nessuna ricerca attiva (si mostra l'albero). */
  searchResults: IFolderSearchHit[] | null = null;
  /** La cartella scelta dalla ricerca non è raggiungibile nell'albero caricato. */
  revealFailed = false;

  private search$ = new Subject<string>();
  private revealToken = 0;
  /** Si risolve quando la lettura delle radici è finita, con esito positivo o no. */
  private rootsSettled: Promise<void> = Promise.resolve();
  private destroy$ = new Subject<void>();
  private folderCatalog: IEntity[] = [];

  constructor(private _zClientHttpSrv: SinergiaClientHttpService,
              private _zStoreSrv: SinergiaStoreService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _elementRef: ElementRef<HTMLElement>) {
  }

  ngOnInit(): void {
    this.loadRoots(true);
    this.search$
      .pipe(
        map(text => text.trim()),
        debounceTime(300),
        distinctUntilChanged(),
        tap(query => {
          this.searchError = false;
          this.searchTruncated = false;
          if (query.length < FOLDER_SEARCH_MIN) {
            this.searchResults = null;
            this.searchLoading = false;
          } else {
            this.searchLoading = true;
          }
        }),
        // switchMap scarta le risposte di testi superati
        switchMap(query => query.length < FOLDER_SEARCH_MIN ? of(null) :
          this._zClientHttpSrv.searchHierarchyFolders(query).pipe(
            catchError(() => of('error' as const))
          )),
        takeUntil(this.destroy$)
      )
      .subscribe((response: IFolderSearchResponse | 'error' | null) => {
        this.searchLoading = false;
        if (response === null) {
          return;
        }
        if (response === 'error') {
          this.searchResults = [];
          this.searchError = true;
          return;
        }
        this.searchResults = (response?.results || []).filter(hit => !!hit?.id && Array.isArray(hit.path) && hit.path.length > 0);
        this.searchTruncated = !!response?.truncated;
      });
  }

  /** Testo digitato nel campo di ricerca. */
  onSearchInput(text: string): void {
    this.searchText = text;
    this.revealFailed = false;
    this.search$.next(text || '');
  }

  clearSearch(): void {
    this.onSearchInput('');
  }

  /** Il testo digitato è troppo corto per interrogare il server. */
  searchTooShort(): boolean {
    const length = this.searchText.trim().length;
    return length > 0 && length < FOLDER_SEARCH_MIN;
  }

  /** Percorso leggibile di un risultato, esclusa la cartella stessa. */
  hitPath(hit: IFolderSearchHit): string {
    return hit.path.slice(0, -1).map(step => step.title).join(' › ');
  }

  trackHit(_: number, hit: IFolderSearchHit): string {
    return hit.id;
  }

  /**
   * Sceglie un risultato: chiude la ricerca, apre l'albero lungo il percorso restituito dal
   * server e seleziona la cartella. Se un passo non è presente nell'albero (radici incomplete
   * o permessi cambiati) la cartella resta selezionata e l'albero lo segnala.
   */
  async chooseHit(hit: IFolderSearchHit): Promise<void> {
    const token = ++this.revealToken;
    this.searchText = '';
    this.search$.next('');
    this.searchResults = null;
    this.revealFailed = false;
    const node: IFolderNode = {id: hit.id, entityName: hit.entityName, title: hit.title, sinergiaFolder: true};
    if (!this.multiSelect) {
      this.folderSelected.emit(node);
    } else if (!this.checkedIds.has(hit.id) && !this.checkLimitReached) {
      // dalla ricerca si aggiunge soltanto: un secondo clic sullo stesso risultato non la toglie
      this.folderToggled.emit(node);
    }
    const revealed = await this.revealPath(hit.path.map(step => step.id), token);
    if (token !== this.revealToken) {
      return;
    }
    this.revealFailed = !revealed;
    if (revealed) {
      setTimeout(() => this._elementRef.nativeElement
        .querySelector(`[data-folder-id="${hit.id}"]`)?.scrollIntoView({block: 'nearest'}));
    }
  }

  /** In scelta multipla: la cartella è spuntata. */
  isChecked(entry: IFolderTreeEntry): boolean {
    return this.checkedIds.has(entry.node.id);
  }

  /** In scelta multipla: la casella è bloccata perché il limite è raggiunto. */
  isCheckDisabled(entry: IFolderTreeEntry): boolean {
    return this.checkLimitReached && !this.isChecked(entry);
  }

  /** Spunta o toglie una cartella; nessun effetto oltre il limite. */
  toggleCheck(entry: IFolderTreeEntry): void {
    if (!this.isCheckDisabled(entry)) {
      this.folderToggled.emit(entry.node);
    }
  }

  /**
   * Ripristina la cartella aperta in precedenza (ritorno da un documento): attende le radici,
   * poi apre il percorso e la seleziona come se fosse scelta dalla ricerca.
   */
  async restoreSelection(hit: IFolderSearchHit): Promise<void> {
    await this.rootsSettled;
    await this.chooseHit(hit);
  }

  /** Apre i nodi del percorso uno alla volta, leggendo i figli quando servono. */
  private async revealPath(ids: string[], token: number): Promise<boolean> {
    const group = this.groups.find(candidate => candidate.roots.some(root => root.node.id === ids[0]));
    let entry = group?.roots.find(root => root.node.id === ids[0]);
    if (!group || !entry) {
      return false;
    }
    group.expanded = true;
    for (let index = 1; index < ids.length; index++) {
      if (!entry.loaded) {
        const loaded = await this.fetchChildren(entry);
        if (!loaded || token !== this.revealToken) {
          return false;
        }
      }
      entry.expanded = true;
      entry = entry.children.find(child => child.node.id === ids[index]);
      if (!entry) {
        return false;
      }
    }
    return true;
  }

  /**
   * Seleziona nell'albero una sottocartella diretta di una cartella già caricata
   * (per esempio scelta dall'elenco delle sottocartelle). Restituisce false se non è raggiungibile.
   */
  async revealChild(parentId: string, childId: string): Promise<boolean> {
    const token = ++this.revealToken;
    this.revealFailed = false;
    const parent = this.findEntry(parentId);
    if (!parent) {
      this.revealFailed = true;
      return false;
    }
    if (!parent.loaded) {
      const loaded = await this.fetchChildren(parent);
      if (!loaded || token !== this.revealToken) {
        this.revealFailed = token === this.revealToken;
        return false;
      }
    }
    parent.expanded = true;
    const child = parent.children.find(candidate => candidate.node.id === childId);
    if (!child) {
      this.revealFailed = true;
      return false;
    }
    this.select(child);
    setTimeout(() => this._elementRef.nativeElement
      .querySelector('[aria-current="true"]')?.scrollIntoView({block: 'nearest'}));
    return true;
  }

  /**
   * Aggiorna i conteggi di una cartella già letta dopo un inserimento o una rimozione di un
   * documento. Conteggi ignoti restano ignoti; la cartella non letta non cambia.
   */
  adjustItemCount(folderId: string, delta: number): void {
    const node = this.findEntry(folderId)?.node;
    if (!node) {
      return;
    }
    if (typeof node.childCount === 'number') {
      node.childCount = Math.max(0, node.childCount + delta);
    }
    if (typeof node.itemCount === 'number') {
      node.itemCount = Math.max(0, node.itemCount + delta);
    }
  }

  /**
   * Toglie dall'albero una cartella appena cancellata e aggiorna i conteggi del padre.
   * Restituisce il padre (nodo) se la cartella non era di primo livello, altrimenti null.
   */
  removeFolder(folderId: string): IFolderNode | null {
    for (const group of this.groups) {
      const rootIndex = group.roots.findIndex(root => root.node.id === folderId);
      if (rootIndex >= 0) {
        group.roots.splice(rootIndex, 1);
        if (group.roots.length === 0) {
          this.groups = this.groups.filter(candidate => candidate !== group);
        }
        return null;
      }
    }
    const parent = this.findParentEntry(folderId);
    if (!parent) {
      return null;
    }
    parent.children = parent.children.filter(child => child.node.id !== folderId);
    for (const key of ['childCount', 'folderCount'] as const) {
      if (typeof parent.node[key] === 'number') {
        parent.node[key] = Math.max(0, (parent.node[key] as number) - 1);
      }
    }
    return parent.node;
  }

  private findParentEntry(id: string): IFolderTreeEntry | null {
    const visit = (entries: IFolderTreeEntry[]): IFolderTreeEntry | null => {
      for (const entry of entries) {
        if (entry.children.some(child => child.node.id === id)) {
          return entry;
        }
        const found = visit(entry.children);
        if (found) {
          return found;
        }
      }
      return null;
    };
    for (const group of this.groups) {
      const found = visit(group.roots);
      if (found) {
        return found;
      }
    }
    return null;
  }

  /** Cerca una cartella fra i nodi già letti. */
  private findEntry(id: string): IFolderTreeEntry | null {
    const visit = (entries: IFolderTreeEntry[]): IFolderTreeEntry | null => {
      for (const entry of entries) {
        if (entry.node.id === id) {
          return entry;
        }
        const found = visit(entry.children);
        if (found) {
          return found;
        }
      }
      return null;
    };
    for (const group of this.groups) {
      const found = visit(group.roots);
      if (found) {
        return found;
      }
    }
    return null;
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  /**
   * Legge le radici; un errore svuota l'albero invece di lasciare dati parziali. Con
   * {@code useCache} le radici già lette in sessione appaiono subito e vengono sostituite
   * da quelle del server solo se sono cambiate.
   */
  loadRoots(useCache = false): void {
    const cached = useCache ? this._zClientHttpSrv.getCachedFolderRoots() : null;
    this.loading = !cached;
    this.loadError = false;
    if (cached) {
      this.groups = this.buildGroups(cached);
      this.truncated = !!cached.truncated;
    }
    let settle: () => void;
    this.rootsSettled = new Promise<void>(resolve => settle = resolve);
    forkJoin({
      roots: this._zClientHttpSrv.getHierarchyRootsAll(),
      // Il catalogo generale del Documentale esclude le cartelle: le label plurali
      // vanno lette dal catalogo dedicato, anche quando le radici non sono cambiate.
      catalog: this._zClientHttpSrv.getHierarchyRootEntities().pipe(catchError(() => of(null)))
    })
      .pipe(takeUntil(this.destroy$), finalize(() => {
        this.loading = false;
        settle();
      }))
      .subscribe({
        next: ({roots: response, catalog}) => {
          if (catalog) {
            this.folderCatalog = catalog;
          }
          this.groups = this.buildGroups(response);
          this.truncated = !!response?.truncated;
        },
        error: () => {
          this.groups = [];
          this.truncated = false;
          this.loadError = true;
        }
      });
  }

  /**
   * Rilegge radici e figli delle cartelle aperte senza richiuderle: serve quando i dati possono
   * essere cambiati fuori dalla pagina (per esempio un'entità cartella aggiunta nell'Admin).
   */
  refresh(): void {
    this.loadRoots(true);
    void this.rootsSettled.then(() => this.refreshExpanded(this.groups.flatMap(group => group.roots)));
  }

  private async refreshExpanded(entries: IFolderTreeEntry[]): Promise<void> {
    const open = entries.filter(entry => entry.expanded && entry.loaded && !entry.loading);
    await Promise.all(open.map(async entry => {
      if (await this.fetchChildren(entry)) {
        await this.refreshExpanded(entry.children);
      }
    }));
  }

  /** Apre o chiude una cartella; i figli si leggono alla prima apertura. */
  toggle(entry: IFolderTreeEntry): void {
    entry.expanded = !entry.expanded;
    if (entry.expanded && !entry.loaded && !entry.loading) {
      this.loadChildren(entry);
    }
  }

  toggleGroup(group: IFolderTreeGroup): void {
    group.expanded = !group.expanded;
  }

  /** Seleziona una cartella e la apre, così le sottocartelle diventano visibili. */
  select(entry: IFolderTreeEntry): void {
    this.folderSelected.emit(entry.node);
    if (this.canExpand(entry) && !entry.expanded) {
      this.toggle(entry);
    }
  }

  loadChildren(entry: IFolderTreeEntry): void {
    void this.fetchChildren(entry);
  }

  /** Legge i figli cartella; restituisce false in caso di errore. */
  private fetchChildren(entry: IFolderTreeEntry): Promise<boolean> {
    entry.loading = true;
    entry.loadError = false;
    return firstValueFrom(this._zClientHttpSrv.getHierarchyChildrenWithCounts(entry.node.id)
      .pipe(
        takeUntil(this.destroy$),
        map(response => {
          entry.children = SinergiaFoldersTreeComponent.mergeEntries(entry.children,
            (response?.children || []).filter(child => child?.sinergiaFolder === true));
          entry.truncated = !!response?.truncated;
          entry.loaded = true;
          return true;
        }),
        catchError(() => {
          entry.children = [];
          entry.loadError = true;
          return of(false);
        }),
        finalize(() => entry.loading = false)
      ), {defaultValue: false});
  }

  /** Espandibile se ha sottocartelle o se il loro numero non è noto. */
  canExpand(entry: IFolderTreeEntry): boolean {
    if (entry.loaded) {
      return entry.children.length > 0 || entry.truncated;
    }
    const folders = entry.node.folderCount;
    return folders == null || folders > 0;
  }

  /** Numero dei figli diretti, null se il server non lo conosce. */
  count(entry: IFolderTreeEntry): number | null {
    const value = entry.node.childCount;
    return typeof value === 'number' ? value : null;
  }

  trackEntry(_: number, entry: IFolderTreeEntry): string {
    return entry.node.id;
  }

  trackGroup(_: number, group: IFolderTreeGroup): string {
    return group.entityName;
  }

  private buildGroups(response: IFolderRootsResponse): IFolderTreeGroup[] {
    const truncatedEntities = response?.truncatedEntities || [];
    // le radici già nell'albero conservano lo stato (gruppi chiusi, cartelle aperte)
    const previousGroups = new Map((this.groups || []).map(group => [group.entityName, group]));
    const rootsByEntity = new Map<string, IFolderNode[]>();
    const byEntity = new Map<string, IFolderTreeGroup>();
    for (const root of response?.roots || []) {
      if (!root?.id || root.sinergiaFolder !== true) {
        continue;
      }
      let group = byEntity.get(root.entityName);
      if (!group) {
        group = {
          entityName: root.entityName,
          label: this.entityLabel(root.entityName),
          expanded: previousGroups.get(root.entityName)?.expanded ?? true,
          truncated: truncatedEntities.includes(root.entityName),
          roots: []
        };
        byEntity.set(root.entityName, group);
        rootsByEntity.set(root.entityName, []);
      }
      rootsByEntity.get(root.entityName).push(root);
    }
    for (const [entityName, group] of byEntity) {
      group.roots = SinergiaFoldersTreeComponent.mergeEntries(previousGroups.get(entityName)?.roots,
        rootsByEntity.get(entityName));
    }
    // un'entità troncata senza radici lette va comunque segnalata
    for (const entityName of truncatedEntities) {
      if (!byEntity.has(entityName)) {
        byEntity.set(entityName, {
          entityName, label: this.entityLabel(entityName), expanded: true, truncated: true, roots: []
        });
      }
    }
    return [...byEntity.values()].sort((a, b) => a.label.localeCompare(b.label, 'it'));
  }

  /** Etichetta del catalogo Client per l'entità, con il nome tecnico come ultima scelta. */
  private entityLabel(entityName: string): string {
    const entities = [...this.folderCatalog,
      ...((this._zStoreSrv.getClientInitConfig('entities') || []) as IEntity[])];
    const entity = entities.find(candidate => candidate.key === entityName);
    // Nel catalogo labelMultilingual è già il plurale, non la label singolare del form.
    const labels = entity?.labelMultilingual;
    const language = this._zLocaleSrv.getCurrentLanguage();
    return (language === 'en' ? labels?.en : labels?.it) || labels?.it || labels?.en || entityName;
  }

  /**
   * Voci per i nodi riletti: chi era già nell'albero conserva apertura e figli letti (con i
   * dati del nodo aggiornati), così una rilettura non richiude le cartelle aperte.
   */
  private static mergeEntries(previous: IFolderTreeEntry[] | null | undefined, nodes: IFolderNode[]): IFolderTreeEntry[] {
    const byId = new Map((previous || []).map(entry => [entry.node.id, entry]));
    return nodes.map(node => {
      const kept = byId.get(node.id);
      if (!kept) {
        return SinergiaFoldersTreeComponent.toEntry(node);
      }
      kept.node = node;
      return kept;
    });
  }

  private static toEntry(node: IFolderNode): IFolderTreeEntry {
    return {node, expanded: false, loading: false, loaded: false, loadError: false, truncated: false, children: []};
  }
}
