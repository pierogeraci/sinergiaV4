import {Component, OnDestroy, OnInit} from '@angular/core';
import {Location} from '@angular/common';

// services
import {SinergiaClientManageViewHeaderService} from '../../services';
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';

// models
import {ISubscriptionCollection} from '../../../../models';

@Component({
  selector: 'sinergia-lookup-create-new',
  templateUrl: './sinergia-lookup-create-new.component.html',
  styleUrls: ['./sinergia-lookup-create-new.component.scss']
})
export class SinergiaLookupCreateNewComponent implements OnInit, OnDestroy {

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // used language
  language: string;

  /**
   * @constructor
   * @param {Location} location
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaClientManageViewHeaderService} zViewHeaderSvr
   * @param {SinergiaUtilitiesService} zViewSrv
   */
  constructor(private location: Location,
              private _zStoreSrv: SinergiaStoreService,
              private zLocaleSrv: SinergiaLocaleService,
              private zViewHeaderSvr: SinergiaClientManageViewHeaderService,
              private zViewSrv: SinergiaUtilitiesService) {
    this.subscriptionCollection = {} as ISubscriptionCollection;
    // get used language
    this.language = this.zLocaleSrv.getCurrentLanguage();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // Defer header hide to avoid NG0100 (changing parent binding mid-CD cycle)
    setTimeout(() => this.zViewHeaderSvr.setViewHeaderApp(false), 0);
  }

  ngOnDestroy(): void {
    // set configuration for view header app
    this.zViewHeaderSvr.setViewHeaderApp(true);
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Go to previous page
   */
  doPreviousPage(): void {
    this.location.back();
  }
}
