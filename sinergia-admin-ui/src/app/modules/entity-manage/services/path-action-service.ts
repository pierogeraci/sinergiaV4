import {Injectable} from '@angular/core';
import {EnvironmentService} from '../../shared/services/environment.service';

@Injectable({
  providedIn: 'root'
})
export class PathActionService {

  constructor(private _environmentSrv: EnvironmentService) { }

  private _sinergiaentity =  'api/sinergiaentity';

  /**
   * Path to create a new action
   * @param {string} entityId
   * return {string}
   */
  createAction(entityId: string): string {
    return this._environmentSrv.basePath + `${this._sinergiaentity}/${entityId}/action`;
  }

  /**
   * Path to get a specific action
   * @param {string} entityId
   * @param {string} id
   * return {string}
   */
  getAction(entityId: string, id: string): string {
    return this._environmentSrv.basePath + `${this._sinergiaentity}/${entityId}/action/${id}`;
  }

  /**
   * Path to do the update of the action
   * @param {string} entityId
   * return {string}
   */
  updateAction(entityId: string): string {
    return this._environmentSrv.basePath + `${this._sinergiaentity}/${entityId}/action`;
  }


  /**
   * Path to delete a specific action
   * @param {string} entityId
   * @param {string} id
   */
  deleteAction(entityId: string, id: string): string {
    return this._environmentSrv.basePath + `${this._sinergiaentity}/${entityId}/action/${id}`;
  }
}
