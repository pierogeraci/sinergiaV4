import {Component, OnDestroy, OnInit, Optional, ViewChild} from '@angular/core';
import {CdkOverlayOrigin} from '@angular/cdk/overlay';
import {MatDialog, MatDialogRef} from '@angular/material/dialog';

// components
import {SinergiaWidgetAdvancedSearchComponent} from '../../../../components/sinergia-widget-advanced-search/sinergia-widget-advanced-search.component';

// const
import {
  COND_SEARCH_MULTILINGUAL,
  MIN_INPUT_SEARCH_LENGTH,
  NAME_ENTITY_SEARCH_RESULT, SEARCH_ACTION,
  SINERGIA_FILTER_GENERAL_ASSET_TYPE,
  SINERGIA_FILTER_GENERAL_TAG_TYPE
} from '../../../../config/config';
import {DEFAULT_ENTITYS_FILTERS} from '../../../../../../config/config';

// models
import {IFilter, IMultilingual} from '../../../../../../models';

// service
import {SinergiaStoreService} from '../../../../../../services/sinergia-store.service';
import {SinergiaClientService} from '../../../../services';
import {SinergiaService} from '../../../../../../services/sinergia.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaOverlayService} from '../../../../../sinergia-common/services/sinergia-overlay.service';
import {SinergiaCommonService} from '../../../../../sinergia-common/services/sinergia-common.service';

// ext lib
import {cloneDeep, flattenDeep} from 'lodash';

@Component({
  selector: 'sinergia-search-input',
  templateUrl: './sinergia-search-input.component.html',
  styleUrls: ['./sinergia-search-input.component.scss']
})
export class SinergiaSearchInputComponent implements OnInit, OnDestroy {
  // Overlay
  @ViewChild(CdkOverlayOrigin, {static: false}) private _overlayOrigin: CdkOverlayOrigin;
  // variable for input search
  searchedValue: string;
  // min length of searchedValue for search by mat-icon search
  minInputSearch = MIN_INPUT_SEARCH_LENGTH;
  // language
  language: string;

  /**
   * search input mobile
   * @constructor
   * @param {MatDialogRef} matDialogRef
   * @param {MatDialog} matDialog
   * @param {SinergiaStoreService} _zStoreSrv - Manage sinergia store
   * @param {SinergiaClientService} _zClientSrv
   * @param {SinergiaService} _sinergiaSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaOverlayService} _zOverlaySrv
   * @param {SinergiaCommonService} _zCommonSrv
   */
  constructor(@Optional() public matDialogRef: MatDialogRef<SinergiaSearchInputComponent>,
              private matDialog: MatDialog,
              private _zStoreSrv: SinergiaStoreService,
              private _zClientSrv: SinergiaClientService,
              private _sinergiaSrv: SinergiaService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zOverlaySrv: SinergiaOverlayService,
              private _zCommonSrv: SinergiaCommonService) {
    // init variables
    this.searchedValue = '' ;
    this.language = this._zLocaleSrv.getCurrentLanguage();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void { }

  ngOnDestroy(): void { }
  // Lifecycle hooks - Angular  (fine)

  /**
   * View Search Input on small screen
   */
  viewAdvancedSearch(): void {
    const overlayAdvancedSearchRef = this._zOverlaySrv.open(this._overlayOrigin, SinergiaWidgetAdvancedSearchComponent, {panelClass: ['shadow', 'zs-bg-white']}, this.searchedValue);

    overlayAdvancedSearchRef.afterClosed()
      .subscribe(response => {
        if (response === SEARCH_ACTION) {
          this.searchedValue = '';

          if (!!this.matDialogRef) {
            this.closeInputFilter();
          }
        }
      })
  }

  /**
   * Clear input search
   */
  clearInputSearch(): void {
    this.searchedValue = '';
  }

  /**
   * Hidden icon for clear input search
   * @return boolean
   */
  clearIconHidden(): boolean {
    return !this.searchedValue || this.searchedValue === '';
  }

  /**
   * Close filter dialog
   */
  closeInputFilter(): void {
    // the component can also be rendered outside a dialog (e.g. header search bar):
    // in that case there is no dialog ref to close
    if (this.matDialogRef) {
      this.matDialogRef.close();
    }
  }

  /**
   * Execute input search
   */
  searchPaged(): void {
    // Keep the applied search before buffering the current page state. The
    // navigation buffer intentionally strips some filters, while an active
    // search must remain intact for the next header search.
    const currentEntityName = this._zStoreSrv.getCurrentStateProperty('entityName') as string;
    const currentEntityFilters = currentEntityName === NAME_ENTITY_SEARCH_RESULT
      ? this._zStoreSrv.getEntitysState(currentEntityName)
      : undefined;
    const currentAdvancedSettings = currentEntityName === NAME_ENTITY_SEARCH_RESULT
      ? this._zStoreSrv.getAdvancedSearchSettings(currentEntityName)
      : undefined;
    const reusableFilters = currentEntityFilters?.search?.length
      ? cloneDeep(currentEntityFilters)
      : undefined;

    // store current
    this._zStoreSrv.bufferCurrentState();

    // const entities = this._zStoreSrv.getClientConfig('entities');
    const entities = this._zStoreSrv.getClientInitConfig('searchableEntities');
    const widgets = this._zStoreSrv.getClientConfig('widgets');
    const filters = this._zStoreSrv.getClientConfig('research');

    // set entityName and path for navigate
    const entityName = NAME_ENTITY_SEARCH_RESULT;
    const path = widgets[entityName].path;

    // get updated id for myItems filters
    const filtersEntitySelected = this._zStoreSrv.getEntitysState(entityName);
    let idFilter = this._zClientSrv.generateIdFilter(
      reusableFilters
        ? cloneDeep(reusableFilters.search)
        : (!!filtersEntitySelected ? cloneDeep(filtersEntitySelected.search) : undefined)
    );

    // biuld filter for search
    const filtersParameters = cloneDeep(DEFAULT_ENTITYS_FILTERS);
    filtersParameters.search = [];
    let search: IFilter;

    const regex = /(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g;
    if (reusableFilters) {
      Object.assign(filtersParameters, reusableFilters);
      filtersParameters.search = cloneDeep(reusableFilters.search);
      this.replaceGeneralSearch(filtersParameters.search, idFilter);
    } else {
    for (const field of Object.keys(filters)) {
      search = {} as IFilter;
      // set filter for entity
      if (field === 'entity') {
        const entitiesFiters: Array<IFilter | string> = [];
        for (const [index, entity] of entities.entries()) {
          if (!!entity.path) {
            search.id = idFilter;
            search.type =  'system';
            search.rsqlPF = filters.entity.rsql;
            search.rsqlSF = entity.key;
            search.operator = '==';

            search.labelDataMultilingual = this.setLabelMultilingualFilter(
              search.operator + search.rsqlSF,
              filters.entity.labelMultilingual,
              entity.labelMultilingual);
            entitiesFiters.push(cloneDeep(search));

            // add logic operator
            if (index < entities.length - 1) {
              entitiesFiters.push('OR');
            }
          }
        }

        if (filtersParameters.search.length > 0) {
          filtersParameters.search = filtersParameters.search.concat(['AND', [entitiesFiters]]);
        }
        else {
          filtersParameters.search = filtersParameters.search.concat([entitiesFiters]);
        }
      }
      else if (filters[field].type === 'combobox') { // for others filter set default value

        const valueDefault =
          filters[field].filterDataList.filter(elem => elem.filterDataCatalog.selected === '1')[0];
        if(!!valueDefault) {
            const found = valueDefault.filterDataCatalog.rsql.match(regex)[0];
            // set filters for others combobox element
            search.id = ++idFilter;
            search.type =  'system';
            search.rsqlPF = filters[field].rsql;
            search.rsqlSF = valueDefault.filterDataCatalog.rsql.split(found)[1];
            search.operator = found;
            search.labelDataMultilingual = this.setLabelMultilingualFilter(
              search.operator + search.rsqlSF as string,
              filters[field].labelMultilingual,
              valueDefault.filterDataCatalog.labelDataMultilingual);

            if (filtersParameters.search.length > 0) {
              filtersParameters.search = filtersParameters.search.concat(['AND', search]);
            }
            else {
              filtersParameters.search = filtersParameters.search.concat(search);
            }
        }
      }
    }

    let generalSearch = [];
    // set filter for input search
    search = {} as IFilter;
    search.id = ++idFilter;
    search.type = 'general';
    search.rsqlPF = 'general';
    search.rsqlSF = this.searchedValue;
    search.operator = '==';
    search.labelDataMultilingual = {} as IMultilingual;
    search.labelDataMultilingual.it = this.searchedValue;
    search.labelDataMultilingual.en = this.searchedValue;

    generalSearch.push(search);

    const checkboxFilters = flattenDeep(
      // @ts-ignore
      Object.values(filters).filter(elem => elem.type === 'checkbox')
        .map(elem => {
          // @ts-ignore
          return elem.filterDataList
            .filter(voice => (voice.filterDataCatalog.rsql.includes(SINERGIA_FILTER_GENERAL_TAG_TYPE) ||
                voice.filterDataCatalog.rsql.includes(SINERGIA_FILTER_GENERAL_ASSET_TYPE)) &&
              voice.filterDataCatalog.selected === '1');
        })
    );

    for (const generalDefaultFilter of checkboxFilters) {
      // filters only filter with 'general...' into rsql
      const found = generalDefaultFilter.filterDataCatalog.rsql.match(regex);
      search = {} as IFilter;
      search.id = idFilter;
      search.type = 'general';
      search.rsqlPF = generalDefaultFilter.filterDataCatalog.rsql.split(found)[0];
      search.rsqlSF = this.searchedValue;
      search.operator = found[0];
      generalSearch = generalSearch.concat(['OR', search]);
    }

    if (filtersParameters.search.length > 0) {
      filtersParameters.search = filtersParameters.search.concat(['AND', generalSearch]);
    }
    else {
      filtersParameters.search = filtersParameters.search.concat(generalSearch);
    }
    }

    // reset searchedValue
    this.searchedValue = '';

    // set entity id
    this._zStoreSrv.setCurrentStateProperty('searchPageResults', null);
    this._zStoreSrv.setCurrentStateProperty('entityName', entityName);
    // set entity's filters
    this._zStoreSrv.setEntitysState(entityName, filtersParameters);
    if (currentAdvancedSettings) {
      this._zStoreSrv.setAdvancedSearchSettings(entityName, currentAdvancedSettings);
    } else {
      this._zStoreSrv.clearAdvancedSearchSettings(entityName);
    }
    // navigate to entity
    this._sinergiaSrv.executeNavigate(path);

    this.closeInputFilter();
  }

  /**
   * Replace only general text terms in a saved advanced-search expression.
   * The existing nested groups and their connectors are deliberately retained.
   */
  private replaceGeneralSearch(searchFilters: any[], idFilter: number): void {
    const generalFilters = flattenDeep(searchFilters)
      .filter((filter: any) => !!filter && typeof filter === 'object' && filter.type === 'general') as IFilter[];

    if (generalFilters.length > 0) {
      for (const filter of generalFilters) {
        filter.rsqlSF = this.searchedValue;
        filter.labelDataMultilingual = {
          it: this.searchedValue,
          en: this.searchedValue
        };
      }
      return;
    }

    const generalFilter: IFilter = {
      id: idFilter,
      type: 'general',
      rsqlPF: 'general',
      rsqlSF: this.searchedValue,
      operator: '==',
      labelDataMultilingual: {
        it: this.searchedValue,
        en: this.searchedValue
      }
    };
    if (searchFilters.length > 0) {
      searchFilters.push('AND', [generalFilter]);
    } else {
      searchFilters.push(generalFilter);
    }
  }

  /**
   * Method for set label multilingual of filters applied
   * @param {string} rsqlSF
   * @param {IMultilingual} mlFilter
   * @param {IMultilingual} labelMultilingual
   * @return {IMultilingual}
   */
  setLabelMultilingualFilter(rsqlSF: string, mlFilter: IMultilingual, labelMultilingual: IMultilingual): IMultilingual {
    const label = {} as IMultilingual;
    const regex = /(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g;
    const found = rsqlSF.match(regex)[0];

    label.it = mlFilter.it + COND_SEARCH_MULTILINGUAL[found][this.language] + labelMultilingual.it;
    label.en = mlFilter.en + COND_SEARCH_MULTILINGUAL[found][this.language] + labelMultilingual.en;
    return label;
  }
}
