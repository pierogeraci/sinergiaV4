import {Injectable} from '@angular/core';

// models
import {IAuth, IClientConfig, IClientState} from '../models';

// ext lib

// const
import {APP_PREFIX} from '../config/config';
// root
export type storeKeys = 'auth' | 'clientConfig' | 'clientState';

@Injectable({
  providedIn: 'root'
})
export class SinergiaSessionStorageService {
  // props stored in sessionStorage
  props: string[];

  /**
   * @constructor
   */
  constructor() {
    this.props = ['auth', 'clientState', 'clientConfig'];
  }

  // store in session storage
  /**
   * Set in sessionStorage value for specific property
   * @param {string} key - property to update
   * @param {IAuth | IClientState | IClientConfig} data - New value
   */
  setSessionStorageData(key: storeKeys, data: IAuth | IClientState | IClientConfig): void {
    if (key) {
      sessionStorage.setItem(APP_PREFIX + key, JSON.stringify(data));
    }
  }

  /**
   * Get value of specifik property from sessionStorage
   * @param {string} key - property to update
   */
  getSessionStorageData(key: storeKeys): IAuth | any {
    if (key) {
      return JSON.parse(sessionStorage.getItem(APP_PREFIX + key));
    }
    // property undefined
    return undefined;
  }

  /**
   * Delete session storage
   */
  deleteSessionStorage(): void {
    this.props.map(key => sessionStorage.removeItem(APP_PREFIX + key));
  }
  ///////////////////////////
}
