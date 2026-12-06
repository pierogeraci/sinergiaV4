import { Injectable } from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {SinergiaService} from '../../../../../services/sinergia.service';

@Injectable({
  providedIn: 'root'
})
export class SinergiaNotePathService {
  notePath = '/clients/notes';
  searchPagedPath = '/clients/notes/search/paged';
  searchCountPath = '/clients/notes/search/count';
  suggesteditemListPath = '/clients/notes/items/search/paged';

  /**
   * Provides paths for rest services for SinergiaClient manage note
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * The paths
   */
  private _NOTE = (CONFIG.MOCK.notes ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.notePath + (CONFIG.MOCK.notes ? '.json' : '/');
  private _SEARCH_PAGED = (CONFIG.MOCK.notes ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.searchPagedPath + (CONFIG.MOCK.notes ? '.json' : '/');
  private _SEARCH_COUNT = (CONFIG.MOCK.notes ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.searchCountPath + (CONFIG.MOCK.notes ? '.json' : '/');
  private _SUGGESTED_LIST = (CONFIG.MOCK.notes ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.suggesteditemListPath + (CONFIG.MOCK.notes ? '.json' : '/');

  /**
   * Provide path search paged notes
   * @return {string} return path
   */
  getNote(): string {
    return this._NOTE;
  }

  /**
   * Provide path search paged notes
   * @return {string} return path
   */
  getSearchPaged(): string {
    return this._SEARCH_PAGED;
  }

  /**
   * Provide path search count notes
   * @return {string} return path
   */
  getSearchCount(): string {
    return this._SEARCH_COUNT;
  }

  /**
   * Provide path items suggested list
   * @return {string} return path
   */
  getSuggestedListItem(): string {
    return this._SUGGESTED_LIST;
  }
}
