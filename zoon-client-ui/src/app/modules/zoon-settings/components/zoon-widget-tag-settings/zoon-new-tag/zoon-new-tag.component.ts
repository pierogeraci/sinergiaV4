import {Component, OnDestroy, OnInit} from '@angular/core';
import {UntypedFormGroup} from "@angular/forms";
import {MatDialogRef} from "@angular/material/dialog";

// models
import {ISubscriptionCollection} from '../../../../../models';

// services
import {ZoonLocaleService} from '../../../../../services/zoon-locale.service';
import {ZoonUtilitiesService} from '../../../../zoon-common/services/zoon-utilities.service';
import {ZoonSettingsHttpService} from '../../../services/zoon-settings-http.service';

// config
import {NEW_TAG_CONFIG, POST_TAG_ERROR_MESSAGE} from '../../../config/config';
import {keyBy} from "lodash";

@Component({
  selector: 'zoon-zoon-new-tag',
  templateUrl: './zoon-new-tag.component.html',
  styleUrls: ['./zoon-new-tag.component.scss']
})

export class ZoonNewTagComponent  implements OnInit, OnDestroy {

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // variable for new tag
  InsertTagValue: string;
  // current language
  language: string;
  // form control
  zoonForm: UntypedFormGroup;
  // form fields
  formFields: any;

  /**
   * Dialog insert new tag
   * @constructor
   * @param {ZoonLocaleService} _zLocaleSrv
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   * @param {MatDialogRef<ZoonNewTagComponent>} _matDialogRef
   * @param {ZoonSettingsHttpService} _zSettingsHttpSrv
   */
  constructor(private _zLocaleSrv: ZoonLocaleService,
              private _zUtilitiesSrv: ZoonUtilitiesService,
              private _matDialogRef: MatDialogRef<ZoonNewTagComponent>,
              private _zSettingsHttpSrv: ZoonSettingsHttpService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.formFields = keyBy(NEW_TAG_CONFIG, 'name');
    // set current language
    this.language = this._zLocaleSrv.getCurrentLanguage();

  }

  ngOnInit(): void {
    // initialize form
    this.zoonForm = this._zUtilitiesSrv.initializeFormGroup(NEW_TAG_CONFIG);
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
    return !this.zoonForm.get('nomeTag')?.value || this.zoonForm.get('nomeTag')?.value === '';
  }

  /**
   * Clear input search
   */
  doClearInputSearch(): void {
    this.zoonForm.get('nomeTag')?.setValue('')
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
