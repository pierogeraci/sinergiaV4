import {Component, OnInit} from '@angular/core';
import {ActivatedRoute, Router} from '@angular/router';

// services
import {ZoonAuthenticationHttpService} from '../../services/zoon-authentication-http.service';
import {ZoonStoreService} from '../../../../services/zoon-store.service';
import {ZoonLocaleService} from '../../../../services/zoon-locale.service';
import {ZoonCheckViewSpinnerFullPageService} from '../../../../services/zoon-check-view-spinner-full-page.service';

// const
import {AUTH_LOGIN_PATH} from '../../../../config/config';
import {RESET_PASSW_MESSAGE} from '../../config/config';

// ext lib
import {finalize} from 'rxjs/operators';

@Component({
  selector: 'zoon-zoon-recovery-password',
  templateUrl: './zoon-recovery-password.component.html',
  styleUrls: ['./zoon-recovery-password.component.scss']
})
export class ZoonRecoveryPasswordComponent implements OnInit {
  // message to view
  messageToView: string;
  // current language
  language: string;
  // spinner
  viewSpinner: boolean;

  /**
   * @constructor
   * @param {ZoonAuthenticationHttpService} _zStoreSrv
   * @param {Router} _router
   * @param {ActivatedRoute} _route
   * @param {ZoonCheckViewSpinnerFullPageService} _zCheckViewSpinner
   * @param {ZoonLocaleService} _zLocaleSrv
   * @param {ZoonAuthenticationHttpService} _zAuthHttpSrv
   */
  constructor(private _zStoreSrv: ZoonStoreService,
              private _router: Router,
              private _route: ActivatedRoute,
              private _zCheckViewSpinner: ZoonCheckViewSpinnerFullPageService,
              private _zLocaleSrv: ZoonLocaleService,
              private _zAuthHttpSrv: ZoonAuthenticationHttpService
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
