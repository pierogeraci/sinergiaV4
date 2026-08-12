import { Injectable } from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {ZoonService} from '../../../../../services/zoon.service';

@Injectable()
export class ZoonWidgetEntityPathService {

  searchPagedPath = '/clients/users/profiles/entities/search/paged';
  searchCountPath = '/clients/users/profiles/entities/search/count';
  entitiesActionPath = '/clients/users/profiles/entities/actions';
  configPropertiesPath = '/clients/users/profiles/entities/config/properties';

  /**
   * Provides path for the rest services for ZoonWidgetEntity
   * @constructor
   * @param {ZoonService} _zoonSvr
   */
  constructor(private _zoonSvr: ZoonService) { }

  /**
   * The paths
   */
  private _SEARCH_PAGED = (CONFIG.MOCK.items ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.searchPagedPath + (CONFIG.MOCK.items ? '.json' : '/');
  private _SEARCH_COUNT = (CONFIG.MOCK.itemsCount ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.searchCountPath + (CONFIG.MOCK.items ? '.json' : '/');
  private _ENTITIES_ACTIONS = (CONFIG.MOCK.entitiesActions ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.entitiesActionPath + (CONFIG.MOCK.entitiesActions ? '.json' : '/');
  private _CONFIG_PROPERTIES = (CONFIG.MOCK.entities ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.configPropertiesPath + (CONFIG.MOCK.entities ? '.json' : '/');

  /**
   * Provide path to list item from search paged
   * @return {string} return path
   */
  getSearchPaged(): string {
    return this._SEARCH_PAGED;
  }

  /**
   * Provide path to list item from search paged
   * @return {string} return path
   */
  getSearchCount(): string {
    return this._SEARCH_COUNT;
  }

  /**
   * Provide path to execute entities action
   * @return {string} return path
   */
  getEntitiesAction(): string {
    return this._ENTITIES_ACTIONS;
  }

  /**
   * Provide path to execute entity config properties
   * @return {string} return path
   */
  getConfigProperties(): string {
    return this._CONFIG_PROPERTIES;
  }
}
