import {Injectable} from '@angular/core';

// const
import * as CONFIG from '../../../config/config';

// services
import {SinergiaService} from '../../../services/sinergia.service';

@Injectable()
export class SinergiaClientPathService {

  entitiesConfigPath = '/clients/users/profiles/entities/config';
  widgetsConfigPath = '/clients/config/widgets';
  usedProfilesPath = '/clients/users/profiles/currentlyUsed';
  filtersConfigPath = '/clients/config/researches/filters';
  allEntitiesPath = '/clients/users/profiles/entities';
  searchableEntitiesPath = '/clients/users/profiles/entities/searchable';
  referenceSearchEntitiesPath = '/clients/users/profiles/entities/reference-search';
  allAppsPath = '/clients/apps';
  appsPath = '/clients/users/profiles/apps';
  lastAppOpen = '/clients/users/profiles/apps/last/open';
  entitiesActionsPath = '/clients/users/profiles/items/entity/actions';
  entitiesActionExecutePath = '/clients/users/profiles/items/entity/actions/execute';
  executionRulePath = '/clients/users/profiles/items/rules';
  hierarchyRootsPath = '/clients/users/profiles/items/hierarchy/roots';
  hierarchyRootsAllPath = '/clients/users/profiles/items/hierarchy/rootsAll';
  hierarchyRootEntitiesPath = '/clients/users/profiles/items/hierarchy/rootEntities';
  hierarchyChildrenPath = '/clients/users/profiles/items/hierarchy/children';
  hierarchyChildrenWithCountsPath = '/clients/users/profiles/items/hierarchy/childrenWithCounts';
  folderContentSearchPath = '/clients/users/profiles/entities/search/paged/';
  hierarchySearchFoldersPath = '/clients/users/profiles/items/hierarchy/searchFolders';
  hierarchyMovePath = '/clients/users/profiles/items/hierarchy/move';
  hierarchyLinksPath = '/clients/users/profiles/items/hierarchy/links';
  hierarchyLinkedFoldersPath = '/clients/users/profiles/items/hierarchy/linkedFolders';
  hierarchyRemovePath = '/clients/users/profiles/items/hierarchy/remove';
  hierarchyInsertCandidatesPath = '/clients/users/profiles/items/hierarchy/insertCandidates';
  hierarchyDeleteFolderPath = '/clients/users/profiles/items/hierarchy/folder';
  hierarchySubtreePath = '/clients/users/profiles/items/hierarchy/subtree';
  folderItemPath = '/clients/users/profiles/items/';
  hierarchyBreadcrumbPath = '/clients/users/profiles/items/hierarchy/breadcrumb';
  hierarchyCreationOptionsPath = '/clients/users/profiles/items/hierarchy/creationOptions';
  hierarchyContentTypesPath = '/clients/users/profiles/items/hierarchy/contentTypes';

  /**
   * Provides paths for rest services for SinergiaClient app
   * @constructor
   * @param {SinergiaLocaleService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * The paths
   */
  private _ENTITIES =        (CONFIG.MOCK.entities ?              CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.entitiesConfigPath + (CONFIG.MOCK.entities ? '.json' : '/');
  private _WIDGETS_CONFIG =  (CONFIG.MOCK.widgetsConfig ?         CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.widgetsConfigPath  + (CONFIG.MOCK.widgetsConfig ? '.json' : '/');
  private _USED_PROFILE =    (CONFIG.MOCK.userProfile ?           CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.usedProfilesPath + (CONFIG.MOCK.userProfile ? '.json' : '/');
  private _FILTERS_CONFIG =  (CONFIG.MOCK.advancedFilter ?        CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.filtersConfigPath + (CONFIG.MOCK.advancedFilter ? '.json' : '/');
  private _ALL_ENTITIES =    (CONFIG.MOCK.allEntities ?           CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.allEntitiesPath + (CONFIG.MOCK.allEntities ? '.json' : '/');
  private _SEARCHABLE_ENTITIES = (CONFIG.MOCK.allEntities ?       CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.searchableEntitiesPath + (CONFIG.MOCK.allEntities ? '.json' : '/');
  private _ALL_APPS =        (CONFIG.MOCK.allApps ?               CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.allAppsPath + (CONFIG.MOCK.allApps ? '.json' : '/');
  private _APPS =            (CONFIG.MOCK.apps ?                  CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.appsPath + (CONFIG.MOCK.apps ? '.json' : '/');
  private _LAST_APPS_OPEN =  (CONFIG.MOCK.lastAppOpen ?           CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.lastAppOpen + (CONFIG.MOCK.lastAppOpen ? '.json' : '/');
  private _ENTITIES_ACTION = (CONFIG.MOCK.entities ?              CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.entitiesActionsPath + (CONFIG.MOCK.entities ? '.json' : '/');
  private _ENTITIES_ACTION_EXECUTE = (CONFIG.MOCK.entities ?      CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.entitiesActionExecutePath + (CONFIG.MOCK.entities ? '.json' : '/');
  private _EXECUTE_RULE = (CONFIG.MOCK.entities ?             CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.executionRulePath + (CONFIG.MOCK.entities ? '.json' : '/');
  private _HIERARCHY_ROOTS = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyRootsPath;
  private _HIERARCHY_ROOTS_ALL = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyRootsAllPath;
  private _HIERARCHY_ROOT_ENTITIES = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyRootEntitiesPath;
  private _HIERARCHY_CHILDREN = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyChildrenPath;
  private _HIERARCHY_CHILDREN_WITH_COUNTS = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyChildrenWithCountsPath;
  private _FOLDER_CONTENT_SEARCH = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.folderContentSearchPath;
  private _HIERARCHY_SEARCH_FOLDERS = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchySearchFoldersPath;
  private _HIERARCHY_MOVE = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyMovePath;
  private _HIERARCHY_LINKS = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyLinksPath;
  private _HIERARCHY_LINKED_FOLDERS = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyLinkedFoldersPath;
  private _HIERARCHY_REMOVE = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyRemovePath;
  private _HIERARCHY_INSERT_CANDIDATES = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyInsertCandidatesPath;
  private _HIERARCHY_DELETE_FOLDER = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyDeleteFolderPath;
  private _HIERARCHY_SUBTREE = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchySubtreePath;
  private _FOLDER_ITEM = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.folderItemPath;
  private _HIERARCHY_BREADCRUMB = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyBreadcrumbPath;
  private _HIERARCHY_CREATION_OPTIONS = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyCreationOptionsPath;
  private _HIERARCHY_CONTENT_TYPES = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.hierarchyContentTypesPath;
  // private _TRASLATIONS =    (CONFIG.MOCK.traslations ?    CONFIG.SINERGIA_MOCK_PATH + CONFIG.CLIENT : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + '/gui/traslations' + (CONFIG.MOCK.traslations ? '{var}.json' : '?lang=it');

  /**
   * Provide path to user profile
   * @return {string} return path
   */
  getUsedProfile(): string {
    return this._USED_PROFILE;
  }

  // /**
  //  * Provide path to user profile
  //  * @return {string} return path
  //  */
  // getTraslations(lang: string): string {
  //   return this._TRASLATIONS.replace('{var}', '-' + lang);
  // }

  /**
   * Provide path to entities config
   * @return {string} return path
   */
  getEntities(): string {
    return this._ENTITIES;
  }

  /**
   * Provide path to widgets config
   * @return {string} return path
   */
  getWidgetsConfig(): string {
    return this._WIDGETS_CONFIG;
  }

  /**
   * Provide path to filters config
   * @return {string} return path
   */
  getFiltersConfig(): string {
    return this._FILTERS_CONFIG;
  }
  /**
   * Provide path to all entities list
   * @return {string} return path
   */
  getAllEntities(): string {
    return this._ALL_ENTITIES;
  }

  /**
   * Provide path to entities available for searching
   * @return {string} return path
   */
  getSearchableEntities(): string {
    return this._SEARCHABLE_ENTITIES;
  }

  /**
   * Provide path to the entities that can be chosen as target of the search by reference
   * @return {string} return path
   */
  getReferenceSearchEntities(): string {
    return this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.referenceSearchEntitiesPath + '/';
  }

  /**
   * Provide path to all apps list
   * @return {string} return path
   */
  getAllApps(): string {
    return this._ALL_APPS;
  }

  /**
   * Provide path to update app
   * @return {string} return path
   */
  getApp(): string {
    return this._APPS;
  }

  /**
   * Provide path to all apps list
   * @return {string} return path
   */
  getLastAppOpen(): string {
    return this._LAST_APPS_OPEN;
  }

  /**
   * Provide path to entities config
   * @return {string} return path
   */
  getEntitiesAction(): string {
    return this._ENTITIES_ACTION;
  }

  /**
   * Provide path to entities config
   * @return {string} return path
   */
  getEntitiesActionExecute(): string {
    return this._ENTITIES_ACTION_EXECUTE;
  }

  /**
   * Provide path to check expired password
   * @return {string} return path
   */
  getExecuteRule(): string {
    return this._EXECUTE_RULE;
  }

  /**
   * Provide path to hierarchy roots of a folder entity
   * @return {string} return path
   */
  getHierarchyRoots(entityName: string): string {
    return `${this._HIERARCHY_ROOTS}/${entityName}`;
  }

  getHierarchyRootsAll(): string {
    return this._HIERARCHY_ROOTS_ALL;
  }

  getHierarchyRootEntities(): string {
    return this._HIERARCHY_ROOT_ENTITIES;
  }

  /**
   * Provide path to hierarchy direct children of an item
   * @return {string} return path
   */
  getHierarchyChildren(parentId: string): string {
    return `${this._HIERARCHY_CHILDREN}/${parentId}`;
  }

  getHierarchyChildrenWithCounts(parentId: string): string {
    return `${this._HIERARCHY_CHILDREN_WITH_COUNTS}/${encodeURIComponent(parentId)}`;
  }

  /** Ricerca della lista risultati, usata per leggere i campi del contenuto di una cartella. */
  getFolderContentSearch(): string {
    return this._FOLDER_CONTENT_SEARCH;
  }

  getHierarchySearchFolders(): string {
    return this._HIERARCHY_SEARCH_FOLDERS;
  }

  getHierarchyMove(itemId: string): string {
    return `${this._HIERARCHY_MOVE}/${encodeURIComponent(itemId)}`;
  }

  getHierarchyLinks(itemId: string): string {
    return `${this._HIERARCHY_LINKS}/${encodeURIComponent(itemId)}`;
  }

  getHierarchyLinkedFolders(itemId: string): string {
    return `${this._HIERARCHY_LINKED_FOLDERS}/${encodeURIComponent(itemId)}`;
  }

  getHierarchyRemove(itemId: string): string {
    return `${this._HIERARCHY_REMOVE}/${encodeURIComponent(itemId)}`;
  }

  getHierarchyInsertCandidates(parentId: string): string {
    return `${this._HIERARCHY_INSERT_CANDIDATES}/${encodeURIComponent(parentId)}`;
  }

  getHierarchyDeleteFolder(itemId: string): string {
    return `${this._HIERARCHY_DELETE_FOLDER}/${encodeURIComponent(itemId)}`;
  }

  /**
   * Provide path to hierarchy subtree rooted at an item
   * @return {string} return path
   */
  getHierarchySubtree(nodeId: string): string {
    return `${this._HIERARCHY_SUBTREE}/${nodeId}`;
  }

  /**
   * Provide path to hierarchy breadcrumb of an item
   * @return {string} return path
   */
  /** Dettaglio di un item (cartella): id e collection viaggiano negli header. */
  getFolderItem(): string {
    return this._FOLDER_ITEM;
  }

  getHierarchyBreadcrumb(itemId: string): string {
    return `${this._HIERARCHY_BREADCRUMB}/${itemId}`;
  }

  /**
   * Provide path to hierarchy creation options for a parent item
   * @return {string} return path
   */
  getHierarchyCreationOptions(parentId: string): string {
    return `${this._HIERARCHY_CREATION_OPTIONS}/${parentId}`;
  }

  /**
   * Provide path to hierarchy content types (entities actually present) for a parent folder.
   * Used only by the folder-tree list's filter panel.
   * @return {string} return path
   */
  getHierarchyContentTypes(parentId: string): string {
    return `${this._HIERARCHY_CONTENT_TYPES}/${parentId}`;
  }

}
