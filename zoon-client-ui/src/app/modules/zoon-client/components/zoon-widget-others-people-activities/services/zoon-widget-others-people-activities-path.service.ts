import {Injectable} from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {ZoonService} from '../../../../../services/zoon.service';

@Injectable()
export class ZoonWidgetOthersPeopleActivitiesPathService {

  private othersToDoPath = '/clients/users/profiles/entities/todolist/others';

  /**
   * Provides paths for rest services for ZoonWidgetOthersPeopleActivities
   * @constructor
   * @param {ZoonService} _zoonSvr
   */
  constructor(private _zoonSvr: ZoonService) { }

  /**
   * The paths
   */
  private _OTHER_PEOPLE_ACTIVITIES = (CONFIG.MOCK.othPeopleActivities ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.othersToDoPath + (CONFIG.MOCK.othPeopleActivities ? '.json' : '/');

  /**
   * Provide path to items require my action
   * @return {string} return path
   */
  getOtherPeopleActivities(): string {
    return this._OTHER_PEOPLE_ACTIVITIES;
  }
}
