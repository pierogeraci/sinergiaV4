import { Injectable } from '@angular/core';

// settings
import {EnvironmentService} from '../../shared/services/environment.service';

@Injectable({
  providedIn: 'root'
})
export class PathContentService {

  private _basePathContent = 'api/content';
  private _basePathSinergiaEntity = 'api/sinergiaentity';

  constructor(private _environmentSrv: EnvironmentService) { }

  /**
   * Path to create a new content
   * @param {string} entityId
   * return {string}
   */
  createContent(entityId: string): string {
    return this._environmentSrv.basePath + `${this._basePathContent}/${entityId}/content`;
  }

  /**
   * Path to get a specific content
   * @param {string} entityId
   * @param {string} id
   * return {string}
   */
  getContent(entityId: string, id: string): string {
    return this._environmentSrv.basePath + `${this._basePathContent}/${entityId}/content/${id}`;
  }

  /**
   * Path to do the update of the content
   * @param {string} entityId
   * return {string}
   */
  updateContent(entityId: string): string {
    return this._environmentSrv.basePath + `${this._basePathContent}/${entityId}/content`;
  }


  /**
   * Path to delete a specific content
   * @param {string} entityId
   * @param {string} id
   */
  deleteContent(entityId: string, id: string): string {
    return this._environmentSrv.basePath + `${this._basePathContent}/${entityId}/content/${id}`;
  }

  /**
   * Path to get all contents by entityId
   */
  getAllContents(): string {
    return this._environmentSrv.basePath + `${this._basePathSinergiaEntity}/contents`;
  }
}
