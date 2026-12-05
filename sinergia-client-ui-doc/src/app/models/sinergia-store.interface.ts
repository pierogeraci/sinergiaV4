// sinergia app store interface
import {BehaviorSubject} from 'rxjs';
import {IApp, IAppsCollection, IEntitiesConfig, IEntity, IEntitysFilters, IResearch} from './sinergia-client.interface';
import {IMultilingual} from './sinergia-general.interface';

/**
 * Interface of store
 */
export interface ISinergiaStore {
  auth: IAuth;
  clientConfig: IClientConfig;
  clientState: IClientState;
  buffer: IBuffer;
}

/**
 * Interface store of user data
 */
export interface IAuth {
  access_token: string;
  refresh_token: string;
  user: IUserState;
  profiles: IProfileState[];
}

/**
 * Interface store of user state
 */
export interface IUserState {
  profileJcrUUID: string;
  userProfileMultilingual: IMultilingual;
  roleMultilingual: IMultilingual;
  firstName: string;
  surname: string;
  emailAddress: string;
  image: string;
  admin: boolean;
  enabledChangePassword: boolean;
}

/**
 * Interface store of user profile state
 */
export interface IProfileState {
  jcrUUID: string;
  roleDescriptionMultilingual: IMultilingual;
}

/**
 * Interface store of trasmission subsribers
 */
export interface IDataTransmissionSubscribers {
  [property: string]: BehaviorSubject<any>;
}

/**
 * Interface store of client configurations
 */
export interface IClientConfig {
  locale: string;               // lingua attiva
  logo: string;                 // logo organizzazione
  research: IResearch;          // configurazione dei filtri scaricati dal BE (visualizzati nell'advanced search)
  initConfig: {                 // configurazione (lista apps e lista entities collegata al profilo)
    apps: IAppsCollection,
    entities: IEntity[],
    searchableEntities: IEntity[]
  };
  app: IApp;                    // selected app
  entities: IEntitiesConfig;    // configurazione delle entità
  widgets: IEntitiesConfig;     // configurazione del widgets
}

/**
 * Interface store of client state
 */
export interface IClientState {
  current: IState;                    // stato corrente
  queue: IQueue;                      // coda dei stati
  stateBuffer: IStateBuffer;          // buffer for current before store in the queue
  entitysStateBuffer: IEntitysState;  // store entitys filters (entitysState) for restore filter operation (by snack bar)
}

/**
 * App State interface
 */
export interface IState {
  entityName: string;                   // entity name
  activePath: string;                   // actived path
  entitysState: IEntitysState;          // filtri per le entità
  itemState: IItemState;                // info item state
  assetState: IAssetState;              // info asset state (preview)
  app: IApp;                            // selected app
  returnUuidStateFromSettings?: string; // uuid to restore from settings
  searchPageResults?: ISearchPageResultsState | null;
  foldersPage?: ISavedFoldersPage | null;
}

/** Cartella e scheda aperte nella pagina Cartelle, per ritrovarle al ritorno da un documento. */
export interface ISavedFoldersPage {
  folderId: string;
  entityName: string;
  title: string;
  tab: 'detail' | 'documents' | 'history';
}

/** Saved UI state for the dedicated document-search results page. */
export interface ISearchPageEntityPageState {
  pageIndex: number;
  pageSize: number;
}

export interface ISearchPageResultsState {
  entityKeys: string[];
  filters: IEntitysFilters;
  /** Riepilogo della ricerca per referenza applicata (solo per mostrarlo: i criteri veri sono in `filters`). */
  referenceSummary?: {entityLabel: IMultilingual; criteria: IMultilingual[]} | null;
  activeEntityKey?: string;
  entityPageStates?: {[entityKey: string]: ISearchPageEntityPageState};
}

/**
 * App Queue interface
 */
export interface IQueue {
 [uuidKey: string]: IState;
}

/**
 * Interface for Item store
 */
export interface IItemStore {
  current: any;
  original: any;
}

/**
 * Interface for Parent item
 */
export interface IParentItem {
  entityName: string;
  property: string;
  multeplicity: number;
  value: any;
}

/**
 * State buffer for navigation event
 */
export interface IStateBuffer {
  uuid: string;
  state: IState;
}

/**
 * Interface store of entity's state
 */
export interface IEntitysState {
  [entityProperty: string]: IEntitysFilters;
}

/**
 * Interface item state
 */
export interface IItemState {
  id: string;                   // id item
  entityName: string;           // entityName dell'item
  entityLookupField: string;    // entity name of Lookup Field
  formPermissions: any;         // permissions for form - eventuali permissions da visualizzare nella form nella modalita di consultazione dei item da related e lookup
  formActions: any;             // actions for forms - eventuali action da visualizzare nella form nella modalita di consultazione dei item da related e lookup
  itemStore: IItemStore;        // store item {origin; current} for save items modified
  structureErrors: any;         // properety: list[] - le liste di singole property
  parentItem: IParentItem;      // info of parent (lookup): entityName, property, multeplicity property
}

/**
 * Interface asset preview
 */
export interface IAssetState {
  idAsset: string;           // id Asset
  collectionName?: string;   // MongoDB collection of the parent item (e.g. DocumentoInstances)
  permissions: any;          // actions permissions
  consultation: boolean;     // express status of the item change
  assetChanged: boolean;     // change asset list from preview or tab asset
}

/**
 * Interface store of buffer data
 */
export interface IBuffer {
  [name: string]: any;
}

// classes sinergia store
export class SinergiaStore implements ISinergiaStore {
  auth: IAuth;
  clientConfig: IClientConfig;
  clientState: IClientState;
  buffer: IBuffer;

  constructor() {
    this.auth = new Auth();
    this.clientConfig = new ClientConfig();
    this.clientState = new ClientState();
    this.buffer = {} as IBuffer;
  }
}

export class Auth implements IAuth {
  access_token: string;
  refresh_token: string;
  user: IUserState;
  profiles: IProfileState[];

  constructor() {
    this.access_token = undefined;
    this.refresh_token = undefined;
    this.user = undefined;
    this.profiles = undefined;
  }
}

export class ClientConfig implements IClientConfig {
  locale: string;
  logo: string;
  research: IResearch;
  initConfig: {
    apps: IAppsCollection,
    entities: IEntity[],
    searchableEntities: IEntity[]
  };
  app: IApp;
  entities: IEntitiesConfig;
  widgets: IEntitiesConfig;

  constructor() {
    this.locale = undefined;
    this.logo = undefined;
    this.research = undefined;
    this.initConfig = {
      apps: {} as IAppsCollection,
      entities: [],
      searchableEntities: []
    };
    this.app = {} as IApp;
    this.entities = {} as IEntitiesConfig;
    this.widgets = {} as IEntitiesConfig;
  }
}

export class ClientState implements IClientState {
  current: IState;
  queue: IQueue;
  stateBuffer: IStateBuffer;
  entitysStateBuffer: IEntitysState;

  constructor() {
    this.current = new CurrentState();
    this.queue = {} as IQueue;
    this.stateBuffer = new StateBuffer();
    this.entitysStateBuffer = {} as IEntitysState;
  }
}

export class CurrentState implements IState {
  entityName: string;
  activePath: string;
  entitysState: IEntitysState;
  itemState: IItemState;
  assetState: IAssetState;
  app: IApp;
  returnUuidStateFromSettings: string;
  searchPageResults: ISearchPageResultsState | null;
  foldersPage: ISavedFoldersPage | null;

  constructor() {
    this.entityName = undefined;
    this.activePath = undefined;
    this.entitysState = {} as IEntitysState;
    this.itemState = {} as IItemState;
    this.assetState = {} as IAssetState;
    this.app = undefined;
    this.returnUuidStateFromSettings = undefined;
    this.searchPageResults = null;
    this.foldersPage = null;
  }
}

export class StateBuffer implements IStateBuffer {
  uuid: string;
  state: IState;

  constructor() {
    this.uuid = undefined;
    this.state = undefined;
  }
}

// classes for subscribers
export class SinergiaStoreSubscribers {
  auth: AuthSubscribers;
  clientConfig: ClientConfigSubscribers;
  clientState: ClientStateSubscribers;

  constructor() {
    this.auth = new AuthSubscribers();
    this.clientConfig = new ClientConfigSubscribers();
    this.clientState = new ClientStateSubscribers();
  }
}

export class AuthSubscribers {
  token: BehaviorSubject<any>;
  user: BehaviorSubject<any>;
  profiles: BehaviorSubject<any>;

  constructor() {
    this.token = new BehaviorSubject(null);
    this.user = new BehaviorSubject(null);
    this.profiles = new BehaviorSubject(null);
  }
}

export class ClientConfigSubscribers {
  locale: BehaviorSubject<any>;
  research: BehaviorSubject<any>;
  initConfig: IDataTransmissionSubscribers;
  app: BehaviorSubject<any>;
  entities: IDataTransmissionSubscribers; // add prop self: BehaviorSubject<any> to subscribe to entities
  widgets: IDataTransmissionSubscribers; // add prop self: BehaviorSubject<any> to subscribe to widgets

  constructor() {
    this.locale = new BehaviorSubject(null);
    this.research = new BehaviorSubject(null);
    this.initConfig = new DataTransmissionSubscribers();
    this.app = new BehaviorSubject(null);
    this.entities = new DataTransmissionSubscribers();
    this.widgets = new DataTransmissionSubscribers();
  }
}

export class ClientStateSubscribers {
  current: CurrentStateSubscribers;

  constructor() {
    this.current = new CurrentStateSubscribers();
  }
}

export class CurrentStateSubscribers {
  entityName: BehaviorSubject<any>;
  activePath: BehaviorSubject<any>;
  entitysState: IDataTransmissionSubscribers;   // add self to subscribe to entitysState
  itemState: IDataTransmissionSubscribers;              // subscribe to item state
  assetState: DataTransmissionSubscribers;             // subscribe to asset preview
  self: BehaviorSubject<any>;                  // to subscribe to CurrentStateObj

  constructor() {
    this.entityName = new BehaviorSubject(null);
    this.activePath = new BehaviorSubject(null);
    this.entitysState = new DataTransmissionSubscribers();
    this.itemState = new DataTransmissionSubscribers();
    this.assetState = new DataTransmissionSubscribers();
    this.self = new BehaviorSubject(null);
  }
}

export class DataTransmissionSubscribers {
  self: BehaviorSubject<any>;
  [property: string]: BehaviorSubject<any>;

  constructor() {
    this.self = new BehaviorSubject(null);
  }
}
