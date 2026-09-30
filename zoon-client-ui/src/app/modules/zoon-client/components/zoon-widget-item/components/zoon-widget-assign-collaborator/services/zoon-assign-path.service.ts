import { Injectable } from '@angular/core';

// const
import * as CONFIG from '../../../../../../../config/config';

// services
import {ZoonService} from '../../../../../../../services/zoon.service';

@Injectable()
export class ZoonAssignPathService {

  itemCollaboratorPath = '/clients/users/profiles/items/collaborators';

  /**
   * Provides path for the rest services for  ZoonWidgetAssignCollaborator
   * @constructor
   * @param {ZoonService} _zoonSvr
   */
  constructor(private _zoonSvr: ZoonService) { }

  /**
   * The paths
   */
  private _ITEM_COLLABORATOR = (CONFIG.MOCK.itemAssignCollaborator ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.itemCollaboratorPath + (CONFIG.MOCK.itemAssignCollaborator ? '.json' : '/');

  /**
   * Provide path to item collaborator
   * @return {string} return path
   */
  getItemCollaborator(): string {
    return this._ITEM_COLLABORATOR;
  }

}
