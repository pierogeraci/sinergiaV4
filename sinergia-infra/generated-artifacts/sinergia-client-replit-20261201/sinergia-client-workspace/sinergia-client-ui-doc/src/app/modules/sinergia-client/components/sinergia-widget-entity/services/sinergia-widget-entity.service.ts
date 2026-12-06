import {Injectable} from '@angular/core';
import {SinergiaStoreService} from '../../../../../services/sinergia-store.service';
import {SinergiaCommonHttpService} from '../../../../sinergia-common/services/sinergia-common-http.service';
import {IEntityComponent, IEntityData, IItem, IItemAction} from '../../../../../models';
import {SinergiaFormValidationService} from '../../../../sinergia-common/services/sinergia-form-validation.service';

@Injectable()
export class SinergiaWidgetEntityService {

  /**
   * @constructor
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaCommonHttpService} _zCommonHttpSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   */
  constructor(private _zStoreSrv: SinergiaStoreService,
              private _zCommonHttpSrv: SinergiaCommonHttpService,
              private _zFormValidationSrv: SinergiaFormValidationService) { }

  /**
   * Check if the configuration is saved in 'clientConfig/entities' or 'clientConfig/widgets' in  for the entity passed in input
   * @param {string} entityName - entity name
   * @returns {IEntityData} configuration for input entityName or undefined if not exist
   */
  getEntityConfiguration(entityName: string): IEntityData {
    // X Entity
    const entityConfig = this._zStoreSrv.getEntityConfig(entityName);
    // verifico se selezionare la configurazione tra le entities config
    if (!!entityConfig) {
      return entityConfig;
    }
    // X Widget
    const widgetConfig = this._zStoreSrv.getWidgetConfig(entityName);
    // verifico se selezionare la configurazione tra le widgets config
    if (!!widgetConfig) {
      return widgetConfig;
    }

    // there is no configuration
    return undefined;
  }

  /**
   * Validation for execute actions (only for entities)
   * @param {any[]} items
   * @param {IItemAction} action
   * @param {IEntityComponent} propertyList - configurazions of the properties
   * @return boolean
   */
  executeActionValidity(items: IItem[], action: IItemAction, propertyList?: IEntityComponent): boolean {
    for (const item of items) {
      for (const key of action.required) {
        // structured properties has next structure: father_son
        const name = key.split('_');
        if (!this._zFormValidationSrv.checkRequireValueValidity(item.data[name[0]], name[1])) {
          return false;
        }
      }
    }
    return true;
  }
}
