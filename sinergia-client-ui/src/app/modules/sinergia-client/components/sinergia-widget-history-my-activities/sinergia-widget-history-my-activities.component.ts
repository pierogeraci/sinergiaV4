import {Component, OnDestroy, OnInit, ViewEncapsulation} from '@angular/core';
import {Router} from '@angular/router';

// service
import {SinergiaWidgetHistoryMyActivitiesHttpService} from './services/sinergia-widget-history-my-activities-http.service';
import {SinergiaClientService} from '../../services';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';
import {SinergiaService} from '../../../../services/sinergia.service';

// model
import {
  ISubscriptionCollection,
  IEntitiesConfig,
  IEntitysFilters,
  IHistories,
  IEntityData
} from '../../../../models';

// const
import {DEFAULT_WIDGET_HEADER, ITEM_PATH, PAGE_STEP, SCROLL_BUFFER} from '../../../../config/config';

// ext lib
import {filter} from 'rxjs/operators';
import {cloneDeep} from 'lodash';

@Component({
  selector: 'sinergia-widget-history-my-activities',
  templateUrl: './sinergia-widget-history-my-activities.component.html',
  styleUrls: ['./sinergia-widget-history-my-activities.component.scss'],
  encapsulation: ViewEncapsulation.None  // Disabilita l'incapsulamento
})
export class SinergiaWidgetHistoryMyActivitiesComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // history list of activities
  activities: IHistories[];
  // entities configuration
  entities: IEntitiesConfig;
  // current language
  language: string;
  // id Entity
  entityName: string;
  // configuration entity
  config: IEntityData;
  // default filter obj
  entitysState: IEntitysFilters;
  // loading state
  isLoading: boolean;
  // global spinner flag
  hideSpinner: boolean;
  // true when the last paged request failed: "empty" must depend on totalElements, not on a failure
  loadError: boolean;

  // const color default for icon
  colorDefault = '#777';

  // pagination
  // last scroll left
  lastScrollLeft: number;
  listParams: any;

  /**
   * Widget History my activities
   * @constructor
   * @param {Router} router
   * @param {SinergiaWidgetHistoryMyActivitiesHttpService} zwHistoryMyActHttpSrv
   * @param {SinergiaClientService} zClientSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner
   * @param {SinergiaService} _sinergiaSrv
   */
  constructor(private router: Router,
              private zwHistoryMyActHttpSrv: SinergiaWidgetHistoryMyActivitiesHttpService,
              private zClientSrv: SinergiaClientService,
              private zLocaleSrv: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService,
              private _sinergiaSrv: SinergiaService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.activities = [];
    this.entityName = 'userHistory';
    this.isLoading = false;
    this.hideSpinner = true;
    this.loadError = false;

    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();

    this.lastScrollLeft = 0;
    // list params
    this.listParams = {
      offset: 0,          // from
      limit: PAGE_STEP,   // number of items required
      totalElements: 0    // tot elements
    };
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // subsription to receive widegts config
    this.subscriptionCollection.getWidgetsConfig =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'widgets', this.entityName])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (response: IEntityData) => {
          if (!!response) {
            this.config = response;

            this.entitysState = cloneDeep(DEFAULT_WIDGET_HEADER);
            this.updateListParams('start');
            // set filter in store
            this._zStoreSrv.setEntitysState(this.entityName, this.entitysState);
          }
        });

    // subscription to receive filter applied from others component
    this.subscriptionCollection.getFilters =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'entitysState', this.entityName])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (response: IEntitysFilters) => {
          this.entitysState = cloneDeep(response);
          this.getHistoriesPaged();
        });

    this.subscriptionCollection.fullPageSpinner =
      this._zCheckViewSpinner.getViewSpinnerFullPage$()
        .subscribe(responce => {
          this.hideSpinner = !responce;
        });
  }

  ngOnDestroy(): void {
    // effettua .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Get History my activities list
   */
  getHistoriesPaged(): void {
    if (this.isLoading) { return; }
    if (this.config && this.entitysState) {
      // set condition for view spinner
      this.isLoading = true;
      this.loadError = false;
      this.subscriptionCollection.getStoryList =
        this.zwHistoryMyActHttpSrv.getHistoriesPaged(this.entitysState)
          .subscribe(
            (response) => {
              this.activities = this.activities.concat(response.content);
              this.listParams.totalPages = response.totalPages;
              this.listParams.totalElements = response.totalElements;
              // set condition for stop spinner
              this.isLoading = false;
            },
            (err) => {
              // request failed: the list is not "empty", the history could not be read
              this.loadError = true;
              // set condition for stop spinner
              this.isLoading = false;
            });
    }
  }

  /**
   * Navigate to item
   * @param {IHistories} activity
   */
  doViewItemDetails(activity: IHistories): void {
    if (!activity.idDataAssociated || !activity.additionalData?.entityJcrName) { return; }
    this._zStoreSrv.bufferCurrentState();

    // set in the store id item & id entity to view
    this._zStoreSrv.setItemState('id', activity.idDataAssociated);
    // save entityName of Item in store
    this._zStoreSrv.setItemState('entityName', activity.additionalData.entityJcrName);

    // navigate to item details
    this._sinergiaSrv.executeNavigate(ITEM_PATH);
  }

  /**
   * Method invoked by the entity table's onScroll event. The next page in the list is requested
   * @param {any} event
   */
  onTableScroll(event): void {
    if (this.lastScrollLeft === event.target.scrollLeft) {
      // if the whole list has been loaded, I will not make the call
      if (this.listParams.totalElements !== null && this.listParams.totalElements > this.activities.length) {

        const tableViewHeight = event.target.offsetHeight; // viewport
        const tableScrollHeight = event.target.scrollHeight; // length of all table
        const scrollLocation = event.target.scrollTop; // how far user scrolled

        const bufferLimit = tableScrollHeight - tableViewHeight - SCROLL_BUFFER;
        if (scrollLocation > bufferLimit && !this.isLoading && !this.loadError) {
          if (!this.updateListParams('next')) {
            return;
          }

          // call WRest
          this.getHistoriesPaged();
        }
      }
    }
    else {
      this.lastScrollLeft = event.target.scrollLeft;
    }
  }

  /**
   * Update list params
   * @param {'next' | 'start' | 'order' | 'refresh'} option - operation to do
   * @returns {boolean} check params and abort the rest
   */
  updateListParams(option: 'next' | 'start' | 'order' | 'refresh'): boolean {
    switch (option) {
      case 'next':
        if ((this.listParams.offset + 1) < this.listParams.totalPages) {
          this.listParams.offset++;
          this.listParams.limit = PAGE_STEP;
        } else {
          return false;
        }
        break;
      case 'start':
        this.listParams.offset = 0;
        this.listParams.limit = PAGE_STEP;
        break;
      case 'order':
        this.listParams.offset = 0;
        this.listParams.limit = PAGE_STEP;
        break;
      case 'refresh':
        this.listParams.limit = PAGE_STEP;
        this.listParams.offset = 0;
        break;
    }

    // update filters x wrest
    this.entitysState.offset = this.listParams.offset.toString(10);
    this.entitysState.limit = this.listParams.limit.toString(10);

    return true;
  }
}
