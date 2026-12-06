import {Component, EventEmitter, Input, OnDestroy, OnInit, Output} from '@angular/core';
import {Router} from '@angular/router';

// services
import {SinergiaStoreService} from '../../../../../../services/sinergia-store.service';
import {SinergiaWidgetItemHttpService} from '../../services/sinergia-widget-item-http.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaClientService} from '../../../../services';
import {SinergiaCommonService} from '../../../../../sinergia-common/services/sinergia-common.service';
import {SinergiaService} from '../../../../../../services/sinergia.service';

// const
import {DEFAULT_ENTITYS_FILTERS, VIEW_ALL_RELATED_PATH} from '../../../../../../config/config';

// models
import {IItemRelated, ISubscriptionCollection} from '../../../../../../models';

// ext lib
import {filter} from 'rxjs/operators';
import {cloneDeep} from 'lodash';

@Component({
  selector: 'sinergia-item-related',
  templateUrl: './sinergia-item-related.component.html',
  styleUrls: ['./sinergia-item-related.component.scss']
})

export class SinergiaItemRelatedComponent implements OnInit, OnDestroy {
  @Input() entityName: string;
  @Output() existRelated: EventEmitter<any> = new EventEmitter();
  @Output() closeRelatedSidenav: EventEmitter<any> = new EventEmitter();
  // subscriber collecctions
  subscriptionCollection: ISubscriptionCollection;
  // list related
  relatedList: IItemRelated[];
  // id item
  itemId: string;
  // language
  language: string;

  /**
   * Widget Related items - view accordion list and record of related
   * @constructor
   * @param {Router} _router
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaWidgetItemHttpService} _zwItemHttpSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaCommonService} _zCommonSrv
   * @param {SinergiaClientService} _zClientSrv
   * @param {SinergiaService} _sinergiaSrv
   */

  constructor(private _router: Router,
              private _zStoreSrv: SinergiaStoreService,
              private _zwItemHttpSrv: SinergiaWidgetItemHttpService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zCommonSrv: SinergiaCommonService,
              private _zClientSrv: SinergiaClientService,
              private _sinergiaSrv: SinergiaService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.relatedList = [];

    // get current language
    this.language = this._zLocaleSrv.getCurrentLanguage();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // sottoscrizione aggiornamento dati dell'item
    this.subscriptionCollection.getItemId =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'itemState', 'id'])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (response: any) => {
          this.itemId = response;
          if (this.itemId !== 'create_new' && this.entityName != null) {
            // get item related
            this.getItemRelated();
          }
        });
  }

  ngOnDestroy(): void {
    // .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * View all related items
   * @param {IItemRelated} related
   */
  doViewAllRelated(related: IItemRelated): void {
    // buffer the state
    this._zStoreSrv.bufferCurrentState();

    // set entityName in store
    this._zStoreSrv.setCurrentStateProperty('entityName', related.entityJcrName + '_' + this.entityName);

    // build filters
    const filtersParameters = cloneDeep(DEFAULT_ENTITYS_FILTERS);
    // convert from filters return by wsRest
    filtersParameters.search = filtersParameters.search.concat(related.filters , 'AND');

    // add item default filter (all-item)
    this._zClientSrv.generateDefaultFilterItem(filtersParameters);

    // set filter in store
    this._zStoreSrv.setEntitysState(related.entityJcrName + '_' + this.entityName, filtersParameters);

    // navigate to all related
    this._sinergiaSrv.executeNavigate(VIEW_ALL_RELATED_PATH);
  }

  /**
   * Get list item related
   */
  getItemRelated(): void {
    //   // do rest for results
    this.subscriptionCollection.getItemRelated =
      this._zwItemHttpSrv.getItemRelated(this.itemId, this.entityName)
        .subscribe({
          next: (response: IItemRelated[]) => {
            this.relatedList = response ?? [];
            // set view related section in parent
            this.existRelated.emit(this.relatedList?.length !== 0);
          },
          // il pannello dei correlati è accessorio: se la chiamata fallisce (item non ancora
          // indicizzato, definizione dell'entità non risolvibile) la scheda item deve restare
          // utilizzabile, quindi si degrada a stato vuoto invece di propagare l'errore.
          error: (error: any) => {
            console.warn('[sinergia-item-related] elementi correlati non disponibili', error);
            this.relatedList = [];
            this.existRelated.emit(false);
          }
        });
  }

  /**
   * Event for close sidenav related
   */
  doCloseSideNav(): void {
    this.closeRelatedSidenav.emit(true);
  }
}
