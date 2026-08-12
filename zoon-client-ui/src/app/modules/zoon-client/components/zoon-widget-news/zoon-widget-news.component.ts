import {Component, OnDestroy, OnInit} from '@angular/core';
import {filter} from 'rxjs/operators';

// models
import {IEntitiesConfig, IEntityData, ISubscriptionCollection} from '../../../../models';

// service
import {ZoonLocaleService} from '../../../../services/zoon-locale.service';
import {ZoonStoreService} from '../../../../services/zoon-store.service';

@Component({
  selector: 'zoon-widget-news',
  templateUrl: './zoon-widget-news.component.html',
  styleUrls: ['./zoon-widget-news.component.scss']
})
export class ZoonWidgetNewsComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // current language
  language: string;
  entityName: string;
  config: IEntityData;

  /**
   * Widget News
   * @constructor
   * @param {ZoonStoreService} zoonStoreSrv - Manage zoon store
   * @param {ZoonLocaleService} zLocaleSrv - Manage zoon store
   */
  constructor(private zoonStoreSrv: ZoonStoreService,
              private zLocaleSrv: ZoonLocaleService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.entityName = 'info';
  }


  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.subscriptionCollection.getwidgetsConfig =
      this.zoonStoreSrv.getPropertySubject$(['clientConfig', 'widgets'])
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
