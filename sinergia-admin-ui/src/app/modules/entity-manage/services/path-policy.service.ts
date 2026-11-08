import {Injectable} from '@angular/core';
import {EnvironmentService} from '../../shared/services/environment.service';

@Injectable({
  providedIn: 'root'
})
export class PathPolicyService {

  constructor(private _environmentSrv: EnvironmentService) { }

  private readonly baseUrl = 'api/sinergiapolicy';

  /**
   * Path to create a new policy
   * @param {string} entityId
   * return {string}
   */
  createPolicy(entityId: string): string {
    return this._environmentSrv.basePath + `${this.baseUrl}/${entityId}/policy`;
  }

  /**
   * Path to get a specific Policy
   * @param {string} entityId
   * @param {string} id
   * return {string}
   */
  getPolicy(entityId: string, id: string): string {
    return this._environmentSrv.basePath + `${this.baseUrl}/${entityId}/policy/${id}`;
  }

  /**
   * Path to do the update of the Policy
   * @param {string} entityId
   * return {string}
   */
  updatePolicy(entityId: string): string {
    return this._environmentSrv.basePath + `${this.baseUrl}/${entityId}/policy`;
  }


  /**
   * Path to delete a specific Policy
   * @param {string} entityId
   * @param {string} id
   */
  deletePolicy(entityId: string, id: string): string {
    return this._environmentSrv.basePath + `${this.baseUrl}/${entityId}/policy/${id}`;
  }

  /**
   * Path to get reference by principal and source type
   * @param {string} entityId
   */
  getReferencesBySourceType(entityId: string): string {
    return this._environmentSrv.basePath +  `${this.baseUrl}/${entityId}/policy/principal`;
  }
}
