import {Component, Inject, OnDestroy, OnInit} from '@angular/core';
import {UntypedFormControl, UntypedFormGroup} from '@angular/forms';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

// components
import {ZoonWidgetConfirmDialogComponent} from '../../../../../zoon-confirm-dialog/zoon-widget-confirm-dialog.component';

// services
import {ZoonUtilitiesService} from '../../../../../../services/zoon-utilities.service';
import {ZoonFormValidationService} from '../../../../../../services/zoon-form-validation.service';
import {ZoonFormCollectionService} from '../../../../../../services/zoon-form-collection.service';

// const
import {FAIL_ERROR_VALIDATE_STRUCTURED_DATA} from '../../../../../../config/config';
import {IEntityComponentCollection} from '../../../../../../../../models';

// ext lib
import {utcToZonedTime} from 'date-fns-tz';
import {isValid} from 'date-fns';

@Component({
  selector: 'zoon-structure-form',
  templateUrl: './zoon-structure-form.component.html',
  styleUrls: ['./zoon-structure-form.component.scss']
})
export class ZoonStructureFormComponent implements OnInit, OnDestroy {
  // form
  zoonForm: UntypedFormGroup;
  // form fields list
  formFieldsList: string[];

  /**
   * Structured properties
   * @constructor
   * @param {MatDialogRef} _matDialogRef
   * @param {any} formConfig
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   * @param {ZoonFormValidationService} _zFormValidationSrv
   * @param {ZoonFormCollectionService} _zFormCollectionSrv
   */
  constructor(private _matDialogRef: MatDialogRef<ZoonWidgetConfirmDialogComponent>,
              @Inject(MAT_DIALOG_DATA) public formConfig: any,
              private _zUtilitiesSrv: ZoonUtilitiesService,
              private _zFormValidationSrv: ZoonFormValidationService,
              private _zFormCollectionSrv: ZoonFormCollectionService) {

    // init form
    this.zoonForm = this._zUtilitiesSrv.initializeFormGroup();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // build form fields list
    this.formFieldsList = Object.keys(this.formConfig.properties);// TODO Virgy: verificare se serve SORT, o ordine gia è giusto

    /** RECORD FORM & CONFIG in validation service */
    const key = 'item_' + (!!this.formConfig.itemJCRUUID ? this.formConfig.itemJCRUUID : this.formConfig.entityJcrName ) + '_' + this.formConfig.parentField;
    this._zFormCollectionSrv.setForm(key, this.zoonForm);
    this._zFormCollectionSrv.setConfig(key, this.formConfig.properties);
  }

  ngOnDestroy(): void { }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Save data
   */
  saveData(): void {
    // validazione required widget-item perchè dipendente dalla action
    const newStrData = {} as any;

    this._zFormValidationSrv.checkFormValidity(this.zoonForm, this.formConfig.properties);

    if (!(this.zoonForm.valid || (!this.zoonForm.valid && !this.zoonForm.invalid))) {
      this._zUtilitiesSrv.viewSnackBar('error', FAIL_ERROR_VALIDATE_STRUCTURED_DATA);
      return;
    }

    for (const [key, prop] of Object.entries(this.formConfig.properties as IEntityComponentCollection)) {
      // conrtoll weakref type
      if (prop.type === 'weakreference' ) {
        const fieldValue = this.zoonForm.get(prop.name).value;
        if (!!fieldValue && typeof fieldValue !== 'object') {
          // set error
          this._zFormValidationSrv.setFieldAsErrored(this.zoonForm.get(prop.name) as UntypedFormControl);
          this._zFormValidationSrv.setFieldAsTouched(this.zoonForm.get(prop.name) as UntypedFormControl);
        }
      }

      // controll type date data
      if (prop.type === 'datetime') {
        const timeZone = Intl.DateTimeFormat().resolvedOptions().timeZone;
        const dateUTC =
          this.zoonForm.get(prop.name).value
            ? utcToZonedTime(new Date(this.zoonForm.get(prop.name).value), timeZone)
            : utcToZonedTime(new Date(), timeZone);

        if (!isValid(dateUTC)) {
          this._zFormValidationSrv.setFieldAsErrored(this.zoonForm.get(prop.name) as UntypedFormControl);
          this._zFormValidationSrv.setFieldAsTouched(this.zoonForm.get(prop.name) as UntypedFormControl);
        }
      }
      newStrData[prop.name] = !!this.zoonForm.get(prop.name).value ? this.zoonForm.get(prop.name).value : null;
    }

    if (this.zoonForm.invalid) {
      return;
    }
    // caso della modifica
    if (!!this.formConfig.data?.structuredJcrUUID) {
      newStrData.structuredJcrUUID = this.formConfig.data.structuredJcrUUID;
    }

    // close without save
    this._matDialogRef.close(newStrData);
  }

  /**
   * Close structured properties form dialog
   */
  closeDialog(): void {
    // close without save
    this._matDialogRef.close();
  }
}
