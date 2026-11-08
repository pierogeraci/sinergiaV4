import { Injectable } from '@angular/core';

// const
import * as CONFIG from '../../../../../../../config/config';

// services
import {SinergiaService} from '../../../../../../../services/sinergia.service';

@Injectable()
export class SinergiaAssignPathService {

  itemCollaboratorPath = '/clients/users/profiles/items/collaborators';

  /**
   * Provides path for the rest services for  SinergiaWidgetAssignCollaborator
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * The paths
   */
  private _ITEM_COLLABORATOR = (CONFIG.MOCK.itemAssignCollaborator ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemCollaboratorPath + (CONFIG.MOCK.itemAssignCollaborator ? '.json' : '/');

  /**
   * Provide path to item collaborator
   * @return {string} return path
   */
  getItemCollaborator(): string {
    return this._ITEM_COLLABORATOR;
  }

}
