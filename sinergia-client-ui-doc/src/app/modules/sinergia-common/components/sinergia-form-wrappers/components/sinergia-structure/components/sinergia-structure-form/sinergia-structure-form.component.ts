import {Component, Inject, OnDestroy, OnInit} from '@angular/core';
import {UntypedFormControl, UntypedFormGroup} from '@angular/forms';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

// components
import {SinergiaWidgetConfirmDialogComponent} from '../../../../../sinergia-confirm-dialog/sinergia-widget-confirm-dialog.component';

// services
import {SinergiaUtilitiesService} from '../../../../../../services/sinergia-utilities.service';
import {SinergiaFormValidationService} from '../../../../../../services/sinergia-form-validation.service';
import {SinergiaFormCollectionService} from '../../../../../../services/sinergia-form-collection.service';

// const
import {FAIL_ERROR_VALIDATE_STRUCTURED_DATA} from '../../../../../../config/config';
import {IEntityComponentCollection} from '../../../../../../../../models';

// ext lib
import {utcToZonedTime} from 'date-fns-tz';
import {isValid} from 'date-fns';

@Component({
  selector: 'sinergia-structure-form',
  templateUrl: './sinergia-structure-form.component.html',
  styleUrls: ['./sinergia-structure-form.component.scss']
})
export class SinergiaStructureFormComponent implements OnInit, OnDestroy {
  // form
  sinergiaForm: UntypedFormGroup;
  // form fields list
  formFieldsList: string[];

  /**
   * Structured properties
   * @constructor
   * @param {MatDialogRef} _matDialogRef
   * @param {any} formConfig
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaFormCollectionService} _zFormCollectionSrv
   */
  constructor(private _matDialogRef: MatDialogRef<SinergiaWidgetConfirmDialogComponent>,
              @Inject(MAT_DIALOG_DATA) public formConfig: any,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zFormValidationSrv: SinergiaFormValidationService,
              private _zFormCollectionSrv: SinergiaFormCollectionService) {

    // init form
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // build form fields list
    this.formFieldsList = Object.keys(this.formConfig.properties);// TODO Virgy: verificare se serve SORT, o ordine gia è giusto

    /** RECORD FORM & CONFIG in validation service */
    const key = 'item_' + (!!this.formConfig.itemJCRUUID ? this.formConfig.itemJCRUUID : this.formConfig.entityJcrName ) + '_' + this.formConfig.parentField;
    this._zFormCollectionSrv.setForm(key, this.sinergiaForm);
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

    this._zFormValidationSrv.checkFormValidity(this.sinergiaForm, this.formConfig.properties);

    if (!(this.sinergiaForm.valid || (!this.sinergiaForm.valid && !this.sinergiaForm.invalid))) {
      this._zUtilitiesSrv.viewSnackBar('error', FAIL_ERROR_VALIDATE_STRUCTURED_DATA);
      return;
    }

    for (const [key, prop] of Object.entries(this.formConfig.properties as IEntityComponentCollection)) {
      // conrtoll weakref type
      if (prop.type === 'weakreference' ) {
        const fieldValue = this.sinergiaForm.get(prop.name).value;
        if (!!fieldValue && typeof fieldValue !== 'object') {
          // set error
          this._zFormValidationSrv.setFieldAsErrored(this.sinergiaForm.get(prop.name) as UntypedFormControl);
          this._zFormValidationSrv.setFieldAsTouched(this.sinergiaForm.get(prop.name) as UntypedFormControl);
        }
      }

      // controll type date data
      if (prop.type === 'datetime') {
        const timeZone = Intl.DateTimeFormat().resolvedOptions().timeZone;
        const dateUTC =
          this.sinergiaForm.get(prop.name).value
            ? utcToZonedTime(new Date(this.sinergiaForm.get(prop.name).value), timeZone)
            : utcToZonedTime(new Date(), timeZone);

        if (!isValid(dateUTC)) {
          this._zFormValidationSrv.setFieldAsErrored(this.sinergiaForm.get(prop.name) as UntypedFormControl);
          this._zFormValidationSrv.setFieldAsTouched(this.sinergiaForm.get(prop.name) as UntypedFormControl);
        }
      }
      newStrData[prop.name] = !!this.sinergiaForm.get(prop.name).value ? this.sinergiaForm.get(prop.name).value : null;
    }

    if (this.sinergiaForm.invalid) {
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
