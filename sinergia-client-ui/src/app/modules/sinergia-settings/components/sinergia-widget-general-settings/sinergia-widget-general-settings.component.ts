import {Component, OnDestroy, OnInit} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';
import {DateAdapter} from '@angular/material/core';

// services
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaSettingsHttpService} from '../../services/sinergia-settings-http.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';

// const
import {SETTING_GENERAL_FIELDS} from '../../config/config';
import {CONFIGURATION_LANGUAGE, CONFIGURATION_LANGUAGE_COMBOBOX} from '../../../sinergia-common/config/config';

// models
import {IConfigUsers, ISubscriptionCollection} from '../../../../models';
import {cloneDeep} from "lodash";

@Component({
  selector: 'sinergia-widget-general-settings',
  templateUrl: './sinergia-widget-general-settings.component.html',
  styleUrls: ['./sinergia-widget-general-settings.component.scss']
})
export class SinergiaWidgetGeneralSettingsComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // Variable that contains the form of the setting notifications
  sinergiaForm: UntypedFormGroup;
  // Variabile contain languages list
  languages: any[];
  // current language
  language: string;
  // current config
  currentConfig: IConfigUsers;
  // spinner flag
  isLoading: boolean;
  // combobox fields
  optionlist: any;
  // combobox configuration
  config: any;

/**
 * Sinergia widget general settings
 * @constructor
 * @param {SinergiaUtilitiesService} _zUtilitiesSrv
 * @param {SinergiaLocaleService} zLocaleSrv - Manage sinergia store
 * @param {DateAdapter} _adapter - Angular Material Date Adapter
 * @param {SinergiaSettingsHttpService} zSettingsHttpSrv
 * @param {SinergiaStoreService} _zStoreSrv
 */
  constructor(private _zUtilitiesSrv: SinergiaUtilitiesService,
              private zLocaleSrv: SinergiaLocaleService,
              private _adapter: DateAdapter<Date>,
              private zSettingsHttpSrv: SinergiaSettingsHttpService,
              private _zStoreSrv: SinergiaStoreService) {

  // init variables
  this.subscriptionCollection = {} as ISubscriptionCollection;
  this.optionlist = {};
  this.config = CONFIGURATION_LANGUAGE_COMBOBOX;
  // get current language
  this.language = this.zLocaleSrv.getCurrentLanguage();
  // supported languages
  this.languages  = CONFIGURATION_LANGUAGE;

  // initialize form
  this.initializeForm();

  // get configuration
  this.getConfigUser();
}

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // populate combobox fields
    this.getFieldList();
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
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup(SETTING_GENERAL_FIELDS);
  }

  /**
   * Select Compare language
   * @param {any} listElem
   * @param {any} selectedElem
   * @return boolean
   */
  selectCompareLanguage(listElem: any, selectedElem: any): boolean {
    return listElem.id === selectedElem.id;
  }

  /**
   * Method call service for general settings
   */
  sendGeneralSettigs(): void {
    // set condition for view spinner
    this.isLoading = true;
    this.subscriptionCollection.getConfigUser =
      this.zSettingsHttpSrv.getUserLanguages(this.sinergiaForm.value.language)
        .subscribe(
          (response) => {
            // get selected lang
            // this.language = this.sinergiaForm.value.language + '-' + this.sinergiaForm.value.language.toUpperCase();
            this.language = this.languages.filter(el => el.lang === this.sinergiaForm.value.language)[0].id;
            // set current language in Locale service
            this.zLocaleSrv.setLocale(this.language);
            const currentLang = this.language.substr(0, 2);
            this._adapter.setLocale(currentLang);
            // save in store language
            this._zStoreSrv.setClientConfig('locale', this.language);
            this.getConfigUser();
          }
        );
  }

  /**
   * Method for get user configuration
   */
  private getConfigUser(): void {
    // set condition for view spinner
    this.isLoading = true;
    this.subscriptionCollection.getConfigUser =
      this.zSettingsHttpSrv.getConfigUser()
        .subscribe(
          (response: IConfigUsers) => {
            this.currentConfig = response;
            this.sinergiaForm.get('language').setValue( this.optionlist.filter(elem => elem.key === this.currentConfig.applicationLanguage)[0] ? this.optionlist.filter(elem => elem.key === this.currentConfig.applicationLanguage)[0].key : '' );
            // set condition stop spinner
            this.isLoading = false;
            // get current language
            this.language = this.zLocaleSrv.getCurrentLanguage();
          }, error => {
            // set condition stop spinner
            this.isLoading = false;
          }
        );
  }

  /**
   * Method to populate combobox fields
   */
  getFieldList(){
    this.optionlist = cloneDeep(this.languages);
    this.optionlist.map(elem => {
      elem.value = elem.labelMultilingual;
      elem.key = elem.lang;
      delete elem.labelMultilingual;
      delete elem.lang;
    })
  }

}

