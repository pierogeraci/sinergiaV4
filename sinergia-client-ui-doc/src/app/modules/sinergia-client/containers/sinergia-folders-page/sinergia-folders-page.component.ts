import {AfterViewInit, Component, ElementRef, HostListener, OnDestroy, OnInit, QueryList, ViewChild, ViewChildren} from '@angular/core';
import {MatDialog} from '@angular/material/dialog';
import {TranslateService} from '@ngx-translate/core';
import {forkJoin, Observable, of, Subject} from 'rxjs';
import {catchError, finalize, map, mergeMap, shareReplay, switchMap, takeUntil, takeWhile, tap, toArray} from 'rxjs/operators';

// services
import {SinergiaClientHttpService} from '../../services';
import {SinergiaBreadcrumbService} from '../../services/sinergia-breadcrumb.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaService} from '../../../../services/sinergia.service';
import {SinergiaSdkService} from '../../../sinergia-common/services/sinergia-sdk.service';
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {FAIL_ERROR_EXECUTE_ACTIONS} from '../../../sinergia-common/config/config';
import {SinergiaWidgetEntityHttpService} from '../../components/sinergia-widget-entity/services/sinergia-widget-entity-http.service';
import {SinergiaWidgetEntityService} from '../../components/sinergia-widget-entity/services/sinergia-widget-entity.service';

// const
import {ITEM_PATH} from '../../../../config/config';

// components
import {SinergiaFoldersTreeComponent} from './components/sinergia-folders-tree/sinergia-folders-tree.component';
import {
  IFolderInsertDialogData,
  IFolderInsertDialogResult,
  SinergiaFolderInsertDialogComponent
} from './components/sinergia-folder-insert-dialog/sinergia-folder-insert-dialog.component';
import {
  IFolderRemoveDialogData,
  SinergiaFolderRemoveDialogComponent
} from './components/sinergia-folder-remove-dialog/sinergia-folder-remove-dialog.component';
import {
  IFolderDeleteDialogData,
  SinergiaFolderDeleteDialogComponent
} from './components/sinergia-folder-delete-dialog/sinergia-folder-delete-dialog.component';

// models
import {IEntity, IItem, IItemAction} from '../../../../models';
import {ISavedFoldersPage} from '../../../../models';
import {
  folderPlacementOf,
  IFolderEntityConfig,
  IFolderItem,
  IFolderCommonActionRequest,
  IFolderContentItem,
  IFolderNode,
  IFolderPathNode,
  IFolderTypeTable,
  TITLE_ONLY_TABLE
} from './sinergia-folders.models';
import {
  buildEntityTableConfig,
  moveLinkColumnFirst,
  visibleTableColumns
} from '../../components/sinergia-table-cell/sinergia-table-columns';

/** Righe lette per pagina e pagine massime per i campi del contenuto di una cartella. */
const CONTENT_PAGE_SIZE = 100;
const CONTENT_MAX_PAGES = 5;
const CONTENT_PARALLEL_PAGES = 2;


/** Tipo di cartella che il profilo può creare alla radice. */
export interface IFolderCreateOption {
  entityName: string;
  label: string;
}

/** Tipo creabile dentro la cartella selezionata, come restituito dal server. */
export interface IFolderChildCreateOption {
  entityName: string;
  labelIT: string;
  labelEN: string;
  sinergiaFolder: boolean;
}

export type FolderTab = 'detail' | 'documents' | 'history';

export interface IFolderTabDef {
  id: FolderTab;
  label: string;
}

interface IFolderContentSnapshot {
  rows: Record<string, Record<string, unknown>>;
  actions: Record<string, IItemAction[]>;
  items: Record<string, IFolderContentItem>;
}

/**
 * Pagina Cartelle: albero a sinistra e scheda della cartella selezionata a destra
 * (intestazione e tab Dettaglio, Documenti e collegamenti, Storia).
 * La scheda scelta resta la stessa quando si cambia cartella.
 */
@Component({
  selector: 'sinergia-folders-page',
  templateUrl: './sinergia-folders-page.component.html',
  styleUrls: ['./sinergia-folders-page.component.scss']
})
export class SinergiaFoldersPageComponent implements OnInit, AfterViewInit, OnDestroy {

  readonly tabs: IFolderTabDef[] = [
    {id: 'detail', label: 'sinergia-client.folders.tab.detail'},
    {id: 'documents', label: 'sinergia-client.folders.tab.documents'},
    {id: 'history', label: 'sinergia-client.folders.tab.history'}
  ];

  selected: IFolderNode | null = null;
  activeTab: FolderTab = 'documents';

  /** Percorso dalla radice alla cartella selezionata; null finché non è letto o se non è disponibile. */
  path: IFolderPathNode[] | null = null;
  pathLoading = false;
  pathError = false;

  /** Dati e permessi della cartella selezionata. */
  item: IFolderItem | null = null;
  itemLoading = false;
  itemError = false;
  /** Configurazione dell'entità della cartella; null se non disponibile. */
  entityConfig: IFolderEntityConfig | null = null;

  /** Figli diretti della cartella selezionata; null finché non sono letti. */
  children: IFolderNode[] | null = null;
  childrenLoading = false;
  childrenError = false;
  childrenTruncated = false;
  /** Etichette dei tipi dei documenti contenuti. */
  typeLabels: Record<string, string> = {};
  /** Colonne di ciascun tipo di documento contenuto, come nella lista risultati. */
  typeTables: Record<string, IFolderTypeTable> = {};
  /** Campi dei documenti contenuti per id; null se non è stato possibile leggerli. */
  contentRows: Record<string, Record<string, unknown>> | null = null;
  /** Risposte complete: gerarchia e permessi non appartengono ai campi data. */
  contentItems: Record<string, IFolderContentItem> | null = null;
  /** Azioni autorizzate dal server per documento. */
  contentActions: Record<string, IItemAction[]> | null = null;
  /** Blocca selezione e menu durante un'azione multipla. */
  bulkActionRunning = false;
  /** Conteggio storia: null quando non è ancora noto o il server ha dato errore. */
  historyCount: number | null = null;

  /** Tipi di cartella creabili alla radice; vuoto finché le configurazioni non sono lette. */
  createOptions: IFolderCreateOption[] = [];
  /** Vero quando il catalogo non contiene nessuna entità cartella visibile nel Client. */
  noFolderEntities = false;
  createMenuOpen = false;

  /** Tipi creabili nella cartella selezionata; null finché non sono letti o dopo un errore. */
  childOptions: IFolderChildCreateOption[] | null = null;
  childOptionsLoading = false;
  childOptionsError = false;
  /** Menu aperto fra quelli di sottocartella e documento. */
  childMenu: 'folder' | 'document' | null = null;
  private childOptions$ = new Subject<IFolderNode>();

  /** La cartella aperta in precedenza non è più disponibile. */
  restoreFailed = false;

  @ViewChild(SinergiaFoldersTreeComponent) private tree: SinergiaFoldersTreeComponent;

  private children$ = new Subject<IFolderNode>();

  /** Configurazioni già lette, per non rileggerle a ogni selezione. */
  private configCache = new Map<string, Observable<IFolderEntityConfig | null>>();

  @ViewChildren('tabButton') private tabButtons: QueryList<ElementRef<HTMLButtonElement>>;

  private select$ = new Subject<IFolderNode>();
  private destroy$ = new Subject<void>();

  constructor(private _zClientHttpSrv: SinergiaClientHttpService,
              private _zStoreSrv: SinergiaStoreService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _sinergiaSrv: SinergiaService,
              private _dialog: MatDialog,
              private _zSdkSrv: SinergiaSdkService,
              private _zWidgetEntityHttpSrv: SinergiaWidgetEntityHttpService,
              private _zWidgetEntitySrv: SinergiaWidgetEntityService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _translate: TranslateService,
              private _zBreadcrumbSrv: SinergiaBreadcrumbService) {
  }

  ngOnInit(): void {
    this._zBreadcrumbSrv.setFolderPath(null);
    // all'ingresso nella pagina si riparte da dati freschi: creazioni e modifiche fatte altrove
    // le radici già lette restano: l'albero le mostra subito e le rilegge in background
    this._zClientHttpSrv.invalidateFolderChildren(true);
    this.loadCreateOptions();
    // switchMap: le opzioni di una cartella non più selezionata vengono scartate
    this.childOptions$
      .pipe(
        tap(() => {
          this.childOptions = null;
          this.childOptionsError = false;
          this.childOptionsLoading = true;
          this.childMenu = null;
        }),
        switchMap(node => this._zClientHttpSrv.getHierarchyCreationOptions(node.id).pipe(
          catchError(() => of('error' as const))
        )),
        takeUntil(this.destroy$)
      )
      .subscribe(options => {
        this.childOptionsLoading = false;
        if (options === 'error' || !Array.isArray(options)) {
          this.childOptionsError = true;
          return;
        }
        this.childOptions = (options as IFolderChildCreateOption[]).filter(option => !!option?.entityName);
      });
    this.children$
      .pipe(
        tap(() => {
          this.children = null;
          this.childrenError = false;
          this.childrenTruncated = false;
          this.childrenLoading = true;
          this.contentRows = null;
          this.contentItems = null;
          this.contentActions = null;
        }),
        switchMap(node => this._zClientHttpSrv.getHierarchyChildrenWithCounts(node.id).pipe(
          switchMap(response => {
            const children = response?.children || [];
            return forkJoin({
              labels: this.loadTypeLabels(children),
              tables: this.loadTypeTables(children),
              // un errore nei campi non nasconde l'elenco: la scheda lo segnala a parte
              rows: this.loadContentRows(node, children).pipe(catchError(() => of(null)))
            }).pipe(map(({labels, tables, rows}) => ({response, children, labels, tables, rows})));
          }),
          catchError(() => of(null))
        )),
        takeUntil(this.destroy$)
      )
      .subscribe(result => {
        this.childrenLoading = false;
        if (!result) {
          this.childrenError = true;
          return;
        }
        this.typeLabels = result.labels;
        this.typeTables = result.tables;
        this.contentRows = result.rows?.rows ?? null;
        this.contentItems = result.rows?.items ?? null;
        this.contentActions = result.rows?.actions ?? null;
        this.children = result.children;
        this.childrenTruncated = !!result.response?.truncated;
      });

    // switchMap: la risposta di una cartella non più selezionata viene scartata
    this.select$
      .pipe(
        tap(() => {
          this.path = null;
          this.pathError = false;
          this.pathLoading = true;
        }),
        switchMap(node => this._zClientHttpSrv.getHierarchyBreadcrumb(node.id).pipe(
          catchError(() => of('error' as const))
        )),
        takeUntil(this.destroy$)
      )
      .subscribe(response => {
        this.pathLoading = false;
        if (response === 'error' || !Array.isArray(response) || response.length === 0) {
          this.pathError = true;
          this._zBreadcrumbSrv.setFolderPath(null);
          return;
        }
        this.path = response as IFolderPathNode[];
        this._zBreadcrumbSrv.setFolderPath(this.path);
      });

    // clic su una cartella del percorso in alto: si riseleziona nell'albero senza ricaricare la pagina
    this._zBreadcrumbSrv.folderSelectRequest$
      .pipe(takeUntil(this.destroy$))
      .subscribe(path => {
        const target = path[path.length - 1];
        if (target && target.id !== this.selected?.id) {
          void this.tree?.restoreSelection({
            id: target.id, entityName: target.entityName, title: target.title, sinergiaFolder: true, path
          });
        }
      });

    this.select$
      .pipe(
        tap(() => {
          this.item = null;
          this.entityConfig = null;
          this.itemError = false;
          this.itemLoading = true;
        }),
        switchMap(node => forkJoin({
          item: this._zClientHttpSrv.getFolderItem(node.id, node.entityName).pipe(
            catchError(() => of(null))
          ),
          config: this.loadEntityConfig(node.entityName)
        })),
        takeUntil(this.destroy$)
      )
      .subscribe(({item, config}) => {
        this.itemLoading = false;
        this.item = item;
        this.itemError = !item;
        this.entityConfig = config;
      });
  }

  /** Al ritorno da un documento si riapre la cartella che era selezionata, con la stessa scheda. */
  ngAfterViewInit(): void {
    const saved = this._zStoreSrv.getCurrentStateProperty('foldersPage') as ISavedFoldersPage | null;
    if (!saved?.folderId || !this.tree) {
      return;
    }
    this.activeTab = this.tabs.some(tab => tab.id === saved.tab) ? saved.tab : this.activeTab;
    this._zClientHttpSrv.getHierarchyBreadcrumb(saved.folderId).pipe(
      catchError(() => of('error' as const)),
      takeUntil(this.destroy$)
    ).subscribe(path => {
      if (path === 'error' || !Array.isArray(path) || path.length === 0 ||
        path[path.length - 1]?.id !== saved.folderId) {
        // cartella cancellata, spostata fuori portata o non più visibile: nessuna selezione inventata
        this.restoreFailed = true;
        this._zStoreSrv.setCurrentStateProperty('foldersPage', null);
        return;
      }
      void this.tree.restoreSelection({
        id: saved.folderId,
        entityName: saved.entityName,
        title: saved.title,
        sinergiaFolder: true,
        path: path as IFolderPathNode[]
      });
    });
  }

  private saveSelection(): void {
    if (this.selected) {
      this._zStoreSrv.setCurrentStateProperty('foldersPage', {
        folderId: this.selected.id,
        entityName: this.selected.entityName,
        title: this.selected.title,
        tab: this.activeTab
      });
    }
  }

  /**
   * Entità cartella visibili nel Client con creazione abilitata dalla configurazione.
   * Il catalogo iniziale delle liste esclude le cartelle, quindi si legge quello dedicato: così
   * l'azione c'è anche quando non esiste ancora nessuna cartella. Se il catalogo o la
   * configurazione di un'entità non sono leggibili, quell'entità resta fuori: nessuna creazione
   * non verificata, e senza opzioni l'azione non compare.
   */
  private loadCreateOptions(): void {
    this._zClientHttpSrv.getHierarchyRootEntities().pipe(
      tap(catalog => this.noFolderEntities = !(catalog || []).some(entity => !!entity?.key)),
      catchError(() => of([] as IEntity[])),
      switchMap(catalog => {
        const entities = (catalog || []).filter(entity => !!entity?.key);
        if (entities.length === 0) {
          return of([]);
        }
        return this.loadEntityConfigs(entities.map(entity => entity.key)).pipe(
          map(configs => entities.map(entity => ({entity, config: configs[entity.key] ?? null})))
        );
      }),
      takeUntil(this.destroy$)
    ).subscribe(rows => {
      this.createOptions = rows
        .filter(({config}) => config?.creatable === '1')
        .map(({entity, config}) => ({
          entityName: entity.key,
          label: this.pickLabel(config?.labelMultilingual) || this.pickLabel(entity.labelMultilingual) || entity.key
        }))
        .sort((a, b) => a.label.localeCompare(b.label, 'it'));
    });
  }

  /** Un solo tipo: si apre subito il modulo; più tipi: si sceglie dal menu. */
  onNewFolder(): void {
    if (this.createOptions.length === 1) {
      this.createRootFolder(this.createOptions[0]);
    } else if (this.createOptions.length > 1) {
      this.createMenuOpen = !this.createMenuOpen;
    }
  }

  closeCreateMenu(): void {
    this.createMenuOpen = false;
  }

  /** Apre il modulo di una nuova cartella senza padre, con lo stesso flusso della creazione dalle liste. */
  createRootFolder(option: IFolderCreateOption): void {
    this.createMenuOpen = false;
    this._zStoreSrv.bufferCurrentState();
    this._zStoreSrv.setItemState('id', 'create_new');
    this._zStoreSrv.setItemState('entityName', option.entityName);
    // senza padre: si azzera anche un'eventuale cartella rimasta da una creazione precedente
    this._zStoreSrv.setItemStateParentItem('sinergiaParentId', null);
    this._sinergiaSrv.executeNavigate(ITEM_PATH);
  }

  /** Tipi creabili nella cartella selezionata, per sottocartelle o documenti. */
  optionsOf(kind: 'folder' | 'document'): IFolderChildCreateOption[] {
    return (this.childOptions || []).filter(option => (option.sinergiaFolder === true) === (kind === 'folder'));
  }

  optionLabel(option: IFolderChildCreateOption): string {
    const english = this._zLocaleSrv.getCurrentLanguage() === 'en';
    return (english ? option.labelEN : option.labelIT) || option.labelIT || option.labelEN || option.entityName;
  }

  /** Un solo tipo: si apre subito il modulo; più tipi: si sceglie dal menu. */
  onCreateChild(kind: 'folder' | 'document'): void {
    const options = this.optionsOf(kind);
    if (options.length === 1) {
      this.createChild(options[0]);
    } else if (options.length > 1) {
      this.childMenu = this.childMenu === kind ? null : kind;
    }
  }

  /**
   * Apre il modulo di nuovo elemento con la cartella selezionata come padre proposto.
   * Il server ricontrolla contenuto e permessi al salvataggio.
   */
  createChild(option: IFolderChildCreateOption): void {
    if (!this.selected) {
      return;
    }
    this.childMenu = null;
    this._zStoreSrv.bufferCurrentState();
    this._zStoreSrv.setItemState('id', 'create_new');
    this._zStoreSrv.setItemState('entityName', option.entityName);
    this._zStoreSrv.setItemStateParentItem('sinergiaParentId', this.selected.id);
    this._sinergiaSrv.executeNavigate(ITEM_PATH);
  }

  /** Tipi che il profilo può togliere dalla cartella selezionata; null finché la cartella non è letta. */
  removableTypes(): string[] | null {
    const removable = this.item?.permissions?.removable;
    return Array.isArray(removable) ? removable : null;
  }

  /** Inserisce un documento esistente: nella finestra si sceglie se collegarlo qui o spostarlo qui. */
  openInsert(): void {
    const folder = this.selected;
    const types = this.optionsOf('document');
    if (!folder || types.length === 0) {
      return;
    }
    const data: IFolderInsertDialogData = {
      folder,
      typeLabels: Object.fromEntries(types.map(option => [option.entityName, this.optionLabel(option)]))
    };
    this._dialog.open<SinergiaFolderInsertDialogComponent, IFolderInsertDialogData, IFolderInsertDialogResult>(
      SinergiaFolderInsertDialogComponent, {data, disableClose: true, autoFocus: 'first-tabbable', maxWidth: '92vw'})
      .afterClosed()
      .pipe(takeUntil(this.destroy$))
      .subscribe(result => {
        if (!result) {
          return;
        }
        // Collegando, il documento resta anche nella cartella in cui era: lì il conteggio non cambia.
        if (result.mode === 'move' && result.previousParentId) {
          this.tree?.adjustItemCount(result.previousParentId, -1);
        }
        this.afterContentChange(folder, +1);
      });
  }

  /** Toglie il documento dalla cartella, dopo conferma: non viene cancellato. Se qui è solo collegato, si toglie il collegamento. */
  removeFromFolder(item: IFolderNode): void {
    const folder = this.selected;
    if (!folder) {
      return;
    }
    const data: IFolderRemoveDialogData = {
      folder,
      item,
      typeLabel: this.typeLabels[item.entityName] || item.entityName,
      placement: folderPlacementOf(this.contentItems?.[item.id], folder.id)
    };
    this._dialog.open<SinergiaFolderRemoveDialogComponent, IFolderRemoveDialogData, boolean>(
      SinergiaFolderRemoveDialogComponent, {data, disableClose: true, maxWidth: '92vw'})
      .afterClosed()
      .pipe(takeUntil(this.destroy$))
      .subscribe(done => {
        if (done) {
          this.afterContentChange(folder, -1);
        }
      });
  }

  /**
   * «Cancella cartella» solo se la cartella è letta come vuota o con soli documenti collegati (elenco completo, senza errori)
   * e il profilo ha un'azione Elimina; il server ricontrolla vuoto e permessi.
   */
  canDeleteFolder(): boolean {
    const hasDelete = !!this.item?.actions?.some(action => String(action?.actionType).toUpperCase() === 'ELIMINA');
    return hasDelete && !!this.children && !this.hasPrimaryContent(this.children)
      && !this.childrenLoading && !this.childrenError && !this.childrenTruncated;
  }

  /**
   * Vero se almeno un figlio ha questa cartella come padre principale o se non si sa. Chi è solo
   * collegato non blocca la cancellazione (i collegamenti si tolgono da soli); il server ricontrolla.
   */
  private hasPrimaryContent(children: IFolderNode[]): boolean {
    const folderId = this.selected?.id;
    return children.some(child => {
      const parent = (this.contentItems?.[child.id] as any)?.sinergiaParentId;
      return child.sinergiaFolder === true || !folderId || typeof parent !== 'string' || parent === folderId;
    });
  }

  deleteFolder(): void {
    const folder = this.selected;
    if (!folder || !this.canDeleteFolder()) {
      return;
    }
    const data: IFolderDeleteDialogData = {folder, pathText: this.path && this.path.length > 1 ? this.pathText() : ''};
    this._dialog.open<SinergiaFolderDeleteDialogComponent, IFolderDeleteDialogData, boolean>(
      SinergiaFolderDeleteDialogComponent, {data, disableClose: true, maxWidth: '92vw'})
      .afterClosed()
      .pipe(takeUntil(this.destroy$))
      .subscribe(done => {
        if (!done) {
          return;
        }
        const parent = this.tree?.removeFolder(folder.id) ?? null;
        this._zStoreSrv.setCurrentStateProperty('foldersPage', null);
        if (parent) {
          this.onFolderSelected(parent);
        } else {
          this.selected = null;
          this.path = null;
          this._zBreadcrumbSrv.setFolderPath(null);
          this.item = null;
          this.children = null;
        }
        this.deletedTitle = folder.title;
      });
  }

  /** Titolo dell'ultima cartella cancellata, per il messaggio di conferma. */
  deletedTitle: string | null = null;

  /** Conteggi aggiornati e contenuto riletto, se la cartella è ancora quella selezionata. */
  private afterContentChange(folder: IFolderNode, delta: number): void {
    this.tree?.adjustItemCount(folder.id, delta);
    this._zClientHttpSrv.invalidateFolderChildren();
    if (this.selected?.id === folder.id) {
      this.historyCount = null;
      this.children$.next(this.selected);
    }
  }

  /** Esegue un'azione comune sulle righe selezionate, come nella lista Home. */
  async runFolderCommonAction(request: IFolderCommonActionRequest): Promise<void> {
    const folder = this.selected;
    if (!folder || this.bulkActionRunning || !request?.action?.name || !request?.items?.length) {
      return;
    }
    const ids = request.items
      .map(item => item.data?.jcrUUID || item.data?.itemId)
      .filter((id): id is string => typeof id === 'string' && !!id);
    if (ids.length !== request.items.length) {
      return;
    }

    if (!this._zWidgetEntitySrv.executeActionValidity(request.items as unknown as IItem[], request.action)) {
      const label = request.action.labelMultilingual;
      this._zUtilitiesSrv.viewSnackBar('error', {
        it: FAIL_ERROR_EXECUTE_ACTIONS.it.replace('{action}', label?.it || request.action.name),
        en: FAIL_ERROR_EXECUTE_ACTIONS.en.replace('{action}', label?.en || request.action.name)
      });
      return;
    }

    const type = String(request.action?.actionType || '').trim().toUpperCase();
    const configuredConfirmation = request.action?.confirmationMessage?.trim();
    const deleteMessage = this._translate.instant('sinergia-client.folders.contents.delete-selected-confirm', {count: ids.length});
    const confirmation = type === 'ELIMINA'
      ? {
          it: `${configuredConfirmation ? configuredConfirmation + '\n\n' : ''}${deleteMessage}`,
          en: `${configuredConfirmation ? configuredConfirmation + '\n\n' : ''}${deleteMessage}`
        }
      : configuredConfirmation
        ? {it: configuredConfirmation, en: configuredConfirmation}
        : null;
    if (confirmation && !await this._zSdkSrv.openConfirmDialog(
      'sinergia-client.widget-item.title-confirm',
      confirmation,
      type === 'ELIMINA' ? 'zs-bg-red' : 'zs-bg-darkblue'
    )) {
      return;
    }

    this.bulkActionRunning = true;
    // Il server legge gli item dalla collection dell'entità (`<entità>Instances`):
    // il servizio la ricava dall'entità di ogni record, mai dal solo nome passato qui.
    const targets = request.items.map((item, index) => ({
      id: ids[index],
      entityName: item.data?.entityJcrName || item.data?.entityName || request.entityName
    }));
    this._zWidgetEntityHttpSrv.runMultiAction(request.action.name, targets)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => this.bulkActionRunning = false)
      )
      .subscribe({
        next: result => this.afterContentChange(
          folder,
          type === 'ELIMINA' ? -Number(result?.succeededCount ?? 0) : 0
        ),
        // The HTTP service reports the localized error; keep the selection for retry.
        error: () => undefined
      });
  }

  retryChildOptions(): void {
    if (this.selected) {
      this.childOptions$.next(this.selected);
    }
  }

  /**
   * Configurazioni di più entità con una sola richiesta per quelle non ancora lette; la cache
   * vive quanto la pagina, quindi a ogni ingresso le modifiche fatte nell'Admin si rileggono.
   * Se la richiesta in blocco fallisce (per esempio un'entità non più leggibile), si ripiega
   * sulle letture singole: un'entità in errore non deve togliere la configurazione alle altre.
   */
  private loadEntityConfigs(entityNames: string[]): Observable<Record<string, IFolderEntityConfig | null>> {
    const names = [...new Set(entityNames.filter(name => !!name))];
    if (names.length === 0) {
      return of({});
    }
    const missing = names.filter(name => !this.configCache.has(name));
    if (missing.length > 1) {
      const batch = this._zClientHttpSrv.getEntities(missing.join(',')).pipe(
        map((configs: IFolderEntityConfig[]) => configs || []),
        shareReplay(1)
      );
      missing.forEach(name => {
        const single = batch.pipe(
          map(configs => configs.find(config => config?.name === name) || null),
          catchError(() => {
            this.configCache.delete(name);
            return this.loadEntityConfig(name);
          }),
          shareReplay(1)
        );
        this.configCache.set(name, single);
      });
    }
    return forkJoin(names.map(name => this.loadEntityConfig(name))).pipe(
      map(configs => Object.fromEntries(names.map((name, index) => [name, configs[index]])))
    );
  }

  /** Configurazione dell'entità; un errore non resta in cache, così si riprova alla selezione successiva. */
  private loadEntityConfig(entityName: string): Observable<IFolderEntityConfig | null> {
    let cached = this.configCache.get(entityName);
    if (!cached) {
      cached = this._zClientHttpSrv.getEntities(entityName).pipe(
        map((configs: IFolderEntityConfig[]) => (configs || []).find(config => config?.name === entityName) || null),
        catchError(() => {
          this.configCache.delete(entityName);
          return of(null);
        }),
        shareReplay(1)
      );
      this.configCache.set(entityName, cached);
    }
    return cached;
  }

  /** Valore di una proprietà di creazione/modifica della cartella letta. */
  audit(name: string): unknown {
    return this.item?.data?.[name] ?? null;
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  /** Pausa minima fuori dalla pagina perché il ritorno rilegga i dati. */
  private static readonly EXTERNAL_REFRESH_MIN_AWAY_MS = 2_000;
  /** Intervallo minimo fra due riletture al ritorno. */
  private static readonly EXTERNAL_REFRESH_MIN_INTERVAL_MS = 5_000;
  private leftAt: number | null = null;
  private lastExternalRefresh = 0;

  @HostListener('window:blur')
  onWindowBlur(): void {
    this.leftAt ??= Date.now();
  }

  @HostListener('document:visibilitychange')
  onVisibilityChange(): void {
    if (document.visibilityState === 'hidden') {
      this.onWindowBlur();
    } else {
      this.onReturn();
    }
  }

  @HostListener('window:focus')
  onReturn(): void {
    const leftAt = this.leftAt;
    this.leftAt = null;
    const now = Date.now();
    if (leftAt == null || now - leftAt < SinergiaFoldersPageComponent.EXTERNAL_REFRESH_MIN_AWAY_MS
      || now - this.lastExternalRefresh < SinergiaFoldersPageComponent.EXTERNAL_REFRESH_MIN_INTERVAL_MS) {
      return;
    }
    this.lastExternalRefresh = now;
    this.refreshAfterExternalChange();
  }

  /**
   * Al ritorno sulla pagina da un'altra scheda o finestra (per esempio l'Admin, dove si può
   * aggiungere o modificare un'entità cartella) si rileggono configurazioni, azioni di
   * creazione, albero e contenuto della cartella selezionata, senza perdere apertura e selezione.
   */
  private refreshAfterExternalChange(): void {
    this._zClientHttpSrv.invalidateFolderChildren(true);
    this.configCache.clear();
    this.loadCreateOptions();
    this.tree?.refresh();
    if (this.selected) {
      this.childOptions$.next(this.selected);
      this.children$.next(this.selected);
    }
  }

  onFolderSelected(node: IFolderNode): void {
    this.selected = node;
    this.restoreFailed = false;
    this.deletedTitle = null;
    this.saveSelection();
    this.historyCount = null;
    this.childOptions$.next(node);
    this.select$.next(node);
    this.children$.next(node);
  }

  /** Conteggio esatto dei figli diretti, non dei soli documenti. */
  directChildrenCount(): number | null {
    if (typeof this.selected?.childCount === 'number') {
      return this.selected.childCount;
    }
    if (this.children && !this.childrenLoading && !this.childrenError && !this.childrenTruncated) {
      return this.children.length;
    }
    return null;
  }

  reloadChildren(): void {
    this._zClientHttpSrv.invalidateFolderChildren();
    if (this.selected) {
      this.children$.next(this.selected);
    }
  }

  /** Sottocartella scelta dall'elenco: la si seleziona anche nell'albero. */
  async openSubfolder(child: IFolderNode): Promise<void> {
    const parentId = this.selected?.id;
    const revealed = parentId && this.tree ? await this.tree.revealChild(parentId, child.id) : false;
    if (!revealed) {
      this.onFolderSelected(child);
    }
  }

  /** Apre la scheda del documento, come dalle altre liste del Client. */
  openItem(item: IFolderNode): void {
    this._zStoreSrv.bufferCurrentState();
    this._zStoreSrv.setItemState('id', item.id);
    this._zStoreSrv.setItemState('entityName', item.entityName);
    this._sinergiaSrv.executeNavigate(ITEM_PATH);
  }

  /** Etichette dei tipi dei documenti: catalogo Client, poi configurazione dell'entità, poi nome tecnico. */
  private loadTypeLabels(children: IFolderNode[]): Observable<Record<string, string>> {
    const names = [...new Set(children.filter(child => child?.sinergiaFolder !== true).map(child => child.entityName))];
    if (names.length === 0) {
      return of({});
    }
    const fromCatalog = Object.fromEntries(names.map(name => [name, this.catalogLabel(name)]));
    return this.loadEntityConfigs(names.filter(name => !fromCatalog[name])).pipe(
      map(configs => Object.fromEntries(names.map(name =>
        [name, fromCatalog[name] || this.pickLabel(configs[name]?.labelMultilingual) || name])))
    );
  }

  /**
   * Colonne di ciascun tipo di documento: le colonne visibili configurate sull'entità, con le
   * regole della lista risultati. Senza colonne visibili, o se la configurazione non è
   * leggibile, si mostra solo il titolo.
   */
  private loadTypeTables(children: IFolderNode[]): Observable<Record<string, IFolderTypeTable>> {
    const names = [...new Set(children.filter(child => child?.sinergiaFolder !== true).map(child => child.entityName))];
    if (names.length === 0) {
      return of({});
    }
    return this.loadEntityConfigs(names).pipe(map(configs => Object.fromEntries(names.map(name => {
      const tableConfig = buildEntityTableConfig(configs[name]?.entityComponentList as any);
      const columns = moveLinkColumnFirst(visibleTableColumns(tableConfig), tableConfig);
      return [name, columns.length ? {tableConfig, columns} : TITLE_ONLY_TABLE];
    }))));
  }

  /**
   * Campi dei documenti contenuti, letti con la ricerca della lista risultati filtrata sulla
   * cartella. Le pagine si leggono finché non sono stati trovati tutti i documenti
   * dell'elenco, entro un massimo di pagine.
   */
  private loadContentRows(folder: IFolderNode, children: IFolderNode[]): Observable<IFolderContentSnapshot> {
    const wanted = new Set(children.filter(child => child?.sinergiaFolder !== true && !!child.id).map(child => child.id));
    const rows: Record<string, Record<string, unknown>> = {};
    const actions: Record<string, IItemAction[]> = {};
    const fullItems: Record<string, IFolderContentItem> = {};
    if (wanted.size === 0) {
      return of({rows, actions, items: fullItems});
    }
    const collect = (items: IFolderContentItem[]): void => {
      for (const item of items) {
        const id = (item?.data?.itemId || item?.data?.jcrUUID) as string | undefined;
        if (id && wanted.has(id)) {
          rows[id] = item.data;
          fullItems[id] = item;
          actions[id] = Array.isArray(item.actions) ? item.actions : [];
          wanted.delete(id);
        }
      }
    };
    const page = (pageNumber: number): Observable<IFolderContentItem[]> =>
      this._zClientHttpSrv.searchFolderContent(folder.id, folder.entityName, pageNumber, CONTENT_PAGE_SIZE);
    // La prima pagina basta quasi sempre; solo se mancano documenti le altre si leggono in
    // parallelo (tetto CONTENT_PARALLEL_PAGES). Un errore in una pagina fallisce l'insieme.
    return page(0).pipe(
      tap(collect),
      switchMap(first => {
        if (wanted.size === 0 || first.length < CONTENT_PAGE_SIZE) {
          return of({rows, actions, items: fullItems});
        }
        const rest = Array.from({length: CONTENT_MAX_PAGES - 1}, (_, i) => i + 1);
        return of(...rest).pipe(
          mergeMap(n => page(n).pipe(tap(collect)), CONTENT_PARALLEL_PAGES),
          // appena i documenti attesi sono tutti trovati, le pagine ancora in corso si annullano
          takeWhile(() => wanted.size > 0, true),
          toArray(),
          map(() => ({rows, actions, items: fullItems}))
        );
      })
    );
  }

  private catalogLabel(name: string): string {
    const entities = (this._zStoreSrv.getClientInitConfig('entities') || []) as IEntity[];
    return this.pickLabel(entities.find(entity => entity.key === name)?.labelMultilingual);
  }

  private pickLabel(labels: {it?: string; en?: string} | null | undefined): string {
    const language = this._zLocaleSrv.getCurrentLanguage();
    return (language === 'en' ? labels?.en : labels?.it) || labels?.it || labels?.en || '';
  }

  /** Cartella radice (primo livello) o sottocartella; ignoto finché il percorso non è letto. */
  isRoot(): boolean | null {
    return this.path ? this.path.length === 1 : null;
  }

  /** Percorso leggibile, titoli separati da ›. */
  pathText(): string {
    return (this.path || []).map(step => step.title).join(' › ');
  }

  /** Etichetta dell'entità della cartella, con il nome tecnico come ultima scelta. */
  entityLabel(): string {
    const name = this.selected?.entityName;
    const entities = (this._zStoreSrv.getClientInitConfig('entities') || []) as IEntity[];
    // il catalogo copre le entità visibili nel Client; per le altre valgono l'item e la configurazione letti
    const labels = entities.find(entity => entity.key === name)?.labelMultilingual
      || (this.item?.data?.entityLabelMultilingual as {it?: string; en?: string} | undefined)
      || this.entityConfig?.labelMultilingual;
    const language = this._zLocaleSrv.getCurrentLanguage();
    return (language === 'en' ? labels?.en : labels?.it) || labels?.it || labels?.en || name || '';
  }

  selectTab(tab: FolderTab): void {
    this.activeTab = tab;
    this.saveSelection();
  }

  /** Frecce, Home e Fine spostano la scheda attiva, come previsto per i tablist. */
  onTabKeydown(event: KeyboardEvent, index: number): void {
    const last = this.tabs.length - 1;
    let next: number;
    switch (event.key) {
      case 'ArrowRight': next = index === last ? 0 : index + 1; break;
      case 'ArrowLeft': next = index === 0 ? last : index - 1; break;
      case 'Home': next = 0; break;
      case 'End': next = last; break;
      default: return;
    }
    event.preventDefault();
    this.selectTab(this.tabs[next].id);
    this.tabButtons.get(next)?.nativeElement.focus();
  }
}
