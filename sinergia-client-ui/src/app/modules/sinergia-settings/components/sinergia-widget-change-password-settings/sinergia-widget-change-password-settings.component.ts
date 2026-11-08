import {Component, OnInit} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';

// models
import {IChangePasswordPayload, ISubscriptionCollection, IUser} from '../../../../models';

// const
import {SETTING_CHANGEPASSWORD_FIELDS, USERPROFILE_ERROR_FORM} from '../../config/config';
import {ERROR_CODE} from '../../../sinergia-common/config/config';

// ext lib
import {finalize} from 'rxjs/operators';
import {keyBy} from 'lodash';

// services
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaSettingsHttpService} from '../../services/sinergia-settings-http.service';
import {SinergiaFormValidationService} from '../../../sinergia-common/services/sinergia-form-validation.service';

@Component({
  selector: 'sinergia-sinergia-widget-change-password-settings',
  templateUrl: './sinergia-widget-change-password-settings.component.html',
  styleUrls: ['./sinergia-widget-change-password-settings.component.scss']
})
export class SinergiaWidgetChangePasswordSettingsComponent implements OnInit {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // Variable that contains the form of the setting user profile
  changePasswordForm: UntypedFormGroup;
  // current language
  language: string;
  // spinner flag
  isLoading: boolean;
  // manage hide/view password
  hidePassword: boolean;
  // User
  user: IUser;
  // message validate password regex
  messageValidatePassword: string;
  // change password fields
  changePasswordFields: any;

  /**
   * Sinergia widget user profile settings
   * @constructor
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaStoreService} _zStoreSrv - Manage sinergia store
   * @param {SinergiaSettingsHttpService} _zSettingsHttpSrv
   */
  constructor(private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zFormValidationSrv: SinergiaFormValidationService,
              private zLocaleSrv: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private _zSettingsHttpSrv: SinergiaSettingsHttpService) {
    // init variables
    this.hidePassword = true;
    this.messageValidatePassword = '';
    this.subscriptionCollection = {} as ISubscriptionCollection;
    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();
    // get user data
    this.getUser();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // start view spinner
    this.isLoading = true;
    this.subscriptionCollection.getMessageValidatePassword =
      this._zSettingsHttpSrv.getMessageValidatePassword()
        .pipe(
          finalize(() => {
            // initialize form
            this.initializeForm();
            // stop view spinner
            this.isLoading = false;
          })
        )
        .subscribe(
          (response) => {
            this.messageValidatePassword = response[this.language];
          });

    this.changePasswordFields = keyBy(SETTING_CHANGEPASSWORD_FIELDS, 'name');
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
    this.changePasswordForm = this._zUtilitiesSrv.initializeFormGroup(SETTING_CHANGEPASSWORD_FIELDS);
  }

  /**
   * Get data user
   */
  getUser(): void {
    // select name  profile for linguage
    this.user = this._zStoreSrv.getAuth('user');
  }

  /**
   * Method call service for change password
   */
  changePassword(): void {
    // mark as touched controls of form
    this._zFormValidationSrv.markControlsAsTouched(this.changePasswordForm);

    // set form valid
    this._zFormValidationSrv.setFormAsValid(this.changePasswordForm);

    // validate form
    this._validateForm();

    if (this.changePasswordForm.valid) {
      // create payload to sent for change password
      const authDataChangePassword: IChangePasswordPayload = {
        passwordOld: this.changePasswordForm.value.passwordOld,
        passwordNew: this.changePasswordForm.value.passwordNew,
        username: this.user.emailAddress
      };
      // set condition for view spinner
      this.isLoading = true;

      this.subscriptionCollection.getPasswordChange =
        this._zSettingsHttpSrv.getPasswordChange(authDataChangePassword)
          .subscribe(
            (response) => {
              this.initializeForm();
              // set condition stop spinner
              this.isLoading = false;
              // view success message for change password
              if (response.messageMultilingual) {
                this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
              }
            },
            err => {
              // set condition stop spinner
              this.isLoading = false;
              if (err.code === ERROR_CODE.code400001) { // vecchia password errata
                this.changePasswordForm.get('passwordOld').setErrors({incorrect: true});
              }
              if (err.code === ERROR_CODE.code400002) { //  nuova password errata
                this.changePasswordForm.get('passwordNew').setErrors({incorrect: true});
                this.changePasswordForm.get('passwordConfirm').setErrors({incorrect: true});
              }
            });
    }
  }

  /**
   * Method form validate form change password
   */
  private _validateForm(): void {
    let required = false;
    // Required old_password
    if (this.changePasswordForm.get('passwordOld').value === '') {
      this._zUtilitiesSrv.viewSnackBar('error', USERPROFILE_ERROR_FORM.requiredField);
      this.changePasswordForm.get('passwordOld').setErrors({incorrect: true});
      required = true;
    }
    // Required passwordNew
    if (this.changePasswordForm.get('passwordNew').value === '') {
      this._zUtilitiesSrv.viewSnackBar('error', USERPROFILE_ERROR_FORM.requiredField);
      this.changePasswordForm.get('passwordNew').setErrors({incorrect: true});
      required = true;
    }
    // Required passwordConfirm
    if (this.changePasswordForm.get('passwordConfirm').value === '') {
      this._zUtilitiesSrv.viewSnackBar('error', USERPROFILE_ERROR_FORM.requiredField);
      this.changePasswordForm.get('passwordConfirm').setErrors({incorrect: true});
      required = true;
    }
    // verify required
    if (!!required) {
      return;
    }

    // passwordNew !== passwordConfirm
    if (this.changePasswordForm.get('passwordNew').value !== this.changePasswordForm.get('passwordConfirm').value) {
      this._zUtilitiesSrv.viewSnackBar('error', USERPROFILE_ERROR_FORM.newPasswordMatch);
      this.changePasswordForm.get('passwordNew').setErrors({incorrect: true});
      this.changePasswordForm.get('passwordConfirm').setErrors({incorrect: true});
      return;
    }
    return;
  }

  /**
   * Method for checking the formal validity of fields
   * @param {string} field name of FormControlName
   * @return boolean
   */
  isInvalid(field: string): boolean {
    return this.changePasswordForm.get(field).invalid;
  }
}
