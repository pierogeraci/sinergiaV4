import {Component, OnDestroy, OnInit} from '@angular/core';
import {ActivatedRoute, Router} from '@angular/router';
import {DateAdapter} from '@angular/material/core';

// services
import {ZoonLocaleService} from '../../../../services/zoon-locale.service';
import {ZoonStoreService} from '../../../../services/zoon-store.service';
import {ZoonCommonService} from '../../../zoon-common/services/zoon-common.service';
import {ZoonCheckViewSpinnerFullPageService} from '../../../../services/zoon-check-view-spinner-full-page.service';

// consts
import {ZOON_CLIENT_UI_VERSION} from '../../../../config/config';
import {CONFIGURATION_LANGUAGE} from '../../../zoon-common/config/config';
import {ISubscriptionCollection} from '../../../../models';

@Component({
  selector: 'zoon-authentication',
  templateUrl: './zoon-authentication.component.html',
  styleUrls: ['./zoon-authentication.component.scss']
})
export class ZoonAuthenticationComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  languages = CONFIGURATION_LANGUAGE;
  appVersion = ZOON_CLIENT_UI_VERSION;
  // manage spinner full page
  viewSpinner: boolean;
  /**
   * Authentication module container
   * @constructor
   * @param {Router} _router - Angular Router
   * @param {ActivatedRoute} _activatedRoute - Angular ActivatedRoute
   * @param {DateAdapter<Date>} _adapter - Angular Material date adapter
   * @param {ZoonLocaleService} _zLocaleServ - Translate service of Zoon app
   * @param {ZoonStoreService} _zStoreSrv - Manage zoon store
   * @param {ZoonCommonService} _zCommonSrv  - Common service
   * @param {ZoonCheckViewSpinnerFullPageService} _zCheckViewSpinner  - Check view spinner full page
   */
  constructor(private _router: Router,
              private _activatedRoute: ActivatedRoute,
              private _adapter: DateAdapter<Date>,
              private _zLocaleServ: ZoonLocaleService,
              private _zStoreSrv: ZoonStoreService,
              private _zCommonSrv: ZoonCommonService,
              private _zCheckViewSpinner: ZoonCheckViewSpinnerFullPageService) {

    // init var
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.viewSpinner = false;
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {

    // sottoscrizione per visualizzazione dello spinner di caricamento full page
    this.subscriptionCollection.getViewSpinner =
      this._zCheckViewSpinner.getViewSpinnerFullPage$()
        .subscribe(spinner => {
          this.viewSpinner = spinner;
        });

    let keySession = this._zStoreSrv.getAuth('keySession');
    // set key session in store
    if (!keySession) {
      // generate key session
      keySession = this._zCommonSrv.generateKeySession();
      this._zStoreSrv.setAuth('keySession', keySession);
    }
  }

  ngOnDestroy(): void {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Change language
   * @param {string} lang - linguage to set
   */
  changeLanguage(lang: string): void {
    this._zLocaleServ.setLocale(lang);
    const currentLang = lang.substr(0, 2);
    this._adapter.setLocale(currentLang);
  }

  /**
   * Open in _blanck privacy-policy page of Humanativa s.p.a.
   */
  doViewPrivacy(): void {
    window.open('https://www.csadocuments.com/privacy-policy/', '_blank');
  }
}
