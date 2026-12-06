import {Component, OnDestroy, OnInit} from '@angular/core';
import {Router} from '@angular/router';
import {UntypedFormGroup} from '@angular/forms';
import {MatDialog} from "@angular/material/dialog";

// components
import {SinergiaWidgetForgotPasswordComponent} from '../sinergia-widget-forgot-password/sinergia-widget-forgot-password.component';
import {SinergiaWidgetConfirmDialogComponent} from '../../../sinergia-common/components/sinergia-confirm-dialog/sinergia-widget-confirm-dialog.component';

// services
import {SinergiaAuthenticationHttpService} from '../../services/sinergia-authentication-http.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';
import {SinergiaFormValidationService} from '../../../sinergia-common/services/sinergia-form-validation.service';
import {SinergiaService} from '../../../../services/sinergia.service';

// consts
import {AUTH_CHANGE_PASSW_PATH, ITEM_PATH, ROOT_PATH} from '../../../../config/config';
import {Z_FORGOT_PASSWORD_DIALOG_CONFIG, AUTH_FIELDS,} from '../../config/config';
import {ERROR_CODE, Z_CONFIRM_DIALOG_CONFIG} from '../../../sinergia-common/config/config';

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
  selector: 'sinergia-widget-login',
  templateUrl: './sinergia-widget-login.component.html',
  styleUrls: ['./sinergia-widget-login.component.scss']
})
export class SinergiaWidgetLoginComponent  implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // Variable that contains the form of the authentication
  sinergiaForm: UntypedFormGroup;
  language: string;
  properties: any;

  // flg server config view reset password
  viewResetPassword: boolean;

  /**
   * Sinergia Login component
   * @constructor
   * @param {Router} _router
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaAuthenticationHttpService} zAuthHttpSrv
   * @param {MatDialog} matDialog
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaService} _zSrv
   */
  constructor(private _router: Router,
              private _zStoreSrv: SinergiaStoreService,
              private zAuthHttpSrv: SinergiaAuthenticationHttpService,
              private matDialog: MatDialog,
              private zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService,
              private _zFormValidationSrv: SinergiaFormValidationService,
              private _zSrv: SinergiaService) {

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
      this.sinergiaForm.patchValue({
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
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup(AUTH_FIELDS);
  }

  /**
   * Method for logIn
   */
  doSignin(): void {
    // set/remove email in localStorage
    if (this.sinergiaForm.value.rememberMe) {
      localStorage.setItem('email', this.sinergiaForm.value.email);
    } else {
      localStorage.removeItem('email');
    }
    // check validity of fields
    this._zFormValidationSrv.checkReqFormFieldValidity(this.sinergiaForm, this.properties)

    if (this.sinergiaForm.valid || (!this.sinergiaForm.valid && !this.sinergiaForm.invalid)) {
      // set configuration for view spinner full page
      this._zCheckViewSpinner.setViewSpinnerFullPage$(true);

      // create payload to sent for login
      const authData: IAuthenticationPayload = {
        language: this.zLocaleSrv.getCurrentLanguage(),
        username: this.sinergiaForm.value.email,
        password: this.sinergiaForm.value.password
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
                // goto sinergia-client home
                this._router.navigate([ROOT_PATH]);
              }
              else {
                // goto sinergia-client home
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
              user.emailAddress = this.sinergiaForm.value.email;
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
      title: 'sinergia-authentication.confim-new-login.title',
      message: 'sinergia-authentication.confim-new-login.message',
      labelButtonConfim: null,
      styleButtonConfim: 'zs-bg-darkblue'
    };
    const confirmDialogRef = this.matDialog.open(SinergiaWidgetConfirmDialogComponent, config);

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
    const forgotPasswordDialogRef = this.matDialog.open(SinergiaWidgetForgotPasswordComponent, Z_FORGOT_PASSWORD_DIALOG_CONFIG);
  }

  /**
   * Method for checking the formal validity of fields
   * @param {string} field name of FormControlName
   * @return {boolean}
   */
  isInvalid(field: string): boolean {
    return this.sinergiaForm.get(field).invalid;
  }
}
