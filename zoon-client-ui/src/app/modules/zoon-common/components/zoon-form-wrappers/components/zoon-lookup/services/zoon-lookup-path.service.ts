import {Injectable} from '@angular/core';

// models
import * as CONFIG from '../../../../../../../config/config';

// services
import {ZoonService} from '../../../../../../../services/zoon.service';

@Injectable()
export class ZoonLookupPathService {

  itemReferenceSearchPath = '/clients/users/profiles/items/reference/search';

  private _ITEM_REFERENCE_SEARCH = (CONFIG.MOCK.entities ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.itemReferenceSearchPath + (CONFIG.MOCK.entities ? '.json' : '/');

  /**
   * @constructor
   * @param {ZoonService} _zoonSvr
   */
  constructor(private _zoonSvr: ZoonService) { }

  /**
   * Provide path to action on weakReferences search
   * @return {string} return path
   */
  getItemReferenceSearch(): string {
    return this._ITEM_REFERENCE_SEARCH;
  }
}
