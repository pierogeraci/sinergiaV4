import {Injectable} from '@angular/core';
import {IEntityComponent} from '../../../../../../../models';

@Injectable()
export class SinergiaLookupUtilityService {

  /**
   * @constructor
   */
  constructor() { }

  /**
   * Metodo utilizzato per recuperare le informazioni aggiuntivi per lookup
   * @param {string} name
   * @override
   * @return {IEntityComponent[]}
   */
  getAdditionalConfig(name: string): any {
    return null;
  }
}
