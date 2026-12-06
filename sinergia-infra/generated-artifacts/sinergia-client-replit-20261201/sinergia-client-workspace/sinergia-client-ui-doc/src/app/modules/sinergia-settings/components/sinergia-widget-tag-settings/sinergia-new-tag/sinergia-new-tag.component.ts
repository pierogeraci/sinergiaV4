import {Component, OnDestroy, OnInit} from '@angular/core';
import {UntypedFormGroup} from "@angular/forms";
import {MatDialogRef} from "@angular/material/dialog";

// models
import {ISubscriptionCollection} from '../../../../../models';

// services
import {SinergiaLocaleService} from '../../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaSettingsHttpService} from '../../../services/sinergia-settings-http.service';

// config
import {NEW_TAG_CONFIG, POST_TAG_ERROR_MESSAGE} from '../../../config/config';
import {keyBy} from "lodash";

@Component({
  selector: 'sinergia-sinergia-new-tag',
  templateUrl: './sinergia-new-tag.component.html',
  styleUrls: ['./sinergia-new-tag.component.scss']
})

export class SinergiaNewTagComponent  implements OnInit, OnDestroy {

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // variable for new tag
  InsertTagValue: string;
  // current language
  language: string;
  // form control
  sinergiaForm: UntypedFormGroup;
  // form fields
  formFields: any;

  /**
   * Dialog insert new tag
   * @constructor
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {MatDialogRef<SinergiaNewTagComponent>} _matDialogRef
   * @param {SinergiaSettingsHttpService} _zSettingsHttpSrv
   */
  constructor(private _zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _matDialogRef: MatDialogRef<SinergiaNewTagComponent>,
              private _zSettingsHttpSrv: SinergiaSettingsHttpService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.formFields = keyBy(NEW_TAG_CONFIG, 'name');
    // set current language
    this.language = this._zLocaleSrv.getCurrentLanguage();

  }

  ngOnInit(): void {
    // initialize form
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup(NEW_TAG_CONFIG);
  }

  ngOnDestroy(): void {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Hidden icon for clear input search
   * @return boolean
   */
  doClearIconHidden(): boolean {
    return !this.sinergiaForm.get('nomeTag')?.value || this.sinergiaForm.get('nomeTag')?.value === '';
  }

  /**
   * Clear input search
   */
  doClearInputSearch(): void {
    this.sinergiaForm.get('nomeTag')?.setValue('')
  }

  /**
   * Insert tag
   */
  doInsertTag(): void {
    if (this.InsertTagValue) {
      if (!this.InsertTagValue.toLowerCase().includes('preferit') && !this.InsertTagValue.toLowerCase().includes('favorit')) {
        this.subscriptionCollection.getPostTags =
          this._zSettingsHttpSrv.getPostTags(this.InsertTagValue)
            .subscribe(
              (response) => {
                this.InsertTagValue = '';
                this._matDialogRef.close(true);
              });
      } else {
        this._zUtilitiesSrv.viewSnackBar('error', POST_TAG_ERROR_MESSAGE);
      }
    }
  }
}
