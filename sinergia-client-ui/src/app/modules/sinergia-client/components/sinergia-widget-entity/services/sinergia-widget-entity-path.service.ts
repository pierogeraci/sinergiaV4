import { Injectable } from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {SinergiaService} from '../../../../../services/sinergia.service';

@Injectable()
export class SinergiaWidgetEntityPathService {

  searchPagedPath = '/clients/users/profiles/entities/search/paged';
  searchCountPath = '/clients/users/profiles/entities/search/count';
  entitiesActionPath = '/clients/users/profiles/entities/actions';
  configPropertiesPath = '/clients/users/profiles/entities/config/properties';

  /**
   * Provides path for the rest services for SinergiaWidgetEntity
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * The paths
   */
  private _SEARCH_PAGED = (CONFIG.MOCK.items ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.searchPagedPath + (CONFIG.MOCK.items ? '.json' : '/');
  private _SEARCH_COUNT = (CONFIG.MOCK.itemsCount ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.searchCountPath + (CONFIG.MOCK.items ? '.json' : '/');
  private _ENTITIES_ACTIONS = (CONFIG.MOCK.entitiesActions ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.entitiesActionPath + (CONFIG.MOCK.entitiesActions ? '.json' : '/');
  private _CONFIG_PROPERTIES = (CONFIG.MOCK.entities ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.configPropertiesPath + (CONFIG.MOCK.entities ? '.json' : '/');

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
