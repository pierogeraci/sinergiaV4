import {Component, ElementRef, EventEmitter, Input, OnChanges, Output, SimpleChanges, ViewChild} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';

// services
import {ZoonLocaleService} from '../../../../../services/zoon-locale.service';
import {ZoonUtilitiesService} from '../../../services/zoon-utilities.service';
import {ZoonAssetHttpService} from '../services/zoon-asset-http.service';
import {ZoonCommonHttpService} from '../../../services/zoon-common-http.service';
import {ZoonFormValidationService} from '../../../services/zoon-form-validation.service';
import {ZoonFormCollectionService} from '../../../services/zoon-form-collection.service';

// ext lib
import {cloneDeep, isEqual, keyBy} from 'lodash';

// models
import {FAIL_ERROR_EXECUTE_ACTIONS} from '../../../config/config';

@Component({
  selector: 'zoon-asset-document',
  templateUrl: './zoon-asset-document.component.html',
  styleUrls: ['./zoon-asset-document.component.scss']
})
export class ZoonAssetDocumentComponent implements OnChanges {
  @ViewChild('fileInput', {static: false}) fileInput: ElementRef;

  @Input() config: any;
  @Input() data: any;
  @Input() isLoading: boolean;
  @Output() updateAssets: EventEmitter<any> = new EventEmitter();

  // file
  files: any;
  // Variable that contains the form of change password component
  zoonForm: UntypedFormGroup;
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
   * @param {ZoonLocaleService} zLocaleSrv
   * @param {ZoonUtilitiesService} zViewSrv
   * @param {ZoonAssetHttpService} zItemAssetHttpSrv
   * @param {ZoonCommonHttpService} zViewHttpSrv
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   * @param {ZoonFormValidationService} _zFormValidationSrv
   * @param {ZoonFormCollectionService} _zFormCollectionSrv
   */
  constructor(private zLocaleSrv: ZoonLocaleService,
              private zItemAssetHttpSrv: ZoonAssetHttpService,
              private zViewHttpSrv: ZoonCommonHttpService,
              private _zUtilitiesSrv: ZoonUtilitiesService,
              private _zFormValidationSrv: ZoonFormValidationService,
              private _zFormCollectionSrv: ZoonFormCollectionService) {
    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();

    this.zoonForm = this._zUtilitiesSrv.initializeFormGroup();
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
    this._zFormCollectionSrv.setForm(key, this.zoonForm);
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
    this.zoonForm.reset();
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
    if (!(this.zoonForm.valid || (!this.zoonForm.valid && !this.zoonForm.invalid))) {
      const errorMessage = cloneDeep(FAIL_ERROR_EXECUTE_ACTIONS);
      errorMessage.it = errorMessage.it.replace('{action}', 'Upload');
      errorMessage.en = errorMessage.it.replace('{action}', 'Upload');
      this._zUtilitiesSrv.viewSnackBar('error', errorMessage);
      return;
    }

    /** check required */
    this._zFormValidationSrv.checkReqFormFieldValidity(this.zoonForm, this.properties, this.config.required);
    /** check form validity */
    this._zFormValidationSrv.checkFormValidity(this.zoonForm, this.properties);

    // possible future control of required structure

    // if form is valid
    if (this.zoonForm.valid || (!this.zoonForm.valid && !this.zoonForm.invalid)) {
      // set condition for view spinner
      this.isLoading = true;

      this.zItemAssetHttpSrv.uploadItemAsset(this.files)
        .subscribe(response => {
          // add asset in assetList of item
          const assetItem = this._zFormValidationSrv.createPayload(this.properties, this.zoonForm);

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
          this.zoonForm.reset();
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
    if (!!this.zoonForm) {
      return this.zoonForm.get(field).valid || (!this.zoonForm.get(field).valid && !this.zoonForm.get(field).invalid);
    }
    return true;
  }
}
