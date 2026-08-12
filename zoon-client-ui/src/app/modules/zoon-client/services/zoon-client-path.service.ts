import {Injectable} from '@angular/core';

// const
import * as CONFIG from '../../../config/config';

// services
import {ZoonService} from '../../../services/zoon.service';

@Injectable()
export class ZoonClientPathService {

  entitiesConfigPath = '/clients/users/profiles/entities/config';
  widgetsConfigPath = '/clients/config/widgets';
  usedProfilesPath = '/clients/users/profiles/currentlyUsed';
  filtersConfigPath = '/clients/config/researches/filters';
  allEntitiesPath = '/clients/users/profiles/entities';
  allAppsPath = '/clients/apps';
  appsPath = '/clients/users/profiles/apps';
  lastAppOpen = '/clients/users/profiles/apps/last/open';
  entitiesActionsPath = '/clients/users/profiles/items/entity/actions';
  entitiesActionExecutePath = '/clients/users/profiles/items/entity/actions/execute';
  executionRulePath = '/clients/users/profiles/items/rules';

  /**
   * Provides paths for rest services for ZoonClient app
   * @constructor
   * @param {ZoonLocaleService} _zoonSvr
   */
  constructor(private _zoonSvr: ZoonService) { }

  /**
   * The paths
   */
  private _ENTITIES =        (CONFIG.MOCK.entities ?              CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.entitiesConfigPath + (CONFIG.MOCK.entities ? '.json' : '/');
  private _WIDGETS_CONFIG =  (CONFIG.MOCK.widgetsConfig ?         CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.widgetsConfigPath  + (CONFIG.MOCK.widgetsConfig ? '.json' : '/');
  private _USED_PROFILE =    (CONFIG.MOCK.userProfile ?           CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.usedProfilesPath + (CONFIG.MOCK.userProfile ? '.json' : '/');
  private _FILTERS_CONFIG =  (CONFIG.MOCK.advancedFilter ?        CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.filtersConfigPath + (CONFIG.MOCK.advancedFilter ? '.json' : '/');
  private _ALL_ENTITIES =    (CONFIG.MOCK.allEntities ?           CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.allEntitiesPath + (CONFIG.MOCK.allEntities ? '.json' : '/');
  private _ALL_APPS =        (CONFIG.MOCK.allApps ?               CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.allAppsPath + (CONFIG.MOCK.allApps ? '.json' : '/');
  private _APPS =            (CONFIG.MOCK.apps ?                  CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.appsPath + (CONFIG.MOCK.apps ? '.json' : '/');
  private _LAST_APPS_OPEN =  (CONFIG.MOCK.lastAppOpen ?           CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.lastAppOpen + (CONFIG.MOCK.lastAppOpen ? '.json' : '/');
  private _ENTITIES_ACTION = (CONFIG.MOCK.entities ?              CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.entitiesActionsPath + (CONFIG.MOCK.entities ? '.json' : '/');
  private _ENTITIES_ACTION_EXECUTE = (CONFIG.MOCK.entities ?      CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.entitiesActionExecutePath + (CONFIG.MOCK.entities ? '.json' : '/');
  private _EXECUTE_RULE = (CONFIG.MOCK.entities ?             CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.executionRulePath + (CONFIG.MOCK.entities ? '.json' : '/');
  // private _TRASLATIONS =    (CONFIG.MOCK.traslations ?    CONFIG.ZOON_MOCK_PATH + CONFIG.CLIENT : this._zoonSvr.getBuildCongif().zoonBasePath) + '/gui/traslations' + (CONFIG.MOCK.traslations ? '{var}.json' : '?lang=it');

  /**
   * Provide path to user profile
   * @return {string} return path
   */
  getUsedProfile(): string {
    return this._USED_PROFILE;
  }

  // /**
  //  * Provide path to user profile
  //  * @return {string} return path
  //  */
  // getTraslations(lang: string): string {
  //   return this._TRASLATIONS.replace('{var}', '-' + lang);
  // }

  /**
   * Provide path to entities config
   * @return {string} return path
   */
  getEntities(): string {
    return this._ENTITIES;
  }

  /**
   * Provide path to widgets config
   * @return {string} return path
   */
  getWidgetsConfig(): string {
    return this._WIDGETS_CONFIG;
  }

  /**
   * Provide path to filters config
   * @return {string} return path
   */
  getFiltersConfig(): string {
    return this._FILTERS_CONFIG;
  }
  /**
   * Provide path to all entities list
   * @return {string} return path
   */
  getAllEntities(): string {
    return this._ALL_ENTITIES;
  }

  /**
   * Provide path to all apps list
   * @return {string} return path
   */
  getAllApps(): string {
    return this._ALL_APPS;
  }

  /**
   * Provide path to update app
   * @return {string} return path
   */
  getApp(): string {
    return this._APPS;
  }

  /**
   * Provide path to all apps list
   * @return {string} return path
   */
  getLastAppOpen(): string {
    return this._LAST_APPS_OPEN;
  }

  /**
   * Provide path to entities config
   * @return {string} return path
   */
  getEntitiesAction(): string {
    return this._ENTITIES_ACTION;
  }

  /**
   * Provide path to entities config
   * @return {string} return path
   */
  getEntitiesActionExecute(): string {
    return this._ENTITIES_ACTION_EXECUTE;
  }

  /**
   * Provide path to check expired password
   * @return {string} return path
   */
  getExecuteRule(): string {
    return this._EXECUTE_RULE;
  }

}
