import {Component, OnDestroy, OnInit} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';
import {Router} from '@angular/router';
import {MatDialog} from "@angular/material/dialog";

// models
import {IChangePasswordPayload, ISubscriptionCollection, IUser} from '../../../../models';

// const
import {CHANGE_PASSW_ERROR_FORM, CHANGE_PASSW_FIELDS, CHANGE_PASSW_SYSTEM_ERROR} from '../../config/config';
import {AUTH_LOGIN_PATH} from '../../../../config/config';
import {ERROR_CODE} from '../../../sinergia-common/config/config';

// services
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaAuthenticationHttpService} from '../../services/sinergia-authentication-http.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaService} from '../../../../services/sinergia.service';
import {SinergiaFormValidationService} from '../../../sinergia-common/services/sinergia-form-validation.service';

// ext lib
import {finalize} from 'rxjs/operators';
import {cloneDeep, keyBy} from 'lodash';

@Component({
  selector: 'sinergia-widget-change-password',
  templateUrl: './sinergia-widget-change-password.component.html',
  styleUrls: ['./sinergia-widget-change-password.component.scss']
})
export class SinergiaWidgetChangePasswordComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // Variable that contains the form of change password component
  sinergiaForm: UntypedFormGroup;
  // current language
  language: string;
  // current user
  user: IUser;
  // recaptcha is valid
  isRecaptchaValid: boolean;
  // variable for view spinner
  viewSpinner: boolean;
  // manage hide/view password
  hidePassword: boolean;
  // message validate password regex
  messageValidatePassword: string;
  // properties fields
  properties: any;

  /**
   * Sinergia change password component
   * @constructor
   * @param {Router} _router
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaLocaleService} zLocaleSrv - Manage sinergia store
   * @param {SinergiaAuthenticationHttpService} zaHttpSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {MatDialog} matDialog
   * @param {SinergiaService} _sinergiaSrv
   */
  constructor(private _router: Router,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zFormValidationSrv: SinergiaFormValidationService,
              private zLocaleSrv: SinergiaLocaleService,
              private zaHttpSrv: SinergiaAuthenticationHttpService,
              private _zStoreSrv: SinergiaStoreService,
              private matDialog: MatDialog,
              private _sinergiaSrv: SinergiaService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.isRecaptchaValid = false;
    this.hidePassword = true;
    this.messageValidatePassword = '';

    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();

    // get username value from store
    // @ts-ignore
    this.user = this._zStoreSrv.getAuth('user');
    if (!this.user || !this.user.emailAddress) {
      // view snackbar error and naviate to login
      this._zUtilitiesSrv.viewSnackBar('error', CHANGE_PASSW_SYSTEM_ERROR);
      this.goToLogin();
    }
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // start view spinner
    this.viewSpinner = true;
    this.subscriptionCollection.getMessageValidatePassword =
      this.zaHttpSrv.getMessageValidatePassword()
        .pipe(
          finalize(() => {
            // stop view spinner
            this.viewSpinner = false;
            // initialize form
            this.initializeForm();
          })
        )
        .subscribe(
          (response) => {
            this.messageValidatePassword = response[this.language];
          });

    // set fields' properties
    this.properties = cloneDeep(keyBy(CHANGE_PASSW_FIELDS, 'name'))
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
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup(CHANGE_PASSW_FIELDS);
  }

  /**
   * Method call service for change password
   */
  passwordChange(): void {

    // mark as touched controls of form
    this._zFormValidationSrv.markControlsAsTouched(this.sinergiaForm);

    // set form valid
    this._zFormValidationSrv.setFormAsValid(this.sinergiaForm);

    // validate form
    this.validateForm();

    if (this.sinergiaForm.valid) {
      // create payload to sent for change password
      const authDataChangePassword: IChangePasswordPayload = {
        passwordOld: this.sinergiaForm.value.passwordOld,
        passwordNew: this.sinergiaForm.value.passwordNew,
        username: this.user.emailAddress
      };

      // start view spinner
      this.viewSpinner = true;
      this.subscriptionCollection.getPasswordChange =
        this.zaHttpSrv.getPasswordChange(authDataChangePassword)
          .pipe(
            finalize(() => {
              // stop view spinner
              this.viewSpinner = false;
            })
          )
          .subscribe(
            (response) => {
              this.goToLogin();
            },
            err => {
              if (err.code === ERROR_CODE.code400001) { // vecchia password errata
                this.sinergiaForm.get('passwordOld').setErrors({incorrect: true});
              }
              if (err.code === ERROR_CODE.code400002) { //  nuova password errata
                this.sinergiaForm.get('passwordNew').setErrors({incorrect: true});
                this.sinergiaForm.get('passwordConfirm').setErrors({incorrect: true});
              }
            });
    }
  }

  /**
   * Method form validate form
   */
  private validateForm(): void {
    let required = false;
    // Required passwordOld
    if (this.sinergiaForm.get('passwordOld').value === '') {
      this.sinergiaForm.get('passwordOld').setErrors({incorrect: true});
      this._zUtilitiesSrv.viewSnackBar('error', CHANGE_PASSW_ERROR_FORM.requiredField);
      required = true;
    }
    // Required passwordNew
    if (this.sinergiaForm.get('passwordNew').value === '') {
      this.sinergiaForm.get('passwordNew').setErrors({incorrect: true});
      this._zUtilitiesSrv.viewSnackBar('error', CHANGE_PASSW_ERROR_FORM.requiredField);
      required = true;
    }
    // Required passwordConfirm
    if (this.sinergiaForm.get('passwordConfirm').value === '') {
      this.sinergiaForm.get('passwordConfirm').setErrors({incorrect: true});
      this._zUtilitiesSrv.viewSnackBar('error', CHANGE_PASSW_ERROR_FORM.requiredField);
      required = true;
    }
    // verify required
    if (!!required) {
      return;
    }
    // passwordNew !== passwordConfirm
    if (this.sinergiaForm.get('passwordNew').value !== this.sinergiaForm.get('passwordConfirm').value) {
      this._zUtilitiesSrv.viewSnackBar('error', CHANGE_PASSW_ERROR_FORM.newPasswordMatch);
      this.sinergiaForm.get('passwordNew').setErrors({incorrect: true});
      this.sinergiaForm.get('passwordConfirm').setErrors({incorrect: true});
      return;
    }
    return;
  }

  /**
   * Method form navigate to Login component
   */
  goToLogin(): void {
// navigate to authentication login
    this._router.navigate([AUTH_LOGIN_PATH]);
  }

  /**
   * Method for checking the formal validity of fields
   * @param {string} field name of FormControlName
   * @return {boolean}
   */
  isInvalid(field: string): boolean {
    return this.sinergiaForm.get(field).invalid;
  }

  /**
   * Metodo che inverte la variabile isRecaptchaValid ogni volta che cambia lo stato del recaptcha
   * @param {any} event
   */
  resolve(event: any): void {
    this.isRecaptchaValid = event;
  }
}
