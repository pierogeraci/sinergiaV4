import {Component, inject, OnDestroy, OnInit} from '@angular/core';
import {ActivatedRoute, Router} from '@angular/router';
import {DateAdapter} from '@angular/material/core';

// services
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaCommonService} from '../../../sinergia-common/services/sinergia-common.service';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';

// consts
import {SINERGIA_CLIENT_UI_VERSION} from '../../../../config/config';
import {ConfiguredLogo} from '../../../../config/logo';
import {ENV} from '../../../../../environment/environment.token';
import {CONFIGURATION_LANGUAGE} from '../../../sinergia-common/config/config';
import {ISubscriptionCollection} from '../../../../models';

@Component({
  selector: 'sinergia-authentication',
  templateUrl: './sinergia-authentication.component.html',
  styleUrls: ['./sinergia-authentication.component.scss']
})
export class SinergiaAuthenticationComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  languages = CONFIGURATION_LANGUAGE;
  appVersion = SINERGIA_CLIENT_UI_VERSION;
  // logo della login: chiave LOGO_LOGIN di environment.json
  readonly logo = new ConfiguredLogo(inject(ENV), 'LOGO_LOGIN');
  // manage spinner full page
  viewSpinner: boolean;
  /**
   * Authentication module container
   * @constructor
   * @param {Router} _router - Angular Router
   * @param {ActivatedRoute} _activatedRoute - Angular ActivatedRoute
   * @param {DateAdapter<Date>} _adapter - Angular Material date adapter
   * @param {SinergiaLocaleService} _zLocaleServ - Translate service of Sinergia app
   * @param {SinergiaStoreService} _zStoreSrv - Manage sinergia store
   * @param {SinergiaCommonService} _zCommonSrv  - Common service
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner  - Check view spinner full page
   */
  constructor(private _router: Router,
              private _activatedRoute: ActivatedRoute,
              private _adapter: DateAdapter<Date>,
              private _zLocaleServ: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private _zCommonSrv: SinergiaCommonService,
              private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService) {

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
   * Open in _blanck privacy-policy page of CSA S.c.p.a.
   */
  doViewPrivacy(): void {
    window.open('https://www.csadocuments.com/privacy-policy/', '_blank');
  }
}
