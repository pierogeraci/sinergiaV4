import {Observable, Subscription} from 'rxjs';
import {
  IAsssetRequired,
  IGeneralBooleanType,
  IItemsPermissions,
  IMultilingual,
  IResultResponse
} from './sinergia-general.interface';
import {HttpHeaders} from '@angular/common/http';
import {MatTabNavPanel} from "@angular/material/tabs";

/**
 * Store all subscriptions to make .unsubscribe (subscriptionList.indexName.unsubscribe)
 */
export interface ISubscriptionCollection {
  [index: string]: Subscription;
}

/**
 * Single tab of tab-bar
 */
export interface ITab {
/*  id: number;*/
  name: string;
  labelMultilingual: IMultilingual;
  path: string;
  panel?: MatTabNavPanel;
}

/**
 *  Configuration for load the widget entity in unclean mode
 */
export interface IUncleanMode {
  entityName: string;
  color: string;
  icon: string;
  title: string;
  subtitle: string;
}

/**
 * Profile
 */
export interface IProfile {
  jcrUUID: string;
  roleDescriptionMultilingual: IMultilingual;
}

/**
 * User
 */
export interface IUser {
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
 * Single filter
 */
export interface IFilter {
  id: number; // for manage delete && update operation
  type: 'system' | 'base' | 'general' | 'generalEntity' | 'custom'; //
  rsqlPF: string;
  operator?: string;
  rsqlSF: string | string[];
  labelDataMultilingual: IMultilingual;
}
// action?: any; // <- specificare funzione da eseguire

/**
 * Filters of the entity
 */
export interface IEntitysFilters {
  limit: string;
  searchId: string;
  orderBy?: string;
  type?: string;
  search: any[]; // IFilter[] || IFilter[][]; // entityType: [ filtri ] -> [ [[A], [B]], [C]], [[D], [E]] ]
  offset?: string;
}

/**
 * Headers param for widget wsRest
 */
export interface IWidgetHeaders{
  limit: string;
  offset: string;
  orderBy: string;
  type: string;
}

/**
 * Group of filters
 */
export interface IFilterGroup {
  key: string;
  label: string;
  type: string;
  rsql?: string;
  values: IFilter[];
}

/**
 * Notification
 */
export interface INotification {
  creationDate: string;
  entityJcrName: string;
  entityLabelMultilingual: IMultilingual;
  entityColor: string;
  id: number;
  tenantId: string;
  recipientProfileId: string;
  senderEngineUserId: string;
  itemJcrUUID: string; // idItem
  itemTitle: string;
  message: string;
  read: string;
  userNotificationSender: ISender | null;
  tooltip?: string;
  fullText?: boolean;
}

/**
 * User
 */
export interface ISender {
  fileAvatar: string;
  id: number;
  userFistName: string;
  userSurname: string;
  userInitials?: string;
  username?: string;
}

/**
 * Interface all entities config
 */
export interface IEntitiesConfig {
  [entityType: string]: IEntityData;
}

/**
 * Interface entity data
 */
export interface IEntityData {
  id: number;
  creatable: string;
  containerJcrUUID: string;
  idOwner: number;
  name: string;
  path: string;
  icon: string;
  color: string;
  labelMultilingual: IMultilingual;
  titleMultilingual: IMultilingual;
  subtitleMultilingual: IMultilingual;
  sinergiaType: string;
  useFilter: string;
  hiddenFilter: string;
  openFilter: string;
  showColumnFavorite: string;
  showColumnAction: string;
  showColumnMultipleSelection: string;
  // Il backend serializza questo flag come 'showColumnentityName' (Entity.flg_ent).
  // Il nome precedente 'showColumnEntityJcrName' non esisteva nel payload, quindi
  // la colonna con il nome dell'entità non veniva mai aggiunta alla tabella.
  showColumnentityName: string;
  showColumnMatchingSearch: string;
  entityComponentList: IEntityComponent[];
  entityFieldsetList: any[];
  preLoadingCode: string;
  versionable?: string;
  // Marca l'entità come contenitore navigabile (cartella). Opzionale: risposte legacy/mock potrebbero non averlo ancora.
  // Non introduce ancora navigazione/breadcrumb; valutare sempre con === true, mai con la sola presenza del campo.
  sinergiaFolder?: boolean;
  // Calcolato dal motore sui Contenuti dell'entità, non sugli asset presenti nell'item.
  hasEmbeddedSinergiaDocContent?: boolean;
}

/**
 * Interface entity action
 */
export interface IEntityActions {
  id: number;
  containerJcrUUID: string;
  icon: string;
  idUserProfileAvailableEntity: number;
  jcrRoute: string;
  labelMultilingual: IMultilingual;
  order: number;
  syncSession: string;
}

/**
 * Interface of the property of the entity
 */
export interface IEntityComponent {
  componentType: string;
  id: number;
  idComponentRelated: number;
  labelMultilingual: IMultilingual;
  multeplicity: number;
  name: string;
  order: number;
  reference: string;
  searchable: string;
  type: string;
  entityComponentFormConfig: IComponentConfig;
  entityComponentTableConfig: IComponentConfig;
  entityComponentWidget: any;
  entityComponentRelated: IEntityComponent | IEntityComponent[];
  filters?: any[];
  permissions?: IGeneralBooleanType;
  additionalFieldsConfig?: IAdditionalFieldsConfig;
  importedAdditionalFilters?: any;
}

/**
 * Collection of the entities
 */
export interface IEntityComponentCollection {
  [name: string]: IEntityComponent;
}

/**
 * Collection of the entities
 */
export interface IEntityComponentListCollection {
  [name: string]: IEntityComponent[];
}

/**
 * Interface of the property config
 */
export interface IComponentConfig {
  id: number;
  name: string;
  componentRelatedName?: string;
  labelMultilingual: IMultilingual;
  placeholderMultilingual?: IMultilingual;
  hidden: string;
  sortable: string;
  fixedPosition: string;
  visible: string;
  entityTableColumn: string;
  lookupTableColumn?: string;
  style: string;
  type: string;
  order: number;
  icon?: string;
  datePattern?: string;
  validator?: string;
  additionalData?: string;
  searchable: string;
  changeEventListenerCode?: string;
  creatableAction?: string;          // property for creatable item of lookup
}

export interface ITableConfig {
  [name: string]: IComponentConfig;
}

/**
 * Interface of record chart
 */
export interface IChartRecord {
  entityJcrName: string;
  color: string;
  value: number;
  filters: any[]; // IFilter[] || IFilter[][]; // entityType: [ filtri ] -> [ [[A], [B]], [C]], [[D], [E]] ]
  entityLabelMultilingual: IMultilingual;
  path?: string;
}

/**
 * Interface history my activities
 */
export interface IHistory {
  date: string;
  descriptionMultilingual: IMultilingual;
  item: IItemStory;
}

/**
 * IItem for Hostory
 */
export interface IItemStory {
  id: string;
  title: string;
}

/**
 * Interface Authentication user
 */
export interface IAuthenticationPayload {
  language: string;
  username: string;
  password: string;
}

/**
 * Interface Change password
 */
export interface IChangePasswordPayload {
  passwordNew: string;
  passwordOld: string;
  username: string;
}

/**
 * Interface input of Confirm dialog
 */
export interface IConfirmDialog {
  /** Chiave di traduzione oppure testo già pronto per lingua */
  title: string | IMultilingual;
  /** Chiave di traduzione oppure testo già pronto per lingua */
  message: string | IMultilingual;
  labelButtonConfim: string;
  styleButtonConfim: string;
}

export interface ISuggestedList {
  list$: Observable<any[]>[];
  spinner: boolean;
}
// options: any[]; // servera per effettuare i filtraggio con quelle selezionati

/**
 * Interface Item
 */
export interface IItem {
  actions: IItemAction[];
  data: IItemData;
  permissions: IItemsPermissions;
  requiredAsset: IAsssetRequired;
  type: 'entity' | 'note';         // type of the entity to which the item belongs (required to set the navigation). Types currently managed 'entity', 'note'.
  workflowInstanceId?: string | number | null;
  workflowTaskId?: string | number | null;
  workflowStateMultilingualLabel?: any;
}

export interface IItemDetails {
  entityName: string;                     // id entity
  // config: any;                            // item form config
  fieldsetList: any;                      // list of the panels
  properties: IEntityComponentCollection; // IEntityComponentCollection prop config -> key: value
  structured: string[];                // config of the structured prop
  asset?: string[];
}
/**
 * Info for manage item in item.component
 */
export interface IItemInfo {
  id: string;
  config: any;
  buffer: IItem;
  details: IItem;
  tags: ITag[];
  entityName: string;
}

/**
 * Response of the get paged rest
 */
export interface IDataPaged {
  lastPage: boolean;
  items: IItem[];
}

/**
 * Interface Item's action
 */
export interface IItemAction {
  color: string;
  icon: string;
  class?: string;
  labelMultilingual: IMultilingual;
  name: string;
  required: string[];
  system: boolean;
  disabled?: boolean;
  hidden?: boolean;
  preAction?: string;
  postAction?: string;
  /**
   * Testo della richiesta di conferma configurato sull'azione in Admin UI.
   * Se valorizzato, l'azione chiede conferma all'utente prima di essere eseguita.
   */
  confirmationMessage?: string;
  disabledIf?: string;
  hiddenIf?: string;
  /** Tipo dell'azione configurato in Admin UI: 'Salva', 'Elimina' o 'Custom'. */
  actionType?: string;
}

/**
 * Interface entity's action
 */
export interface IEntityAction {
  containerJcrUUID: string;
  icon: string;
  id: number;
  idUserProfileAvailableEntity: number;
  jcrRoute: string;
  labelMultilingual: IMultilingual;
  order: number;
  syncSession: string;
}

/**
 *
 */
export interface IItemData {
  creationDate: string;
  creator: any;
  favorite: string;
  entityJcrName: string;
  containerJcrUUID: string;
  jcrUUID: string;
  lastModified: string;
  lastModifiedBy: any;
  oldAssignees: any;
  title: string;
  subtitle: string;
  workflow: any;
  hasCollaborator: string;
  isCollaborator: string;
  // Viste calcolate dall'engine (non persistite): chi ha in carico il nodo corrente e chi può prenderlo.
  workflowAssignee?: string;
  workflowPotentialOwners?: string;
  sinergiaFileAsset: IFileAssetCollection;
  entityLabelMultilingual: IMultilingual;
}

/**
 *
 */
export interface IFileAssetCollection {
  [key: string]: IFileAsset;
}

/**
 *
 */
export interface IFileAsset {
  assetList: IAsset[];
  entityJcrName: string;
  entityLabelMultilingual: IMultilingual;
}

/**
 *
 */
export interface IAsset {
  creationDate: string;
  creator: any;
  description: any;
  jcr: string;
  jcrUUID: string;
  lastModified: string;
  lastModifiedBy: any;
  name: string;
  oldAssignees: any[];
  resources: any;
  entityJcrName: string;
  owner: any;
  sinergiaAssetVersion?: string;
  modifyForServer?: any;
}

/**
 * I ITEM TAG
 */
export interface ITag {
  checked: any;
  jcrUUID: string;
  /** Presente nella risposta di getItemAllTags (mapTagResponse nel motore) come hex string dell'ObjectId. */
  itemId?: string;
  name: string;
}

/**
 * IHistories interface
 */
export interface IHistories {
  activityMultilingual: IMultilingual;
  additionalData: any;
  additionalDataMultilingual: any;
  additionalUserData: any;
  additionalUserDataMultilingual: any;
  creationDate: string;
  descriptionMultilingual: IMultilingual;
  flagDelete: string;
  id: number;
  idDataAssociated: string;
  idOwner: number;
  idUserProfile: number;
  level: string;
  system: string;
  type: string;
  userName: string;
}

/**
 *
 */
export interface IItemActions {
  individuals: IItemAction[];
  generals: IItemAction[];
}

export interface IStructured {
  [name: string]: IStructureElement;
}

export interface IStructuredFields {
  [name: string]: string[];
}

/**
 * interface for component config structure & lookupMultiple
 */
export interface IStructureElement {
  source: any;
  tableConfig: ITableConfig;
  formConfig: any[];
  displayedColumns: string[];
}

export class StructureElement implements IStructureElement {
  source: any;
  tableConfig: ITableConfig;
  formConfig: any;
  displayedColumns: string[];

  constructor() {
    this.source = null;
    this.tableConfig = null;
    this.formConfig = null;
    this.displayedColumns = null;
  }
}

/**
 * IResearch interface
 */
export interface IResearch {
  [filterName: string]: IResearchConfig;
}

/**
 * IResearchConfig interface
 */
export interface IResearchConfig {
  active: string;
  filterDataList: IFilterDataList;
  filterName: string;
  id: number;
  labelMultilingual: IMultilingual;
  rsql: string;
  type: string;
  order: number;
  grouped: string;
}

/**
 * IFilterDataList interface
 */
export interface IFilterDataList {
  idFilterConfig: number;
  filterDataCatalog: IFilterDataCatalog[];
}

/**
 * IFilterDataCatalog interface
 */
export interface IFilterDataCatalog {
  active: string;
  id: number;
  key: string; // TODO eliminare property key (per tutti i filtri)
  name?: string; // TODO eliminare property key (per tutti i filtri)
  labelDataMultilingual: IMultilingual;
  rsql: string;
  selected: string;
}

/**
 * IFilterDataCatalog interface
 */
export interface IConfigProperty {
  propertyName: string;
  propertyRelatedName: string;
}


/**
 * IItemsNotesAttachs interface
 */
export interface IItemsNotesAttachs {
  creationDate: string;
  entityJcrName: string;
  jcrUUID: string;
  fileExtension?: string;
  fileSizeUserFriendly?: string;
  originalFilename?: string;
  description?: string;
  title?: string;
  icon?: string;
}

/**
 * IItemsHistoryPeriod interface
 */
export interface IItemsHistoryPeriod {
  descriptionMultilingual: IMultilingual;
  key: string;
  rsql: string;
}

/**
 * IItemAssetVesions interface
 */
export interface IItemAssetVesions {
  jcrUUID: string;
  preview: string;
  version: string;
  lastModifiedBy: any;
  lastModified: string;
  originalFileName: string;
  restoredFrom: string;
  selected?: boolean;
  actions?: any;
}

/**
 * IItemAssetVesions interface
 */
export interface ILabelFiltersApplied {
  labelPeriodUpdate: string;
  recordsOrderBy: string;
  system: string;
  general: string;
  generalEntity: string;
  custom: string;
}


/**
 * IItemRelated interface
 */
export interface IItemRelated {
  color: string;
  entityJcrName: string;
  entityLabelMultilingual: IMultilingual;
  itemList: IRelateditemList[];
  filters: any[];
}

/**
 * IItemRelated interface
 */
export interface IRelateditemList{
  entityJcrName: string;
  jcrUUID: string;
  repr: IMultilingual;
}

/**
 * Collection of the lookup action
 */
export interface ILookupActionCollection {
  [name: string]: ILookupAction[];
}

/**
 * ILookupAction interface
 */
export interface ILookupAction {
  name: string;
  labelMultilingual: IMultilingual;
  entityName: string;
}

/**
 * ILookupMultiple interface
 */
export interface ILookupMultiple {
  [name: string]: ILookupMultipleElement;
}

export interface ILookupMultipleElement {
  entityName: string[];
  data: any;
  tableConfig: ITableConfig;
  formConfig: any;
  displayedColumns: string[];
  permissions: IItemsPermissions;
}

export class LookupMultipleElement implements ILookupMultipleElement {
  entityName: string[];
  data: any;
  tableConfig: ITableConfig;
  formConfig: any;
  displayedColumns: string[];
  permissions: any;

  constructor() {
    this.entityName = [];
    this.data = null;
    this.tableConfig = null;
    this.formConfig = null;
    this.displayedColumns = null;
    this.permissions = null;
  }
}

/**
 * Additional Fields Config interface
 */
export interface IAdditionalFieldsConfig {
  optionsList: IOption[];
  hiddenAdvancedSearchAction: boolean;
  hiddenCreateAction: boolean;
  hiddenInsertAction: boolean;
}

/**
 *
 */
export interface IOption {
  key: any;
  value: any;
  icon?: string;
  disabled?: boolean;
}

// APPS
/**
 * Short info af the entity
 */
export interface IEntity {
  key: string;                      // entityName
  labelMultilingual: IMultilingual; // label
  /** Etichetta plurale configurata per l'entità, usata nei gruppi che contengono più record. */
  subtitleMultilingual?: IMultilingual;
  owner?: boolean;                  // if saved by current profile
  external?: boolean;               // if not included into selected app
  path?: string;                    // path to entity
  type: string;                     // type of the entity (required to set the navigation and filters). Types currently managed 'entity', 'note'.
  checked?: boolean;                // status of the checkbox. Needed for enable/disable add to item button
  sinergiaFolder?: boolean;             // if true, the entity is browsable via the hierarchical folder view instead of the generic search results
}

/**
 * Single node of the folder hierarchy (root/child/subtree item), returned by the hierarchy endpoints
 */
export interface IHierarchyNode {
  id: string;           // item id (jcrUUID)
  entityName: string;    // real entity of the item (a folder node's children can be of a different entity)
  title: string;         // resolved item title
  sinergiaFolder: boolean;   // true if this node is itself a folder (can have children), false if it's a leaf
}

/**
 * info of single app
 */
export interface IApp {
  nameMultilingual: IMultilingual;        // name
  descriptionMultilingual: IMultilingual; // description
  code: string;                           // unique code
  image: string;                          // image in base 64
  color: string;                          // color
  flagDefault: boolean;                   // flag default
  flagOpen: boolean;                      // flag opened app
  entityList: IEntity[];                  // entities list
}

/**
 * Interface app collection
 */
export interface IAppsCollection {
  [code: string]: IApp;
}

/**
 * Notes interface
 */
export interface INote {
  jcrUUID: any;
  title: string;
  favorite: string;
  description: string;
  lastModified: string;
  lastModifiedBy: IRelateditem;
  items: IRelateditem[];
  pinned: string;
}

/**
 * IItemRelated interface - general interface of reference
 */
export interface IRelateditem {
  entityJcrName: string;
  entityLabelMultilingual: any;
  jcrUUID: string;
  repr: IMultilingual;
}

/**
 * Interface for autocomplete configuration
 */
export interface IConfigurationAutocomplete {
  dynamicList: boolean;
  restPath: string;
  parameters: IParameters;
  output: boolean;
}

/**
 * Interface for autocomplete configuration
 */
export interface IParameters {
  headers: any;
  body: any;
}

/**
 * Collection of the expandedRowStructured
 */
export interface IExpanderRowStructuredCollection {
  [name: string]: IExpanderRowStructured;
}

/**
 * Interface for expandedRowStructured
 */
export interface IExpanderRowStructured {
  record: any;
  col: string;
}

/**
 * Interface data sinergia form
 */
export interface IDataForm {
  data: any;
  itemJCRUUID: string;
  entityJcrName: string;
}

/**
 * Interface LoginResponse
 */

export interface ILoginResponse extends IResultResponse {
  refreshToken: string;
}

