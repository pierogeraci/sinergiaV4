import {Injectable} from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {SinergiaService} from '../../../../../services/sinergia.service';

@Injectable()
export class SinergiaWidgetOthersPeopleActivitiesPathService {

  private othersToDoPath = '/clients/users/profiles/entities/todolist/others';

  /**
   * Provides paths for rest services for SinergiaWidgetOthersPeopleActivities
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * The paths
   */
  private _OTHER_PEOPLE_ACTIVITIES = (CONFIG.MOCK.othPeopleActivities ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.othersToDoPath + (CONFIG.MOCK.othPeopleActivities ? '.json' : '/');

  /**
   * Provide path to items require my action
   * @return {string} return path
   */
  getOtherPeopleActivities(): string {
    return this._OTHER_PEOPLE_ACTIVITIES;
  }
}
