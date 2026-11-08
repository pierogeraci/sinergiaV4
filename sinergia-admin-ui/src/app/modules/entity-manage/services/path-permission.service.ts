import {Injectable} from '@angular/core';

import {EnvironmentService} from '../../shared/services/environment.service';

@Injectable({
  providedIn: 'root'
})
export class PathPermissionService {

  constructor(private _environmentSrv: EnvironmentService) { }
  private readonly _permission = 'api/sinergiaentity/';

  /**
   * Provide path to permission by id
   */
  getPermission(entityId: string, id: string): string {
    return this._environmentSrv.basePath +  `${this._permission}${entityId}/permission/${id}`;
  }

  /**
   * Provide path to new job
   */
  newPermission(entityId: string): string {
    return this._environmentSrv.basePath + `${this._permission}${entityId}/permission`;
  }

  /**
   * Provide path to put job
   */
  updatePermission(entityId: string, id: string): string {
    return this._environmentSrv.basePath + `${this._permission}${entityId}/permission/${id}`;
  }

  /**
   * Provide path to delete job
   */
  deletePermission(entityId: string, id: string): string {
    return this._environmentSrv.basePath + `${this._permission}${entityId}/permission/${id}`;
  }

  /**
   * Provide path to all jobs
   */
  getAllPermission(): string {
    return this._environmentSrv.basePath + `${this._permission}`;
  }
}
