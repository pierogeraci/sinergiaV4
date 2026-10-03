import {Component, OnDestroy, OnInit} from '@angular/core';
import {filter} from 'rxjs/operators';

// models
import {IEntitiesConfig, IEntityData, ISubscriptionCollection} from '../../../../models';

// service
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';

@Component({
  selector: 'sinergia-widget-news',
  templateUrl: './sinergia-widget-news.component.html',
  styleUrls: ['./sinergia-widget-news.component.scss']
})
export class SinergiaWidgetNewsComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // current language
  language: string;
  entityName: string;
  config: IEntityData;

  /**
   * Widget News
   * @constructor
   * @param {SinergiaStoreService} sinergiaStoreSrv - Manage sinergia store
   * @param {SinergiaLocaleService} zLocaleSrv - Manage sinergia store
   */
  constructor(private sinergiaStoreSrv: SinergiaStoreService,
              private zLocaleSrv: SinergiaLocaleService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.entityName = 'info';
  }


  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.subscriptionCollection.getwidgetsConfig =
      this.sinergiaStoreSrv.getPropertySubject$(['clientConfig', 'widgets'])
        .pipe(filter(value => value !== null))
        .subscribe( (response: IEntitiesConfig) => {
          this.config = response[this.entityName];
          // get current language
          this.language = this.zLocaleSrv.getCurrentLanguage();
        });
  }

  ngOnDestroy(): void {
    // does unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Method that redirect to link Humanativa
   */
  gotoNews(): void {
    window.open('https://humanativaspa.it/hn-digee/', '_blank');
  }
}
