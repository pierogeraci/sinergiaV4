import {
  AfterViewChecked,
  ChangeDetectorRef,
  Component,
  ElementRef,
  EventEmitter,
  HostListener,
  Input,
  OnChanges,
  OnDestroy,
  OnInit,
  Output,
  SimpleChanges,
  ViewChild
} from '@angular/core';
import {SinergiaFolderPathService} from '../../services/sinergia-folder-path.service';
import {Router} from '@angular/router';
import {MatDialog} from "@angular/material/dialog";
import {MatTable, MatTableDataSource} from "@angular/material/table";
import {MatSelect, MatSelectChange} from "@angular/material/select";
import {MatOptionSelectionChange} from "@angular/material/core";

// services
import {multiActionCollectionName, SinergiaWidgetEntityHttpService} from './services/sinergia-widget-entity-http.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaCommonHttpService} from '../../../sinergia-common/services/sinergia-common-http.service';
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaClientHttpService, SinergiaClientService} from '../../services';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';
import {SinergiaService} from '../../../../services/sinergia.service';
import {SinergiaSdkService} from '../../../sinergia-common/services/sinergia-sdk.service';
import {SinergiaWindowOnresizeService} from '../../../sinergia-common/services/sinergia-window-onresize.service';
import {SinergiaWidgetEntityService} from './services/sinergia-widget-entity.service';
import {buildEntityTableConfig, moveLinkColumnFirst} from '../sinergia-table-cell/sinergia-table-columns';
import {ICreationOption, IFolderContentType, IFolderCreateRequest} from './components/sinergia-folder-tree/sinergia-folder-tree.component';

// Models
import {
  IComponentConfig,
  IConfigProperty,
  IDataPaged,
  IEntityComponent,
  IEntityData,
  IEntitysFilters,
  IFilter,
  IHierarchyNode,
  IItem,
  IItemAction,
  ILabelFiltersApplied,
  IMultilingual,
  IPropertySelectionModelCollection,
  ISubscriptionCollection,
  ITableConfig,
  IUncleanMode,
  PropertySelectionModel
} from '../../../../models';

// const
import {
  COND_SEARCH_MULTILINGUAL,
  CREATE_NEW_ACTION,
  GENERAL_ENTITY_FILTER,
  LABEL_FILTER_APPLIED_HOUR_AGO,
  LABEL_FILTER_APPLIED_MIN_AGO,
  LABEL_FILTER_APPLIED_SEC_AGO,
  LABEL_FILTER_APPLIED_UPDATE,
  NAME_ENTITY_SEARCH_RESULT,
  SINERGIA_ENTITY_HEADER_CUSTOM_APPLIED,
  SINERGIA_ENTITY_HEADER_FILTERS_APPLIED,
  SINERGIA_ENTITY_HEADER_GENERAL_APPLIED,
  SINERGIA_ENTITY_HEADER_GENERALENTITY_APPLIED,
  SINERGIA_ENTITY_HEADER_ORDER_BY_APPLIED,
  SINERGIA_ENTITY_HEADER_RECORDS_FOUND,
  SINERGIA_FILTER_GENERAL_ASSET_TYPE,
  SINERGIA_FILTER_GENERAL_TAG_TYPE,
  ZW_ENTITY_ACTIONS_COL_CONFIG,
  ZW_ENTITY_OPEN_COL_CONFIG,
  ZW_ENTITY_COMMON_ACTIONS_COL_CONFIG,
  ZW_ENTITY_FAVORITE_COL_CONFIG,
  ZW_WIDGET_ENTITY_NAME_COL_CONFIG,
  ZW_WIDGET_MATCHING_SEARCH_COL_CONFIG,
} from '../../config/config';
import {
  DEFAULT_ENTITYS_FILTERS,
  DEFAULT_NOTES_FILTERS,
  HOME_PATH,
  ITEM_PATH,
  PAGE_STEP,
  SCROLL_BUFFER
} from '../../../../config/config';
import {FAIL_ERROR_EXECUTE_ACTIONS, SUCCESS_UPDATED_ITEMS_LIST} from '../../../sinergia-common/config/config';

// Exernal lib
import {catchError, filter, finalize, map, mergeMap, startWith, switchMap} from 'rxjs/operators';
import {cloneDeep, flattenDeep, intersectionBy, isEqual} from 'lodash';
import {forkJoin, from, fromEvent, noop, Observable, of, Subject, Subscription, timer} from 'rxjs';
import {differenceInHours, differenceInMinutes, differenceInSeconds} from 'date-fns';
import {SinergiaRecordNavigationService} from '../../services/sinergia-record-navigation.service';

@Component({
  selector: 'sinergia-widget-entity',
  templateUrl: './sinergia-widget-entity.component.html',
  styleUrls: ['./sinergia-widget-entity.component.scss']
})
export class SinergiaWidgetEntityComponent implements OnInit, OnDestroy, OnChanges, AfterViewChecked {
  // Material table
  @ViewChild('entityTable', {static: false}) entityTable: MatTable<any>;
  @ViewChild('actionSelect') actionSelect: MatSelect;
  @ViewChild('toolbarActionSelect') toolbarActionSelect: MatSelect;
  @Input() uncleanMode: IUncleanMode;
  /** Usa il paginatore a pulsanti solo nei widget della Home Documentale. */
  @Input() homePagination = false;
  /** Applica il tema condiviso delle liste Documentale senza cambiare la configurazione colonne. */
  @Input() unifiedListStyle = false;
  /** Abilita il ridimensionamento delle colonne per le liste Recenti e Ricerca. */
  @Input() enableColumnResize = false;
  /** Nasconde gli strumenti legacy e i dettagli di stato nella lista recente. */
  @Input() hideAppliedFilterSummary = false;
  @Input() hideRefreshButton = false;
  /** Nasconde il menu di azioni singole per riga. */
  @Input() hideRowActions = false;
  /** Mostra le azioni comuni accanto alla ricerca invece che nell'intestazione estesa. */
  @Input() showCommonActionsInToolbar = false;
  private columnWidths: Record<string, number> = {};
  private resizingColumn: {name: string; startX: number; startWidth: number} | null = null;
  private expectedHomeTotal: number | null = null;
  @Input()
  set homeExpectedTotal(value: number | null) {
    this.expectedHomeTotal = typeof value === 'number' && Number.isFinite(value) && value >= 0
      ? value : null;
    if (this.expectedHomeTotal !== null) {
      this.homeServerLastPage = this.homeLoadedItems.length >= this.expectedHomeTotal;
    }
  }
  get homeExpectedTotal(): number | null {
    return this.expectedHomeTotal;
  }
  @Input() initialHomePageIndex = 0;
  @Input() initialHomePageSize = PAGE_STEP;
  @Input() hideHeader = false;
  @Input() initialFilters: IEntitysFilters | null = null;
  @Input() fixedSearchFilters: any[] = [];
  @Output() resultCountChange = new EventEmitter<number | null>();
  @Output() homePageStateChange = new EventEmitter<{pageIndex: number; pageSize: number}>();

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // controls the view of the first 2 lines
  reducedHeader: boolean;
  // language used
  language: string;

  // id of the entity
  entityName: string;
  // config of the entity
  entityConfig: IEntityData;

  // table config
  tableConfig: ITableConfig;
  // cols to display
  displayedColumns: string[];
  // viewwed cosl in the table (selected cols in the select)
  colsManager: IComponentConfig[];
  // all selections are grouped in here
  selectionGroup: IPropertySelectionModelCollection;
  // array con gli azioni comuni ( tra item selezionati)
  commonActions: IItemAction[];
  // view common Action select
  commonActionSelection: boolean;

  // list of the items
  itemsList: MatTableDataSource<any>;

  // Info in the header
  // filtered value input search
  filteredValue: string;
  // condition if entity = searchResult
  searchResult: boolean;
  // records filtered (number of items showed in the table)
  recordsFiltered: number;
  // count of length item list
  countItemList: number;
  // last page of list
  lastPage: boolean;

  // spinner flag
  isLoading: boolean;
  // global spinner flag
  hideSpinner: boolean;

  // show icon for clear icon
  showClearFilters: boolean;

  // filters for the paginations
  appliedFilters: IEntitysFilters;
  // params of the list - offset, limit, count
  listParams: any;
  lastScrollLeft: number;
  // filter dialog ref
  filterDialogRef: any;
  private _reset = new Subject();
  timer$: Observable<any>;
  timestamp: Date;
  // object label for filters applied
  labelFilterApplied: ILabelFiltersApplied;
  // flag View Notification
  flagViewNotification: boolean;
  // action button create new
  actionNew: any;
  // Hide sidenav
  screenWidth: number;

  // imported code
  importedCode: any;
  // var for importedCode to check execute action from entityTable
  executeFromEntity = true;
  // action of entity table
  actions: any[];
  // flag server config automatic search
  flgAutomaticFilter: boolean;
  // condition for view label in template
  haveCustomFilters: boolean;
  // true when the last search request failed: distinguishes "empty result" from "request error"
  loadError: boolean;

  // folder hierarchy: the left panel with the folder tree is shown only for folder entities
  // (sinergiaFolder) and never inside workplace boxes (unclean mode)
  showFolderTree = false;
  // id of the folder selected in the tree; null/undefined = no folder filter (whole entity list)
  selectedFolderId: string = null;
  // Parent titles are only fetched for the folder list. A missing/inaccessible parent
  // stays blank rather than exposing an id or a title from an unfiltered lookup.
  private folderLocations = new Map<string, string>();
  private folderLocationRequests = new Subscription();
  private nativeSearchFilters: IEntitysFilters | null = null;
  private nativeNextPage = 1;
  private nativePendingItems: any[] = [];
  private nativeServerLastPage = true;
  homePageIndex = 0;
  homePageSize = 10;
  homeLoadedItems: any[] = [];
  homeServerLastPage = true;
  private homePageTarget = 0;
  private outerScrollSubscription: Subscription | null = null;
  private favoriteUpdates = new Set<IItem>();
  // Only non-folder contents that the user may add to the selected folder belong in the header.
  selectedNormalCreationOptions: ICreationOption[] = [];
  // Entity types actually present among the selected folder's direct children, with counts.
  // Used only by the filter panel (sinergia-filters) to propose the right columns for a folder-tree
  // list, since the folder entity's own searchable/table-column fields are often empty.
  selectedFolderContentTypes: IFolderContentType[] = null;
  // Configurations of the entities contained in the browsed folders, cached for this page only.
  // Never written to the shared entity store, so the global search filter panel keeps building
  // its field list exactly as before.
  private folderContentEntityConfigs: {[entityName: string]: IEntityData} = {};

  get newActionLabel(): string {
    if (!this.showFolderTree || this.selectedNormalCreationOptions.length !== 1) {
      return this.actionNew.labelMultilingual[this.language];
    }
    const option = this.selectedNormalCreationOptions[0];
    const label = this.language === 'en' ? option.labelEN : option.labelIT;
    return `${this.actionNew.labelMultilingual[this.language]} ${label || option.entityName}`;
  }

  /**
   * Widget Entity
   * @constructor
   * @param {SinergiaWidgetEntityHttpService} zwEntityHttpSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {Router} router - Angular Router
   * @param {SinergiaWidgetEntityService} _zWEntitySrv
   * @param {SinergiaService} _sinergiaSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {MatDialog} matDialog
   * @param {SinergiaClientService} zClientSrv
   * @param {SinergiaClientHttpService} _zClientHttpSrv
   * @param {SinergiaCommonHttpService} _zCommonHttpSrv
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner
   * @param {SinergiaWindowOnresizeService} _zWindowOnResizeSrv
   * @param {SinergiaSdkService} _zSdkSrv
   */
  constructor(private zwEntityHttpSrv: SinergiaWidgetEntityHttpService,
              private zLocaleSrv: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private router: Router,
              private _zWEntitySrv: SinergiaWidgetEntityService,
              private _sinergiaSrv: SinergiaService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private matDialog: MatDialog,
              private zClientSrv: SinergiaClientService,
              private _zClientHttpSrv: SinergiaClientHttpService,
              private _zCommonHttpSrv: SinergiaCommonHttpService,
              private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService,
              private _zWindowOnResizeSrv: SinergiaWindowOnresizeService,
              private _zSdkSrv: SinergiaSdkService,
              private host: ElementRef<HTMLElement>,
              private changeDetector: ChangeDetectorRef,
              private _zRecordNavigationSrv: SinergiaRecordNavigationService,
              private _zFolderPathSrv: SinergiaFolderPathService) {
    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.searchResult = undefined;
    this.reducedHeader = false;
    this.flagViewNotification = true;
    this.lastPage = true;
    this.actionNew = CREATE_NEW_ACTION;
    this.actions = [];
    this.timer$ = this._reset.pipe(
      startWith(0),
      switchMap(() => timer(0, 15000))
    );
    this.timestamp = new Date();

    // table's config
    this.tableConfig = {} as ITableConfig;
    this.displayedColumns = [];
    this.selectionGroup = {};
    this.filteredValue = '';
    this.commonActions = [];
    this.commonActionSelection = false;
    this.lastScrollLeft = 0;

    // init imported code
    this.importedCode = {};

    // init label filters
    this.labelFilterApplied = this._zUtilitiesSrv.resetLabelEntityFilter();

    // init dataSource of the table
    this.itemsList = new MatTableDataSource<any>();

    this.countItemList = null;
    this.recordsFiltered = null;

    // list params
    this.listParams = {
      offset: 0,          // from
      limit: PAGE_STEP,   // number of items required
      sortActive: null,
      sortDirection: null,
    };

    this.isLoading = false;
    this.hideSpinner = true;
    this.loadError = false;

    this.flgAutomaticFilter = this._sinergiaSrv.getAutomaticFilter();

    // hide sidenav in mobile
    this.screenWidth = window.innerWidth;
    this.subscriptionCollection.windowOnResize =
      this._zWindowOnResizeSrv.getWindowOnResize$()
        .subscribe(responce => {
          // set screenWidth on screen size change
          this.screenWidth = window.innerWidth;
        });
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    if (this.homePagination) {
      this.homePageSize = [10, 20, 50, 100].includes(this.initialHomePageSize)
        ? this.initialHomePageSize
        : PAGE_STEP;
      this.homePageTarget = Number.isInteger(this.initialHomePageIndex) && this.initialHomePageIndex >= 0
        ? this.initialHomePageIndex
        : 0;
    }

    this.subscriptionCollection.fullPageSpinner =
      this._zCheckViewSpinner.getViewSpinnerFullPage$()
        .subscribe(responce => {
          this.hideSpinner = !responce;
        });

    // In "unclean mode" the parent supplies the feed name: either a system widget
    // (myItems / myFavoritesItems / ...) or an authorized catalog entity.
    // It must NEVER be replaced by clientState.current.entityName, which holds the entity the user
    // last visited: doing so resolves config, filters, actions and search calls for the wrong entity.
    const entityName = !!this.uncleanMode
      ? this.uncleanMode.entityName
      : this._zStoreSrv.getCurrentStateProperty('entityName') as string;

    if (!!entityName) {
      // get idEntity
      this.entityName = entityName;
      if (!this.uncleanMode) {
        const returnFolderId = this._zStoreSrv.consumeReturnFolderSelection(entityName);
        if (returnFolderId !== undefined) {
          this.selectedFolderId = returnFolderId;
        }
      }

      // System widgets have no entity-level actions.
      if (!this.uncleanMode && this.entityName !== NAME_ENTITY_SEARCH_RESULT) {
        // get entity's actions
        this._zClientHttpSrv.getEntitiesAction(this.entityName)
          .subscribe({
            next: (res: any) => {
              this.actions = res;
              for (let action of this.actions) {
                // set preAction function
                if (!!action.preAction) {
                  if (!this.importedCode[action.name]) {
                    this.importedCode[action.name] = {};
                  }
                  this.importedCode[action.name].preAction = new Function('args', action.preAction).bind(this);
                }

                // set postAction function
                if (!!action.postAction) {
                  if (!this.importedCode[action.name]) {
                    this.importedCode[action.name] = {};
                  }
                  this.importedCode[action.name].postAction = new Function('args', action.postAction).bind(this);
                }

                // set hiddenIf function
                if (!!action.hiddenIf) {
                  if (!this.importedCode[action.name]) {
                    this.importedCode[action.name] = {};
                  }
                  this.importedCode[action.name].hiddenIf = new Function('args', action.hiddenIf).bind(this);
                }

                // set disabledIf function
                if (!!action.disabledIf) {
                  if (!this.importedCode[action.name]) {
                    this.importedCode[action.name] = {};
                  }
                  this.importedCode[action.name].disabledIf = new Function('args', action.disabledIf).bind(this);
                }
              }
            }
          });
      }

      // get entity config
      const catalog: {key: string}[] = this._zStoreSrv.getClientConfig('initConfig')?.entities || [];
      const isCatalogEntity = catalog.some(entity => entity.key === this.entityName);
      // Real entities in homepage tabs need their actual column configuration.
      // Only virtual system widgets use clientConfig.widgets instead.
      const entityCnfg = !this.uncleanMode || isCatalogEntity
        ? this._zWEntitySrv.getEntityConfiguration(this.entityName) : true;
      // The entity may have been published or made creatable since this session loaded.
      // Refresh normal entity pages even when a cached configuration is present.
      if (!entityCnfg || (!this.uncleanMode && this.entityName !== NAME_ENTITY_SEARCH_RESULT)) {
        this._zClientHttpSrv.getEntities(this.entityName)
          .subscribe(
            (missingEntities: IEntityData[]) => {

              // set validator 'number' for type field long and double
              for (const entity of missingEntities) {
                entity.entityComponentList
                  .filter(elem => !!elem.entityComponentFormConfig && (elem.type === 'long' || elem.type === 'double'))
                  .map(elem => !!elem.entityComponentFormConfig.validator ?
                    elem.entityComponentFormConfig.validator = elem.entityComponentFormConfig.validator + ',number' :
                    elem.entityComponentFormConfig.validator = 'number'
                  );
              }

              const entityConfig = missingEntities[0];
              this._zStoreSrv.setEntityConfig(this.entityName, entityConfig);
            });
      }
    }

    // Legacy entity pages show the relative-time label. Home/search lists do not,
    // so do not start the 15-second JavaScript timer for those widgets.
    if (!this.unifiedListStyle) {
      this.subscriptionCollection.timer$ =
        this.timer$
          .subscribe(() => {
            let result = differenceInSeconds(new Date(), this.timestamp);
            if (!!result) {
              if (result < 60) {
                this.labelFilterApplied.labelPeriodUpdate = LABEL_FILTER_APPLIED_UPDATE[this.language] + '<strong>' + result + LABEL_FILTER_APPLIED_SEC_AGO[this.language] + '</strong>';
              } else if (result < 3600) {
                result = differenceInMinutes(new Date(), this.timestamp);
                this.labelFilterApplied.labelPeriodUpdate = LABEL_FILTER_APPLIED_UPDATE[this.language] + '<strong>' + result + LABEL_FILTER_APPLIED_MIN_AGO[this.language] + '<strong>';
              } else {
                result = differenceInHours(new Date(), this.timestamp);
                this.labelFilterApplied.labelPeriodUpdate = LABEL_FILTER_APPLIED_UPDATE[this.language] + '<strong>' + result + LABEL_FILTER_APPLIED_HOUR_AGO[this.language] + '</strong>';
              }
            }
          });
    }

    // subscription to receive the config entities
    this.subscriptionCollection.getConfigEntities =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'entities', this.entityName])
        .pipe(filter(value => value !== null))
        .subscribe((response: IEntityData) => {
          if (!!response) {
            // set condition for view clear filers applied
            this.showClearFilters = true;
            this.setEntityConfiguration(response);
          }
        });

    // subscription to receive the config widgets
    this.subscriptionCollection.getConfigWidgets =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'widgets', this.entityName])
        .pipe(filter(value => value !== null))
        .subscribe((response: IEntityData) => {
          if (!!response) {
            // set condition for not view clear filers applied
            this.showClearFilters = false;

            this.setEntityConfiguration(response);

            if (this.entityName === NAME_ENTITY_SEARCH_RESULT) {
              this.searchResult = true;
            }
          }
        });

    if (this.initialFilters) {
      // Isolated homepage tables must not read or overwrite the filter state of
      // the user's regular entity page.
      this.receiveFilters(cloneDeep(this.initialFilters));
    } else {
      // subscription to receive the filters
      this.subscriptionCollection.getFilters =
        this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'entitysState', this.entityName])
          .pipe(filter(value => value !== null))
          .subscribe((entitysFilters: IEntitysFilters) => {
            if (!!entitysFilters) {
              // Earlier advanced searches wrote their text filters into the selected
              // entity's tab. They can survive in session storage after navigation.
              // Text searches now belong only to the shared search-results page.
              const restoredFilters = this.removeLeakedSearchFromEntityTab(entitysFilters);
              if (restoredFilters) {
                this._zStoreSrv.setEntitysState(this.entityName, restoredFilters);
                return;
              }
              this.labelFilterApplied = this._zUtilitiesSrv.resetLabelEntityFilter();
              this._zUtilitiesSrv.buildFilterLabel(cloneDeep(entitysFilters.search) as IFilter[], this.labelFilterApplied);
              this.labelFilterApplied.labelPeriodUpdate = '';
              this.timestamp = new Date();
              this.refreshTimer();

              this.receiveFilters(entitysFilters);
            }
          });
    }
  }

  private removeLeakedSearchFromEntityTab(filters: IEntitysFilters): IEntitysFilters | null {
    if (this.uncleanMode || this.entityName === NAME_ENTITY_SEARCH_RESULT || !Array.isArray(filters.search)) {
      return null;
    }
    const groupIndex = filters.search.findIndex(entry =>
      Array.isArray(entry) && flattenDeep(entry).some(value =>
        value && typeof value === 'object' && value.type === 'general'
      )
    );
    if (groupIndex < 0) {
      return null;
    }
    const restored = cloneDeep(filters);
    restored.search.splice(groupIndex, 1);
    if (typeof restored.search[groupIndex - 1] === 'string') {
      restored.search.splice(groupIndex - 1, 1);
    } else if (typeof restored.search[groupIndex] === 'string') {
      restored.search.splice(groupIndex, 1);
    }
    restored.searchId = null;
    return restored;
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes.uncleanMode !== undefined) {
      if (!isEqual(changes.uncleanMode.previousValue, changes.uncleanMode.currentValue)) {
        this.reducedHeader = true;
        this.entityName = this.uncleanMode.entityName;
      }
    }
    if (changes.fixedSearchFilters && !changes.fixedSearchFilters.firstChange && this.appliedFilters) {
      const filters = cloneDeep(this.appliedFilters);
      filters.searchId = null;
      this.updateListParams('start');
      this.receiveFilters(filters);
    }
  }

  ngAfterViewChecked(): void {
    // Home uses one outer vertical scroller, not the table's inner wrapper.
    if (this.uncleanMode && !this.homePagination && !this.outerScrollSubscription) {
      const outer = this.host.nativeElement.closest('.doc-route-container--workplace');
      if (outer) {
        this.outerScrollSubscription = fromEvent(outer, 'scroll')
          .subscribe(event => this.onTableScroll(event));
      }
    }
    // render sticky col style
    // the table is rendered conditionally (widgets are created/destroyed with the workplace grid),
    // so the ViewChild may not exist yet or may already be gone
    if (!!this.entityTable) {
      this.entityTable.updateStickyColumnStyles();
    }
  }

  ngOnDestroy(): void {
    this.outerScrollSubscription?.unsubscribe();
    this.folderLocationRequests.unsubscribe();
    // delete cache search on framework
    this.killSearchId();
    // close all matDialog
    this.matDialog.closeAll();

    if (!!this.filterDialogRef) {
      this.filterDialogRef.close();
    }

    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }

  // Lifecycle hooks - Angular  (fine)
  //
  // receiveOnlyFilters(filters: IEntitysFilters): void {
  //   if (!filters) {
  //     return;
  //   }
  //
  //   this.appliedFilters = cloneDeep(filters);
  //
  //   // check matchingSearch
  //   this.checkColumnMatchFilter();
  //
  //   // get general filter if exist
  //   const general = this.zClientSrv.getGeneralFilteredValue(filters.search);
  //   if (!!general) {
  //     this.filteredValue = general;
  //   } else {
  //     this.filteredValue = '';
  //   }
  //
  //   // set order of the filter
  //   if (!!this.appliedFilters.orderBy && !!this.appliedFilters.type) {
  //     this.listParams.sortActive = this.appliedFilters.orderBy.split('_')[0];
  //     this.listParams.sortDirection = this.appliedFilters.type.toLocaleLowerCase();
  //
  //     // piece of the header info for order
  //     if (!!this.tableConfig[this.appliedFilters.orderBy.split('_')[0]]) {
  //       this.labelFilterApplied.recordsOrderBy = SINERGIA_ENTITY_HEADER_ORDER_BY_APPLIED[this.language]
  //         + ' ' + '<strong>' + this.tableConfig[this.appliedFilters.orderBy.split('_')[0]].labelMultilingual[this.language]
  //         + ' (' + this.appliedFilters.type + ')' + '</strong>';
  //     }
  //   }
  // }

  /**
   * Receive filters fot Wsrest
   * @param {IEntitysFilters} filters - filters of the specific entity type
   */
  receiveFilters(filters: IEntitysFilters): void {
    if (!filters) {
      return;
    }
    this.subscriptionCollection.bufferedPage?.unsubscribe();
    if (this.homePagination && filters.searchId === null) {
      const restorePageIndex = this.initialFilters ? this.homePageTarget : 0;
      this.homePageIndex = 0;
      this.homePageTarget = restorePageIndex;
      this.homeLoadedItems = [];
      this.homeServerLastPage = false;
      this.nativeNextPage = 0;
      this.nativeSearchFilters = null;
      this.itemsList.data = [];
    }

    // set condition for view spinner
    this.isLoading = true;
    // a new request starts: clear the previous error state
    this.loadError = false;

    // kill serachId into cache framework
    this.killSearchId();

    this.appliedFilters = cloneDeep(filters);

    // check matchingSearch
    this.checkColumnMatchFilter();

    // get general filter if exist
    const general = this.zClientSrv.getGeneralFilteredValue(filters.search);
    if (!!general) {
      this.filteredValue = general;
    } else {
      this.filteredValue = '';
    }

    // set order of the filter
    if (!!this.appliedFilters.orderBy && !!this.appliedFilters.type) {
      this.listParams.sortActive = this.appliedFilters.orderBy.split('_')[0];
      this.listParams.sortDirection = this.appliedFilters.type.toLocaleLowerCase();

      // piece of the header info for order
      if (!!this.tableConfig[this.appliedFilters.orderBy.split('_')[0]]) {
        this.labelFilterApplied.recordsOrderBy = SINERGIA_ENTITY_HEADER_ORDER_BY_APPLIED[this.language]
          + ' ' + '<strong>' + this.tableConfig[this.appliedFilters.orderBy.split('_')[0]].labelMultilingual[this.language]
          + ' (' + this.appliedFilters.type + ')' + '</strong>';
      }
    }

    // get searchId for get Count & listPaged
    if (this.appliedFilters.searchId === null) {
      // update info with .../n
      this.recordsFiltered = null;
      // update info with n/...
      this.countItemList = null;

      if (!this.flgAutomaticFilter &&
        Array.isArray(filters.search) && filters.search.length === 3 &&
        Array.isArray(filters.search[0]) && filters.search[0].length === 1
      ) {
        this.haveCustomFilters = false;
        this.itemsList.data = [];
        // set condition stop spinner
        this.isLoading = false;

        if(!!this.subscriptionCollection.getSearchPaged) {
          this.subscriptionCollection.getSearchPaged.unsubscribe();
        }
      } else {
        this.haveCustomFilters = true;

        // drop the previous search: switching folder (or filters) quickly would otherwise let
        // an older, slower response overwrite the table with the content of the previous one
        if (!!this.subscriptionCollection.getSearchPaged) {
          this.subscriptionCollection.getSearchPaged.unsubscribe();
        }
        this.folderLocationRequests.unsubscribe();
        this.folderLocationRequests = new Subscription();
        this.folderLocations.clear();
        this._zFolderPathSrv.invalidate();

        this.subscriptionCollection.getSearchPaged =
          this.zwEntityHttpSrv.postSearchPaged(
            filters, this.entityName, this.selectedFolderId, undefined, this.fixedSearchFilters || [],
            this.homePagination ? this.homePageSize : undefined)
            .subscribe((data: any) => {
                // Backend may respond in two shapes:
                //  - JCR flow: { searchId } -> continue with count/paged rest calls
                //  - engine-native flow: direct array of items (no searchId)
                const searchId = data && !Array.isArray(data) ? data.searchId : null;
                if (searchId) {
                  this.nativeSearchFilters = null;
                  // update searchId in the filters
                  this.appliedFilters.searchId = searchId;

                  // do rest for get count
                  this.subscriptionCollection.getSearchCount =
                    this.zwEntityHttpSrv.getSearchCount(this.appliedFilters.searchId)
                      .subscribe(result => {
                        this.countItemList = result;
                  this.resultCountChange.emit(Number(result));
                      });

                  // do rest for get list
                  this.getListPaged();
                } else {
                  // direct list response: populate the table without count/paged calls
                  const items = Array.isArray(data) ? data : [];
                  this.nativeSearchFilters = {...filters};
                  if (this.homePagination) {
                    this.nativeNextPage = 1;
                    this.homeLoadedItems = [];
                    this.homePageIndex = 0;
                    this.homeServerLastPage = items.length < this.homePageSize;
                    this.appendHomeItems(items);
                    if (this.homeServerLastPage &&
                        this.homePageTarget * this.homePageSize >= this.homeLoadedItems.length) {
                      this.homePageTarget = Math.max(0, Math.ceil(this.homeLoadedItems.length / this.homePageSize) - 1);
                    }
                    if (this.homePageTarget === 0 || this.homeServerLastPage) {
                      this.renderHomePage();
                    } else {
                      this.isLoading = false;
                      this.loadHomePage();
                    }
                  } else {
                    this.nativeNextPage = 1;
                    this.applyNativePage(items, false);
                  }
                }
              },
              (err) => {
                // request failed: show the error state instead of an empty table
                this.itemsList.data = [];
                this.recordsFiltered = null;
                this.countItemList = null;
                this.resultCountChange.emit(null);
                this.loadError = true;
                // set condition stop spinner
                this.isLoading = false;
              });
      }
    }
  }

  /**
   * Get record of list
   */
  getListPaged(): void {
    if (this.nativeSearchFilters) {
      if (this.homePagination) {
        this.loadHomePage();
        return;
      }
      if (this.isLoading || this.lastPage) {
        return;
      }
      // Le ricerche multi-entità possono restituire un blocco per ogni entità.
      // Esporlo progressivamente senza scartare righe o anticipare la pagina server.
      if (this.nativePendingItems.length > 0) {
        // Lascia finire l'evento scroll condiviso prima di cambiare l'altezza:
        // anche gli altri widget devono poter rilevare il raggiungimento del fondo.
        this.isLoading = true;
        this.subscriptionCollection.bufferedPage =
          timer(0).subscribe(() => this.applyNativePage([], true, true));
        return;
      }
      this.isLoading = true;
      const filters = {
        ...this.nativeSearchFilters,
        offset: String(this.nativeNextPage * PAGE_STEP),
        limit: String(PAGE_STEP)
      };
      this.subscriptionCollection.getSearchPaged = this.zwEntityHttpSrv.postSearchPaged(
        filters, this.entityName, this.selectedFolderId, undefined, this.fixedSearchFilters || [],
        this.homePagination ? this.homePageSize : undefined)
        .subscribe((data: any) => {
          this.nativeNextPage++;
          this.applyNativePage(Array.isArray(data) ? data : [], true);
        }, () => {
          this.isLoading = false;
          this.loadError = true;
        });
      return;
    }
    // engine-native flow: no searchId available, the full list was already loaded
    if (!this.appliedFilters || this.appliedFilters.searchId == null) {
      this.isLoading = false;
      return;
    }
    // set condition for view spinner
    this.isLoading = true;

    this.subscriptionCollection.getSearchPaged =
      this.zwEntityHttpSrv.getSearchPaged(this.appliedFilters.searchId)
        .subscribe((response: IDataPaged) => {
            if (this.recordsFiltered === null) {
              this.itemsList.data = response.items;
              this.resolveFolderLocations(response.items);
              // set checkbox selections
              this.clearSelectionMasterToogle();
              // view success snackbar
              if (!this.uncleanMode && !this.flagViewNotification) {
                this._zUtilitiesSrv.viewSnackBar('done', SUCCESS_UPDATED_ITEMS_LIST);
              }
            } else {
              this.itemsList.data = this.itemsList.data.concat(response.items);
              this.resolveFolderLocations(response.items);
            }
            // render rows
            this.renderTableRows();
            // update searchId in the filters
            this.lastPage = response.lastPage;
            // set count of record filtered
            this.recordsFiltered = this.itemsList.data.length;
            // set condition stop spinner
            this.isLoading = false;
            // set value of flagViewNotification false
            this.flagViewNotification = false;
          },
          (err) => {
            // request failed: keep whatever was already loaded but signal the failure
            this.loadError = true;
            // set condition stop spinner
            this.isLoading = false;
          });
  }

  /**
   * Render the rows of the material table, if the table is currently in the view.
   * The table lives inside conditional blocks, so the ViewChild can legitimately be undefined.
   */
  private renderTableRows(): void {
    if (!!this.entityTable) {
      this.entityTable.renderRows();
    }
  }

  private applyNativePage(items: any[], append: boolean, fromBuffer = false): void {
    if (!append) {
      this.nativePendingItems = [];
    }
    if (!fromBuffer) {
      this.nativeServerLastPage = items.length < PAGE_STEP;
      this.nativePendingItems.push(...items);
    }
    const pageItems = this.nativePendingItems.splice(0, PAGE_STEP);
    const previous = append ? this.itemsList.data : [];
    const ids = new Set(previous.map(item => item.data?.itemId || item.data?.jcrUUID));
    const additions = append ? pageItems.filter(item => {
      const id = item.data?.itemId || item.data?.jcrUUID;
      if (id && ids.has(id)) {
        return false;
      }
      if (id) {
        ids.add(id);
      }
      return true;
    }) : pageItems;
    this.itemsList.data = [...previous, ...additions];
    this.resolveFolderLocations(additions);
    this.countItemList = this.itemsList.data.length;
    this.recordsFiltered = this.itemsList.data.length;
    this.resultCountChange.emit(this.itemsList.data.length);
    this.lastPage = this.nativeServerLastPage && this.nativePendingItems.length === 0;
    if (!append) {
      this.clearSelectionMasterToogle();
    }
    this.renderTableRows();
    this.isLoading = false;
    this.flagViewNotification = false;
  }

  /** True when a next Home page is already cached or can still be fetched. */
  get canGoToNextHomePage(): boolean {
    if ((this.homePageIndex + 1) * this.homePageSize < this.homeLoadedItems.length) {
      return true;
    }
    if (this.homeServerLastPage) {
      return false;
    }
    return this.homeExpectedTotal === null || this.homeLoadedItems.length < this.homeExpectedTotal;
  }

  get homePageRangeStart(): number {
    return this.homeLoadedItems.length ? this.homePageIndex * this.homePageSize + 1 : 0;
  }

  get homePageRangeEnd(): number {
    return Math.min((this.homePageIndex + 1) * this.homePageSize, this.homeLoadedItems.length);
  }

  goToHomePage(index: number): void {
    if (!this.homePagination || index < 0 || index > this.homePageIndex + 1 ||
        (index > this.homePageIndex && !this.canGoToNextHomePage)) {
      return;
    }
    this.homePageTarget = index;
    this.loadHomePage();
  }

  changeHomePageSize(event: Event): void {
    const size = Number((event.target as HTMLSelectElement)?.value);
    if (![10, 20, 50, 100].includes(size) || size === this.homePageSize) {
      return;
    }
    this.homePageSize = size;
    this.homePageIndex = 0;
    this.homePageTarget = 0;
    this.homeLoadedItems = [];
    this.homeServerLastPage = false;
    this.nativeNextPage = 0;
    this.lastPage = false;
    this.nativeSearchFilters.limit = String(size);
    this.loadHomePage();
  }

  private loadHomePage(): void {
    if (this.isLoading) {
      return;
    }
    const targetStart = this.homePageTarget * this.homePageSize;
    const targetEnd = targetStart + this.homePageSize;
    if (targetEnd <= this.homeLoadedItems.length) {
      this.renderHomePage();
      return;
    }
    if (this.homeServerLastPage || !this.nativeSearchFilters) {
      this.homePageTarget = Math.max(0, Math.ceil(this.homeLoadedItems.length / this.homePageSize) - 1);
      this.renderHomePage();
      return;
    }

    const pageSize = this.homePageSize;
    const filters = {
      ...this.nativeSearchFilters,
      offset: String(this.nativeNextPage * pageSize),
      limit: String(pageSize)
    };
    this.isLoading = true;
    this.subscriptionCollection.getSearchPaged = this.zwEntityHttpSrv.postSearchPaged(
      filters, this.entityName, this.selectedFolderId, undefined, this.fixedSearchFilters || [], pageSize)
      .subscribe((response: any[]) => {
        const items = Array.isArray(response) ? response : [];
        this.nativeNextPage++;
        const before = this.homeLoadedItems.length;
        this.appendHomeItems(items);
        const noNewItems = this.homeLoadedItems.length === before;
        this.homeServerLastPage = this.homeExpectedTotal !== null
          ? this.homeLoadedItems.length >= this.homeExpectedTotal || noNewItems
          : items.length === 0 || noNewItems;
        this.isLoading = false;
        if ((this.homePageTarget + 1) * pageSize <= this.homeLoadedItems.length || this.homeServerLastPage) {
          if (this.homeServerLastPage && this.homePageTarget * pageSize >= this.homeLoadedItems.length) {
            this.homePageTarget = Math.max(0, Math.ceil(this.homeLoadedItems.length / pageSize) - 1);
          }
          this.renderHomePage();
        } else {
          this.loadHomePage();
        }
      }, () => {
        this.isLoading = false;
        this.loadError = true;
      });
  }

  private appendHomeItems(items: any[]): void {
    const knownIds = new Set(this.homeLoadedItems.map(item => item.data?.itemId || item.data?.jcrUUID));
    const additions = items.filter(item => {
      const id = item.data?.itemId || item.data?.jcrUUID;
      if (id && knownIds.has(id)) {
        return false;
      }
      if (id) {
        knownIds.add(id);
      }
      return true;
    });
    this.homeLoadedItems.push(...additions);
  }

  private renderHomePage(): void {
    this.homePageIndex = this.homePageTarget;
    const start = this.homePageIndex * this.homePageSize;
    this.itemsList.data = this.homeLoadedItems.slice(start, start + this.homePageSize);
    this.recordsFiltered = this.homeLoadedItems.length;
    this.countItemList = this.homeLoadedItems.length;
    this.resolveFolderLocations(this.itemsList.data);
    this.renderTableRows();
    this.resultCountChange.emit(this.homeLoadedItems.length);
    this.homePageStateChange.emit({pageIndex: this.homePageIndex, pageSize: this.homePageSize});
    this.isLoading = false;
  }

  /** Resolve each distinct parent once per result set, with bounded parallel requests. */
  private resolveFolderLocations(items: any[]): void {
    if (!this.showFolderTree || !Array.isArray(items)) {
      return;
    }
    const parentIds = items.map(item => item.sinergiaParentId as string)
      .filter(id => typeof id === 'string' && !!id && !this.folderLocations.has(id));
    const distinctIds = Array.from(new Set(parentIds));
    distinctIds.forEach(id => this.folderLocations.set(id, ''));
    this.folderLocationRequests.add(from(distinctIds).pipe(
      mergeMap(id => this._zClientHttpSrv.getHierarchyBreadcrumb(id).pipe(
        map((path: {id: string; title: string}[]) => {
          const parent = Array.isArray(path) ? path.find(entry => entry.id === id) : null;
          return {id, title: parent && typeof parent.title === 'string' ? parent.title : ''};
        }),
        catchError(() => of({id, title: ''}))
      ), 4)
    ).subscribe(({id, title}) => {
      this.folderLocations.set(id, title);
    }));
  }

  folderLocationFor(item: any): string {
    if (!item.sinergiaParentId) {
      const label = item.data && item.data.entityLabelMultilingual;
      return label ? String(this._zUtilitiesSrv.getObjValue(label)) : '';
    }
    return this.folderLocations.get(item.sinergiaParentId) || '';
  }

  folderLocationMatches(item: any): string[] {
    const location = this.folderLocationFor(item);
    return location ? [location] : [];
  }

  foundInMatches(item: any, name: string): string[] {
    const origins = this.doViewMatchText(name, item.data[name]) || [];
    return this.showFolderTree ? [...this.folderLocationMatches(item), ...origins] : origins;
  }

  // All for the table - start ////////////////////
  /**
   * Goto details of the selected item
   * @param {IItem} item
   */
  viewItemDetails(item: IItem): void {
    if (this.showFolderTree && item.type !== 'note') {
      this._zStoreSrv.rememberReturnFolderSelection(this.entityName, this.selectedFolderId);
    }
    this._zStoreSrv.bufferCurrentState();

    let path = '';
    // check type of item's entityName
    if (item.type === 'note') { // type entity is 'note'
      // get path of entity by store
      const entityPath = this._zStoreSrv.getClientInitConfig('entities').filter(elem => elem.key === item.data.entityJcrName).map(elem => elem.path)[0];

      // create filter
      const filtersParameters = cloneDeep(DEFAULT_NOTES_FILTERS);
      let search: IFilter;
      // all item filter
      search = {} as IFilter;
      search.id = 0;
      search.type = 'system';
      search.rsqlPF = 'jcrUUID';
      search.rsqlSF = item.data.jcrUUID;
      search.operator = '==';
      filtersParameters.search = filtersParameters.search.concat([search]);

      // set filter in store
      this._zStoreSrv.setEntitysState(item.data.entityJcrName, filtersParameters);
      // set entityName in store
      this._zStoreSrv.setCurrentStateProperty('entityName', item.data.entityJcrName);
      // set path
      path = entityPath;
    } else { // type entity is 'entity'
      // remember the visible rows so the record page can show «n di N» and previous/next
      this.rememberRecordNavigation();
      // set in the store id item & id entity to view
      this._zStoreSrv.setItemState('id', item.data.jcrUUID);
      // save entityName of Item in store
      this._zStoreSrv.setItemState('entityName', item.data.entityJcrName);
      // set path item
      path = ITEM_PATH;
    }

    this._sinergiaSrv.executeNavigate(path);
  }

  /**
   * Salva le righe visibili dell'elenco (ordinate, filtrate e paginate come a video)
   * per la navigazione «Precedente / Successivo» nella pagina del record.
   */
  private rememberRecordNavigation(): void {
    let rows: any[] = [];
    try {
      rows = this.itemsList.sortData(this.itemsList.filteredData.slice(), this.itemsList.sort);
      if (!!this.itemsList.paginator) {
        const start = this.itemsList.paginator.pageIndex * this.itemsList.paginator.pageSize;
        rows = rows.slice(start, start + this.itemsList.paginator.pageSize);
      }
    } catch (error) {
      rows = this.itemsList?.data || [];
    }
    const config = this._zStoreSrv.getWidgetConfig(this.entityName) || this._zStoreSrv.getEntityConfig(this.entityName);
    const label = config?.labelMultilingual ? String(this._zUtilitiesSrv.getObjValue(config.labelMultilingual)) : '';
    this._zRecordNavigationSrv.setContext(
      label,
      rows
        .filter(row => row?.type !== 'note' && !!row?.data?.jcrUUID && !!row?.data?.entityJcrName)
        .map(row => ({id: row.data.jcrUUID, entityName: row.data.entityJcrName}))
    );
  }

  columnWidth(name: string): number | null {
    return this.columnWidths[name] || null;
  }

  isResizableColumn(name: string): boolean {
    return this.enableColumnResize &&
      !['multipleSelection', 'favorite', 'actions', 'openItem'].includes(name) &&
      !!this.tableConfig?.[name] &&
      this.tableConfig[name].type !== 'checkbox';
  }

  beginColumnResize(event: PointerEvent, name: string): void {
    if (!this.isResizableColumn(name) || event.button !== 0) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    const header = (event.currentTarget as HTMLElement).closest('th');
    this.resizingColumn = {
      name,
      startX: event.clientX,
      startWidth: header?.getBoundingClientRect().width || 140
    };
  }

  resizeColumnByKeyboard(event: KeyboardEvent, name: string): void {
    if (!this.isResizableColumn(name) || (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight')) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    const current = this.columnWidth(name) || 140;
    this.setColumnWidth(name, current + (event.key === 'ArrowRight' ? 16 : -16));
  }

  @HostListener('document:pointermove', ['$event'])
  onColumnResizeMove(event: PointerEvent): void {
    if (!this.resizingColumn) {
      return;
    }
    this.setColumnWidth(this.resizingColumn.name,
      this.resizingColumn.startWidth + event.clientX - this.resizingColumn.startX);
  }

  @HostListener('document:pointerup')
  @HostListener('document:pointercancel')
  endColumnResize(): void {
    this.resizingColumn = null;
  }

  private setColumnWidth(name: string, width: number): void {
    this.columnWidths[name] = Math.max(80, Math.min(800, Math.round(width)));
  }

  /**
   * Ordina la lista secondo una colonna
   * @param {any} event
   */
  sortItemList(event: any): void {
    if (!!event) {
      if (!!event.active) {
        // set value of flagViewNotification true
        this.flagViewNotification = true;
        // se la colonna ha valorizzata la property componentRelatedName effettuo ordinamento per name_componentRelatedName (ex. workflow_state)
        this.appliedFilters.orderBy = !!this.tableConfig[event.active]?.componentRelatedName ?
          this.tableConfig[event.active].name + '_' + this.tableConfig[event.active].componentRelatedName :
          event.active;

        if (!!event.direction) {
          this.appliedFilters.type = event.direction.toUpperCase();
          // piece of the header info
          this.labelFilterApplied.recordsOrderBy = SINERGIA_ENTITY_HEADER_ORDER_BY_APPLIED[this.language]
            + ' ' + this.tableConfig[event.active].labelMultilingual[this.language]
            + ' (' + event.direction.toUpperCase() + ')';

          this.updateListParams('order');
        } else {
          // order by default
          this.updateListParams('orderDefault');
        }
      } else {
        this.labelFilterApplied.recordsOrderBy = null;
        this.updateListParams('orderDefault');
      }

      this.applyEntityFilterState(this.appliedFilters);
    }
  }

  /**
   * Clear filter value of the table
   */
  doClearFilterValue(): void {
    this.filteredValue = '';
    this.applyFilter();
  }

  /**
   * Hidden icon for clear input filter value
   * @return boolean
   */
  doClearFilterIconHidden(): boolean {
    return !this.filteredValue;
  }

  /**
   * Apply the filter
   */
  applyFilter(): void {
    // set value of flagViewNotification true
    this.flagViewNotification = true;
    this.appliedFilters.search = this.zClientSrv.delGeneralFilteredValue(this.appliedFilters.search) as any;
    const idFilter = this.zClientSrv.generateIdFilter(!!this.appliedFilters.search ? cloneDeep(this.appliedFilters.search) : undefined);

    if (this.filteredValue) {
      const generalEntityFilter = {
        id: idFilter,
        type: GENERAL_ENTITY_FILTER,
        rsqlPF: GENERAL_ENTITY_FILTER,
        rsqlSF: this.filteredValue.trim(),
        operator: '==',
        labelDataMultilingual:
          {
            it: this.filteredValue.trim(),
            en: this.filteredValue.trim()
          }
      };
      this.appliedFilters.search = this.appliedFilters.search.concat(['AND', generalEntityFilter]);
    }

    this.updateListParams('start');
    // set entity's filters
    this.applyEntityFilterState(this.appliedFilters);
  }

  private applyEntityFilterState(filters: IEntitysFilters): void {
    if (this.initialFilters) {
      this.receiveFilters(filters);
      return;
    }
    this._zStoreSrv.setEntitysState(this.entityName, filters);
  }

  /**
   * View info in switchDefault case (simple string, string[], and obj with key title)
   * @param {string} name - value of the item to show
   * @param {any} value - value of the item to show
   * @return {string|boolean|number}
   */
  doViewAsText(name: string, value: any): string | boolean | number {
    if (this.tableConfig[name].componentRelatedName) {
      return this._zUtilitiesSrv.getObjValue(value, (this.tableConfig[name].componentRelatedName));
    }
    return this._zUtilitiesSrv.getObjValue(value);
  }

  /**
   * Update property viewed of tableConfig elements
   * @param {MatSelectChange} eventMSC
   */
  updateTableCols(eventMSC: MatSelectChange): void {
    const viewedCol = eventMSC.value.map(elem => elem.name);
    const displayedColumnsTmp = [];
    for (const elem of Object.values(this.tableConfig) as IComponentConfig[]) {
      if (elem.hidden === '1') {
        elem.visible = viewedCol.includes(elem.name) ? '1' : null;
      }

      if (elem.visible === '1') {
        if (!this.uncleanMode) {
          if (elem.fixedPosition === 'start') {
            if (elem.name === 'entityLabelMultilingual') {
              continue;
            }
            displayedColumnsTmp.unshift(elem.name);
            if (elem.name === 'title' && !!this.searchResult) {
              displayedColumnsTmp.push('entityLabelMultilingual');
            }
          } else {
            displayedColumnsTmp.push(elem.name);
          }
        } else {
          switch (elem.name) {
            case 'entityLabelMultilingual':
              break;
            case 'title':
              displayedColumnsTmp.push('entityLabelMultilingual');
              displayedColumnsTmp.unshift(elem.name);
              break;
            case 'favorite':
              displayedColumnsTmp.unshift(elem.name);
              break;
            default:
              displayedColumnsTmp.push(elem.name);
          }
        }
      }
    }

    this.displayedColumns = this.moveLinkColumnFirst(displayedColumnsTmp);
  }

  /** La colonna scelta come collegamento Apri (tipo link) è la prima colonna dati della lista. */
  private moveLinkColumnFirst(columns: string[]): string[] {
    return moveLinkColumnFirst(columns, this.tableConfig);
  }

  /**
   * Compare column selected
   * @param {IComponentConfig} listElem
   * @param {IComponentConfig} selectedElem
   * @return {boolean}
   */
  doTableColsCompare(listElem: IComponentConfig, selectedElem: IComponentConfig): boolean {
    return listElem.name === selectedElem.name && selectedElem.visible === '1';
  }

  /* Metodi per la gestione delle colonne selezionati, item favoriti ( colonne di tipo SelectionModel) */
  /**
   * Whether the number of selected elements matches the total number of rows.
   * @param {string} name
   * @return boolean
   */
  doIsAllSelected(name: string): boolean {
    if (!this.selectionGroup[name]) {
      return false;
    }
    return this.itemsList.data.length !== 0 && this.itemsList.data.length === this.selectionGroup[name].selection.selected.length;
  }

  /**
   * Selects all rows (by specific key), if they are not all selected; otherwise clear selection on specific col
   * @param {string} name
   */
  doColMasterToggle(name: string): void {
    this.doIsAllSelected(name) ?
      this.selectionGroup[name].selection.clear() : this.itemsList.data.map(row => this.selectionGroup[name].selection.select(row));
    this.findCommonActions(name);
  }

  /**
   * Method that checks whether the specific selection has at least one element selected
   * @param {string} name
   * @return {boolean}
   */
  doVerifySelectionHasValue(name: string): boolean {
    if (!!this.selectionGroup[name]) {
      return this.selectionGroup[name].selection.hasValue() && !this.doIsAllSelected(name);
    }
    return false;
  }

  /**
   * Verify if row is selected
   * @param {string} name
   * @param {IItem} item
   * @return boolean
   */
  doIsRowSelected(name: string, item: IItem): boolean {
    if (!!this.selectionGroup[name]) {
      return this.selectionGroup[name].selection.isSelected(item);
    }
    return false;
  }


  /**
   * clear selection master toogle
   */
  clearSelectionMasterToogle(): void {
    (Object.values(this.tableConfig) as any)
      // @ts-ignore
      .filter(elem => elem.type === 'checkbox')
      .map(elem => {
        this.selectionGroup[elem.name] = new PropertySelectionModel(null, true);
      });
  }

  /* ************************************************************************************************** */

  // Actions
  /**
   * Method that finds the actions in common among the selected elements
   * @param {string} name
   * @param {any} row
   */
  findCommonActions(name: string, row?: any): void {
    // check if selection exist
    if (!this.selectionGroup[name]) {
      return;
    }
    // toggle row
    if (row) {
      this.selectionGroup[name].selection.toggle(row);
    }

    const selectedItems = this.selectionGroup[name].selection.selected;
    const commonActions = intersectionBy(
      ...(selectedItems.map(item => item.actions || []) as any),
      'name'
    ) as unknown as IItemAction[];
    if (this.showCommonActionsInToolbar) {
      this.commonActions = commonActions.filter(action => {
        const type = String(action?.actionType || '').trim().toUpperCase();
        return (type === 'CUSTOM' || type === 'ELIMINA') &&
          !action.hidden && !action.disabled &&
          selectedItems.every(item => (item.actions || []).some(candidate =>
            candidate.name === action.name &&
            String(candidate.actionType || '').trim().toUpperCase() === type &&
            !candidate.hidden && !candidate.disabled
          ));
      });
    } else {
      this.commonActions = commonActions;
    }
  }

  /**
   * Execute selected common action
   * @param {MatSelectChange} event
   */
  async doExecuteSelectedCommonAction(event: MatSelectChange): Promise<void> {
    const action = event.value;
    event.source.writeValue(undefined);
    if (this._zWEntitySrv.executeActionValidity(this.selectionGroup.multipleSelection.selection.selected, action)) {
      // La conferma vale anche sulla selezione multipla: qui l'azione colpisce più item
      // contemporaneamente, quindi saltarla sarebbe ancora più dannoso.
      if (!await this.confirmActionIfRequired(action)) {
        // reset selected action
        this.resetCommonActionSelect();
        return;
      }

      // Ogni record porta la propria entità: nei risultati di ricerca la selezione può
      // contenere tipi diversi, e il server legge gli item dalla collection di ciascuno.
      const targets = this.selectionGroup.multipleSelection.selection.selected.map(item => ({
        id: item?.data?.jcrUUID,
        entityName: this.multiActionEntityName(item)
      }));

      this.zwEntityHttpSrv.runMultiAction(action.name, targets)
        .subscribe(() => {
            this.commonActions = [];
            this.doRefreshData();
          },
          () => {
            // reset selected action; la selezione resta per poter riprovare
            this.resetCommonActionSelect();
          });
    } else {
      const errorMessage = cloneDeep(FAIL_ERROR_EXECUTE_ACTIONS);
      errorMessage.it = errorMessage.it.replace('{action}', action.labelMultilingual.it);
      errorMessage.en = errorMessage.it.replace('{action}', action.labelMultilingual.en);
      this._zUtilitiesSrv.viewSnackBar('error', errorMessage);
      // reset selected action
      this.resetCommonActionSelect();
    }
  }

  /** Entità del record: quella dei dati dell'item, altrimenti quella della lista se è monotipo. */
  private multiActionEntityName(item: IItem): string | undefined {
    const own = item?.data?.entityJcrName || (item?.data as any)?.entityName;
    if (own) {
      return own;
    }
    return this.entityName && this.entityName !== NAME_ENTITY_SEARCH_RESULT
      ? this.entityName : undefined;
  }

  private resetCommonActionSelect(): void {
    (this.toolbarActionSelect || this.actionSelect)?.writeValue(undefined);
  }

  // All for the table - end////////////////////


  /**
   * Execute item's single action
   * @param {MatOptionSelectionChange} $event
   * @param {IItemAction} action
   * @param {IItem} item
   */
  async executeAction($event: MatOptionSelectionChange, action: IItemAction, item: IItem): Promise<void> {
    if ($event.isUserInput) {
      if (this._zWEntitySrv.executeActionValidity([item], action)) {
        // La conferma precede lo spinner: altrimenti girerebbe dietro la finestra di dialogo.
        if (!await this.confirmActionIfRequired(action)) {
          // reset selected action
          this.resetCommonActionSelect();
          return;
        }

        // set condition for view spinner
        this.isLoading = true;

        // process imported code
        const entityPreActionName = item.data.entityJcrName + '_' + action.name + '_preAction';
        const entityPostActionName = item.data.entityJcrName + '_' + action.name + '_postAction';

        if (!!action.preAction) {
          if (!this.importedCode[entityPreActionName]) {
            this.importedCode[entityPreActionName] = new Function('args', action.preAction).bind(this);
          }
        }

        if (!!action.postAction) {
          if (!this.importedCode[entityPostActionName]) {
            this.importedCode[entityPostActionName] = new Function('args', action.postAction).bind(this);
          }
        }

        // pre execute action. TODO NOTA!!! modificare con await/async, getEntitiesAction non deve partire finche non finisce preexecution
        if (this.importedCode[entityPreActionName]) {
          this.importedCode[entityPreActionName]();
        }

        this.zwEntityHttpSrv.getEntitiesAction(
          action.name, [item.data.jcrUUID], multiActionCollectionName(this.multiActionEntityName(item))
        )
          .subscribe(
            response => {
              // emit event for refresh widget components
              // set no view snackbar for insert/delete favorite
              this.flagViewNotification = true;
              this._zStoreSrv.generateEntitysFiltersEvent(); // generate event for all filters -> clientState - current - entitysState
              this._zStoreSrv.generateEntitysStateEvent(); // generate event for entitysState -> clientState - current - entitysState

              // post execute action
              if (this.importedCode[entityPostActionName]) {
                this.importedCode[entityPostActionName]([response]);
              }
            },
            (err) => {
              // set condition for stop spinner
              this.isLoading = false;

              // set in store executeSingleAction for required fields
              this._zStoreSrv.setBuffer('executeSingleAction', action);
              this.viewItemDetails(item);
            }
          );
      } else {
        const errorMessage = cloneDeep(FAIL_ERROR_EXECUTE_ACTIONS);
        errorMessage.it = errorMessage.it.replace('{action}', action.labelMultilingual.it);
        errorMessage.en = errorMessage.it.replace('{action}', action.labelMultilingual.en);
        this._zUtilitiesSrv.viewSnackBar('error', errorMessage);

        // set in store executeSingleAction for required fields
        this._zStoreSrv.setBuffer('executeSingleAction', action);
        this.viewItemDetails(item);
      }
    }
  }

  /**
   * Execute entity action
   * @param {any} action
   */
  doExecuteEntityAction(action: any): void {
    if (!!action) {
      if (action?.jcrRoute?.includes('/create')) {  // new button

        this._zStoreSrv.bufferCurrentState();
        // set store item = 'new'
        this._zStoreSrv.setItemState('id', 'create_new');
        // save entityName of Item in store
        this._zStoreSrv.setItemState('entityName', this.entityName);
        // navigate to item path
        this._sinergiaSrv.executeNavigate(ITEM_PATH);
      } else { // other action
        this.executeEntityAction(action);
      }
    }
  }

  /**
   * Remove/Add item  from favorite list
   * @param {IItem} item
   */
  doSetFavorite(item: IItem): void {
    if (this.favoriteUpdates.has(item)) {
      return;
    }
    // set no view snackbar for insert/delete favorite
    this.flagViewNotification = true;
    const collectionName = this.entityName.endsWith('Instances') ? this.entityName : `${this.entityName}Instances`;
    const nextFavorite = item.data.favorite === '0' ? '1' : '0';
    const request = nextFavorite === '1'
      ? this._zCommonHttpSrv.postAddFavorites(item.data.jcrUUID, collectionName)
      : this._zCommonHttpSrv.deleteRemoveFavorites(item.data.jcrUUID, collectionName);

    this.favoriteUpdates.add(item);
    this.subscriptionCollection.SetFavorite = request
      .pipe(finalize(() => this.favoriteUpdates.delete(item)))
      .subscribe({
        next: () => {
          // The filters event may not reload this search tab. Update the row
          // from the confirmed result before notifying the other lists.
          item.data.favorite = nextFavorite;
          this.changeDetector.detectChanges();
          this._zStoreSrv.generateEntitysFiltersEvent();
        },
        // The HTTP interceptor reports the error; keep the confirmed state.
        error: noop
      });
  }

  /**
   * Process entities/widget configuration
   * @param {IEntityData} response
   */
  private setEntityConfiguration(response: IEntityData): void {
    this.entityConfig = response;

    // Folder entities get the folder tree in a left slide-out panel. Checked with === true:
    // legacy/mock configurations may not carry the flag at all.
    this.showFolderTree = !this.uncleanMode && !!this.entityConfig && this.entityConfig.sinergiaFolder === true;
    if (!this.showFolderTree) {
      this.selectedFolderId = null;
      this.selectedNormalCreationOptions = [];
      this.selectedFolderContentTypes = null;
    } else if (this.selectedFolderId) {
      this.loadFolderCreationOptions(this.selectedFolderId);
      this.loadFolderContentTypes(this.selectedFolderId);
    }

    if (this.entityConfig) {
      // stesse colonne della pagina Cartelle: regole in sinergia-table-columns
      this.tableConfig = buildEntityTableConfig(this.entityConfig.entityComponentList);

      // Folder contents can contain different entity types, so their columns must
      // describe each result rather than properties of the folder entity.
      // searchResults uses the same columns when its system config is missing.
      // Home "recent" tabs (uncleanMode): an entity without any column visible in the table
      // falls back to the default columns (title and last modification date).
      const noVisibleColumns = !(Object.values(this.tableConfig) as any[]).some(elem => elem.visible === '1');
      if (this.showFolderTree ||
        (this.entityName === NAME_ENTITY_SEARCH_RESULT && Object.keys(this.tableConfig).length === 0) ||
        (!!this.uncleanMode && noVisibleColumns)) {
        this.tableConfig = {
          title: {
            id: null,
            name: 'title',
            labelMultilingual: {it: 'Titolo', en: 'Title'},
            hidden: '0',
            sortable: '0',
            fixedPosition: 'start',
            visible: '1',
            entityTableColumn: '1',
            searchable: '0',
            style: 'sinergia-col-lg',
            // 'link' rende il titolo cliccabile: viewItemDetails() apre la form
            // dell'item usando entityJcrName presente nei dati del risultato.
            type: 'link',
            order: 1
          } as any,
          modificationDate: {
            id: null,
            name: 'modificationDate',
            labelMultilingual: {it: 'Ultima modifica', en: 'Last modified'},
            hidden: '0',
            sortable: '0',
            fixedPosition: null,
            visible: '1',
            entityTableColumn: '1',
            searchable: '0',
            style: 'sinergia-col-md',
            type: 'datetime',
            order: 2
          } as any
        };
      }

      this.displayedColumns =
        (Object.values(this.tableConfig) as any).filter(elem => elem.visible === '1')
          .map(elem => elem.name);
      this.displayedColumns = this.moveLinkColumnFirst(this.displayedColumns);

      // check entity name column
      if (this.showFolderTree || this.entityConfig.showColumnentityName === '1') {
        // upgrade table config (add entity name col)
        this.tableConfig.entityLabelMultilingual = cloneDeep(ZW_WIDGET_ENTITY_NAME_COL_CONFIG);

        // for entitys workplace not set sticky column
        if (!!this.uncleanMode) {
          this.tableConfig.entityLabelMultilingual.fixedPosition = null;
        }

        for (const [i, column] of Object.entries(this.displayedColumns)) {
          if (column === 'title') {
            this.displayedColumns.splice(Number(i + 1), 0, 'entityLabelMultilingual');
          }
        }
      }

      // Card Workflow della Home: chi ha in carico l'attività corrente (vista calcolata dall'engine).
      if (this.uncleanMode?.entityName === 'myItems' && !this.displayedColumns.includes('workflowAssignee')) {
        this.tableConfig.workflowAssignee = {
          id: null,
          name: 'workflowAssignee',
          labelMultilingual: {it: 'Assegnato a', en: 'Assigned to'},
          hidden: '0',
          sortable: '0',
          fixedPosition: null,
          visible: '1',
          entityTableColumn: '1',
          searchable: '0',
          style: 'sinergia-col-md',
          type: 'string'
        } as any;
        const after = this.displayedColumns.indexOf('entityLabelMultilingual') >= 0
          ? this.displayedColumns.indexOf('entityLabelMultilingual')
          : this.displayedColumns.indexOf('title');
        this.displayedColumns.splice(after + 1, 0, 'workflowAssignee');
      }

      if (this.showFolderTree) {
        this.tableConfig.matchingSearch = cloneDeep(ZW_WIDGET_MATCHING_SEARCH_COL_CONFIG);
        this.displayedColumns.splice(this.displayedColumns.indexOf('entityLabelMultilingual') + 1, 0, 'matchingSearch');
      }

      // check matchingSearch
      this.checkColumnMatchFilter();

      // check favorite column
      if (this.entityConfig.showColumnFavorite === '1') {
        // upgrade table config (add favorite col)
        this.tableConfig.favorite = cloneDeep(ZW_ENTITY_FAVORITE_COL_CONFIG);

        // for entitys workplace not set sticky column -
        // Intervento del 8/04/2021 non ci tornano per le tabelle multientity colonne non sticky( favorite e tems req my action)
        /*        if (!!this.uncleanMode) {
                  this.tableConfig.favorite.fixedPosition = null;
                }*/
        this.displayedColumns.unshift('favorite');
      }

      // check common actions column
      if (this.entityConfig.showColumnMultipleSelection === '1') {
        // upgrade table config (add check col for common actions)
        this.tableConfig.multipleSelection = ZW_ENTITY_COMMON_ACTIONS_COL_CONFIG;
        this.displayedColumns.unshift('multipleSelection'); // commonAction
      }

      // column actions in always visible for entity component
      // upgrade table config (add select col for actions)
      if (this.entityConfig.showColumnAction === '1' && !this.hideRowActions) {
        this.tableConfig.actions = cloneDeep(ZW_ENTITY_ACTIONS_COL_CONFIG);
        this.displayedColumns.push('actions');
      }

      // «Apri» su ogni riga, non dipende dal campo link né dalle azioni workflow
      this.tableConfig.openItem = cloneDeep(ZW_ENTITY_OPEN_COL_CONFIG);
      this.displayedColumns.push('openItem');

      // check common actions header select
      if (this.entityConfig.showColumnMultipleSelection === '1' &&
        (this.entityConfig.showColumnAction === '1' || this.showCommonActionsInToolbar)) {
        // view common action select
        this.commonActionSelection = true;
      }

      // set colsManager property hidden === '1' -> column hideaway
      this.colsManager = (Object.values(this.tableConfig) as any).filter(elem => elem.hidden === '1'); // old persistent

      // set checkbox selections
      (Object.values(this.tableConfig) as any)
        // @ts-ignore
        .filter(elem => elem.type === 'checkbox')
        .map(elem => {
          this.selectionGroup[elem.name] = new PropertySelectionModel(null, true);
        });
    }
  }

  /**
   * Refresh dataset of component
   */
  doRefreshData(): void {
    // set value of flagViewNotification true
    this.flagViewNotification = true;

    // reset timer for update label
    this.labelFilterApplied.labelPeriodUpdate = '';
    this.timestamp = new Date();
    this.refreshTimer();

    this.updateListParams('refresh');
    // // NOTA: verra effettuata in caso di neccessita di ricaricare non solo la prima pagina ma tutto
    // this._zStoreSrv.setEntitysState(this.entityConfig.name, this.appliedFilters);
    this.receiveFilters(this.appliedFilters);
  }

  /**
   * A folder has been selected in the left tree panel: restrict the list to its direct content.
   * The user filters of the page stay applied, so the two selections combine.
   * @param {IHierarchyNode} node - null when the root ("all items") is selected
   */
  onFolderSelected(node: IHierarchyNode | null): void {
    const folderId = node ? node.id : null;
    if (this.selectedFolderId === folderId) {
      return;
    }
    this.selectedFolderId = folderId;
    this.loadFolderCreationOptions(folderId);
    this.loadFolderContentTypes(folderId);

    // a different folder is a different result set: restart from the first page
    this.updateListParams('start');
    this.receiveFilters(this.appliedFilters);
  }

  /**
   * Fetches the entity types actually present among the direct children of the selected folder,
   * so the filter panel (sinergia-filters) can propose the right columns instead of relying on the
   * folder entity's own (often empty) searchable/table-column fields. Folder-tree list only.
   */
  private loadFolderContentTypes(folderId: string | null): void {
    this.selectedFolderContentTypes = null;
    this.subscriptionCollection.folderContentTypes?.unsubscribe();
    if (folderId) {
      this.subscriptionCollection.folderContentTypes =
        this._zClientHttpSrv.getHierarchyContentTypes(folderId)
          .pipe(
            // The fields of the contained entities are unknown to this page (the store only holds
            // the configuration of the entity being browsed, i.e. the folder), so resolve them
            // before publishing the content types.
            switchMap((contentTypes: IFolderContentType[]) =>
              this.resolveFolderContentConfigs(contentTypes || []))
          )
          .subscribe({
            next: (contentTypes: IFolderContentType[] | null) => {
              if (this.selectedFolderId === folderId) {
                this.selectedFolderContentTypes = contentTypes;
              }
            },
            error: () => {
              // Scope unknown, not empty: leave it null so the filter panel keeps the fields it
              // already has and never drops filters on the basis of a failed lookup.
              if (this.selectedFolderId === folderId) {
                this.selectedFolderContentTypes = null;
              }
            }
          });
    }
  }

  /**
   * Resolves the configuration of every entity present in the folder and attaches it to the
   * corresponding content type. Emits null when at least one configuration cannot be resolved:
   * a partial field set is not a smaller scope, it is an unknown one, and acting on it would drop
   * filters that are still legitimate for this folder.
   */
  private resolveFolderContentConfigs(contentTypes: IFolderContentType[]): Observable<IFolderContentType[] | null> {
    if (contentTypes.length === 0) {
      return of(contentTypes);
    }

    return forkJoin(
      contentTypes.map(contentType => this.getFolderContentEntityConfig(contentType.entityName))
    ).pipe(
      map((configs: IEntityData[]) =>
        configs.some(config => !config)
          ? null
          : contentTypes.map((contentType, index) => ({...contentType, entityConfig: configs[index]}))),
      catchError(() => of(null))
    );
  }

  /**
   * Configuration of an entity contained in a folder, from the page cache, from the store when the
   * entity is the one being browsed, or from the server. A configuration fetched here is
   * deliberately NOT written to the shared entity store: the global search filter panel builds its
   * field list from that store and must not change because a folder was visited.
   */
  private getFolderContentEntityConfig(entityName: string): Observable<IEntityData> {
    const known = this.folderContentEntityConfigs[entityName] || this._zStoreSrv.getEntityConfig(entityName);
    if (known) {
      return of(known);
    }

    return this._zClientHttpSrv.getEntities(entityName)
      .pipe(
        map((entities: IEntityData[]) => {
          const config = (entities || [])[0] || null;
          if (config) {
            this.folderContentEntityConfigs[entityName] = config;
          }
          return config;
        }),
        catchError(() => of(null))
      );
  }

  private loadFolderCreationOptions(folderId: string | null): void {
    this.selectedNormalCreationOptions = [];
    this.subscriptionCollection.folderCreationOptions?.unsubscribe();
    if (folderId) {
      this.subscriptionCollection.folderCreationOptions =
        this._zClientHttpSrv.getHierarchyCreationOptions(folderId)
          .subscribe({
            next: (options: ICreationOption[]) => {
              if (this.selectedFolderId === folderId) {
                this.selectedNormalCreationOptions = (options || []).filter(option => option.sinergiaFolder === false);
              }
            },
            error: () => {
              if (this.selectedFolderId === folderId) {
                this._zUtilitiesSrv.viewSnackBar('error', null);
              }
            }
          });
    }
  }

  /**
   * Use the same new-item state and navigation as the normal list's Create action.
   * The optional parent is only proposed here; the server checks content and addable
   * permissions again when the new item is saved.
   */
  onFolderCreateRequested(request: IFolderCreateRequest): void {
    // The "+" menu can belong to a different folder than the one currently selected.
    this._zStoreSrv.rememberReturnFolderSelection(this.entityName, request.parentId ?? null);
    this._zStoreSrv.bufferCurrentState();
    this._zStoreSrv.setItemState('id', 'create_new');
    this._zStoreSrv.setItemState('entityName', request.entityName);
    // Explicitly clear any previous folder when creating at the root. The same
    // path is used by folder options and by leaf-entity options in the list header.
    this._zStoreSrv.setItemStateParentItem('sinergiaParentId', request.parentId ?? null);
    this._sinergiaSrv.executeNavigate(ITEM_PATH);
  }

  /**
   * Clear filters applied
   */
  doClearFilters(): void {
    // get filters configuration
    const filters = this._zStoreSrv.getClientConfig('research');
    // set filter in the store
    const filtersParameters: IEntitysFilters = cloneDeep(DEFAULT_ENTITYS_FILTERS);
    filtersParameters.search = [];
    const search = {} as IFilter;

    search.id = this.zClientSrv.generateIdFilter(!!filtersParameters.search ? cloneDeep(filtersParameters.search) : undefined);
    search.type = 'system';
    search.rsqlPF = 'entity';
    search.rsqlSF = this.entityConfig.name;
    search.operator = '==';
    search.labelDataMultilingual = {} as IMultilingual;
    search.labelDataMultilingual.it = filters.entity.labelMultilingual.it + COND_SEARCH_MULTILINGUAL[search.operator].it + this.entityConfig.labelMultilingual.it;
    search.labelDataMultilingual.en = filters.entity.labelMultilingual.en + COND_SEARCH_MULTILINGUAL[search.operator].en + this.entityConfig.labelMultilingual.en;
    // @ts-ignore
    filtersParameters.search.push([search]);
    // set condition for view spinner
    this.isLoading = true;
    // clear itemList
    this.itemsList.data = [];
    // set filter in store
    this.applyEntityFilterState(filtersParameters);
  }

  /**
   * Method invoked by the entity table's onScroll event. The next page in the list is requested
   * @param {any} event
   */
  onTableScroll(event: any): void {
    if (this.lastScrollLeft === event.target.scrollLeft) {
      // if the whole list has been loaded, I will not make the call
      if (!this.lastPage) {

        const tableViewHeight = event.target.offsetHeight; // viewport
        const tableScrollHeight = event.target.scrollHeight; // length of all table
        const scrollLocation = event.target.scrollTop; // how far user scrolled

        const bufferLimit = tableScrollHeight - tableViewHeight - SCROLL_BUFFER;
        if (scrollLocation > bufferLimit && !this.isLoading) {
          // this.updateListParams('next');
          // // NOTA: verra effettuata in caso di neccessita di ricaricare non solo la prima pagina ma tutto
          // this._zStoreSrv.setEntitysState(this.entityConfig.name, this.appliedFilters);

          // call WRest ( this.updateListParams('next') non serve, invio solo searchId )
          this.getListPaged();
        }
      }
    } else {
      this.lastScrollLeft = event.target.scrollLeft;
    }
  }

  /**
   * Update list params
   * @param {'start' | 'order' | 'orderDefault'  | 'refresh'} option - operation to do
   */
  updateListParams(option: 'start' | 'order' | 'orderDefault' | 'refresh'): void {
    // delete cache search on framework
    this.killSearchId();

    switch (option) {
      case 'start':
        this.listParams.searchId = null;
        this.listParams.limit = PAGE_STEP;
        break;
      case 'order':
        this.listParams.searchId = null;
        this.listParams.limit = PAGE_STEP;
        break;
      case 'orderDefault':
        this.listParams.searchId = null;
        this.listParams.limit = PAGE_STEP;

        this.appliedFilters.orderBy = 'creationDate';
        this.appliedFilters.type = 'DESC';
        break;
      case 'refresh':
        this.listParams.searchId = null;
        this.listParams.limit = PAGE_STEP;
        break;
    }

    this.appliedFilters.searchId = this.listParams.searchId;
    this.appliedFilters.limit = this.listParams.limit.toString(10);
  }

  /**
   * Save entity config (wsRest)
   */
  private saveUpdateEntityConfig(): void {
    const configProperties: IConfigProperty[] = [];
    for (const property of this.colsManager) {
      const element = {} as IConfigProperty;
      element.propertyName = !property.componentRelatedName ? property.name : property.componentRelatedName;
      element.propertyRelatedName = !!property.componentRelatedName ? property.name : null;
      configProperties.push(element);
    }

    const permanentProperty = this.entityConfig.entityComponentList.filter(elem => !!elem.entityComponentTableConfig && elem.entityComponentTableConfig.hidden === '0');
    for (const property of permanentProperty) {
      const element = {} as IConfigProperty;
      element.propertyName = property.name;
      // @ts-ignore
      element.propertyRelatedName = !!property.entityComponentRelated ? property.entityComponentRelated.name : null;
      configProperties.push(element);
    }

    this.zwEntityHttpSrv.getConfigProperties(configProperties, this.entityName)
      .subscribe(response => {
        this.updateEntityConfig();
      });
  }

  /**
   * Update entity config in store
   */
  private updateEntityConfig(): void {
    this._zClientHttpSrv.getEntities(this.entityName)
      .subscribe((entities: IEntityData[]) => {
        // set validator 'number' for type field long and double
        for (const entity of entities) {
          entity.entityComponentList
            .filter(elem => !!elem.entityComponentFormConfig && (elem.type === 'long' || elem.type === 'double'))
            .map(elem => !!elem.entityComponentFormConfig.validator ?
              elem.entityComponentFormConfig.validator = elem.entityComponentFormConfig.validator + ',number' :
              elem.entityComponentFormConfig.validator = 'number'
            );

          this._zStoreSrv.setEntityConfig(entity.name, entity);
        }
      });
  }

  /**
   * Refresh time sor label updated list
   */
  refreshTimer(): void {
    this._reset.next(void 0);
  }

  /**
   * Set header info for filter applied
   * @return {string}
   */
  doFilterApplied(): string {
    let tableStatus = '';

    if (this.recordsFiltered !== null || this.countItemList !== null) {
      tableStatus = SINERGIA_ENTITY_HEADER_RECORDS_FOUND[this.language] + (this.recordsFiltered === null ?
        '...' :
        '<strong>' + this.recordsFiltered.toString()) + '</strong>' + '/' + (this.countItemList === null ? '...' : '<strong>' + this.countItemList.toString() + '</strong>');
    }

    if (!!this.labelFilterApplied.labelPeriodUpdate) {
      tableStatus += ' * ' + this.labelFilterApplied.labelPeriodUpdate;
    }
    if (!!this.labelFilterApplied.recordsOrderBy) {
      tableStatus += ' * ' + this.labelFilterApplied.recordsOrderBy;
    }
    if (!!this.labelFilterApplied.system && !this.uncleanMode) {
      tableStatus += ' * ' + SINERGIA_ENTITY_HEADER_FILTERS_APPLIED[this.language] + '<strong>' + this.labelFilterApplied.system + '</strong>';
    }
    if (!!this.labelFilterApplied.general) {
      tableStatus += ' * ' + SINERGIA_ENTITY_HEADER_GENERAL_APPLIED[this.language] + '<strong>' + this.labelFilterApplied.general + '</strong>';
    }
    if (!!this.labelFilterApplied.generalEntity) {
      tableStatus += ' * ' + SINERGIA_ENTITY_HEADER_GENERALENTITY_APPLIED[this.language] + '<strong>' + this.labelFilterApplied.generalEntity + '</strong>';
    }
    if (!!this.labelFilterApplied.custom) {
      tableStatus += ' * ' + SINERGIA_ENTITY_HEADER_CUSTOM_APPLIED[this.language] + '<strong>' + this.labelFilterApplied.custom + '</strong>';
    }

    return tableStatus;
  }

  /**
   * Send configuration
   * @param {boolean} event
   */
  doSendConfiguration(event: boolean): void {
    // if opened return or is not entities (send table config only for entities)
    if (!!event || !!this.uncleanMode || !!this.searchResult) {
      return;
    }

    // visible columns and permanent columns from config
    const visibleColumnsConfig = this.entityConfig.entityComponentList // visibili o permanenti
      .filter(elem => !!elem.entityComponentTableConfig && (elem.entityComponentTableConfig.visible === '1' || elem.entityComponentTableConfig.hidden === '0'))
      .map(elem => elem.name);

    const displayColumns = this.displayedColumns.filter(elem => elem !== 'multipleSelection' && elem !== 'favorite' && elem !== 'actions' && elem !== 'openItem');
    // compare length config whit displaycolumns
    if (displayColumns.length !== visibleColumnsConfig.length) {
      this.saveUpdateEntityConfig();
      return;
    }
    // compare columns config whit displaycolumns
    for (const field of visibleColumnsConfig) {
      if (!displayColumns.includes(field)) {
        this.saveUpdateEntityConfig();
        break;
      }
    }
  }

  /**
   * View tooltip text Without Html
   * @param {string} name
   * @param {any} data
   * @return {any}
   */
  doViewWithoutHtml(name: string, data: any): any {
    let value = '';
    if (typeof this.doViewAsText(name, data) === 'string') {
      value = this.doViewAsText(name, data) as string;
    } else {
      value = this.doViewAsText(name, data).toString();
    }
    return this.vievWithoutHTML(value);

  }

  /**
   * ViewCithoutHTML
   */
  vievWithoutHTML(value: string): string {
    const div = document.createElement('div');
    div.innerHTML = value;
    return div.innerText;
  }


  /**
   * View match text
   * @param {string} name
   * @param {any} data
   * @return {string[]}
   */
  doViewMatchText(name, data: any): string[] {
    const value = this.doViewAsText(name, data) as string;

    return !!value ? value.split(',') : null;
  }

  /**
   * Kill searchId from chaching framework
   */
  private killSearchId(): void {
    const token = this._zStoreSrv.getAuth('access_token');
    if (this.appliedFilters?.searchId && token) {
      this._zCommonHttpSrv.getDeleteSearchPaged(this.appliedFilters.searchId)
        .subscribe(response => {
        });
    }
  }

  /**
   * Check column matching filter
   */
  checkColumnMatchFilter(): void {
    // sync dei filtri e di entityTable
    if (!!this.appliedFilters && !!this.tableConfig) {
      const generalTagAssetFilters =
        flattenDeep(this.appliedFilters.search)
          .filter(elem => !!elem.rsqlPF && (elem.rsqlPF === SINERGIA_FILTER_GENERAL_TAG_TYPE || elem.rsqlPF === SINERGIA_FILTER_GENERAL_ASSET_TYPE));
      if (generalTagAssetFilters.length !== 0 && !this.displayedColumns.includes('matchingSearch')) {
        // upgrade table config (add matchingSearch name col)
        this.tableConfig.matchingSearch = cloneDeep(ZW_WIDGET_MATCHING_SEARCH_COL_CONFIG);

        // for entitys workplace not set sticky column
        if (!!this.uncleanMode) {
          this.tableConfig.matchingSearch.fixedPosition = null;
        }
        let columnForInsert;
        if (this.displayedColumns.includes('entityLabelMultilingual')) {
          columnForInsert = 'entityLabelMultilingual';
        } else {
          columnForInsert = 'title';
        }

        for (let [i, column] of Object.entries(this.displayedColumns)) {
          if (column === columnForInsert) {
            this.displayedColumns.splice(Number(i) + 1, 0, 'matchingSearch');
          }
        }
      } else if (generalTagAssetFilters.length === 0 && !this.showFolderTree && this.displayedColumns.includes('matchingSearch')) {
        const index = this.displayedColumns.indexOf('matchingSearch');
        this.displayedColumns.splice(index, 1);
      }
    }
  }

  /**
   * To verify url in spinner
   * @return boolean
   */
  thisRoute(): boolean {
    return this.router.url.includes(HOME_PATH);
  }

  /**
   * Execute entity action
   * @param {IItemAction} action
   */
  async executeEntityAction(action: IItemAction): Promise<void> {
    if (!await this.confirmActionIfRequired(action)) {
      return;
    }

    // init body for exeute action
    let body = {};

    /** preExecution action */
    if (!!this.importedCode[action.name]) {
      if (typeof this.importedCode[action.name]?.preAction === 'function') {
        try {
          const preActionOutcome = await this.executeImportedCode(this.importedCode[action.name]?.preAction);
          // Come nel dettaglio item: false annulla l'azione (conferma rifiutata dall'utente).
          // Negli altri casi il valore resta il body della richiesta, come prima.
          if (preActionOutcome === false) {
            return;
          }
          body = preActionOutcome;
        } catch (error) {
          noop();
        }
      }
    }

    // set condition for view spinner
    // Impostato dopo il preAction, così un eventuale dialog di conferma non ha lo spinner acceso
    // alle spalle mentre l'utente decide.
    this.isLoading = true;

    this._zClientHttpSrv.executeAction(this.entityName, action.name, body)
      .pipe(
        finalize(() => {
          // stop view spinner
          this.isLoading = false;
        })
      )
      .subscribe(async res => {

        /** postExecution action */
        if (!!this.importedCode[action.name]) {
          if (typeof this.importedCode[action.name]?.postAction === 'function') {
            try {
              await this.executeImportedCode(this.importedCode[action.name]?.postAction, res);
            } catch (error) {
              noop();
            }
          }
        }

        this._zStoreSrv.generateEntitysFiltersEvent(); // generate event for all filters -> clientState - current - entitysState
        this._zStoreSrv.generateEntitysStateEvent(); // generate event for entitysState -> clientState - current - entitysState
      });
  }

  /**
   * Chiede all'utente la conferma configurata sull'azione in Admin UI
   * (campo "Messaggio di conferma"). Se il campo è vuoto l'azione procede senza chiedere nulla.
   *
   * @param {IItemAction} action azione che si sta per eseguire
   * @return {Promise<boolean>} true se l'azione può proseguire
   */
  private async confirmActionIfRequired(action: IItemAction): Promise<boolean> {
    if (!action || !action.confirmationMessage || action.confirmationMessage.trim() === '') {
      return true;
    }

    try {
      // Testo già pronto: passato per lingua così il dialogo non lo scambia per
      // una chiave di traduzione.
      const messaggio: IMultilingual = {it: action.confirmationMessage, en: action.confirmationMessage};

      return await this._zSdkSrv.openConfirmDialog(
        'sinergia-client.widget-item.title-confirm',
        messaggio,
        'zs-bg-red'
      );
    } catch (error) {
      // Se la conferma non può essere mostrata l'azione non parte: su un'operazione
      // potenzialmente distruttiva è preferibile bloccare piuttosto che procedere
      // senza il consenso dell'utente.
      return false;
    }
  }

  /**
   * Execute imported code
   * @param action
   * @param params
   */
  async executeImportedCode(action, params = null): Promise<any> {
    try {
      if (!!params) {
        return await action(params);
      } else {
        return await action();
      }
    } catch (error) {
      noop();
    }
  }

  /**
   * Set button hidden for individual action
   * @param {IItemAction} action
   * @return boolean
   */
  isIndividualActionButtonHidden(action: IItemAction): boolean {
    // imported condition for disable
    if (!!this.importedCode[action.name]) {
      if (typeof this.importedCode[action.name].hiddenIf === 'function') {
        try {
          const condition = this.importedCode[action.name].hiddenIf();
          if (condition) {
            return true;
          }
        } catch (error) {
          noop();
        }
      }
    }
    return false;
  }

  /**
   * Set button disable for individual action
   * @param {IItemAction} action
   * @return boolean
   */
  isIdividualActionButtonDisabled(action: IItemAction): boolean {
    // imported condition for disable
    if (!!this.importedCode && !!this.importedCode[action.name]) {
      if (typeof this.importedCode[action.name].disabledIf === 'function') {
        try {
          const condition = this.importedCode[action.name].disabledIf();
          if (condition) {
            return true;
          }
        } catch (error) {
          noop();
        }
      }
    }
    return false;
  }
}
