import { Injectable } from '@angular/core';

import {EnvironmentService} from '../../shared/services/environment.service';

@Injectable({
  providedIn: 'root'
})
export class PathPropertyService {

  constructor(private _environmentSrv: EnvironmentService) { }

  private _configurationProprties = 'api/associationConfiguration/'
  private _id = '/{id}';
  private _entity_id = '/{entityId}';
  private _property = "/property";
  private _structured_property = "/structuredproperty";
  private _assign = "/assign";
  private _base = 'api/sinergiaentity';
  private _structuredId = '/{structuredId}';

  /**
   * The paths
   */
  private _GET_PROPERTY = this._base + this._entity_id + this._property + this._id;
  private _NEW_PROPERTY = this._base + this._entity_id + this._property;
  private _PUT_PROPERTY = this._base + this._entity_id + this._property + this._id;
  private _DELETE_PROPERTY = this._base + this._entity_id + this._property + this._id;
  private _CONFIGURATION_PROPERTIES = this._configurationProprties;

  private _NEW_SUB_PROPERTY = this._base + this._entity_id + this._structured_property + this._structuredId + this._assign;
  private _PUT_SUB_PROPERTY =  this._base + this._entity_id + this._structured_property + this._structuredId + this._id;
  private _DELETE_SUB_PROPERTY =  this._base + this._entity_id + this._structured_property + this._structuredId + this._id;

  private _GET_STRUCTURED_PROPERTY =  this._base + this._entity_id + this._structured_property + this._id;
  private _NEW_STRUCTURED_PROPERTY =  this._base + this._entity_id + this._structured_property;
  private _PUT_STRUCTURED_PROPERTY =  this._base + this._entity_id + this._structured_property + this._id;
  private _DELETE_STRUCTURED_PROPERTY =  this._base + this._entity_id + this._structured_property + this._id;


  /**
   * Provide path to property by id
   */
  getProperty(): string {
    return this._environmentSrv.basePath + this._GET_PROPERTY;
  }

  /**
   * Provide path to create new property
   */
  newProperty(): string {
    return this._environmentSrv.basePath + this._NEW_PROPERTY;
  }

  /**
   * Provide path to save property
   */
  saveProperty(): string {
    return this._environmentSrv.basePath + this._PUT_PROPERTY;
  }

  /**
   * Provide path to delete property
   */
  deleteProperty(): string {
    return this._environmentSrv.basePath + this._DELETE_PROPERTY;
  }

  /**
   * Provide path to create new sub-property
   */
  newSubProperty(): string {
    return this._environmentSrv.basePath + this._NEW_SUB_PROPERTY;
  }

  /**
   * Provide path to save sub-property
   */
  saveSubProperty(): string {
    return this._environmentSrv.basePath + this._PUT_SUB_PROPERTY;
  }

  /**
   * Provide path to delete sub-property
   */
  deleteSubProperty(): string {
    return this._environmentSrv.basePath + this._DELETE_SUB_PROPERTY;
  }



  /**
   * Provide path to structured property by id
   */
  getStructuredProperty(): string {
    return this._environmentSrv.basePath + this._GET_STRUCTURED_PROPERTY;
  }

  /**
   * Provide path to create new Structured property
   */
  newStructuredProperty(): string {
    return this._environmentSrv.basePath + this._NEW_STRUCTURED_PROPERTY;
  }

  /**
   * Provide path to save Structured property
   */
  saveStructuredProperty(): string {
    return this._environmentSrv.basePath + this._PUT_STRUCTURED_PROPERTY;
  }

  /**
   * Provide path to delete Structured property
   */
  deleteStructuredProperty(): string {
    return this._environmentSrv.basePath + this._DELETE_STRUCTURED_PROPERTY;
  }

  /**
   * Provide path to configurazion properties
   */
  getConfigProperty(): string {
    return this._environmentSrv.basePath + this._CONFIGURATION_PROPERTIES;
  }
}
