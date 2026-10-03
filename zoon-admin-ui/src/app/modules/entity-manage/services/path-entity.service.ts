import { Injectable } from '@angular/core';
import {EnvironmentService} from '../../shared/services/environment.service';

@Injectable({
  providedIn: 'root'
})
export class PathEntityService {
  private _id = '/{id}';
  private _entity = 'api/sinergiaentity';
  private _search = '/search';
  private _deliveryStatusEntity = '/{id}/deliverystatus/{devStatus}';
  private _syncStatusEntity = '/{id}/sync-status';
  private _retryEntitySync = '/{id}/sync/retry';
  private _components = '/components';
  private _multiple_components = '/{id}/components/multiple';

  /**
   * The paths
   */
  private _GET_ENTITY = this._entity + this._id;
  private _NEW_ENTITY = this._entity + '/';
  private _SEARCH_ENTITIES = this._entity + this._search;
  private _ALL_ENTITIES = this._entity + '/';
  private _ALL_ENTITIES_EXCLUDING_ID = this._entity + this._id + '/';
  private _DELIVERY_STATUS = this._entity + this._deliveryStatusEntity;
  private _SYNC_STATUS = this._entity + this._syncStatusEntity;
  private _RETRY_SYNC = this._entity + this._retryEntitySync;
  private _ALL_COMPONENTS  = this._entity + this._id + this._components;
  private _MULTIPLE_COMPONENTS  = this._entity + this._multiple_components;

  constructor(private _environmentSrv: EnvironmentService) { }

  /**
   * Provide path to entity by id
   */
  getEntity(): string {
    return this._environmentSrv.basePath + this._GET_ENTITY;
  }

  /**
   * Provide path to create new entity
   */
  newEntity(): string {
    return this._environmentSrv.basePath + this._NEW_ENTITY;
  }

  /**
   * Provide path to search all entities list paged
   */
  searchEntities(): string {
    return this._environmentSrv.basePath + this._SEARCH_ENTITIES;
  }

  /**
   * Provide path to search all entities
   */
  allEntities(): string {
    return this._environmentSrv.basePath + this._ALL_ENTITIES;
  }

  /**
   * Provide path to serach all entities excluding id
   */
  allEntitiesExcludingId(): string {
    return this._environmentSrv.basePath + this._ALL_ENTITIES_EXCLUDING_ID;
  }

  /**
   * Provide path to updtate entity's delivery status
   */
  deliveryStatusEntity(): string {
    return this._environmentSrv.basePath + this._DELIVERY_STATUS;
  }

  syncStatusEntity(): string {
    return this._environmentSrv.basePath + this._SYNC_STATUS;
  }

  retryEntitySync(): string {
    return this._environmentSrv.basePath + this._RETRY_SYNC;
  }

  /**
   * Path to get all components
   * return {string}
   */
  getAllComponents(): string {
    return this._environmentSrv.basePath + this._ALL_COMPONENTS;
  }
  /**
   * Path to get multiple components
   * return {string}
   */
  getMultipleComponents(): string {
    return this._environmentSrv.basePath + this._MULTIPLE_COMPONENTS;
  }
}
