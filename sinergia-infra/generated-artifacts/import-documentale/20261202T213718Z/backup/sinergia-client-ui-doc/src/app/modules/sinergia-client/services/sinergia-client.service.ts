import {Injectable} from '@angular/core';
import {Router} from '@angular/router';

// services
import {SinergiaLocaleService} from '../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../services/sinergia-store.service';

// models
import {IEntity, IEntitysFilters, IFilter, IMultilingual} from '../../../models';
import {DEFAULT_ENTITYS_FILTERS, DEFAULT_NOTES_FILTERS} from '../../../config/config';
import {COND_SEARCH_MULTILINGUAL, GENERAL_ENTITY_FILTER, NAME_ENTITY_SEARCH_RESULT, TYPE_ENTITY} from '../config/config';

// ext lib
import {cloneDeep, flattenDeep} from 'lodash';

@Injectable()
export class SinergiaClientService {

  /**
   *
   * @constructor
   * @param {Router} _router
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   */
  constructor( private _router: Router,
               private _zStoreSrv: SinergiaStoreService,
               private _zLocaleSrv: SinergiaLocaleService) { }

  /**
   * Add paths to router
   * @params {any}
   */
  addChildrenPath(rootPath: string, entitiesInfo: IEntity[]): void {
    const routerConfig = this._router.config;
    const mapEntityComponent = TYPE_ENTITY;
    for (const [index, config] of routerConfig.entries()) {
      if (config.path === rootPath) {
        // a root-module-path trovato assegno nuovi children
        // @ts-ignore
        const childrenPaths = this._router.config[index]._loadedRoutes[0].children.map(elem => elem.path);
        for (const entity of entitiesInfo.filter(elem => elem.path)) {
          if (!childrenPaths.includes(entity.path + '/:id')) {
            const entityConfig = mapEntityComponent[entity.type?.toLowerCase()];
            if (!entityConfig) { continue; }
            // @ts-ignore
            this._router.config[index]._loadedRoutes[0]
              .children.push(
              {
                path: entity.path + '/:id',
                component: entityConfig.component
              });
          }
        }
        break;
      }
    }
  }

  /**
   * Build param value fro search paged rsql
   * @param {IFilter[]} params
   * @returns {string} rsql
   */
  buildParamValue(params: IFilter[] | string): string {
    let rsql = '';
    // altrimenti costruire la stringa rsql
    for (const param of params as IFilter[]) {
      if (Array.isArray(param)) {                             // array with N elements
        if (param.length > 1) {
          rsql = rsql + '(' + this.buildParamValue(param) + ')' + ';'; // add parentesi (this.buildParamValue)
        }
        else if (param.length === 1) {                                               // array with 1 elem => A &&
          if (rsql.slice(rsql.length - 1) === ',') {
            rsql = rsql.slice(0, -1) + ';';
          }
          rsql = rsql + '(' + this.processFilter(param[0]) + ')' + ';' ;
        }
      }
      else {                                                  // param isn't array
        rsql = rsql + '(' + this.processFilter(param) + ')' + ',' ;
      }
    }
    return rsql.slice(0, -1);
  }

  /**
   * process filter for build rsql
   * @param {IFilter} filter
   * @return {string} rsql
   */
  processFilter(filter: IFilter): string {
    let outcome = '';
    switch (filter.operator) {
      case '==':
        if (Array.isArray(filter.rsqlSF)) {
          outcome = filter.rsqlPF + '=ge=' + filter.rsqlSF[0] + ';' + filter.rsqlPF + '=le=' + filter.rsqlSF[1];
        } else {
          outcome = filter.rsqlPF + '==' + filter.rsqlSF;
        }
        break;
      case '!=':
        if (Array.isArray(filter.rsqlSF)) {
          outcome = filter.rsqlPF + '=le=' + filter.rsqlSF[0] + ';' + filter.rsqlPF + '=ge=' + filter.rsqlSF[1];
        } else {
          outcome = filter.rsqlPF + '!=' + filter.rsqlSF;
        }
        break;
      case '=gt=':
        outcome = filter.rsqlPF + '=gt=' + filter.rsqlSF;
        break;
      case '=ge=':
        outcome = filter.rsqlPF + '=ge=' + filter.rsqlSF;
        break;
      case '=le=':
        outcome = filter.rsqlPF + '=le=' + filter.rsqlSF;
        break;
      case '=lt=':
        outcome = filter.rsqlPF + '=lt=' + filter.rsqlSF;
        break;
      case '=*=':
        if (Array.isArray(filter.rsqlSF)) {
          outcome = filter.rsqlPF + '=ge=' + filter.rsqlSF[0] + ';' + filter.rsqlPF + '=le=' + filter.rsqlSF[1];
        } else {
          outcome = filter.rsqlPF + '=*=' + filter.rsqlSF;
        }
        break;
      case '=!*=':
        if (Array.isArray(filter.rsqlSF)) {
          outcome = filter.rsqlPF + '=le=' + filter.rsqlSF[0] + ';' + filter.rsqlPF + '=ge=' + filter.rsqlSF[1];
        } else {
          outcome = filter.rsqlPF + '=!*=' + filter.rsqlSF;
        }
        break;
      case '=gle=':
        if (Array.isArray(filter.rsqlSF)) {
          outcome = filter.rsqlPF + '=ge=' + filter.rsqlSF[0] + ';' + filter.rsqlPF + '=le=' + filter.rsqlSF[1];
        }
        break;

    }
    return outcome;
  }

  /**
   * Generate last used id for filter
   * @param {any} filters
   * @returns {number} updated id
   */
  generateIdFilter(filters: any): number {
    if (!filters || filters?.length === 0) {
      return 0;
    }

    // @ts-ignore
    const id = flattenDeep(filters).filter(filter => typeof filter !== 'string').map(elem => elem.id);
    return Math.max(...id) + 1;
  }

  /**
   * Set default filter for Entity by entity name (filter 1: by entity id, filter2: by items-'all items')
   * @param {string} entityName
   */
  generateDefaultEntitysFilter(entityName: string): void {
    let entities = [];
    if (entityName === NAME_ENTITY_SEARCH_RESULT) {
      entities = this._zStoreSrv.getClientInitConfig('searchableEntities');
    } else {
      entities = this._zStoreSrv.getClientInitConfig('entities').filter(elem => elem.key === entityName);
    }


    // get filters configuration
    const filters = this._zStoreSrv.getClientConfig('research');
    // set filter in the store
    const filtersParameters = cloneDeep(DEFAULT_ENTITYS_FILTERS);
    filtersParameters.search = [];
    const entitiesFiters: Array<IFilter | string> = [];
    let search: IFilter;

    for (const [index, entity] of entities.entries()) { // all entityes config
      search = {} as IFilter;
      search.id = 0;
      search.type = 'system';
      search.rsqlPF = filters.entity.rsql;
      search.rsqlSF = entity.key;
      search.operator = '==';

      search.labelDataMultilingual = {} as IMultilingual;
      search.labelDataMultilingual.it = filters.entity.labelMultilingual.it + COND_SEARCH_MULTILINGUAL[search.operator].it + entity.labelMultilingual.it;
      search.labelDataMultilingual.en = filters.entity.labelMultilingual.en + COND_SEARCH_MULTILINGUAL[search.operator].en + entity.labelMultilingual.en;
      entitiesFiters.push(cloneDeep(search));

      // add logic operator
      if (index < entities.length - 1) {
        entitiesFiters.push('OR');
      }
    }

    filtersParameters.search = filtersParameters.search.concat([entitiesFiters], 'AND');

    // add item default filter
    this.generateDefaultFilterItem(filtersParameters);

    // set filter in store
    this._zStoreSrv.setEntitysState(entityName, filtersParameters);
  }

  /**
   * Set default item filter (filter : by items-'all items')
   * @param {IEntitysFilters} filters
   */
  generateDefaultFilterItem(filters: IEntitysFilters): void {
    const idFilter = this.generateIdFilter(!!filters ? cloneDeep(filters.search) : undefined);

    // get filters configuration
    const filtersDefault = this._zStoreSrv.getClientConfig('research');
    let search: IFilter;
    // all item filter
    const regex = /(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g;
    const valueDefaultSelected = filtersDefault.item.filterDataList.filter(elem => elem.filterDataCatalog.selected === '1')[0];
    const found = valueDefaultSelected.filterDataCatalog.rsql.match(regex)[0];

    search = {} as IFilter;
    search.id = idFilter;
    search.type = 'system';
    search.rsqlPF = 'item';
    search.rsqlSF = valueDefaultSelected.filterDataCatalog.rsql.split(found)[1];
    search.operator = found;

    search.labelDataMultilingual = {} as IMultilingual;
    search.labelDataMultilingual.it = filtersDefault.item.labelMultilingual.it
      + COND_SEARCH_MULTILINGUAL[search.operator].it
      + filtersDefault.item.filterDataList[0].filterDataCatalog.labelDataMultilingual.it;
    search.labelDataMultilingual.en = filtersDefault.item.labelMultilingual.en
      + COND_SEARCH_MULTILINGUAL[search.operator].en
      + filtersDefault.item.filterDataList[0].filterDataCatalog.labelDataMultilingual.en;

    filters.search = filters.search.concat([search]);
  }

  /**
   * Set default filter for Note by entity name
   * @param {string} entityName
   */
  generateDefaultNotesFilter(entityName: string): void {
    // set filter in the store
    const filtersParameters = cloneDeep(DEFAULT_NOTES_FILTERS);
    // set filter in store
    this._zStoreSrv.setEntitysState(entityName, filtersParameters);
  }

  /**
   * Delete filter with type === generalEnity
   * @param {IFilter[]} filters - filters to analize
   * @returns {IFilter[]} filters without general
   */
  delGeneralFilteredValue(filters: IFilter | IFilter[]): IFilter | IFilter[] {
    if (Array.isArray(filters)) {
      for (let i = 0; i < filters.length; i++) {
        if (!filters[i]) {
          continue;
        }
        if (Array.isArray(filters[i])) {
          filters[i] = this.delGeneralFilteredValue(filters[i]) as any;
          // @ts-ignore
          if (filters[i].length === 0) {
            // @ts-ignore
            filters.splice(i, 1);
            i--;
          }
        }
        else if (filters[i].type === GENERAL_ENTITY_FILTER) {
          filters.splice(i - 1, 2);
          i = i - 2;
        }
      }
    }
    return filters;
  }

  /**
   * Search filter with rsqlPF === generalEntity
   * @param {IFilter | IFilter[]} filters - filters to analize
   * @returns {string} outcome of the research
   */
  getGeneralFilteredValue(filters: IFilter | IFilter[]): string {
    if (!filters) {
      return null;
    }

    if (Array.isArray(filters)) {
      for (const filter of filters) {
        const outcome = this.getGeneralFilteredValue(filter);
        if (!!outcome) {
          return outcome;
        }
      }
    } else {
      if (filters.type === GENERAL_ENTITY_FILTER) {
        return filters.rsqlSF as string;
      }
    }

    return null;
  }

  /**
   * Add external entity in selectedApp.entityList
   * @param {IEntity} entity
   */
  addExternalEntity(entity: IEntity): void {
    if (!!entity?.key) {
      this._zStoreSrv.updateCurrentAppEntitiesList(entity.key, 'add', entity);
    }
  }
}
