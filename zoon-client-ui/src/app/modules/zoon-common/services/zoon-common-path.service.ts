import { Injectable } from '@angular/core';

// const
import * as CONFIG from '../../../config/config';

// services
import {ZoonService} from '../../../services/zoon.service';

@Injectable()
export class ZoonCommonPathService {
  notificatiosUreadSCountPath = '/clients/users/profiles/notifications/unreads/count';
  comboPropertiesAvailableValuesPath = '/clients/users/profiles/items/properties/available/values';
  itemReferencePath = '/clients/users/profiles/items/reference/{weakReference}/search';
  favoritePath = '/clients/users/profiles/items/favorites';
  itemReferenceSearchPath = '/clients/users/profiles/items/reference/search';
  organizationLogoPath = '/clients/config/organization/logo';
  executionRulePath = '/clients/users/profiles/items/rules';

  /**
   * Provides paths for rest services for Zoon-Common
   * @constructor
   * @param {ZoonService} _zoonSvr
   */
  constructor(private _zoonSvr: ZoonService) { }

  /**
   * The paths
   */
  private _NOTIFICATIONS_UNREADS_COUNT =
    (CONFIG.MOCK.notifications ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) +
    this.notificatiosUreadSCountPath + (CONFIG.MOCK.notifications ? '.json' : '/');
  private _COMBO_PROPERTIES_AVAILABLE_VALUE = (CONFIG.MOCK.items ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.comboPropertiesAvailableValuesPath + (CONFIG.MOCK.items ? '.json' : '/');
  private _ITEM_REFERENCE = (CONFIG.MOCK.itemReference ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.itemReferencePath + (CONFIG.MOCK.itemReference ? '.json' : '/');
  private _FAVORITE = (CONFIG.MOCK.favorites ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.favoritePath + (CONFIG.MOCK.favorites ? '.json' : '/');
  private _ITEM_REFERENCE_SEARCH = (CONFIG.MOCK.entities ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.itemReferenceSearchPath + (CONFIG.MOCK.entities ? '.json' : '/');
  private _ORGANIZATION_LOGO = (CONFIG.MOCK.organizationLogo ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.organizationLogoPath + (CONFIG.MOCK.organizationLogo ? '.json' : '/');
  private _EXECUTE_RULE = (CONFIG.MOCK.executionRule ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.executionRulePath + (CONFIG.MOCK.executionRule ? '.json' : '/');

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
