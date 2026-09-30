import {Injectable} from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {ZoonService} from '../../../../../services/zoon.service';

@Injectable()
export class ZoonWidgetHistoryMyActivitiesPathService {

  historiesPagedPath = '/clients/users/profiles/histories/paged';

  /**
   * Provides paths for rest services for ZoonWidgetHistoryMyActivities
   * @constructor
   * @param {ZoonService} _zoonSvr
   */
  constructor(private _zoonSvr: ZoonService) { }

  /**
   * The paths
   */
  private _HISTORIES_PAGED = (CONFIG.MOCK.history ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.historiesPagedPath + (CONFIG.MOCK.history ? '.json' : '/');

  /**
   * Provide path to history activities list
   * @return {string} return path
   */
  getHistoriesPaged(): string {
    return this._HISTORIES_PAGED;
  }
}
