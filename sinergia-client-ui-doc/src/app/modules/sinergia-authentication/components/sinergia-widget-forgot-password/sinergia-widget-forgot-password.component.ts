import {Component, OnDestroy, OnInit} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';
import {MatDialogRef} from "@angular/material/dialog";

// services
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaAuthenticationHttpService} from '../../services/sinergia-authentication-http.service';
import {SinergiaService} from '../../../../services/sinergia.service';
import {SinergiaFormValidationService} from '../../../sinergia-common/services/sinergia-form-validation.service';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';

// consts
import {FORG_PASSW_FIELDS} from '../../config/config';

// models
import {ISubscriptionCollection} from '../../../../models';

// ext lib
import {cloneDeep, keyBy} from 'lodash';
import {finalize} from 'rxjs/operators';

@Component({
  selector: 'sinergia-widget-forgot-password',
  templateUrl: './sinergia-widget-forgot-password.component.html',
  styleUrls: ['./sinergia-widget-forgot-password.component.scss']
})
export class SinergiaWidgetForgotPasswordComponent implements OnInit, OnDestroy {
  // recaptcha is valid
  isRecaptchaValid: boolean;

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // Variable that contains the form of the forgot password component
  sinergiaForm: UntypedFormGroup;
  language: string;
  properties: any;

  /**
   * Sinergia Login - dialog Forgot Password
   *
   * @constructor
   * @param {matDialogRef} matDialogRef
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaAuthenticationHttpService} _zAuthHttpSrv
   * @param {SinergiaService} _sinergiaSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaCheckViewSpinnerFullPageService} _zSpinnerSrv
   */
  constructor(private matDialogRef: MatDialogRef<SinergiaWidgetForgotPasswordComponent>,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zFormValidationSrv: SinergiaFormValidationService,
              private _zAuthHttpSrv: SinergiaAuthenticationHttpService,
              private _sinergiaSrv: SinergiaService,
              private zLocaleSrv: SinergiaLocaleService,
              private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.isRecaptchaValid = false;
    this.language = this.zLocaleSrv.getCurrentLanguage();

    // initialize form
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup(FORG_PASSW_FIELDS);
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {

    // set properties of input fields
    this.properties = keyBy(FORG_PASSW_FIELDS, 'name')
  }

  ngOnDestroy(): void {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Method for close dialog forgot password
   */
  doCloseDialog(): void {
    this.matDialogRef.close(true);
  }

  /**
   * Method for send mail
   */
  doSendMail(): void {
    const fields =
      keyBy(
        cloneDeep(FORG_PASSW_FIELDS).map(elem => {elem.entityComponentFormConfig.validator = elem.entityComponentFormConfig.validator + ',email'; return elem}),
        'name'
      );

    // check required fields validity
    this._zFormValidationSrv.checkReqFormFieldValidity(this.sinergiaForm, fields);
    // check form validity
    this._zFormValidationSrv.checkFormValidity(this.sinergiaForm, fields);

    if (this.sinergiaForm.valid || (!this.sinergiaForm.valid && !this.sinergiaForm.invalid)) {
      // set configuration for view spinner full page
      this._zCheckViewSpinner.setViewSpinnerFullPage$(true);

      this.subscriptionCollection.setPasswordRecovery =
        this._zAuthHttpSrv.getPasswordRecovery(this.sinergiaForm.get('email').value)
          .pipe(
            finalize(() => {
              // set configuration for view spinner full page
              this._zCheckViewSpinner.setViewSpinnerFullPage$(false);
            })
          )
          .subscribe((response) => {
              // close dialog
              this.matDialogRef.close(true);
            }
          );
    }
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

  /**
   * Disable submit button
   * @return boolean
   */
  isResolved(): boolean {
    return !this.isRecaptchaValid;
  }
}
