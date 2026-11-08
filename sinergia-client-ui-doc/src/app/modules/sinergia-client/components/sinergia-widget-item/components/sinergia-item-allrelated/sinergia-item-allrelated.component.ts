import {Component, OnDestroy, OnInit, ViewChild} from '@angular/core';
import {Location} from '@angular/common';
import {Router} from '@angular/router';
import {MatTable, MatTableDataSource} from '@angular/material/table';
import {MatSelectChange} from '@angular/material/select';

// services
import {SinergiaClientHttpService, SinergiaClientManageViewHeaderService} from '../../../../services';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../../../services/sinergia-store.service';
import {SinergiaCommonService} from '../../../../../sinergia-common/services/sinergia-common.service';
import {SinergiaUtilitiesService} from '../../../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaWidgetEntityHttpService} from '../../../sinergia-widget-entity/services/sinergia-widget-entity-http.service';
import {SinergiaClientService} from '../../../../services';
import {SinergiaWidgetEntityService} from '../../../sinergia-widget-entity/services/sinergia-widget-entity.service';
import {SinergiaService} from '../../../../../../services/sinergia.service';
import {SinergiaCommonHttpService} from '../../../../../sinergia-common/services/sinergia-common-http.service';
import {SinergiaWindowOnresizeService} from '../../../../../sinergia-common/services/sinergia-window-onresize.service';

// models
import {
  IComponentConfig,
  IDataPaged,
  IEntityComponent,
  IEntityData,
  IEntitysFilters,
  IFilter,
  IItem,
  ILabelFiltersApplied,
  ISubscriptionCollection,
  ITableConfig
} from '../../../../../../models';

// ext lib
import {cloneDeep, flattenDeep, keyBy} from 'lodash';
import {filter, startWith, switchMap} from 'rxjs/operators';
import {Observable, Subject, timer} from 'rxjs';
import {differenceInHours, differenceInMinutes, differenceInSeconds} from 'date-fns';

// const
import {ITEM_PATH, PAGE_STEP, SCROLL_BUFFER} from '../../../../../../config/config';
import {SUCCESS_UPDATED_ITEMS_LIST} from '../../../../../sinergia-common/config/config';
import {
  GENERAL_ENTITY_FILTER,
  LABEL_FILTER_APPLIED_HOUR_AGO,
  LABEL_FILTER_APPLIED_MIN_AGO,
  LABEL_FILTER_APPLIED_SEC_AGO,
  LABEL_FILTER_APPLIED_UPDATE,
  SINERGIA_ENTITY_HEADER_CUSTOM_APPLIED,
  SINERGIA_ENTITY_HEADER_FILTERS_APPLIED,
  SINERGIA_ENTITY_HEADER_GENERALENTITY_APPLIED,
  SINERGIA_ENTITY_HEADER_ORDER_BY_APPLIED,
  SINERGIA_ENTITY_HEADER_RECORDS_FOUND
} from '../../../../config/config';

@Component({
  selector: 'sinergia-item-allrelated',
  templateUrl: './sinergia-item-allrelated.component.html',
  styleUrls: ['./sinergia-item-allrelated.component.scss']
})
export class SinergiaItemAllrelatedComponent implements OnInit, OnDestroy {
  @ViewChild('entityTable', {static: false}) entityTable: MatTable<any>;
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // current language
  language: string;
  // entity name
  entityName: string;
  // entity name related
  entityRelatedName: string;
  // list of the items related
  relatedItemsList: MatTableDataSource<any>;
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
  // variables for update notation
  private _reset = new Subject();
  timer$: Observable<any>;
  timestamp: Date;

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
  // object label for filters applied
  labelFilterApplied: ILabelFiltersApplied;
  // viewwed cosl in the table (selected cols in the select)
  colsManager: IComponentConfig[];
  // Hide sidenav
  screenWidth: number;

  /**
   * @constructor
   * @param {Router} _router
   * @param {Location} _location
   * @param {SinergiaClientManageViewHeaderService} _zViewHeaderSvr
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaWidgetEntityHttpService} _zwEntityHttpSrv
   * @param {SinergiaClientService} _zClientSrv
   * @param {SinergiaClientHttpService} _zClientHttpSrv
   * @param {SinergiaCommonService} _zCommonSvr
   * @param {SinergiaWidgetEntityService} _zwEntitySrv
   * @param {SinergiaService} _sinergiaSrv
   * @param {SinergiaCommonHttpService} _zCommonHttpSrv
   * @param {SinergiaWindowOnresizeService} _zWindowOnResizeSrv
   */
  constructor(private _router: Router,
              private _location: Location,
              private _zViewHeaderSvr: SinergiaClientManageViewHeaderService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zwEntityHttpSrv: SinergiaWidgetEntityHttpService,
              private _zClientSrv: SinergiaClientService,
              private _zClientHttpSrv: SinergiaClientHttpService,
              private _zCommonSvr: SinergiaCommonService,
              private _zwEntitySrv: SinergiaWidgetEntityService,
              private _sinergiaSrv: SinergiaService,
              private _zCommonHttpSrv: SinergiaCommonHttpService,
              private _zWindowOnResizeSrv: SinergiaWindowOnresizeService) {

    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.flagViewNotification = true;
    this.lastPage = true;

    this.timer$ = this._reset.pipe(
      startWith(0),
      switchMap(() => timer(0, 15000))
    );
    this.timestamp = new Date();

    // table's config
    this.tableConfig = {} as ITableConfig;
    this.displayedColumns = [];
    this.filteredValue = '';
    this.lastScrollLeft = 0;

    // get current language
    this.language = this._zLocaleSrv.getCurrentLanguage();

    // get entityName
    this.entityRelatedName = this._zStoreSrv.getCurrentStateProperty('entityName') as string;
    // get entityName
    this.entityName = this.entityRelatedName.split('_')[0];

    // init label filters
    this.labelFilterApplied = this._zUtilitiesSrv.resetLabelEntityFilter();

    // init dataSource of the table
    this.relatedItemsList = new MatTableDataSource<any>();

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

    // get entity configuration -> in clientConfig//entities or clientConfig/widgets
    const entityCnfg = this._zwEntitySrv.getEntityConfiguration(this.entityName);
    // if not exists in store
    if (!entityCnfg) {
      this._zClientHttpSrv.getEntities(this.entityName)
        .subscribe((missingEntities: any) => {
            // set validator 'number' for type field long and double
            for (const entity of missingEntities) {
              entity.entityComponentList
                .filter(elem => !!elem.entityComponentFormConfig && (elem.type === 'long' || elem.type === 'double'))
                .map(elem => !!elem.entityComponentFormConfig.validator ?
                  elem.entityComponentFormConfig.validator = elem.entityComponentFormConfig.validator + ',number' :
                  elem.entityComponentFormConfig.validator = 'number'
                );

              this._zStoreSrv.setEntityConfig(this.entityName, entity);
            }
          });
    }

    // subscription to receive the config entities
    this.subscriptionCollection.getEntitiesConfig =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'entities', this.entityName])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (response: IEntityData) => {
          this.entityConfig = response;
          this.setEntityConfiguration();
        });

    // subscription to receive the filters
    this.subscriptionCollection.getFilters =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'entitysState', this.entityRelatedName])
        .pipe(filter(value => value !== null))
        .subscribe((entitysFilters: IEntitysFilters) => {
          if (!!entitysFilters) {
            this.labelFilterApplied = this._zUtilitiesSrv.resetLabelEntityFilter();
            this._zUtilitiesSrv.buildFilterLabel(cloneDeep(entitysFilters.search) as IFilter[], this.labelFilterApplied);
            this.labelFilterApplied.labelPeriodUpdate = '';
            this.timestamp = new Date();
            this.refreshTimer();
            this.receiveFilters(entitysFilters);
          }
        });

    // subscription at timer for header
    this.subscriptionCollection.timer$ =
      this.timer$
        .subscribe(val => {
          let result = differenceInSeconds(new Date(), this.timestamp);
          if (!!result) {
            if (result < 60) {
               this.labelFilterApplied.labelPeriodUpdate = LABEL_FILTER_APPLIED_UPDATE[this.language] + result + LABEL_FILTER_APPLIED_SEC_AGO[this.language];
            }
            else if (result < 3600) {
              result = differenceInMinutes(new Date(), this.timestamp);
              this.labelFilterApplied.labelPeriodUpdate = LABEL_FILTER_APPLIED_UPDATE[this.language] + result + LABEL_FILTER_APPLIED_MIN_AGO[this.language];
            }
            else {
              result = differenceInHours(new Date(), this.timestamp);
              this.labelFilterApplied.labelPeriodUpdate = LABEL_FILTER_APPLIED_UPDATE[this.language] + result + LABEL_FILTER_APPLIED_HOUR_AGO[this.language];
            }
          }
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
   * Process entities/widget configuration
   */
  setEntityConfiguration(): void {
    if (this.entityConfig) {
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

      // set colsManager property hidden === '1' -> column hideaway
      this.colsManager = (Object.values(this.tableConfig) as any).filter(elem => elem.hidden === '1'); // old persistent

      this.displayedColumns =
        (Object.values(this.tableConfig) as any).filter(elem => elem.visible === '1')
          .map(elem => elem.name);
    }
  }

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

    // get general filter if exist
    const general = this._zClientSrv.getGeneralFilteredValue(filters.search);
    if (!!general) {
      this.filteredValue = general;
    }
    else {
      this.filteredValue = '';
    }

    // set order of the filter
    if (!!this.appliedFilters.orderBy && !!this.appliedFilters.type) {
      this.listParams.sortActive = this.appliedFilters.orderBy.split('_')[0];
      this.listParams.sortDirection = this.appliedFilters.type.toLocaleLowerCase();

      // piece of the header info for order
      if (!!this.tableConfig[this.appliedFilters.orderBy.split('_')[0]]) {
        this.labelFilterApplied.recordsOrderBy = SINERGIA_ENTITY_HEADER_ORDER_BY_APPLIED[this.language]
          + ' ' + this.tableConfig[this.appliedFilters.orderBy.split('_')[0]].labelMultilingual[this.language]
          + ' (' + this.appliedFilters.type + ')';
      }

    }

    // post for get searchId
    if (this.appliedFilters.searchId === null) {
      // update info with .../n
      this.recordsFiltered = null;
      // update info with n/...
      this.countItemList = null;


      this.subscriptionCollection.getSearchPaged =
        this._zwEntityHttpSrv.postSearchPaged(filters, this.entityName)
          .subscribe((searchId: string) => {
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
   * Get record of list
   */
  getListPaged(): void {

    // set condition for view spinner
    this.isLoading = true;

    this.subscriptionCollection.getSearchPaged =
      this._zwEntityHttpSrv.getSearchPaged(this.appliedFilters.searchId)
        .subscribe((response: IDataPaged) => {
            if (this.recordsFiltered === null) {
              this.relatedItemsList.data = response.items;

              // view success snackbar
              if (!this.flagViewNotification) {
                this._zUtilitiesSrv.viewSnackBar('done', SUCCESS_UPDATED_ITEMS_LIST);
              }
            } else {
              this.relatedItemsList.data = this.relatedItemsList.data.concat(response.items);
            }
            // render rows
            this.entityTable.renderRows();
            // update searchId in the filters
            this.lastPage = response.lastPage;
            // set count of record filtered
            this.recordsFiltered = this.relatedItemsList.data.length;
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
   * Go to previous page
   */
  doPreviousPage(): void {

    // reset filter default (base & item ==0 ) set entity's filters
    const filters: IEntitysFilters = this._zStoreSrv.getEntitysState(this.entityRelatedName);
    const flatFilters: IFilter[] = flattenDeep(filters.search);
    // verify filter type to remove
    const typesToRemove = flatFilters.filter(elem => elem.type !== 'base').map(elem => elem.type);
    for (const type of typesToRemove) {
      // remove filters non base
      this._zCommonSvr.removeArrayElem(type, filters.search, 'type');
    }

    this._location.back();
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
      tableStatus = (this.recordsFiltered === null ?
        '...' :
        this.recordsFiltered.toString()) + '/' + (this.countItemList === null ? '...' : this.countItemList.toString()) + SINERGIA_ENTITY_HEADER_RECORDS_FOUND[this.language];
    }
    if (!!this.labelFilterApplied?.labelPeriodUpdate) {
      tableStatus += ' * ' + this.labelFilterApplied.labelPeriodUpdate;
    }
    if (!!this.labelFilterApplied?.recordsOrderBy) {
      tableStatus += ' * ' + this.labelFilterApplied.recordsOrderBy;
    }
    if (!!this.labelFilterApplied?.system) {
      tableStatus += ' * ' + SINERGIA_ENTITY_HEADER_FILTERS_APPLIED[this.language] + this.labelFilterApplied.system;
    }
    if (!!this.labelFilterApplied?.generalEntity) {
      tableStatus += ' * ' + SINERGIA_ENTITY_HEADER_GENERALENTITY_APPLIED[this.language] + this.labelFilterApplied.generalEntity;
    }
    if (!!this.labelFilterApplied?.custom) {
      tableStatus += ' * ' + SINERGIA_ENTITY_HEADER_CUSTOM_APPLIED[this.language] + this.labelFilterApplied.custom;
    }

    return tableStatus;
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
    this.receiveFilters(this.appliedFilters);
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
    this._zStoreSrv.setEntitysState(this.entityRelatedName, this.appliedFilters);
  }

  /**
   * Hidden icon for clear input filter value
   * @return boolean
   */
  doClearFilterIconHidden(): boolean {
    return !this.filteredValue;
  }

  /**
   * Clear filter value of the table
   */
  doClearFilterValue(): void {
    this.filteredValue = '';
    this.applyFilter();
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

      this._zStoreSrv.setEntitysState(this.entityRelatedName, this.appliedFilters);
    }
  }

  /**
   * Goto details of the selected item
   * @param {IItem} item
   */
  doViewItemDetails(item: IItem): void {

    this._zStoreSrv.bufferCurrentState();

    // set in the store id item & id entity to view
    // item id to view
    this._zStoreSrv.setItemState('id', item.data.jcrUUID);
    // save entityName of Item in store
    this._zStoreSrv.setItemState('entityName', item.data.entityJcrName);

    // set in the store empty action and only visible permissions for form
    this._zStoreSrv.setItemState('formActions', []);
    const permissions = {
      visible: true,
      writable: false,
      removable: false,
      addable: false
    };
    this._zStoreSrv.setItemState('formPermissions', permissions);

    // navigate to item details
    this._sinergiaSrv.executeNavigate(ITEM_PATH);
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
        .subscribe(response => {
        });
    }
  }
}
