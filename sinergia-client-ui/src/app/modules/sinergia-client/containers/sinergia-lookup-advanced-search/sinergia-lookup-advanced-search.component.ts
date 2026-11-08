import {Component, OnDestroy, OnInit, ViewChild} from '@angular/core';
import {Location} from '@angular/common';
import {MatTable, MatTableDataSource} from "@angular/material/table";
import {MatSelectChange} from "@angular/material/select";

// services
import {SinergiaClientHttpService, SinergiaClientManageViewHeaderService, SinergiaClientService} from '../../services';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaWidgetEntityHttpService} from '../../components/sinergia-widget-entity/services/sinergia-widget-entity-http.service';
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaWidgetEntityService} from '../../components/sinergia-widget-entity/services/sinergia-widget-entity.service';
import {SinergiaCommonHttpService} from '../../../sinergia-common/services/sinergia-common-http.service';
import {SinergiaWindowOnresizeService} from '../../../sinergia-common/services/sinergia-window-onresize.service';

// models
import {IComponentConfig, IDataPaged, IEntityComponent, IEntityData, IEntitysFilters, IItem, IPropertySelectionModelCollection,
  ISubscriptionCollection, ITableConfig, PropertySelectionModel} from '../../../../models';

// const
import {PAGE_STEP, SCROLL_BUFFER} from '../../../../config/config';
import {SUCCESS_UPDATED_ITEMS_LIST} from '../../../sinergia-common/config/config';
import {
  NAME_ENTITY_SEARCH_RESULT, ZW_LOOKUP_ACTIONS_COL_CONFIG, ZW_ENTITY_COMMON_ACTIONS_COL_CONFIG, ZW_WIDGET_ENTITY_NAME_COL_CONFIG, GENERAL_ENTITY_FILTER
} from '../../config/config';

// ext libs
import {cloneDeep, flattenDeep, keyBy} from 'lodash';
import {filter} from 'rxjs/operators';
import {ILookupTargetType} from '../../components/sinergia-widget-entity/services/lookup-search-filters.util';

@Component({
  selector: 'sinergia-lookup-advanced-search',
  templateUrl: './sinergia-lookup-advanced-search.component.html',
  styleUrls: ['./sinergia-lookup-advanced-search.component.scss']
})
export class SinergiaLookupAdvancedSearchComponent implements OnInit, OnDestroy {
  @ViewChild('lookupTable', {static: false}) entityTable: MatTable<any>;
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // current language
  language: string;
  // entity name
   entityName: string | string[];
  // entity of lookup field
  entityLookupField: string;
  // field name
  fieldName: string;
  // entity name related
  entitiesLookupName: string;
  // determinate multiplicity for field lookup
  multiplicityGreaterThanOne: boolean;
  // list of the items related
  advancedViewItemsList: MatTableDataSource<any>;
  // config of the entity
  entityConfig: IEntityData;
  // table config
  tableConfig: ITableConfig;
  // cols to display
  displayedColumns: string[];
  // filters for the paginations
  appliedFilters: IEntitysFilters;
  // flag View Notification
  flagViewNotification: boolean;
  // spinner flag
  isLoading: boolean;
  // linkable types of the property (with configs), for the filter panel; [] until loaded
  lookupTargets: ILookupTargetType[] = [];
  private _targetsRequest = 0;

  // params of the list - offset, limit, count
  listParams: any;
  lastScrollLeft: number;

  // Info in the header
  // filtered value
  filteredValue: string;
  // records filtered (number of items showed in the table)
  recordsFiltered: number;
  // count of length item list
  countItemList: number;
  // last page of list
  lastPage: boolean;
  // all selections are grouped in here
  selectionGroup: IPropertySelectionModelCollection;
  // viewwed cosl in the table (selected cols in the select)
  colsManager: IComponentConfig[];
  // Hide sidenav
  screenWidth: number;

  /**
   * @constructor
   * @param {Location} _location
   * @param {SinergiaClientManageViewHeaderService} _zViewHeaderSvr
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaWidgetEntityHttpService} _zwEntityHttpSrv
   * @param {SinergiaClientService} _zClientSrv
   * @param {SinergiaClientHttpService} _zClientHttpSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaWidgetEntityService} _zwEntitySrv
   * @param {SinergiaCommonHttpService} _zCommonHttpSrv
   * @param {SinergiaWindowOnresizeService} _zWindowOnResizeSrv
   */
  constructor(private _location: Location,
              private _zViewHeaderSvr: SinergiaClientManageViewHeaderService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private _zwEntityHttpSrv: SinergiaWidgetEntityHttpService,
              private _zClientSrv: SinergiaClientService,
              private _zClientHttpSrv: SinergiaClientHttpService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zwEntitySrv: SinergiaWidgetEntityService,
              private _zCommonHttpSrv: SinergiaCommonHttpService,
              private _zWindowOnResizeSrv: SinergiaWindowOnresizeService) {

    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.flagViewNotification = true;
    this.lastPage = true;

    // table's config
    this.tableConfig = {} as ITableConfig;
    this.displayedColumns = [];
    this.selectionGroup = {};
    this.filteredValue = '';
    this.lastScrollLeft = 0;

    // get current language
    this.language = this._zLocaleSrv.getCurrentLanguage();

    // get entityName for lookup
    this.entitiesLookupName = this._zStoreSrv.getCurrentStateProperty('entityName') as string;

    // get name field
    this.fieldName = this._zStoreSrv.getItemState('lookupPropertyName');

    // entity name of the item !!!!
    this.entityLookupField = this._zStoreSrv.getItemState('lookupEntityName');

    // set from multiplicity of field config
    const entityConfig = this._zStoreSrv.getEntityConfig(this.entityLookupField);
    this.multiplicityGreaterThanOne = entityConfig.entityComponentList
                                      .filter(elem => elem.name === this.fieldName)
                                      .map(elem => elem.multeplicity)[0] > 1;

    // init dataSource of the table
    this.advancedViewItemsList = new MatTableDataSource<any>();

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
    // Defer header hide to avoid NG0100 (changing parent binding mid-CD cycle)
    setTimeout(() => this._zViewHeaderSvr.setViewHeaderApp(false), 0);

    // subscription for entitysState/entitiesLookupName (filters)
    this.subscriptionCollection.getFilters =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'entitysState', this.entitiesLookupName])
        .pipe(filter(value => value !== null))
        .subscribe((entitysFilters: IEntitysFilters) => {
          if (!!entitysFilters) {

            // get table config
            if (this.entitiesLookupName.includes(NAME_ENTITY_SEARCH_RESULT)) {

              // get config from widgets serachResult for more entities
              this.entityConfig = this._zStoreSrv.getWidgetConfig(NAME_ENTITY_SEARCH_RESULT);
              this.entityName =
                flattenDeep(entitysFilters.search)
                  .filter(elem => elem.rsqlPF === 'entity')
                  .map(elem => elem.rsqlSF);
            }
            else {
              this.entityName =
                flattenDeep(entitysFilters.search)
                  .filter(elem => elem.rsqlPF === 'entity')
                  .map(elem => elem.rsqlSF)[0] as string;

              // get config from entity/widgets or add new config in widgets
              this.entityConfig = this._zwEntitySrv.getEntityConfiguration(this.entityName);
            }
            // build table
            if (!!this.entityConfig) {
              this.setEntityConfiguration();
            }
            else {
              this._zClientHttpSrv.getEntities(this.entityName as string)
                .subscribe((missingEntities: any) => {
                  // set validator 'number' for type field long and double
                  for (const entity of missingEntities) {
                    entity.entityComponentList
                      .filter(elem => !!elem.entityComponentFormConfig && (elem.type === 'long' || elem.type === 'double'))
                      .map(elem => !!elem.entityComponentFormConfig.validator ?
                        elem.entityComponentFormConfig.validator = elem.entityComponentFormConfig.validator + ',number' :
                        elem.entityComponentFormConfig.validator = 'number'
                      );

                    // @ts-ignore
                    this._zStoreSrv.setEntityConfig(this.entityName, entity);
                  }
                });
            }
            this.receiveFilters(entitysFilters);
          }
        });

    this.loadLookupTargets();

    // subscription for new widget configurations
    this.subscriptionCollection.getEntityConfig =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'entities', this.entityName as string])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (response: IEntityData) => {
          this.entityConfig = response;
          this.setEntityConfiguration();
        });
  }

  /**
   * Resolve the linkable types of the current property (server-side, with includeDescendants)
   * and their configurations, only for the filter panel. A failure leaves the widget fields only.
   */
  loadLookupTargets(): void {
    const request = ++this._targetsRequest;
    this.subscriptionCollection.getLookupTargets?.unsubscribe();
    this.subscriptionCollection.getLookupTargets =
      this._zwEntityHttpSrv.postSearchPaged({search: []} as any, this.entityLookupField, undefined, {
        entityType: this.entityLookupField,
        propertyName: this.fieldName,
        targetsOnly: true
      }).subscribe({
        next: (rows: any) => {
          if (request !== this._targetsRequest || !Array.isArray(rows)) { return; }
          const metas = rows.map(r => r?.data ?? r).filter(m => !!m?.entityName);
          if (metas.length === 0) { this.lookupTargets = []; return; }
          this._zClientHttpSrv.getEntities(metas.map(m => m.entityName).join(','))
            .subscribe({
              next: (configs: any[]) => {
                if (request !== this._targetsRequest) { return; }
                const byName = keyBy(configs || [], 'name');
                this.lookupTargets = metas.map(m => ({
                  entityName: m.entityName,
                  includeDescendants: m.includeDescendants === true,
                  descendant: m.descendant === true,
                  entityConfig: byName[m.entityName]
                }));
              },
              error: () => { if (request === this._targetsRequest) { this.lookupTargets = []; } }
            });
        },
        error: () => { if (request === this._targetsRequest) { this.lookupTargets = []; } }
      });
  }

  ngOnDestroy(): void {
    // delete cache search on framework
    this.killSearchId();
    // set configuration for view header app
    this._zViewHeaderSvr.setViewHeaderApp(true);

    // .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Receive filters fot Wsrest
   * @param {IEntitysFilters} filters - filters of the specific entity type
   */
  receiveFilters(filters: IEntitysFilters): void {
    if (!filters) {
      return;
    }


    // set condition for view spinner
    this.isLoading = true;

    // kill serachId into cache framework
    this.killSearchId();

    this.appliedFilters = cloneDeep(filters);
    // A cached generic search must never be reused as a verified lookup.
    this.appliedFilters.searchId = null;
    // Do not leave old, selectable results visible if the current lookup fails.
    this.advancedViewItemsList.data = [];
    this.lastPage = true;
    if (this.tableConfig) {
      this.clearSelectionMasterToogle();
    }

    // get general filter if exist
    const general = this._zClientSrv.getGeneralFilteredValue(filters.search);
    if (!!general) {
      this.filteredValue = general;
    }
    else {
      this.filteredValue = '';
    }

    // post for get searchId
    if (this.appliedFilters.searchId === null) {
      // update info with .../n
      this.recordsFiltered = null;
      // update info with n/...
      this.countItemList = null;

      this.subscriptionCollection.getSearchPaged =
        this._zwEntityHttpSrv.postSearchPaged(this.appliedFilters, this.entityLookupField, undefined, {
          entityType: this.entityLookupField,
          propertyName: this.fieldName,
          charactersToSearch: this.filteredValue
        })
          .subscribe((data: any) => {
              // The engine-native contract returns the complete authorized list.
              // Only the legacy paged contract supplies a searchId.
              if (Array.isArray(data)) {
                this.advancedViewItemsList.data = data;
                this.countItemList = data.length;
                this.recordsFiltered = data.length;
                this.lastPage = true;
                this.isLoading = false;
                this.flagViewNotification = false;
                this.entityTable?.renderRows();
                return;
              }
              const searchId = typeof data === 'string' ? data : data?.searchId;
              if (!searchId) {
                this.isLoading = false;
                this._zUtilitiesSrv.viewSnackBar('error', {
                  it: 'Risposta ricerca riferimenti non valida', en: 'Invalid reference search response'
                });
                return;
              }
              // update searchId in the filters
              this.appliedFilters.searchId = searchId;

              // do rest for get count
              this.subscriptionCollection.getSearchCount =
                this._zwEntityHttpSrv.getSearchCount(this.appliedFilters.searchId)
                  .subscribe(result => {
                    this.countItemList = result;
                  });

              // do rest for get list
              this.getListPaged();
            },
            (err) => {
              // set condition stop spinner
              this.isLoading = false;
            });
    }
  }

  /**
   * Get itemList paged
   */
  getListPaged(): void {
    if (!this.appliedFilters?.searchId) {
      return;
    }
    // set condition for view spinner
    this.isLoading = true;

    this.subscriptionCollection.getSearchPaged =
      this._zwEntityHttpSrv.getSearchPaged(this.appliedFilters.searchId)
        .subscribe((response: IDataPaged) => {
            if (this.recordsFiltered === null) {
              this.advancedViewItemsList.data = response.items;

              // view success snackbar
              if (!this.flagViewNotification) {
                this._zUtilitiesSrv.viewSnackBar('done', SUCCESS_UPDATED_ITEMS_LIST);
              }
            } else {
              this.advancedViewItemsList.data = this.advancedViewItemsList.data.concat(response.items);
            }
            // render rows
            this.entityTable.renderRows();
            // update searchId in the filters
            this.lastPage = response.lastPage;
            // set count of record filtered
            this.recordsFiltered = this.advancedViewItemsList.data.length;
            // set condition stop spinner
            this.isLoading = false;
            // set value of flagViewNotification false
            this.flagViewNotification = false;
          },
          (err) => {
            // set condition stop spinner
            this.isLoading = false;
          });
  }

  /**
   * Go to previous page
   */
  doPreviousPage(): void {
    this._location.back();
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
    this.appliedFilters.search = this._zClientSrv.delGeneralFilteredValue(this.appliedFilters.search) as any;
    const idFilter = this._zClientSrv.generateIdFilter(!!this.appliedFilters.search ? cloneDeep(this.appliedFilters.search) : undefined);

    if (this.filteredValue) {
      const generalEntityFilter = {
        id: idFilter,
        type:  GENERAL_ENTITY_FILTER,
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
    this._zStoreSrv.setEntitysState(this.entitiesLookupName, this.appliedFilters);
  }

  /**
   * Refresh dataset of component
   */
  doRefreshData(): void {
    // set value of flagViewNotification true
    this.flagViewNotification = true;

    this.updateListParams('refresh');
    // // NOTA: verra effettuata in caso di neccessita di ricaricare non solo la prima pagina ma tutto
    // this.zStoreSrv.setEntitysState(this.entityConfig.name, this.appliedFilters);
    this.receiveFilters(this.appliedFilters);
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
          // this.zStoreSrv.setEntitysState(this.entityConfig.name, this.appliedFilters);

          // call WRest ( this.updateListParams('next') non serve, invio solo searchId )
          this.getListPaged();
        }
      }
    }
    else {
      this.lastScrollLeft = event.target.scrollLeft;
    }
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
          this.updateListParams('order');
        } else {
          // order by default
          this.updateListParams('orderDefault');
        }
      } else {
        this.updateListParams('orderDefault');
      }
      this._zStoreSrv.setEntitysState(this.entitiesLookupName, this.appliedFilters);
    }
  }

  /**
   * Process entities/widget configuration
   */
  setEntityConfiguration(): void {
    if (!!this.entityConfig) {
      this.tableConfig =
        keyBy(this.entityConfig.entityComponentList
          .filter(elem => elem.entityComponentTableConfig !== null && elem.entityComponentTableConfig.entityTableColumn === '1')
          .map(
            elem => {
              const prop = {
                name: elem.name
              } as any;

              // NOTA !!! Responsabilità di Alexandr
              // Per le property visualizzate nella tabella veranno considerate ‘.type’ di ‘entityComponentTableConfig’,
              // e non di ‘entityComponentWidget’, perche ultimi esprimono il tipo elemento html, non come visualizzare il dato nella tabella.
              // Nella gestione del Form il type di  ‘entityComponentWidget’ prevarrà su ‘entityComponentFormConfig’,
              // perche contiene ulteriori informazioni per form, necessarie , e che non sono presenti nel ‘entityComponentFormConfig’.
              // Tutto questo casino, dovuto a 4 property ‘entityComponent……’, che gentilmente ci ritorna il BE tanto additato (WR)

              // NOTA!!!
              // esclusione: solo per il type date verra consultato 'entityComponentWidget' per prendere la property 'datePattern'
              if (elem.type === 'datetime') {
                if (elem.entityComponentWidget && elem.entityComponentWidget.datePattern) {
                  prop.datePattern = elem.entityComponentWidget.datePattern;
                }
                else {
                  prop.datePatter = null;
                }
              }

              // controll if elem has related elem
              if (elem.idComponentRelated && !isNaN(elem.idComponentRelated)) {
                prop.componentRelatedName = elem.name;
                // get config of related property name
                prop.name = (elem.entityComponentRelated as IEntityComponent).name;
              }

              return Object.assign(prop, elem.entityComponentTableConfig);
            }), 'name');

      this.displayedColumns =
        (Object.values(this.tableConfig) as any).filter(elem => elem.visible === '1')
          .map(elem => elem.name);
    }

    // check entity name column
    if (this.entitiesLookupName.includes(NAME_ENTITY_SEARCH_RESULT)) {
      // upgrade table config (add entity name col)
      this.tableConfig.entityLabelMultilingual = cloneDeep(ZW_WIDGET_ENTITY_NAME_COL_CONFIG);

      // not set sticky column
      this.tableConfig.entityLabelMultilingual.fixedPosition = null;


      for (const [i, column] of Object.entries(this.displayedColumns)) {
        if (column === 'title') {
          this.displayedColumns.splice( Number(i + 1), 0, 'entityLabelMultilingual');
        }
      }
    }

    // check common actions column
    if (!!this.multiplicityGreaterThanOne) {
      // upgrade table config (add check col for common actions)
      this.tableConfig.multipleSelection = ZW_ENTITY_COMMON_ACTIONS_COL_CONFIG;
      this.displayedColumns.unshift('multipleSelection'); // commonAction
    }

    // column actions in always visible for lookup advanced view list component
    // upgrade table config (add select col for actions)
    this.tableConfig.actions = cloneDeep(ZW_LOOKUP_ACTIONS_COL_CONFIG);
    this.displayedColumns.push('actions');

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
    return this.advancedViewItemsList.data.length !== 0 && this.advancedViewItemsList.data.length === this.selectionGroup[name].selection.selected.length;
  }

  /**
   * Selects all rows (by specific key), if they are not all selected; otherwise clear selection on specific col
   * @param {string} name
   */
  doColMasterToggle(name: string): void {
    this.doIsAllSelected(name) ?
      this.selectionGroup[name].selection.clear() : this.advancedViewItemsList.data.map(row => this.selectionGroup[name].selection.select(row));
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
        this.selectionGroup[elem.name] = new PropertySelectionModel(null, true); });
  }

  /**
   * Method that finds the actions in common among the selected elements
   * @param {string} name
   * @param {any} row
   */
  toogleRowselected(name: string, row?: any) : void{
    // check if selection exist
    if (!this.selectionGroup[name]) {
      return;
    }
    // toggle row
    if (row) {
      this.selectionGroup[name].selection.toggle(row);
    }
  }

  /**
   * Method that finds the actions in common among the selected elements
   */
  doInsertAllItemsSelected(): void {
    if (this.selectionGroup.multipleSelection.selection.selected.length > 0) {
      const data =
        this.selectionGroup.multipleSelection.selection.selected
          .map(elem => {
            // mark item as new insert
            elem.data.isNew = true;
            return elem.data;
          });
      this._zStoreSrv.setBufferItemReferencedInfo(this.entitiesLookupName, data);
      // go to item details
      this._location.back();
    }
  }

  /**
   * Method that finds the actions in common among the selected elements
   * @param {IItem} item - selected item insert in lookup
   */
  doInsertItemSelected(item: IItem): void{
    // mark item as new insert
    item.data['isNew'] = true;

    if (!!this.multiplicityGreaterThanOne) {
      this._zStoreSrv.setBufferItemReferencedInfo(this.entitiesLookupName, [item.data]);
    }
    else {
      this._zStoreSrv.setBufferItemReferencedInfo(this.entitiesLookupName, item.data);
    }

    // go to item details
    this._location.back();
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
        if (elem.fixedPosition === 'start') {
          if (elem.name === 'entityLabelMultilingual') {
            continue;
          }
          displayedColumnsTmp.unshift(elem.name);
        }
        else {
          displayedColumnsTmp.push(elem.name);
        }
      }
    }

    this.displayedColumns = displayedColumnsTmp;
  }


  /**
   * Kill searchId from chaching framework
   */
  private killSearchId(): void {
    const token = this._zStoreSrv.getAuth('access_token');
    if(this.appliedFilters?.searchId && token) {
      this._zCommonHttpSrv.getDeleteSearchPaged(this.appliedFilters.searchId)
        .subscribe(response => { });
    }
  }
}
