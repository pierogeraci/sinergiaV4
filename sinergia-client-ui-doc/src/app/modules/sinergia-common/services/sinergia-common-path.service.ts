import { Injectable } from '@angular/core';

// const
import * as CONFIG from '../../../config/config';

// services
import {SinergiaService} from '../../../services/sinergia.service';

@Injectable()
export class SinergiaCommonPathService {
  notificatiosUreadSCountPath = '/clients/users/profiles/notifications/unreads/count';
  comboPropertiesAvailableValuesPath = '/clients/users/profiles/items/properties/available/values';
  itemReferencePath = '/clients/users/profiles/items/reference/{weakReference}/search';
  favoritePath = '/clients/users/profiles/items/favorites';
  itemReferenceSearchPath = '/clients/users/profiles/items/reference/search';
  organizationLogoPath = '/clients/config/organization/logo';
  executionRulePath = '/clients/users/profiles/items/rules';

  /**
   * Provides paths for rest services for Sinergia-Common
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * The paths
   */
  private _NOTIFICATIONS_UNREADS_COUNT =
    (CONFIG.MOCK.notifications ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) +
    this.notificatiosUreadSCountPath + (CONFIG.MOCK.notifications ? '.json' : '/');
  private _COMBO_PROPERTIES_AVAILABLE_VALUE = (CONFIG.MOCK.items ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.comboPropertiesAvailableValuesPath + (CONFIG.MOCK.items ? '.json' : '/');
  private _ITEM_REFERENCE = (CONFIG.MOCK.itemReference ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemReferencePath + (CONFIG.MOCK.itemReference ? '.json' : '/');
  private _FAVORITE = (CONFIG.MOCK.favorites ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.favoritePath + (CONFIG.MOCK.favorites ? '.json' : '/');
  private _ITEM_REFERENCE_SEARCH = (CONFIG.MOCK.entities ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemReferenceSearchPath + (CONFIG.MOCK.entities ? '.json' : '/');
  private _ORGANIZATION_LOGO = (CONFIG.MOCK.organizationLogo ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.organizationLogoPath + (CONFIG.MOCK.organizationLogo ? '.json' : '/');
  private _EXECUTE_RULE = (CONFIG.MOCK.executionRule ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.executionRulePath + (CONFIG.MOCK.executionRule ? '.json' : '/');

  /**
   * Provide path to notifications unreads count
   * @return {string} return path
   */
  getNotificatiosUreadSCount(): string {
    return this._NOTIFICATIONS_UNREADS_COUNT;
  }

  /**
   * Provide path to notifications unreads count
   * @return {string} return path
   */
  getComboPropertiesAvailableValues(): string {
    return this._COMBO_PROPERTIES_AVAILABLE_VALUE;
  }

  /**
   * Provide path to action on weakReferences search
   * @return {string} return path
   */
  getItemReference(): string {
    return this._ITEM_REFERENCE;
  }

  /**
   * Provide path to action on weakReferences search
   * @return {string} return path
   */
  getItemReferenceSearch(): string {
    return this._ITEM_REFERENCE_SEARCH;
  }

  /**
   * Provide path favorite
   * @return {string} return path
   */
  getFavorite(): string {
    return this._FAVORITE;
  }

  /**
   * Provide path to organization logo
   */
  getOrganizationLogo(): string {
    return this._ORGANIZATION_LOGO;
  }

  /**
   * Provide path to execution rule
   */
  getExecutionRule(): string {
    return this._EXECUTE_RULE;
  }
}
