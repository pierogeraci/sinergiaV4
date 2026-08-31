import {Component, OnDestroy, OnInit} from '@angular/core';
import {Router} from '@angular/router';
import {UntypedFormGroup} from '@angular/forms';
import {MatDialog} from "@angular/material/dialog";

// components
import {ZoonWidgetForgotPasswordComponent} from '../zoon-widget-forgot-password/zoon-widget-forgot-password.component';
import {ZoonWidgetConfirmDialogComponent} from '../../../zoon-common/components/zoon-confirm-dialog/zoon-widget-confirm-dialog.component';

// services
import {ZoonAuthenticationHttpService} from '../../services/zoon-authentication-http.service';
import {ZoonLocaleService} from '../../../../services/zoon-locale.service';
import {ZoonUtilitiesService} from '../../../zoon-common/services/zoon-utilities.service';
import {ZoonStoreService} from '../../../../services/zoon-store.service';
import {ZoonCheckViewSpinnerFullPageService} from '../../../../services/zoon-check-view-spinner-full-page.service';
import {ZoonFormValidationService} from '../../../zoon-common/services/zoon-form-validation.service';
import {ZoonService} from '../../../../services/zoon.service';

// consts
import {AUTH_CHANGE_PASSW_PATH, ITEM_PATH, ROOT_PATH} from '../../../../config/config';
import {Z_FORGOT_PASSWORD_DIALOG_CONFIG, AUTH_FIELDS,} from '../../config/config';
import {ERROR_CODE, Z_CONFIRM_DIALOG_CONFIG} from '../../../zoon-common/config/config';

// models
import {
  IAuthenticationPayload,
  ILoginResponse,
  ISubscriptionCollection,
  IUserState
} from '../../../../models';

// ext lib
import {keyBy} from 'lodash';

@Component({
  selector: 'zoon-widget-login',
  templateUrl: './zoon-widget-login.component.html',
  styleUrls: ['./zoon-widget-login.component.scss']
})
export class ZoonWidgetLoginComponent  implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // Variable that contains the form of the authentication
  zoonForm: UntypedFormGroup;
  language: string;
  properties: any;

  // flg server config view reset password
  viewResetPassword: boolean;

  /**
   * Zoon Login component
   * @constructor
   * @param {Router} _router
   * @param {ZoonStoreService} _zStoreSrv
   * @param {ZoonAuthenticationHttpService} zAuthHttpSrv
   * @param {MatDialog} matDialog
   * @param {ZoonLocaleService} zLocaleSrv
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   * @param {ZoonCheckViewSpinnerFullPageService} _zCheckViewSpinner
   * @param {ZoonFormValidationService} _zFormValidationSrv
   * @param {ZoonService} _zSrv
   */
  constructor(private _router: Router,
              private _zStoreSrv: ZoonStoreService,
              private zAuthHttpSrv: ZoonAuthenticationHttpService,
              private matDialog: MatDialog,
              private zLocaleSrv: ZoonLocaleService,
              private _zUtilitiesSrv: ZoonUtilitiesService,
              private _zCheckViewSpinner: ZoonCheckViewSpinnerFullPageService,
              private _zFormValidationSrv: ZoonFormValidationService,
              private _zSrv: ZoonService) {

    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.language = this.zLocaleSrv.getCurrentLanguage();

    this.viewResetPassword = this._zSrv.getViewResetPassword();

    // initialize form
    this.initializeForm();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    if (localStorage.getItem('email')) {
      this.zoonForm.patchValue({
        email: localStorage.getItem('email'),
        rememberMe: true
      });
    }
    // set properties of input and checkbox fields
    this.properties = keyBy(AUTH_FIELDS, 'name');

  }

  ngOnDestroy(): void {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }

  // Lifecycle hooks - Angular  (fine)

  /**
   * Method for initialize Form
   */
  initializeForm(): void {
    this.zoonForm = this._zUtilitiesSrv.initializeFormGroup(AUTH_FIELDS);
  }

  /**
   * Method for logIn
   */
  doSignin(): void {
    // set/remove email in localStorage
    if (this.zoonForm.value.rememberMe) {
      localStorage.setItem('email', this.zoonForm.value.email);
    } else {
      localStorage.removeItem('email');
    }
    // check validity of fields
    this._zFormValidationSrv.checkReqFormFieldValidity(this.zoonForm, this.properties)

    if (this.zoonForm.valid || (!this.zoonForm.valid && !this.zoonForm.invalid)) {
      // set configuration for view spinner full page
      this._zCheckViewSpinner.setViewSpinnerFullPage$(true);

      // create payload to sent for login
      const authData: IAuthenticationPayload = {
        language: this.zLocaleSrv.getCurrentLanguage(),
        username: this.zoonForm.value.email,
        password: this.zoonForm.value.password
      };

      this.zAuthHttpSrv.getLogin(authData)
        .subscribe(
          (response: ILoginResponse) => {
              // save token in the store
            const token = 'Bearer ' +  response.data;
            const refreshToken = response.refreshToken;

            // save tokens into store
            this._zStoreSrv.setAuth('access_token', token);
            if (refreshToken) {
              this._zStoreSrv.setAuth('refresh_token', refreshToken);
            }

              // save in store language
              this._zStoreSrv.setClientConfig('locale', this.zLocaleSrv.getCurrentLocale());
              // set configuration for view spinner full page
              this._zCheckViewSpinner.setViewSpinnerFullPage$(false);

              // goto item if have item id (navigation by external link)
              let itemID = this._zStoreSrv.getItemState('id');
              if (!!itemID) {
                this._zStoreSrv.setCurrentStateProperty('activePath', ITEM_PATH);
                // goto zoon-client home
                this._router.navigate([ROOT_PATH]);
              }
              else {
                // goto zoon-client home
                this._router.navigate([ROOT_PATH]);
              }
          },
          (err) => {
            // l'errore arriva normalizzato dal servizio: `code` è sempre valorizzato.
            // Per gli altri codici (es. 401 credenziali errate) lo snackbar è già stato
            // mostrato dal servizio e l'utente resta sul form di login.
            // error code 409 open dialog for confirm  new authentication: User authenticated in another Client!
            if (err?.code === ERROR_CODE.code409) {
              this.openConfirmNewAuthentication(authData);
            }
            // error code 403 go to change password for expired password
            if (err?.code === ERROR_CODE.code403) {
              let user = {} as IUserState;
              user.emailAddress = this.zoonForm.value.email;
              // save token in the store
              this._zStoreSrv.setAuth('user', user);
              this._router.navigate([AUTH_CHANGE_PASSW_PATH]);
            }
            // set configuration for view spinner full page
            this._zCheckViewSpinner.setViewSpinnerFullPage$(false);
          }
        );
    }
  }

  /**
   * Method for open dialog Confirm New Authentication
   * @param {any} authData
   */
  openConfirmNewAuthentication(authData: any): void {
    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data = {
      title: 'zoon-authentication.confim-new-login.title',
      message: 'zoon-authentication.confim-new-login.message',
      labelButtonConfim: null,
      styleButtonConfim: 'zs-bg-darkblue'
    };
    const confirmDialogRef = this.matDialog.open(ZoonWidgetConfirmDialogComponent, config);

    confirmDialogRef.afterClosed().subscribe(result => {
      if (!!result) {
        // logout old session
        this.subscriptionCollection.getlogout =
          this.zAuthHttpSrv.getLogout(authData)
            .subscribe((response) => {
              // new authentication
              this.doSignin();
            });
      }
    });
  }

  /**
   * Method for open forgot password dialog
   */
  doViewForgotPassword(): void {
    const forgotPasswordDialogRef = this.matDialog.open(ZoonWidgetForgotPasswordComponent, Z_FORGOT_PASSWORD_DIALOG_CONFIG);
  }

  /**
   * Method for checking the formal validity of fields
   * @param {string} field name of FormControlName
   * @return {boolean}
   */
  isInvalid(field: string): boolean {
    return this.zoonForm.get(field).invalid;
  }
}
