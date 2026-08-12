import {Component, OnDestroy, OnInit} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';
import {MatDialogRef} from "@angular/material/dialog";

// services
import {ZoonUtilitiesService} from '../../../zoon-common/services/zoon-utilities.service';
import {ZoonAuthenticationHttpService} from '../../services/zoon-authentication-http.service';
import {ZoonService} from '../../../../services/zoon.service';
import {ZoonFormValidationService} from '../../../zoon-common/services/zoon-form-validation.service';
import {ZoonCheckViewSpinnerFullPageService} from '../../../../services/zoon-check-view-spinner-full-page.service';
import {ZoonLocaleService} from '../../../../services/zoon-locale.service';

// consts
import {FORG_PASSW_FIELDS} from '../../config/config';

// models
import {ISubscriptionCollection} from '../../../../models';

// ext lib
import {cloneDeep, keyBy} from 'lodash';
import {finalize} from 'rxjs/operators';

@Component({
  selector: 'zoon-widget-forgot-password',
  templateUrl: './zoon-widget-forgot-password.component.html',
  styleUrls: ['./zoon-widget-forgot-password.component.scss']
})
export class ZoonWidgetForgotPasswordComponent implements OnInit, OnDestroy {
  // recaptcha is valid
  isRecaptchaValid: boolean;

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // Variable that contains the form of the forgot password component
  zoonForm: UntypedFormGroup;
  language: string;
  properties: any;

  /**
   * Zoon Login - dialog Forgot Password
   *
   * @constructor
   * @param {matDialogRef} matDialogRef
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   * @param {ZoonFormValidationService} _zFormValidationSrv
   * @param {ZoonAuthenticationHttpService} _zAuthHttpSrv
   * @param {ZoonService} _zoonSrv
   * @param {ZoonLocaleService} zLocaleSrv
   * @param {ZoonCheckViewSpinnerFullPageService} _zSpinnerSrv
   */
  constructor(private matDialogRef: MatDialogRef<ZoonWidgetForgotPasswordComponent>,
              private _zUtilitiesSrv: ZoonUtilitiesService,
              private _zFormValidationSrv: ZoonFormValidationService,
              private _zAuthHttpSrv: ZoonAuthenticationHttpService,
              private _zoonSrv: ZoonService,
              private zLocaleSrv: ZoonLocaleService,
              private _zCheckViewSpinner: ZoonCheckViewSpinnerFullPageService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.isRecaptchaValid = false;
    this.language = this.zLocaleSrv.getCurrentLanguage();

    // initialize form
    this.zoonForm = this._zUtilitiesSrv.initializeFormGroup(FORG_PASSW_FIELDS);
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
    this._zFormValidationSrv.checkReqFormFieldValidity(this.zoonForm, fields);
    // check form validity
    this._zFormValidationSrv.checkFormValidity(this.zoonForm, fields);

    if (this.zoonForm.valid || (!this.zoonForm.valid && !this.zoonForm.invalid)) {
      // set configuration for view spinner full page
      this._zCheckViewSpinner.setViewSpinnerFullPage$(true);

      this.subscriptionCollection.setPasswordRecovery =
        this._zAuthHttpSrv.getPasswordRecovery(this.zoonForm.get('email').value)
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
    return this.zoonForm.get(field).invalid;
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
