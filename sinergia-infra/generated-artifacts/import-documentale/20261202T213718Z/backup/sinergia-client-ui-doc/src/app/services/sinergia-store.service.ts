import { Injectable } from '@angular/core';

// services
import {SinergiaSessionStorageService} from './sinergia-session-storage.service';
import {SinergiaCommonService} from '../modules/sinergia-common/services/sinergia-common.service';

// models
import {
  CurrentState,
  IEntitysFilters,
  IEntitysState,
  IBuffer,
  IProfileState,
  IUserState,
  ISinergiaStore,
  SinergiaStore,
  SinergiaStoreSubscribers,
  StateBuffer,
  IAssetState,
  IEntitiesConfig,
  IEntity,
  IEntityData,
  IApp,
  ISearchPageResultsState,
  ISavedFoldersPage,
} from '../models';

// ext lib
import {BehaviorSubject, Observable} from 'rxjs';
import {cloneDeep, merge} from 'lodash';

// consts
import {GENERAL_ENTITY_FILTER} from '../modules/sinergia-client/config/config';

// root
export type storeKeys = 'auth' | 'clientConfig' | 'clientState';
// properties
export type authKeys = 'access_token' | 'refresh_token' | 'user' | 'profiles' | 'keySession';
export type clientConfigKeys = 'locale' | 'logo' | 'research' | 'initConfig' | 'app' | 'entities' | 'widgets';
export type clientConfigInitKeys = 'apps' | 'entities' | 'searchableEntities';
export type clientStateKeys = 'current' | 'queue' | 'stateBuffer' | 'entitysStateBuffer';
export type currentStateKeys = 'entityName' | 'activePath' | 'entitysState' | 'itemState' | 'assetState' | 'app' | 'returnUuidStateFromSettings' | 'searchPageResults' | 'foldersPage';
export type itemStateKeys = 'id' | 'entityName' | 'lookupEntityName' | 'lookupPropertyName' | 'formPermissions' | 'formActions' | 'itemStore' | 'structureErrors' | 'parentItem';
export type itemStoreKeys = 'current' | 'original';
export type itemParent = 'entityName' | 'property' | 'multeplicity' | 'jcrUUIDOrigin' | 'textOrigin' | 'sinergiaParentId';

const ClientConfigDetailedSet = ['entities', 'widgets'];
const ClientStateDetailedSet = ['current'];

@Injectable({
  providedIn: 'root'
})
export class SinergiaStoreService {
  store: ISinergiaStore;
  storeSubscribers: SinergiaStoreSubscribers;
  buffer: IBuffer;
  /** One-time folder origin for returning from an item page to its list. */
  private returnFolderSelection: {entityName: string; folderId: string | null} | null = null;
  /** Applied advanced-search form values, kept for the header search and panel. */
  private advancedSearchSettings: {[entityName: string]: any} = {};

  /**
   * @constructor
   */
  constructor(private zSessionStorageSrv: SinergiaSessionStorageService,
              private zCommonSrv: SinergiaCommonService) {

    this.initStore();

    // check session storage for auth
    const auth = this.zSessionStorageSrv.getSessionStorageData('auth');
    if (auth) {
      this.store.auth = merge(this.store.auth, auth);

      const confg = this.zSessionStorageSrv.getSessionStorageData('clientConfig');
      if (confg) {
        this.store.clientConfig = merge(this.store.clientConfig, confg);
      }

      const state = this.zSessionStorageSrv.getSessionStorageData('clientState');
      if (state) {
        this.store.clientState = merge(this.store.clientState, state);

        // if EntitysState exists (has properties), subscriptions will be created (to restore the structure after F5)
        const entitysStateProp = Object.keys(this.store.clientState.current.entitysState);
        for (const key of entitysStateProp) {
          this.emitUpdatedData(['clientState', 'current', 'entitysState',  key]);
        }

        // if assetState exists (has properties), subscriptions will be created (to restore the structure after F5)
        if (!!this.store.clientState.current.assetState) {
          this.emitUpdatedData(['clientState', 'current', 'assetState']);
        }

        // if Entities exists (has properties), subscriptions will be created (to restore the structure after F5)
        const entitysConfigProp = Object.keys(this.store.clientConfig.entities);
        for (const key of entitysConfigProp) {
          this.emitUpdatedData(['clientConfig', 'entities', key]);
        }

        // if itemState exists (has properties), subscriptions will be created (to restore the structure after F5)
        this.reissueItemStateCurrentValue();
      }
    }
  }

  // Init Store methods ////////////////
  /**
   * Init of the store
   */
  initStore(): void {
    this.returnFolderSelection = null;
    this.advancedSearchSettings = {};
    this.store = new SinergiaStore();

    this.initStoreSubscribers();
  }

  /**
   * Init of the store kepp key session
   */
  initStoreKeepKeySession(): void {
    const keySession = this.getAuth('keySession');
    this.store = new SinergiaStore();

    this.setAuth('keySession', keySession);

    this.initStoreSubscribers();
  }

  /**
   * Init of the store Subscribers
   */
  initStoreSubscribers(): void {
    this.storeSubscribers = new SinergiaStoreSubscribers();
  }

  /**
   * Init entity & widget configuration
   */
  initClientConfig(): void {
    this.store.clientConfig.entities = {} as IEntitiesConfig;
    this.store.clientConfig.widgets = {} as IEntitiesConfig;
  }
  /////////////////////////////

  /// get & set store data //////////////////////////////////////
  /**
   * Returns value of specific slice of the store
   * @param {string} keys
   * @param {any} pieceStore
   */
  private getStoreData(keys: string[], pieceStore: any = this.store): any {
    const key = keys.shift();
    if (!!key && pieceStore[key] !== undefined) {
      if (keys.length === 0) {
        return cloneDeep(pieceStore[key]);
      }
      else {
        return this.getStoreData(keys, pieceStore[key]);
      }
    }

    return undefined;
  }

  /**
   * Set store data
   * @param {any} data
   * @param {string[]} keys
   * @param {any} pieceStore
   */
  private setStoreData(data: any, keys: string[], pieceStore: any = this.store): void {
    const key = keys.shift();
    if (!!key && !!pieceStore[key]) {
      if (keys.length === 1) {
        const prop = keys.shift();
        pieceStore[key][prop] = cloneDeep(data);
      }
      else {
        this.setStoreData(data, keys, pieceStore[key]);
      }
    }
  }
  ///////////////////////////////////////////////////////////////

  // Shortcut methods ///////////////////////////////////
  /**
   * Set value of Auth property
   * @param {authKeys} key
   * @param {string | IUserState | IProfileState} data
   */
  setAuth(key: authKeys, data: string | IUserState | IProfileState): void {
    if (!!key) {
      this.setStoreData(data, ['auth', key] );

      this.manageUpdate(['auth', key]);
    }
  }

  /**
   * Get value of Auth property
   * @param {any} key
   */
  getAuth(key: authKeys): any {
    if (!!key) {
      return this.getStoreData(['auth', key]);
    }
  }

  /**
   * Set value of ClientConfig property
   * @param {clientConfigKeys} key
   * @param {any} data
   */
  setClientConfig(key: clientConfigKeys, data: any ): void {
    if (!!key) {
      if (ClientConfigDetailedSet.includes(key)) {  // set di ogni prop separatamente
        for (const [prop, value] of Object.entries(data)) {
          this.setStoreData(value, ['clientConfig', key, prop]);
          this.manageUpdate(['clientConfig', key, prop]);
        }
      }
      else {
        this.setStoreData(data, ['clientConfig', key]);
      }

      this.manageUpdate(['clientConfig', key]);
    }
  }

  /**
   * Get value of ClientConfig property
   * @param {clientConfigKeys} key
   */
  getClientConfig(key: clientConfigKeys): any {
    if (!!key) {
      return this.getStoreData(['clientConfig', key]);
    }
  }

  /**
   * Set value initConfig of ClientState
   * @param {string} key
   * @param {any} data
   */
  setClientInitConfig(key: string, data: any): void {
    if (!!key) {
        const keys = ['clientConfig', 'initConfig',  key];

        this.setStoreData(data, cloneDeep(keys));

        this.manageUpdate(keys);
    }
  }

  /**
   * Get value initConfig property of ClientState
   * @param {clientConfigInitKeys} key
   */
  getClientInitConfig(key: clientConfigInitKeys): any {
    if (!!key) {
      return this.getStoreData(['clientConfig', 'initConfig', key]);
    }
  }

  /**
   * Set value of Entity Config
   * @param {clientConfigKeys} key
   * @param {IEntityData} data
   */
  setEntityConfig(key: string, data: IEntityData ): void {
    if (!!key) {
      this.setStoreData(data, ['clientConfig', 'entities', key]);

      this.manageUpdate(['clientConfig', 'entities', key]);
    }
  }

  /**
   * Get value of entity config
   * @param {clientConfigKeys} key
   */
  getEntityConfig(key: string): IEntityData {
    if (!!key) {
      return this.getStoreData(['clientConfig', 'entities', key]);
    }

    return null;
  }

  /**
   * Set value of widget Config
   * @param {clientConfigKeys} key
   * @param {any} data
   */
  setWidgetConfig(key: string, data: any ): void {
    if (!!key) {
      this.setStoreData(data, ['clientConfig', 'widgets', key]);

      this.manageUpdate(['clientConfig', 'widgets', key]);
    }
  }

  /**
   * Get value of ClientConfig property
   * @param {clientConfigKeys} key
   */
  getWidgetConfig(key: string): IEntityData {
    if (!!key) {
      return this.getStoreData(['clientConfig', 'widgets', key]);
    }
    return undefined;
  }

  /**
   * Set value of ClientState property
   * @param {clientStateKeys} key
   * @param {any} data
   * @param {boolean} manageUpdate - default true
   */
  setClientState(key: clientStateKeys, data: any, manageUpdate: boolean = true): void {
    if (!!key) {
      if (ClientStateDetailedSet.includes(key)) {  // set di ogni prop separatamente
        for (const [prop, value] of Object.entries(data)) {
          this.setStoreData(value, ['clientState', key, prop]);
          if (!!manageUpdate) {
            this.manageUpdate(['clientState', key, prop]);
          }
        }
        return;
      } else {
        this.setStoreData(data, ['clientState', key]);
      }

      if (!!manageUpdate) {
        this.manageUpdate(['clientState', key]);
      }
    }
  }

  /**
   * Get value of ClientState property
   * @param {clientStateKeys} key
   */
  getClientState(key: clientStateKeys): any {
    if (!!key) {
      return this.getStoreData(['clientState', key]);
    }
    return undefined;
  }

  /**
   * Set current's state property value (set slice of the state)
   * @param {currentStateKeys} key (entityName, activePath, entitysState, itemState, assetState)
   * @param {string | IEntitysState | IAssetState | IApp} data
   */
  setCurrentStateProperty(key: currentStateKeys,
                          data: string | IEntitysState | IAssetState | IApp | ISearchPageResultsState | ISavedFoldersPage | null): void {
    if (!!key) {
      const current = this.getClientState('current');
      if (!current) {
        // init current
        this.setClientState('current', new CurrentState());
      }

      this.setStoreData(data, ['clientState', 'current', key]);

      this.manageUpdate(['clientState', 'current', key]);
    }
  }

  /**
   * Get current's state property value
   * @param {currentStateKeys} key (entityName, activePath, entitysState,itemState, assetState)
   * @returns {string | IEntitysState |IApp} Current state property value
   */
  getCurrentStateProperty(key: currentStateKeys): string | IEntitysState | IAssetState | IApp | ISearchPageResultsState | ISavedFoldersPage | null {
    if (!!key) {
      return this.getStoreData(['clientState', 'current', key]);
    }
    return undefined;
  }

  /**
   * Update selected app entities list
   */
  updateCurrentAppEntitiesList(entityName: string, action: string, externalEntity?: IEntity): void {
    const selectedApp = (this.getCurrentStateProperty('app') as IApp);
    let updatedList;

    switch (action) {
      case 'add':
        if (!selectedApp?.entityList) {
          return;
        }
        const entities = this.getClientInitConfig('entities') as IEntity[];
        // A child entity opened from a folder may not belong to the initial app catalog.
        // Use the navigation metadata supplied by the caller in that case.
        const newEntity = externalEntity ?? entities?.find(elem => elem.key === entityName);
        if (!newEntity) {
          throw new Error(`No navigation metadata available for entity ${entityName}`);
        }

        // add external entity
        if (!selectedApp.entityList.map(elem => elem.key).includes(entityName)) {
          updatedList = selectedApp.entityList.concat([{...newEntity, external: true}]);
          // save selected app updated in the store
          this.setStoreData(updatedList, ['clientState', 'current', 'app', 'entityList']);

          this.manageUpdate(['clientState', 'current', 'app', 'entityList']);
        }

        break;
      case 'remove':
        // get selected app form store
        if (!!selectedApp?.entityList) {
          // filter the external entity to remove
          updatedList = selectedApp.entityList.filter(elem => elem.key !== entityName);
          // save selected app updated in the store
          this.setStoreData(updatedList, ['clientState', 'current', 'app', 'entityList']);

          this.manageUpdate(['clientState', 'current', 'app', 'entityList']);
        }
        break;
    }
  }

  /**
   * Set value of Entity State
   * @param {string} key
   * @param {IEntitysFilters | string} data
   */
  setEntitysState(key: string, data: IEntitysFilters | string): void {
    if (!!key) {
      const current = this.getClientState('current');
      if (!!current?.entitysState) {
        const keys = ['clientState', 'current', 'entitysState',  key];

        this.setStoreData(data, cloneDeep(keys));

        this.manageUpdate(keys);
      }
    }
  }

  /**
   * Get Entity State
   */
  getEntitysState(key: string): any {
    if (!!key) {
      return this.getStoreData(['clientState', 'current', 'entitysState',  key]);
    }
    return undefined;
  }

  rememberReturnFolderSelection(entityName: string, folderId: string | null): void {
    this.returnFolderSelection = {entityName, folderId};
  }

  /** Undefined means there was no folder-list origin; null means the list root was selected. */
  consumeReturnFolderSelection(entityName: string): string | null | undefined {
    if (this.returnFolderSelection?.entityName !== entityName) {
      return undefined;
    }
    const folderId = this.returnFolderSelection.folderId;
    this.returnFolderSelection = null;
    return folderId;
  }

  /**
   * Set value of Entity State Buffer
   * @param {string} key
   */
  setEntitysStateBuffer(key: string): void {
    if (!!key) {
      const current = this.getClientState('current');
      if (!!current && !!current.entitysState && !!current.entitysState[key]) {
        const keys = ['clientState', 'entitysStateBuffer',  key];
        this.setStoreData(current.entitysState[key], keys);
        // no need to run manageUpdate
      }
    }
  }

  /**
   * Restore entitys state from buffer
   * @param {string} key
   */
  restoreEntitysState(key: string): void {
    if (!!key) {
      const enSt = this.getClientState('entitysStateBuffer');
      if (!!enSt && !!enSt[key]) {
        const keys = ['clientState', 'current', 'entitysState',  key];
        this.setStoreData(enSt[key], cloneDeep(keys));

        this.manageUpdate(keys);
      }
    }
  }

  /**
   * Get Entity State Buffer
   */
  getEntitysStateBuffer(key: string): any {
    if (!!key) {
      return this.getStoreData(['clientState', 'entitysStateBuffer',  key]);
    }
    return undefined;
  }

  /**
   * Set value of Assets State
   * @param {string} key
   * @param {string} data
   */
  setAssetsState(key: string, data: boolean): void {
    if (!!key) {
      const current = this.getClientState('current');
      if (current) {
        if (current.assetState) {
          current.assetState = {};
        }

        const keys = ['clientState', 'current', 'assetState',  key];
        this.setStoreData(data, cloneDeep(keys));

        this.manageUpdate(keys);
      }
    }
  }

  /**
   * Get Assets State property
   * @param {string} key
   */
  getAssetsState(key: string): any {
    if (!!key) {
      return this.getStoreData(['clientState', 'current', 'assetState',  key]);
    }
    return undefined;
  }

  /**
   * Set value of Item State
   * @param {itemStateKeys} key (id, formPermissions, formActions, itemStore)
   * @param {any} data
   */
  setItemState(key: itemStateKeys, data: any): void {
    if (!!key) {
      const current = this.getClientState('current');

      if (current) {
        if (!current.itemState) {
          this.setStoreData({}, ['clientState', 'current', 'itemState']);
        }

        const keys = ['clientState', 'current', 'itemState', key];

        this.setStoreData(data, cloneDeep(keys));

        this.manageUpdate(keys);
      }
    }
  }

  /**
   * Get Item State property
   * @param {itemStateKeys} key (id, formPermissions, formActions, itemStore)
   */
  getItemState(key: itemStateKeys): any {
    if (!!key) {
      return this.getStoreData(['clientState', 'current', 'itemState',  key]);
    }
    return undefined;
  }

  /**
   * reset buffer item state (current & original)
   */
  resetItemStore(): void {
    const keys = ['clientState', 'current', 'itemState', 'itemStore'];
    this.setStoreData(undefined, keys.concat('current'));
    this.setStoreData(undefined, keys.concat('original'));
  }

  /**
   * reset buffer item state of stateBuffer (current & original)
   * @param {string} uuid
   */
  resetStoreItemQueue(uuid: string): void {
    const keys = ['clientState', 'queue', uuid, 'itemState', 'itemStore'];
    this.setStoreData(undefined, keys.concat('current'));
    this.setStoreData(undefined, keys.concat('original'));
  }

  /**
   * Set value of item Store
   * @param {itemStoreKeys} key (current, original)
   * @param {any} data
   */
  setItemStore(key: itemStoreKeys, data: any): void {
    if (!!key) {
      const current = this.getClientState('current');
      if (current) {
        if (!current.itemState) {
          this.setStoreData({current: undefined, original: undefined}, ['clientState', 'current', 'itemState']);
        }
        if (!current.itemState.itemStore) {
          this.setStoreData({current: undefined, original: undefined}, ['clientState', 'current', 'itemState', 'itemStore']);
        }

        const keys = ['clientState', 'current', 'itemState', 'itemStore' ,  key];
        this.setStoreData(cloneDeep(data), cloneDeep(keys));

        this.manageUpdate(keys);
      }
    }
  }

  /**
   * Get Item Store property
   * @param {itemStoreKeys} key (current, original)
   */
  getItemStore(key: itemStoreKeys): any {
    if (!!key) {
      return this.getStoreData(['clientState', 'current', 'itemState', 'itemStore',  key]);
    }
    return undefined;
  }

  /**
   * Set value of parent Item
   * @param {itemParent} key (entityName, property, multeplicity, value)
   * @param {any} data
   */
  setItemStateParentItem(key: itemParent, data: any): void {
    if (!!key) {
      const current = this.getClientState('current');
      if (current) {
        if (!current.itemState) {
          this.setStoreData({}, ['clientState', 'current', 'itemState']);
        }
        if (!current.itemState.parentItem) {
          this.setStoreData({entityName: undefined, property: undefined, multeplicity: undefined, value: undefined }, ['clientState', 'current', 'itemState', 'parentItem']);
        }

        const keys = ['clientState', 'current', 'itemState', 'parentItem' ,  key];
        this.setStoreData(cloneDeep(data), cloneDeep(keys));

        this.manageUpdate(keys);
      }
    }
  }

  /**
   * Get parent Item property
   * @param {itemParent} key (entityName, property, multeplicity, value)
   * @returns {any}
   */
  getItemStateParentItem(key: itemParent): any {
    if (!!key) {
      return this.getStoreData(['clientState', 'current', 'itemState', 'parentItem',  key]);
    }
    return undefined;
  }

  /**
   * Generate Entitys Filters Event
   */
  generateEntitysFiltersEvent(): void {
    const keys = Object.keys(this.store.clientState.current.entitysState);

    keys.map( key =>
      this.emitUpdatedData(['clientState', 'current', 'entitysState', key])
    );
  }

  /**
   * Generate Entitys Filters Event
   */
  generateEntitysStateEvent(): void {
    this.emitUpdatedData(['clientState', 'current', 'entitysState']);
  }
  ///////////////////////////////////////////////////////

  // Manage state methods//////////////////////this.emitUpdatedData(keys);/////////
  /**
   * Put current state in queue
   */
  bufferCurrentState(): void {
    const current = this.getClientState('current');
    if (!!current) {
      const bufferedState = cloneDeep(current);
      // remove general entity type filters
      for (const [entity, filters] of Object.entries(bufferedState.entitysState)) {
        if (Array.isArray((filters as IEntitysFilters).search)) {
          this.zCommonSrv.removeArrayElem(GENERAL_ENTITY_FILTER, (filters as IEntitysFilters).search, 'type');
        }
        let length = (filters as IEntitysFilters).search.length - 1;
        if (typeof (filters as IEntitysFilters).search[length] === 'string') {
          (filters as IEntitysFilters).search.splice(length, 1);
        }
      }

      this.store.clientState.stateBuffer.state = bufferedState;

      const newCurrentState = new CurrentState();
      // mantengo nello store i filtri applicati
      newCurrentState.entitysState = current.entitysState;
      // mantengo nello store l'app selezionata
      newCurrentState.app = current.app;
      // mantengo nello store returnUuidStateFromSettings
      newCurrentState.returnUuidStateFromSettings = current.returnUuidStateFromSettings;
      // la ricerca dedicata deve rimanere attiva tornando dai dettagli ai risultati
      newCurrentState.searchPageResults = current.searchPageResults;
      // l'ultima cartella aperta resta disponibile per tornare alla pagina Cartelle
      newCurrentState.foldersPage = current.foldersPage;
      // init del prop current viene effettuata nel metodo setCurrentStateProperty
      this.setClientState('current', newCurrentState, false);
    }
  }

  /**
   * Buffer browser navigation id
   * @param {number} uuid - id of the browser navigations
   */
  bufferNavigationUUID(uuid: string): void {
    this.store.clientState.stateBuffer = new StateBuffer();
    this.store.clientState.stateBuffer.uuid = uuid;
  }

  /**
   * Get previous state from the queue
   * returns (boolean) outcomeof the operation
   */
  getQueueState(uuid: number): boolean {
    if (!!this.store.clientState.queue[uuid]) {
      this.bufferCurrentState();
      this.setClientState('current', cloneDeep(this.store.clientState.queue[uuid]));
      return true;
    }
    return false;
  }

  /**
   * Store state in queue from buffer
   */
  storesState(): void {
    if (!!this.store.clientState.stateBuffer.uuid && !!this.store.clientState.stateBuffer.state) {
      this.store.clientState.queue[this.store.clientState.stateBuffer.uuid] = this.store.clientState.stateBuffer.state;
      this.store.clientState.stateBuffer.state = undefined;
    }
  }

  /**
   * Store state in current from buffer
   */
  restoresBufferStateBuffer(): void {
    if (!!this.store.clientState.stateBuffer.uuid && !!this.store.clientState.stateBuffer.state) {
      this.store.clientState.current = this.store.clientState.stateBuffer.state;
      this.store.clientState.stateBuffer.state = undefined;
    }
  }

  /**
   * reset queue of the states
   */
  resetQueue(): void {
    this.setClientState('queue', {});
  }
  //////////////////////////////////////////////////////

  // Manage Observers / Observables/////////////////////
  /**
   *
   * @param {string[]} keys
   * @param {clientConfigKeys} pieceStore
   */
  getPropertySubject$(keys: string[], pieceStore = this.storeSubscribers): Observable<any> {
    const key = keys.shift();
    if (!!key) {
      if (keys.length === 0) {
        if (pieceStore[key] === undefined) {
          pieceStore[key] = new BehaviorSubject(null);
          return pieceStore[key].asObservable();
        }
        else if (pieceStore[key] instanceof BehaviorSubject) {
          return pieceStore[key].asObservable();
        }
        else if (pieceStore[key].self) {
          return pieceStore[key].self.asObservable();
        }
      }
      else {
        return this.getPropertySubject$(keys, pieceStore[key]);
      }
    }
    return undefined;
  }

  /**
   * Returns observable for emit value
   * @param {string} keys
   * @param {any} pieceStore
   */
  private getObservable(keys: string[], pieceStore: any = this.storeSubscribers): any {
    const key = keys.shift();
    if (!!key) {
      if (keys.length === 0) {
        if (pieceStore[key] === undefined) {
          pieceStore[key] = new BehaviorSubject(null);
        }
        if (pieceStore[key] instanceof BehaviorSubject) {
          return pieceStore[key];
        }
        else { // return self
          return pieceStore[key].self ? pieceStore[key].self : undefined;
        }
      }
      else {
        return this.getObservable(keys, pieceStore[key]);
      }
    }

    return undefined;
  }

  /**
   * Manage update store events
   * @param keys
   * @private
   */
  private manageUpdate(keys: string[]): void {
    // emit event of update
    this.emitUpdatedData(keys);

    // update sessionStorage
    this.zSessionStorageSrv.setSessionStorageData(keys[0] as storeKeys, cloneDeep(this.store[keys[0] as storeKeys]));
  }

  /**
   * Emit current data (updated few a go) to all subscribers
   * @param {string[]} keys
   */
  private emitUpdatedData(keys: string[]): void {
    const value = this.getStoreData(cloneDeep(keys));
    const observable = this.getObservable(cloneDeep(keys));

    if (!!observable && value !== undefined) {
      observable.next(value);
    }
  }

  /**
   * Reissue Current value of BehaviorSubject
   */
  reissueCurrentValue(keys: string[], pieceStore = this.storeSubscribers): void {
    const key = keys.shift();
    if (!!key) {
      if (keys.length === 0) {
        if (!pieceStore[key]) {
          pieceStore[key] = new BehaviorSubject(null);
        }

        let bs = pieceStore[key];
        if (!(bs instanceof BehaviorSubject)) {
          bs = bs['self'];
        }

        if (!!bs) {
          const value = bs.getValue();
          if (!!value) {
            bs.next(value);
          }
        }
      }
      else {
        this.reissueCurrentValue(keys, pieceStore[key]);
      }
    }
  }

  /**
   * Generate event for entitys state with old value
   * @param {string} key
   */
  reissueEntitysStateCurrentValueByName(key: string): void {
    this.emitUpdatedData(['clientState', 'current', 'entitysState', key]);
  }

  /**
   * Generate event for entitys state with old value
   */
  reissueEntitysStateCurrentValue(): void {
    const entitysStateProp = Object.keys(this.store.clientState.current.entitysState);
    for (const key of entitysStateProp) {
      this.emitUpdatedData(['clientState', 'current', 'entitysState', key]);
    }
  }

  /**
   * Generate event for item state with old value
   */
  reissueItemStateCurrentValue(): void {
    const itemStateProp = Object.keys(this.store.clientState.current.itemState);
    for (const key of itemStateProp) {
      this.emitUpdatedData(['clientState', 'current', 'itemState',  key]);
    }
  }

  /**
   * Generate event for App current value
   */
  reissueAppCurrentValue(): void {
    this.emitUpdatedData(['clientState', 'current', 'app']);
  }

  /**
   * Generate event for entities config properties
   */
  reissueEntitiesConfigValue(): void {
    const entitiesConfig = this.getClientConfig('entities');

    for (const [key, value] of Object.entries(entitiesConfig)) {
      this.emitUpdatedData(['clientConfig', 'entities', key]);
    }
  }
  //////////////////////////////////////////////////////

  // buffer (parte dello store che non ha bisogno di Observers) ///////////////////////////////////////////
  // esempio
  /**
   * set local data
   * @param {string} session -
   * @params {any} data
   */
  setBuffer(session: string, data: any): void {
    this.store.buffer[session] = data;
  }

  /**
   * set local data
   * @param {string} session
   * @returns {any}
   */
  getBuffer(session: string): any {
    let responce;
    // reset
    if (!!this.store.buffer[session]) {
      responce = this.store.buffer[session];
      delete this.store.buffer[session];
    }
    return responce;
  }

  /**
   * Keep the advanced-search selections available to the header search and
   * subsequent openings of the advanced-search panel.
   */
  setAdvancedSearchSettings(entityName: string, settings: any): void {
    if (entityName) {
      this.advancedSearchSettings[entityName] = cloneDeep(settings);
    }
  }

  getAdvancedSearchSettings(entityName: string): any {
    return entityName ? cloneDeep(this.advancedSearchSettings[entityName]) : undefined;
  }

  clearAdvancedSearchSettings(entityName: string): void {
    if (entityName) {
      delete this.advancedSearchSettings[entityName];
    }
  }

  /**
   * set local item data
   * @param {string} session - for lookup ex. store.buffer.itemsReferencedColection[prop_entityname]
   * @params {any} data
   */
  setBufferItemReferencedInfo(session: string, data: any): void {
    if (!this.store?.buffer?.itemsReferencedColection) {
      this.store.buffer.itemsReferencedColection = {};
    }

    // store.buffer.item[prop_entityname]
    this.store.buffer.itemsReferencedColection[session] = data;
  }

  /**
   * set local item data
   * @param {string} session
   * @returns {any}
   */
  getBufferItemReferencedInfo(session: string): any {
    // reset
    if (!!this.store?.buffer?.itemsReferencedColection) {
       const data = this.store.buffer.itemsReferencedColection[session];
       delete this.store.buffer.itemsReferencedColection[session];
       return data;
    }
    return null;
  }
  //////////////////////////////////////////////////////
}
