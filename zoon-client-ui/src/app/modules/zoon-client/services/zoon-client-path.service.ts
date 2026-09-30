import {Injectable} from '@angular/core';

// const
import * as CONFIG from '../../../config/config';

// services
import {ZoonService} from '../../../services/zoon.service';

@Injectable()
export class ZoonClientPathService {

  entitiesConfigPath = '/clients/users/profiles/entities/config';
  widgetsConfigPath = '/clients/config/widgets';
  usedProfilesPath = '/clients/users/profiles/currentlyUsed';
  filtersConfigPath = '/clients/config/researches/filters';
  allEntitiesPath = '/clients/users/profiles/entities';
  searchableEntitiesPath = '/clients/users/profiles/entities/searchable';
  allAppsPath = '/clients/apps';
  appsPath = '/clients/users/profiles/apps';
  lastAppOpen = '/clients/users/profiles/apps/last/open';
  entitiesActionsPath = '/clients/users/profiles/items/entity/actions';
  entitiesActionExecutePath = '/clients/users/profiles/items/entity/actions/execute';
  executionRulePath = '/clients/users/profiles/items/rules';
  hierarchyRootsPath = '/clients/users/profiles/items/hierarchy/roots';
  hierarchyChildrenPath = '/clients/users/profiles/items/hierarchy/children';
  hierarchySubtreePath = '/clients/users/profiles/items/hierarchy/subtree';
  hierarchyBreadcrumbPath = '/clients/users/profiles/items/hierarchy/breadcrumb';
  hierarchyCreationOptionsPath = '/clients/users/profiles/items/hierarchy/creationOptions';
  hierarchyContentTypesPath = '/clients/users/profiles/items/hierarchy/contentTypes';

  /**
   * Provides paths for rest services for ZoonClient app
   * @constructor
   * @param {ZoonLocaleService} _zoonSvr
   */
  constructor(private _zoonSvr: ZoonService) { }

  /**
   * The paths
   */
  private _ENTITIES =        (CONFIG.MOCK.entities ?              CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.entitiesConfigPath + (CONFIG.MOCK.entities ? '.json' : '/');
  private _WIDGETS_CONFIG =  (CONFIG.MOCK.widgetsConfig ?         CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.widgetsConfigPath  + (CONFIG.MOCK.widgetsConfig ? '.json' : '/');
  private _USED_PROFILE =    (CONFIG.MOCK.userProfile ?           CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.usedProfilesPath + (CONFIG.MOCK.userProfile ? '.json' : '/');
  private _FILTERS_CONFIG =  (CONFIG.MOCK.advancedFilter ?        CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.filtersConfigPath + (CONFIG.MOCK.advancedFilter ? '.json' : '/');
  private _ALL_ENTITIES =    (CONFIG.MOCK.allEntities ?           CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.allEntitiesPath + (CONFIG.MOCK.allEntities ? '.json' : '/');
  private _SEARCHABLE_ENTITIES = (CONFIG.MOCK.allEntities ?       CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.searchableEntitiesPath + (CONFIG.MOCK.allEntities ? '.json' : '/');
  private _ALL_APPS =        (CONFIG.MOCK.allApps ?               CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.allAppsPath + (CONFIG.MOCK.allApps ? '.json' : '/');
  private _APPS =            (CONFIG.MOCK.apps ?                  CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.appsPath + (CONFIG.MOCK.apps ? '.json' : '/');
  private _LAST_APPS_OPEN =  (CONFIG.MOCK.lastAppOpen ?           CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.lastAppOpen + (CONFIG.MOCK.lastAppOpen ? '.json' : '/');
  private _ENTITIES_ACTION = (CONFIG.MOCK.entities ?              CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.entitiesActionsPath + (CONFIG.MOCK.entities ? '.json' : '/');
  private _ENTITIES_ACTION_EXECUTE = (CONFIG.MOCK.entities ?      CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.entitiesActionExecutePath + (CONFIG.MOCK.entities ? '.json' : '/');
  private _EXECUTE_RULE = (CONFIG.MOCK.entities ?             CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.executionRulePath + (CONFIG.MOCK.entities ? '.json' : '/');
  private _HIERARCHY_ROOTS = this._zoonSvr.getBuildCongif().zoonBasePath + this.hierarchyRootsPath;
  private _HIERARCHY_CHILDREN = this._zoonSvr.getBuildCongif().zoonBasePath + this.hierarchyChildrenPath;
  private _HIERARCHY_SUBTREE = this._zoonSvr.getBuildCongif().zoonBasePath + this.hierarchySubtreePath;
  private _HIERARCHY_BREADCRUMB = this._zoonSvr.getBuildCongif().zoonBasePath + this.hierarchyBreadcrumbPath;
  private _HIERARCHY_CREATION_OPTIONS = this._zoonSvr.getBuildCongif().zoonBasePath + this.hierarchyCreationOptionsPath;
  private _HIERARCHY_CONTENT_TYPES = this._zoonSvr.getBuildCongif().zoonBasePath + this.hierarchyContentTypesPath;
  // private _TRASLATIONS =    (CONFIG.MOCK.traslations ?    CONFIG.ZOON_MOCK_PATH + CONFIG.CLIENT : this._zoonSvr.getBuildCongif().zoonBasePath) + '/gui/traslations' + (CONFIG.MOCK.traslations ? '{var}.json' : '?lang=it');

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

  /**
   * Provide path to hierarchy direct children of an item
   * @return {string} return path
   */
  getHierarchyChildren(parentId: string): string {
    return `${this._HIERARCHY_CHILDREN}/${parentId}`;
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
