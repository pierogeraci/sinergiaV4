import {Component, ElementRef, EventEmitter, Input, OnChanges, Output, SimpleChanges, ViewChild} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';

// services
import {SinergiaLocaleService} from '../../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../../services/sinergia-utilities.service';
import {SinergiaAssetHttpService} from '../services/sinergia-asset-http.service';
import {SinergiaCommonHttpService} from '../../../services/sinergia-common-http.service';
import {SinergiaFormValidationService} from '../../../services/sinergia-form-validation.service';
import {SinergiaFormCollectionService} from '../../../services/sinergia-form-collection.service';

// ext lib
import {cloneDeep, isEqual, keyBy} from 'lodash';

// models
import {FAIL_ERROR_EXECUTE_ACTIONS} from '../../../config/config';

@Component({
  selector: 'sinergia-asset-document',
  templateUrl: './sinergia-asset-document.component.html',
  styleUrls: ['./sinergia-asset-document.component.scss']
})
export class SinergiaAssetDocumentComponent implements OnChanges {
  @ViewChild('fileInput', {static: false}) fileInput: ElementRef;

  @Input() config: any;
  @Input() data: any;
  @Input() isLoading: boolean;
  @Output() updateAssets: EventEmitter<any> = new EventEmitter();

  // file
  files: any;
  // Variable that contains the form of change password component
  sinergiaForm: UntypedFormGroup;
  // form's fields
  formFields: string[];
  // current language
  language: string;

  // Form configuration
  properties: any; // IEntityPropColection


  screenWidth: number;

  /**
   * Item assets document
   * @constructor
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaUtilitiesService} zViewSrv
   * @param {SinergiaAssetHttpService} zItemAssetHttpSrv
   * @param {SinergiaCommonHttpService} zViewHttpSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaFormCollectionService} _zFormCollectionSrv
   */
  constructor(private zLocaleSrv: SinergiaLocaleService,
              private zItemAssetHttpSrv: SinergiaAssetHttpService,
              private zViewHttpSrv: SinergiaCommonHttpService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zFormValidationSrv: SinergiaFormValidationService,
              private _zFormCollectionSrv: SinergiaFormCollectionService) {
    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();

    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnChanges(changes: SimpleChanges) {
    if (!!changes?.config?.currentValue) {
      if (!isEqual(changes.config.previousValue, changes.config.currentValue)) {
        this.processConfig();
      }
    }
  }
  // Lifecycle hooks - Angular  (fine)

  processConfig(): void {
    // set asset form's fields permissions
    this.config.fields
      .map(elem => {
        elem.permissions = this._zFormValidationSrv.setPropertyPermissions(elem.name, this.config.permissions);
        return elem;
      });

    this.formFields =
      this.config.fields
        .map(elem => elem.name);

    this.properties = keyBy(this.config.fields, 'name');

    /** RECORD FORM & CONFIG in validation service */
    const key = 'item_' + (!!this.config.itemJCRUUID ? this.config.itemJCRUUID : 'asset-form' ) + '_' + this.config.name;
    this._zFormCollectionSrv.setForm(key, this.sinergiaForm);
    this._zFormCollectionSrv.setConfig(key,this.properties);
  }

  /**
   * Upload file
   * @param event
   */
  uploadAsset(event): void {
    this.files = event[0];
    if (this.config.fields.length === 0) {
      this.saveAsset(event);
    }
  }

  /**
   * Reset form
   * @param event
   */
  undoUpload(event): void {
    this.sinergiaForm.reset();
    this.files = null;
  }

  /**
   * Metodo che verifica se il documento e l'eventuale form è valida
   * @return boolean
   */
  isDisabledSent(): boolean {
    return !!this.files;
  }

  /**
   * Sends the data to the server
   * @param {MouseEvent} event
   */
  saveAsset(event: MouseEvent): void {
    /** if forms aren't valid: stop */
    if (!(this.sinergiaForm.valid || (!this.sinergiaForm.valid && !this.sinergiaForm.invalid))) {
      const errorMessage = cloneDeep(FAIL_ERROR_EXECUTE_ACTIONS);
      errorMessage.it = errorMessage.it.replace('{action}', 'Upload');
      errorMessage.en = errorMessage.it.replace('{action}', 'Upload');
      this._zUtilitiesSrv.viewSnackBar('error', errorMessage);
      return;
    }

    /** check required */
    this._zFormValidationSrv.checkReqFormFieldValidity(this.sinergiaForm, this.properties, this.config.required);
    /** check form validity */
    this._zFormValidationSrv.checkFormValidity(this.sinergiaForm, this.properties);

    // possible future control of required structure

    // if form is valid
    if (this.sinergiaForm.valid || (!this.sinergiaForm.valid && !this.sinergiaForm.invalid)) {
      // set condition for view spinner
      this.isLoading = true;

      this.zItemAssetHttpSrv.uploadItemAsset(this.files)
        .subscribe(response => {
          // add asset in assetList of item
          const assetItem = this._zFormValidationSrv.createPayload(this.properties, this.sinergiaForm);

          // error case
          if (assetItem === 'err') {
            this.isLoading = false;
            return;
          }

          assetItem.modifyForServer = {};
          assetItem.modifyForServer.upload = response.upload;
          assetItem.resources = response.resources;
          // assetItem.entityJcrName = this.config.formConfig.name; TODO Alex & Virgy verificare se serve passare entityJcrName quando modificheremo invio payload

          // reset form
          this.sinergiaForm.reset();
          this.files = null;
          this.fileInput.nativeElement.value = null;

          // set condition for stop spinner
          this.isLoading = false;

          // refresh the table
          this.updateAssets.emit(assetItem);
        },
        error => {
          // set condition for stop spinner
          this.isLoading = false;
      });
    }
  }

  /**
   * Checks if the field is valid
   * @param {string} field
   * @return boolean
   */
  isValid(field: string): boolean {
    if (!!this.sinergiaForm) {
      return this.sinergiaForm.get(field).valid || (!this.sinergiaForm.get(field).valid && !this.sinergiaForm.get(field).invalid);
    }
    return true;
  }
}
