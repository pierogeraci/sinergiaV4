import {Injectable} from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {SinergiaService} from '../../../../../services/sinergia.service';

@Injectable()
export class SinergiaWidgetHistoryMyActivitiesPathService {

  historiesPagedPath = '/clients/users/profiles/histories/paged';

  /**
   * Provides paths for rest services for SinergiaWidgetHistoryMyActivities
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * The paths
   */
  private _HISTORIES_PAGED = (CONFIG.MOCK.history ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.historiesPagedPath + (CONFIG.MOCK.history ? '.json' : '/');

  /**
   * Provide path to history activities list
   * @return {string} return path
   */
  getHistoriesPaged(): string {
    return this._HISTORIES_PAGED;
  }
}
