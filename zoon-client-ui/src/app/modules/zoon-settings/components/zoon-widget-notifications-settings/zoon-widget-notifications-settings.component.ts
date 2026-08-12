import {Component, OnDestroy, OnInit} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';

// services
import {ZoonUtilitiesService} from '../../../zoon-common/services/zoon-utilities.service';
import {ZoonSettingsHttpService} from '../../services/zoon-settings-http.service';
import {ZoonLocaleService} from '../../../../services/zoon-locale.service';

// const
import {
  CONFIG_SETTINGS_NOTIFICATION,
  SETTING_NOTIFICATIONS_FIELDS,
  SETTINGS_NOTIFICATIONS_EXPIRATION,
  SETTINGS_NOTIFICATIONS_QUANTITY
} from '../../config/config';

// models
import {IConfigUsers, IResultResponse, ISubscriptionCollection} from '../../../../models';

@Component({
  selector: 'zoon-widget-notifications-settings',
  templateUrl: './zoon-widget-notifications-settings.component.html',
  styleUrls: ['./zoon-widget-notifications-settings.component.scss']
})
export class ZoonWidgetNotificationsSettingsComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // Variable that contains the form of the setting notifications
  zoonForm: UntypedFormGroup;

  // Variabile contain expirations
  notificationQuantityValidity: any;
  // Variabile contain quantities
  notificationQuantityMax: any;
  // current config
  currentConfig: IConfigUsers;
  // spinner flag
  isLoading: boolean;
  // actual language
  language: any;
  // Object contain quantities
  optionListNotificationQuantity: any;
  // Object contain quality validity
  optionListNotificationQualityValidity: any;
  // config Notifications
  configNotificationQuantity: any;

  /**
   * Zoon widget notifications settings
   * @constructor
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   * @param {ZoonSettingsHttpService} zSettingsHttpSrv
   * @param {ZoonLocaleService} zLocaleSrv
   */
  constructor(private _zUtilitiesSrv: ZoonUtilitiesService,
              private zSettingsHttpSrv: ZoonSettingsHttpService,
              private zLocaleSrv: ZoonLocaleService) {
    // init variables
    this.optionListNotificationQuantity = [];
    this.optionListNotificationQualityValidity = [];
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.notificationQuantityMax = SETTINGS_NOTIFICATIONS_QUANTITY;
    this.notificationQuantityValidity = SETTINGS_NOTIFICATIONS_EXPIRATION;
    this.language = this.zLocaleSrv.getCurrentLanguage();
    this.configNotificationQuantity = CONFIG_SETTINGS_NOTIFICATION;

    // get configuration
    this.getConfigUser();

    // initialize form
    this.initializeForm();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {

    // populate combobox fields
    this.getNotificationQuantityField();
    this.getNotificationQualityValidityField()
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
    this.zoonForm = this._zUtilitiesSrv.initializeFormGroup(SETTING_NOTIFICATIONS_FIELDS);
  }

  /**
   * Method call service for send notification settings
   */
  doSendNotificationSettigs(): void {
    // set condition for view spinner
    this.isLoading = true;
    this.subscriptionCollection.getConfigUser =
      this.zSettingsHttpSrv.getUserNotifications(this.zoonForm.value.notificationQuantityMax, this.zoonForm.value.notificationQuantityValidity)
        .subscribe(
          (response: IResultResponse) => {
            // view snackbar success
            if (!!response.messageMultilingual) {
              this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
            }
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
            // set default value
            this.zoonForm.get('notificationQuantityMax').setValue( !!this.currentConfig.notificationQuantityMax ? this.currentConfig.notificationQuantityMax : '' );
            this.zoonForm.get('notificationQuantityValidity').setValue( !!this.currentConfig.notificationQuantityValidity ? this.currentConfig.notificationQuantityValidity : '' );
            // set condition stop spinner
            this.isLoading = false;
          },
          error => {
            // set condition stop spinner
            this.isLoading = false;
          }
        );
  }

  /**
   * Select Compare
   * @param {any} listElem
   * @param {any} selectedElem
   * @return boolean
   */
  selectCompare(listElem: any, selectedElem: any): boolean {
    return listElem === selectedElem;
  }

  /**
   * Method to populate notification quantity field
   */
  getNotificationQuantityField() {
    this.notificationQuantityMax.forEach((elem, index) => {
      this.optionListNotificationQuantity[index] = {value: {it: elem, en: elem}, key: elem}
    })
  }

  /**
   * Method to populate notification quality field
   */
  getNotificationQualityValidityField() {
    this.notificationQuantityValidity.forEach((elem, index) => {
      this.optionListNotificationQualityValidity[index] = {value: {it: elem, en: elem}, key: elem}
    })
  }
}
