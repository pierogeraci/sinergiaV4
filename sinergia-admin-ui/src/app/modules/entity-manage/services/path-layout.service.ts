import { Injectable } from '@angular/core';

// services
import {EnvironmentService} from '../../shared/services/environment.service';

@Injectable({
  providedIn: 'root'
})
export class PathLayoutService {
  /**
   * Cosntructor layput path service
   * @param _environmentSrv
   */
  constructor(private _environmentSrv: EnvironmentService) { }

  private readonly baseUrl = 'api/sinergialayout';

  /**
   * @param entityId - ID of the entity
   * @param layoutId - ID of the layout
   * @returns Full API endpoint for retrieving a layout
   */
  getLayoutById(entityId: string, layoutId: string): string {
    return this._environmentSrv.basePath + `${this.baseUrl}/${entityId}/layout/${layoutId}`;
  }

  /**
   * @returns Full API endpoint for create new layout
   * @param entityId - ID of the entity
   */
  saveNewLayout(entityId: string): string {
    return this._environmentSrv.basePath + `${this.baseUrl}/${entityId}/layout`;
  }

  /**
   * @returns Full API endpoint for update Layout
   * @param entityId - ID of the entity
   */
  saveLayout(entityId: string): string {
    return this._environmentSrv.basePath + `${this.baseUrl}/${entityId}/layout`;
  }

  /**
   * @returns Full API endpoint for update Layout
   * @param entityId - ID of the entity
   * @param layoutId - ID of the layout
   */
  deleteLayout(entityId: string, layoutId: string ): string {
    return this._environmentSrv.basePath + `${this.baseUrl}/${entityId}/layout/${layoutId}`;
  }

}
