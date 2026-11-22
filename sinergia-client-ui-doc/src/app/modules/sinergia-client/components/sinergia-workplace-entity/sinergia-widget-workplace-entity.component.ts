import {Component, EventEmitter, Input, OnDestroy, OnInit, Output} from '@angular/core';

// services
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaClientService} from '../../services';

// models
import {
  IEntity,
  IEntityData,
  IEntitysFilters,
  IFilter,
  ISubscriptionCollection,
  IUncleanMode
} from '../../../../models';

// const
import {DEFAULT_MY_ITEMS_WORKPLACE_FILTERS, PAGE_STEP} from '../../../../config/config';

// ext lib
import {filter} from 'rxjs/operators';
import {cloneDeep} from 'lodash';

@Component({
  selector: 'sinergia-widget-workplace-entity',
  templateUrl: './sinergia-widget-workplace-entity.component.html',
  styleUrls: ['./sinergia-widget-workplace-entity.component.scss']
})
export class SinergiaWidgetWorkplaceEntityComponent implements OnInit, OnDestroy {
  // entityName
  @Input() entityName: string;
  @Input() fixedSearchFilters: any[] = [];
  @Input() hideHeader = false;
  @Input() homePagination = false;
  @Input() unifiedListStyle = false;
  @Output() resultCountChange = new EventEmitter<number | null>();

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // Configuration of the My Favorite part of the workplace
  uncleanModeConfig: IUncleanMode;

  // true when the widget configuration has been loaded but this box is missing from it:
  // renders an explicit diagnostic instead of a blank panel
  configError: boolean;

  // current language
  language: string;

  /**
   * MyFavorite Constructor - Contaianer with Widget Entity with table of favorite items
   * @constructor
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaClientService} zClientSrv
   */
  constructor(private _zStoreSrv: SinergiaStoreService,
              private zLocaleSrv: SinergiaLocaleService,
              private zClientSrv: SinergiaClientService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.configError = false;

    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // subscription to receive the config widgets
    this.subscriptionCollection.getWidgetsConfig =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'widgets', this.entityName])
        .pipe(filter(value => value !== null))
        .subscribe((response: IEntityData) => {
          this.configError = false;
          this.uncleanModeConfig = {
            entityName: this.entityName,
            icon: response.icon,
            color: response.color,
            title: response.titleMultilingual[this.language],
            subtitle: response.subtitleMultilingual[this.language]
          };
        });

    // the widget configuration as a whole has been loaded: if this box is not part of it,
    // the panel would stay blank forever. Surface the missing configuration instead.
    this.subscriptionCollection.getAllWidgetsConfig =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'widgets'])
        .pipe(filter(value => value !== null))
        .subscribe(() => {
          if (!this.uncleanModeConfig && !this._zStoreSrv.getWidgetConfig(this.entityName)) {
            this.configError = true;
          }
        });

    // subscription to receive the config entities
    this.subscriptionCollection.getEntitiesConfig =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'initConfig', 'entities'])
        .pipe(filter(value => value !== null))
        .subscribe((entities: IEntity[]) => {
          // check if exists filters
          const filters = this._zStoreSrv.getEntitysState(this.entityName);

          // get updated id for myItems filters
          let idFilter = this.zClientSrv.generateIdFilter(!!filters ? cloneDeep(filters.search) : undefined);

          if (!!filters) {
            this._zStoreSrv.reissueEntitysStateCurrentValueByName(this.entityName);
          } else {
            const filtersParameters: IEntitysFilters = cloneDeep(DEFAULT_MY_ITEMS_WORKPLACE_FILTERS);
            filtersParameters.limit = PAGE_STEP.toString(10);

            // create filters x entities
            const entitiesFiters: Array<IFilter | string> = [];
            let search: IFilter;
            for (const [index, entity] of entities.entries()) {
              search = {} as IFilter;

              search.id = idFilter;
              search.type =  'system';
              search.labelDataMultilingual = entity.labelMultilingual;
              search.rsqlPF = 'entity';
              search.rsqlSF = entity.key;
              search.operator = '==';

              entitiesFiters.push(cloneDeep(search));
              // add logic operator
              if (index < entities.length - 1) {
                entitiesFiters.push('OR');
              }
            }
            filtersParameters.search = filtersParameters.search.concat([entitiesFiters] , 'AND');

            filtersParameters.search.push({
              id: ++idFilter,
              type:  'system',
              labelDataMultilingual: null,
              rsqlPF: 'widget',
              rsqlSF: this.entityName,
              operator: '=='
            });
            // set filter in store
            this._zStoreSrv.setEntitysState(this.entityName, filtersParameters);
          }
        });
  }

  ngOnDestroy(): void {
    // does .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)
}
