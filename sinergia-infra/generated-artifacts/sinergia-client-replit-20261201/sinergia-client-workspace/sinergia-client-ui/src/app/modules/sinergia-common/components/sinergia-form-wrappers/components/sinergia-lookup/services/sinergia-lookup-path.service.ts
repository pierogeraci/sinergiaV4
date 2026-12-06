import {Injectable} from '@angular/core';

// models
import * as CONFIG from '../../../../../../../config/config';

// services
import {SinergiaService} from '../../../../../../../services/sinergia.service';

@Injectable()
export class SinergiaLookupPathService {

  itemReferenceSearchPath = '/clients/users/profiles/items/reference/search';

  private _ITEM_REFERENCE_SEARCH = (CONFIG.MOCK.entities ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemReferenceSearchPath + (CONFIG.MOCK.entities ? '.json' : '/');

  /**
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * Provide path to action on weakReferences search
   * @return {string} return path
   */
  getItemReferenceSearch(): string {
    return this._ITEM_REFERENCE_SEARCH;
  }
}
