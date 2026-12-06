import {Component, OnInit} from '@angular/core';
import {ActivatedRoute, Router} from '@angular/router';

// services
import {SinergiaAuthenticationHttpService} from '../../services/sinergia-authentication-http.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';

// const
import {AUTH_LOGIN_PATH} from '../../../../config/config';
import {RESET_PASSW_MESSAGE} from '../../config/config';

// ext lib
import {finalize} from 'rxjs/operators';

@Component({
  selector: 'sinergia-sinergia-recovery-password',
  templateUrl: './sinergia-recovery-password.component.html',
  styleUrls: ['./sinergia-recovery-password.component.scss']
})
export class SinergiaRecoveryPasswordComponent implements OnInit {
  // message to view
  messageToView: string;
  // current language
  language: string;
  // spinner
  viewSpinner: boolean;

  /**
   * @constructor
   * @param {SinergiaAuthenticationHttpService} _zStoreSrv
   * @param {Router} _router
   * @param {ActivatedRoute} _route
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaAuthenticationHttpService} _zAuthHttpSrv
   */
  constructor(private _zStoreSrv: SinergiaStoreService,
              private _router: Router,
              private _route: ActivatedRoute,
              private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zAuthHttpSrv: SinergiaAuthenticationHttpService
              ) {
    // init var
    this.language = this._zLocaleSrv.getCurrentLanguage();
    this.viewSpinner = true;

    this.messageToView = RESET_PASSW_MESSAGE[this.language];
  }

  ngOnInit(): void {
    // set configuration for view spinner full page
    this.viewSpinner = true;
    this._zStoreSrv.initStore();
    if (!!this._route.snapshot?.params?.id) {
      this._zAuthHttpSrv.getConfirmPasswordRecovery(this._route.snapshot.params.id)
        .pipe(
          finalize(() => {
            this.viewSpinner = false;
          })
        )
        .subscribe(
          response => {
            this.messageToView = response.messageMultilingual[this.language];
          },
          error => {
            this.messageToView = error.messageMultilingual[this.language];
            });
    }
  }

  /**
   * Navigate to Login Component
   */
  goToLogin(): void {
    this._router.navigate([AUTH_LOGIN_PATH]);
  }

}
