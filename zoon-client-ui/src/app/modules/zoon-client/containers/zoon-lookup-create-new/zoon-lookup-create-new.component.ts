import {Component, OnDestroy, OnInit} from '@angular/core';
import {Location} from '@angular/common';

// services
import {ZoonClientManageViewHeaderService} from '../../services';
import {ZoonUtilitiesService} from '../../../zoon-common/services/zoon-utilities.service';
import {ZoonLocaleService} from '../../../../services/zoon-locale.service';
import {ZoonStoreService} from '../../../../services/zoon-store.service';

// models
import {ISubscriptionCollection} from '../../../../models';

@Component({
  selector: 'zoon-lookup-create-new',
  templateUrl: './zoon-lookup-create-new.component.html',
  styleUrls: ['./zoon-lookup-create-new.component.scss']
})
export class ZoonLookupCreateNewComponent implements OnInit, OnDestroy {

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // used language
  language: string;

  /**
   * @constructor
   * @param {Location} location
   * @param {ZoonStoreService} _zStoreSrv
   * @param {ZoonLocaleService} zLocaleSrv
   * @param {ZoonClientManageViewHeaderService} zViewHeaderSvr
   * @param {ZoonUtilitiesService} zViewSrv
   */
  constructor(private location: Location,
              private _zStoreSrv: ZoonStoreService,
              private zLocaleSrv: ZoonLocaleService,
              private zViewHeaderSvr: ZoonClientManageViewHeaderService,
              private zViewSrv: ZoonUtilitiesService) {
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
