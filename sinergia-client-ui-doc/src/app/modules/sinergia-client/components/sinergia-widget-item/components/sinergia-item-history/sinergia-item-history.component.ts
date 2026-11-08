import {Component, Input, OnDestroy, OnInit} from '@angular/core';

// models
import {IHistories, IItem, IItemsHistoryPeriod, IMultilingual, ISubscriptionCollection} from '../../../../../../models';

// const
import {SINERGIA_ITEM_HISTORIES_PERIODS_DEFAULTS} from '../../../../config/config';

// services
import {SinergiaWidgetItemHttpService} from '../../services/sinergia-widget-item-http.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';

// ext lib
import {addDays, subDays, subMonths, subWeeks, subYears} from 'date-fns';
import {finalize} from "rxjs/operators";

@Component({
  selector: 'sinergia-item-history',
  templateUrl: './sinergia-item-history.component.html',
  styleUrls: ['./sinergia-item-history.component.scss']
})
export class SinergiaItemHistoryComponent implements OnInit, OnDestroy {
  @Input() item: IItem;

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // current language
  language: string;
  // item history
  historyPeriods: IItemsHistoryPeriod[];
  // data source
  historyList: any[];
  // spinner flag
  isLoading: any[];

  /**
   * Widget items histories
   * @constructor
   * @param {SinergiaWidgetItemHttpService} zwItemHttpSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   */
  constructor(private zwItemHttpSrv: SinergiaWidgetItemHttpService,
              private zLocaleSrv: SinergiaLocaleService) {

     // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.historyList = [];
    this.historyPeriods = [];
    this.isLoading = [];
    const defaultPeriods = SINERGIA_ITEM_HISTORIES_PERIODS_DEFAULTS;

    for (const period of defaultPeriods) {
      const dataPeriod = {} as IItemsHistoryPeriod;
      dataPeriod.descriptionMultilingual = (Object.values(period)[0] as IMultilingual);
      dataPeriod.key = Object.keys(period)[0];
      dataPeriod.rsql = this.setRsqlDataPeriod(Object.keys(period)[0]);
      // add configuration for period
      this.historyPeriods.push(dataPeriod);
      // set condition for view spinner
      this.isLoading[Object.keys(period)[0]] = false;
    }
    // set language
    this.language = this.zLocaleSrv.getCurrentLanguage();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
  }

  ngOnDestroy(): void {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Get item history
   * @param {IItemsHistoryPeriod} period
   */
  getItemHistory(period: IItemsHistoryPeriod): void {
    if (!!this.item.data.jcrUUID) {

      // set condition for view spinner
      this.isLoading[period.key] = true;
      // clear historyPeriod data record
      this.historyList[period.key] = [];
      const payload = {} as any;
      payload.search = period.rsql;
      payload.itemId = this.item.data.jcrUUID;

      // do rest for results
      this.subscriptionCollection.getItemDetails =
        this.zwItemHttpSrv.getItemHistory(payload)
          .pipe(
            finalize(() => {
              // set condition for stop spinner
              this.isLoading[period.key] = false;
            })
          )
          .subscribe((response: IHistories[]) => {
            this.historyList[period.key] = response;
          });
    }
  }

  /**
   * Set data for different period
   * @param {string} period
   * @return string - rsql
   */
  setRsqlDataPeriod(period: string): string {
    switch (period) {
      case('today'):
        return 'creationDate<' + addDays(new Date(), 1).toISOString().substr(0, 11) + '00:00:00.000Z' + ';creationDate>=' + new Date().toISOString().substr(0, 11) + '00:00:00.000Z';
      case('yesterday'):
        return 'creationDate<' + new Date().toISOString().substr(0, 11) + '00:00:00.000Z' + ';creationDate>' + subDays(new Date(), 1).toISOString().substr(0, 11) + '00:00:00.000Z';
      case('last_3_days'):
        return 'creationDate<' + subDays(new Date(), 1).toISOString().substr(0, 11) + '00:00:00.000Z' + ';creationDate>=' + subDays(new Date(), 3).toISOString().substr(0, 11) + '00:00:00.000Z';
      case('last_week'):
        return 'creationDate<' + subDays(new Date(), 3).toISOString().substr(0, 11) + '00:00:00.000Z' + ';creationDate>=' + subWeeks(new Date(), 1).toISOString().substr(0, 11) + '00:00:00.000Z';
      case('last_month'):
        return 'creationDate<' + subWeeks(new Date(), 1).toISOString().substr(0, 11) + '00:00:00.000Z' + ';creationDate>=' + subMonths(new Date(), 1).toISOString().substr(0, 11) + '00:00:00.000Z';
      case('last_6_month'):
        return 'creationDate<' + subMonths(new Date(), 1).toISOString().substr(0, 11) + '00:00:00.000Z' + ';creationDate>=' + subMonths(new Date(), 6).toISOString().substr(0, 11) + '00:00:00.000Z';
      case('last_year'):
        return 'creationDate<' + subMonths(new Date(), 6).toISOString().substr(0, 11) + '00:00:00.000Z' + ';creationDate>=' + subYears(new Date(), 1).toISOString().substr(0, 11) + '00:00:00.000Z';
      default:
        return 'creationDate<' + subYears(new Date(), 1).toISOString().substr(0, 11) + '00:00:00.000Z';
    }
  }
}
