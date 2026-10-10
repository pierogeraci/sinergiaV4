import {Component, EventEmitter, Input, OnChanges, OnDestroy, OnInit, Output, SimpleChanges} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';
import {DatePipe} from '@angular/common';
import {MatSelectChange} from "@angular/material/select";

// services
import {SinergiaWidgetEntityHttpService} from '../../services/sinergia-widget-entity-http.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../../../services/sinergia-store.service';
import {SinergiaClientService} from '../../../../services';
import {SinergiaUtilitiesService} from '../../../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaCommonService} from '../../../../../sinergia-common/services/sinergia-common.service';
import {SinergiaCommonHttpService} from '../../../../../sinergia-common/services/sinergia-common-http.service';
import {SinergiaFormValidationService} from '../../../../../sinergia-common/services/sinergia-form-validation.service';

// models
import {
  IFilter,
  IFormControlNames,
  IMultilingual,
  IResearchConfig,
  ISubscriptionCollection,
  FilterTypes,
  IEntityComponentCollection,
  IEntitysFilters,
  IEntityData
} from '../../../../../../models';
import {LOCALE_DATE_FORMATS} from '../../../../../../config/config';
import {BOOLEAN_FILTER_COMBOBOX, COND_SEARCH_MULTILINGUAL, CUSTOM_FILTER_OPTIONS_LISTS, NAME_ENTITY_SEARCH_RESULT, NEW_CUSTOM_FILTER_FIELDS,
  ONLY_VIEW_DATE, SINERGIA_ENTITIES_FILTERS_PERMANENT} from '../../../../config/config';
import {
  FAIL_ERROR_ADD_NEW_CUSTOM_FILTER,
  NOTICE_FILTERS_REMOVED_ON_FOLDER_CHANGE,
  SUCCESS_DELETE_FILTERS
} from '../../../../../sinergia-common/config/config';
import {ILookupTargetType} from '../../services/lookup-search-filters.util';
import {IFolderContentType} from '../sinergia-folder-tree/sinergia-folder-tree.component';

// ext libs
import {keyBy, cloneDeep, flattenDeep} from 'lodash';
import {filter} from 'rxjs/operators';

@Component({
  selector: 'sinergia-filters',
  templateUrl: './sinergia-filters.component.html',
  styleUrls: ['./sinergia-filters.component.scss']
})
export class SinergiaFiltersComponent implements OnInit, OnDestroy, OnChanges {
  @Output() closeFilterSidenav: EventEmitter<any> = new EventEmitter();
  // Entity types actually present among the selected folder's direct children (folder-tree list
  // only). Used to propose the right filterable columns when the folder entity itself has none.
  // Always null/undefined outside the folder-tree list, so the normal entity/searchResults
  // filter behavior is completely unaffected.
  @Input() folderContentTypes: IFolderContentType[] = null;
  // Linkable types of the lookup property being searched (lookup advanced search only). Always
  // null elsewhere, so general and folder filters never see it. An empty array means "lookup,
  // targets not loaded yet": only the widget fields are proposed until they arrive.
  @Input() lookupTargets: ILookupTargetType[] = null;
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // entity name
  entityName: string;
  // entity config
  entityConfig: IEntityData;
  // entity fields consfig
  entityFieldsConfig: IEntityComponentCollection;
  // From filter entity
  entityFilterForm: UntypedFormGroup;
  // Form new custom filter
  newCustomFilterForm: UntypedFormGroup;
  // fields of new custom filter form
  newCustomFilterFields: any;
  properties: IEntityComponentCollection;
  // options list for custom filters fields form
  customFilterOptionsList: any;
  // filters list
  filters: IResearchConfig;
  // current language
  language: string;
  // array of field form
  fields: string[];
  // list of the custom filters
  customFiltersList: any[];
  // show/hide form new filter
  hideNewFilterForm: boolean;
  // view icon or button for delete filter
  cancelButtonFilter: any[];
  // indicate if page is entity or all related
  isEntityFilter: boolean;
  // filter applied
  entitysFiltersApplied: IEntitysFilters;
  // value for boolean filter
  valueCombo = BOOLEAN_FILTER_COMBOBOX;
  // filter id for edit mode
  editModeFilterId: any;
  // combobox field list
  optionList: any;
  // boolean combobox list
  booleanList: any;

  /**
   * Filter component - visualizza i filtri, al click cerca effettua update in store dei filtri
   * @constructor
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaUtilitiesService} _zViewSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaClientService} _zClientSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaWidgetEntityHttpService} _zwEntityHttpSrv
   * @param {SinergiaClientService} _zClientSrv
   * @param {DatePipe} _datePipe
   * @param {SinergiaCommonService} _zCommonSvr
   * @param {SinergiaCommonHttpService} _zCommonHttpSvr
   */
  constructor(private _zStoreSrv: SinergiaStoreService,
              private _zViewSrv: SinergiaUtilitiesService,
              private _zFormValidationSrv: SinergiaFormValidationService,
              private _zClientSrv: SinergiaClientService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zwEntityHttpSrv: SinergiaWidgetEntityHttpService,
              private _datePipe: DatePipe,
              private _zCommonSvr: SinergiaCommonService,
              private _zCommonHttpSvr: SinergiaCommonHttpService) {

    // init variables
    this.optionList = {};
    this.booleanList = {};
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.filters = {} as IResearchConfig;
    this.fields = [];
    this.customFiltersList = [];
    this.customFilterOptionsList = {};
    this.cancelButtonFilter = [];
    this.entitysFiltersApplied = {} as IEntitysFilters;
    this.newCustomFilterFields = cloneDeep(NEW_CUSTOM_FILTER_FIELDS);
    this.properties = keyBy(this.newCustomFilterFields, 'name');
    this.hideNewFilterForm = true;
    this.isEntityFilter = true;
    this.editModeFilterId = null;
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // get current language
    this.language = this._zLocaleSrv.getCurrentLanguage();
    // reset button delete
    this.cancelButtonFilter = [];

    // get current idEntity from store current
    // lookup - nameProp_itemNameEntity, multiplicity === 1 -> nameProp_entityName
    // lookup - nameProp_itemNameEntity, multiplicity > 1 -> nameProp_searchResult
    // Related - entityName_entityNameItem    ( entityName della property dell'item, entityNameItem - entityName del item visualizzato in itemDetails)
    this.entityName = this._zStoreSrv.getCurrentStateProperty('entityName') as string;

    this.subscriptionCollection.getPropertySubject =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'entitysState', this.entityName])
        .pipe(filter(value => !!value))
        .subscribe((entitysFilters: IEntitysFilters) => {
            // filters
            this.entitysFiltersApplied = entitysFilters;

            this.customFiltersList =
            flattenDeep(entitysFilters.search)
              .filter(elem => elem.type === 'custom');

            if (!!this.entityConfig) {
              return;
            }

            // get config
            this.getConfiguration();

          // get option list
          this.getFieldList();
          this.getBooleanValueList();
          });
  }

  ngOnDestroy(): void {
     for (const key of Object.keys(this.subscriptionCollection)) {
        this.subscriptionCollection[key].unsubscribe();
      }
  }

  ngOnChanges(changes: SimpleChanges): void {
    // Folder-tree list only: folderContentTypes arrives asynchronously from the parent (after
    // its own HTTP call), possibly after this component already built its filter config from
    // the (typically empty) folder entity fields. Rebuild only when in folder mode: elsewhere
    // this input is always null, so this branch never runs for the normal/searchResults filters.
    if (changes.folderContentTypes && !changes.folderContentTypes.firstChange
        && this.entityConfig?.sinergiaFolder === true) {
      this._refreshFolderFilterableFields();
      this._invalidateFiltersOutOfFolderScope();
    }
    // Lookup panel only: the linkable types arrive asynchronously and can change (definition
    // edited, property changed) while the panel is open.
    if (changes.lookupTargets && !changes.lookupTargets.firstChange && this.lookupTargets !== null
        && this.entityConfig) {
      this._refreshLookupFilterableFields();
      this._invalidateFiltersOutOfFolderScope();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Get configuration entity filter
   */
  getConfiguration(): void {
    const entityNameParts = this.entityName.split('_');
    let entityName = null;

    if (entityNameParts.length === 1) { // is SearchResult or Entity
      if (this.entityName === NAME_ENTITY_SEARCH_RESULT) {          // is SearchResult
        // set system fitlers only for entity
        // for rsql: entity='modulistica',entity='modEntrata'
        this.filters['entity'] = this._zStoreSrv.getClientConfig('research')['entity'];

        // get config from WidgetsConfig
        this.entityConfig = this._zStoreSrv.getWidgetConfig(this.entityName);
      }
      else { // is Entity
        this.entityConfig = this._zStoreSrv.getEntityConfig(this.entityName);
      }
      entityName = this.entityName;
    }
    else { // is Lookup or Related
      this.isEntityFilter = false;

      // get config
      this.entityConfig = this.entityName.endsWith('_' + NAME_ENTITY_SEARCH_RESULT) ?
        null : this._zStoreSrv.getEntityConfig(entityNameParts[0]);

      if (!this.entityConfig) { // is lookup
        if (this.entityName.endsWith('_' + NAME_ENTITY_SEARCH_RESULT)) { // also properties containing underscores
          this.entityConfig = this._zStoreSrv.getWidgetConfig(NAME_ENTITY_SEARCH_RESULT);
          entityName = NAME_ENTITY_SEARCH_RESULT;
        }
        else { // is entity
          // entityName saved in the EntityState 'entity' filter
          entityName =
            flattenDeep(this.entitysFiltersApplied.search)
              .filter(elem => elem.rsqlPF === 'entity')
              .map(elem => elem.rsqlSF)[0];

          this.entityConfig = this._zStoreSrv.getEntityConfig(entityName);
        }
      }
      else { // is related
        // this.entityConfig = this._zStoreSrv.getEntityConfig(entityNameParts[0]);
        entityName = entityNameParts[0];
      }
    }

    // get filters to view( item filters) from configuration
    for (const filterPermanent of SINERGIA_ENTITIES_FILTERS_PERMANENT) {
      this.filters[filterPermanent] = this._zStoreSrv.getClientConfig('research')[filterPermanent];
      // add filter in fields list
      this.fields.push(filterPermanent);
    }

    if (!this.subscriptionCollection.entityConfig) {
      this.subscriptionCollection.entityConfig =
        this._zStoreSrv.getPropertySubject$(['clientConfig', 'entities', entityName])
          .pipe(
            filter(response => !!response)
          )
          .subscribe((entityConfig: IEntityData) => {

            this.entityConfig = entityConfig;

            this.setEntityFilterConfig();

            // set selected value for permanent filters
            this.setSelectedValuePermanentFilter();

            // subscribe and complete custom filter form
            this.entityPropValueChanges();
            this.operartorValueChange();
          });
    }

    if (!this.subscriptionCollection.widgetConfig) {
      this.subscriptionCollection.widgetConfig =
        this._zStoreSrv.getPropertySubject$(['clientConfig', 'widgets', entityName])
          .pipe(
            filter(response => !!response)
          )
          .subscribe((entityConfig: IEntityData) => {

            this.entityConfig = entityConfig;

            this.setEntityFilterConfig();

            // set selected value for permanent filters
            this.setSelectedValuePermanentFilter();

            // subscribe and complete custom filter form
            this.entityPropValueChanges();
            this.operartorValueChange();
          });
    }
  }

  /**
   * set selected value for permanent filters
   */
  setSelectedValuePermanentFilter(): void {
    if (!!this.entityConfig) {
      for (const field of this.fields) {
        // value of filter into store
        const filterValue = flattenDeep(this.entitysFiltersApplied.search)
          .filter(elem => elem.rsqlPF === field)[0];
        // value to insert into form
        const value = this.filters[field].filterDataList
          .filter(elem => elem.filterDataCatalog.rsql === (filterValue.operator + filterValue.rsqlSF))[0];
        this.entityFilterForm.get(field).setValue(value);
      }
    }
  }

  /**
   * Metod for search item list
   * @param {MatSelectChange} event
   * @param {string} fieldChange
   */
  getEntitySearchPaged(event: MatSelectChange, fieldChange: string): void {
    if (!event.value || event.value === '') {
      return;
    }

    const filtersParameters = this._zStoreSrv.getEntitysState(this.entityName);
    // get updated id for myItems filters
    let idFilter = this._zClientSrv.generateIdFilter(!!filtersParameters ? cloneDeep(filtersParameters.search) : undefined);
    const storedFilters: IFilter[] = flattenDeep(filtersParameters.search);

    // create filters
    const entityFilters: any[] = [];
    // for (const field of Object.keys(this.filters)) {
    const entityFilter = {} as IFilter;
    const tmp = storedFilters.filter(elem => elem.rsqlPF === fieldChange)[0];

    const regex = /(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g;
    const found = event.value.filterDataCatalog.rsql.match(regex)[0];

    if (fieldChange === 'entity') {
      if (!!tmp) {
        tmp.rsqlSF = event.value.filterDataCatalog.rsql.split(found)[1];
        tmp.operator = found;
        tmp.labelDataMultilingual =
          this.setLabelMultilingualFilter(
            tmp.operator,
            this.filters[fieldChange].labelMultilingual,
            event.value.filterDataCatalog.labelDataMultilingual
          );
      } else {
        entityFilter.id = idFilter++;
        entityFilter.type = 'system';
        entityFilter.rsqlPF = fieldChange;
        entityFilter.rsqlSF = event.value.filterDataCatalog.rsql.split(found)[1];
        entityFilter.operator = found;
        entityFilter.labelDataMultilingual =
          this.setLabelMultilingualFilter(
            entityFilter.operator,
            this.filters[fieldChange].labelMultilingual,
            event.value.filterDataCatalog.labelDataMultilingual
          );
        entityFilters.push([entityFilter]);
      }
    } else {
      if (!!tmp) {
        tmp.rsqlSF = event.value.filterDataCatalog.rsql.split(found)[1];
        tmp.operator = found;
        tmp.labelDataMultilingual =
          this.setLabelMultilingualFilter(
            tmp.operator,
            this.filters[fieldChange].labelMultilingual,
            event.value.filterDataCatalog.labelDataMultilingual
          );
      } else {
        entityFilter.id = idFilter++;
        entityFilter.type = 'system';
        entityFilter.rsqlPF = fieldChange;
        entityFilter.rsqlSF = event.value.filterDataCatalog.rsql.split(found)[1];
        entityFilter.operator = found;
        entityFilter.labelDataMultilingual =
          this.setLabelMultilingualFilter(
            entityFilter.operator,
            this.filters[fieldChange].labelMultilingual,
            event.value.filterDataCatalog.labelDataMultilingual
          );
        entityFilters.push([entityFilter]);
      }
    }

    // add new filters to filtersParameters
    filtersParameters.search.push(...entityFilters);

    // set entity's filters
    this._zStoreSrv.setEntitysState(this.entityName, filtersParameters);
  }

  /**
   * Method for initialize filters forms
   * @param {FilterTypes} type
   */
  initializeForm(type: FilterTypes): void {
    switch (type) {
      case 'general':
        const formFields: IFormControlNames[] = [];
        for (const field of Object.keys(this.filters)) {
          formFields.push({
            type: this.filters[field].type,
            name: this.filters[field].filterName,
            permissions: {writable: true},
            entityComponentWidget: {type: this.filters[field].type},
          });
        }
        this.entityFilterForm = this._zViewSrv.initializeFormGroup(formFields);
        break;
      case 'custom':
        this.newCustomFilterForm = this._zViewSrv.initializeFormGroup(this.newCustomFilterFields);
        break;
    }
  }

  /**
   * Method for set label multilingual of filters applied
   * @param {string} operator
   * @param {IMultilingual} field
   * @param {IMultilingual} labelMultilingual
   * @return {IMultilingual}
   */
  setLabelMultilingualFilter(operator: string, field: IMultilingual, labelMultilingual: IMultilingual): IMultilingual {
    const label = {} as IMultilingual;
    const regex = /(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g;
    const found = operator.match(regex)[0];
    label.it = field.it + COND_SEARCH_MULTILINGUAL[found].it + labelMultilingual.it;
    label.en = field.en + COND_SEARCH_MULTILINGUAL[found].en + labelMultilingual.en;
    return label;
  }
  /////////////////////////////////////////////////////////

  // Custom Filters //////////////////////////////////////
  /**
   * Open form 'create new filter'
   */
  openNewCustomFilter(): void {
    this.hideNewFilterForm = false;
  }

  /**
   * Close custom filters from the list
   */
  closeNewCustomFilter(): void {
    // hide secondValue field
    // @ts-ignore
    this.properties.secondValue.validators = [];
    // reset form
    this.properties.firstValue.permissions.visible = false;
    this.properties.secondValue.permissions.visible = false;
    this.customFilterOptionsList.operator = CUSTOM_FILTER_OPTIONS_LISTS.operator.concat();

    // reset editModeFilterId
    this.editModeFilterId = null;

    this.newCustomFilterForm.reset();
    this.hideNewFilterForm = true;
  }

  /**
   * Remove custom filters from the list
   * @param {string} searchedValue
   */
  removeCustomFilter(searchedValue: number): void {
    const filtersEntity = this._zStoreSrv.getEntitysState(this.entityName);

    this.delFilter(searchedValue, filtersEntity.search);
    // reset button filter
    this.cancelButtonFilter[searchedValue] = false;

    // reset editModeFilterId
    this.editModeFilterId = null;

    // set filter in store
    this._zStoreSrv.setEntitysState(this.entityName, filtersEntity);
  }

  /**
   * Delete filter with type === generalEnity
   * @param {number} idFilter
   * @param {IFilter[]} filters - filters to analize
   * @returns {IFilter[]} filters without general
   */
  delFilter(idFilter: number, filters: Array<IFilter | IFilter[] | string>): Array<IFilter | IFilter[] | string> {
    for (let i = 0; i < filters.length; i++) {
      if (filters.length === 0) {
        break;
      } else if (i < 0) {
        i = 0;
      }

      if (Array.isArray(filters[i])) {
        // @ts-ignore
        filters[i] = this.delFilter(idFilter, filters[i]);

        // @ts-ignore
        if (filters[i].length === 0) {
          if ((i + 2) < filters.length) {
            filters.splice(i, 2);
          } else {
            filters.splice(--i, 2);
          }
          i--;
        }
      }
      else {
        if (typeof filters[i] !== 'string') {
          if ((filters[i] as IFilter).id === idFilter) {
            if (i + 1 === filters.length) {
              filters.splice(i - 1, 2);
            } else {
              filters.splice(i, 2);
            }
            i = i - 2;
          }
        }
      }
    }

    return filters;
  }

  /**
   * Remove all custom filters from the list
   */
  removeAllCustomFilters(): void {
    // buffer respective custom filters
    this._zStoreSrv.setEntitysStateBuffer(this.entityName);

    if (!!this.isEntityFilter) {
      // store default filter
      this._zClientSrv.generateDefaultEntitysFilter(this.entityName);
    }
    else {
      const filters: IEntitysFilters = this._zStoreSrv.getEntitysState(this.entityName);
      const flatFilters: IFilter[] = flattenDeep(filters.search);

      // verify filter type to remove
      const typesToRemove =
        flatFilters
          .filter(elem => elem.type !== 'base')
          .map(elem => elem.type);

      for (const type of typesToRemove) {
        // remove filters non base
        this._zCommonSvr.removeArrayElem(type, filters.search, 'type');
      }

      // add item default filter (all-item)
      this._zClientSrv.generateDefaultFilterItem(filters);

      // reset editModeFilterId
      this.editModeFilterId = null;

      this._zStoreSrv.setEntitysState(this.entityName, filters);
    }

    // view success snackbar
    const actions = [];
    actions.push({
      color: null,
      label: {
        it: 'sinergia-filters.custom.snack-bar.button.cancel',
        en: 'sinergia-filters.custom.snack-bar.button.cancel'
      },
      callback: this.restoreFilters.bind(this)
    });

    const snackBarNoticeRef = this._zViewSrv.viewSnackBar('done', SUCCESS_DELETE_FILTERS, actions);

    this.subscriptionCollection.noticeSubstription =
      snackBarNoticeRef
        .subscribe(afterDismissed => {
          this._zStoreSrv.setClientState('entitysStateBuffer', {});
        });
  }

  /**
   * Restore bufferezed filters (entitysState)
   */
  restoreFilters(): void {
    this._zStoreSrv.restoreEntitysState(this.entityName);
  }

  /**
   * Add new filter
   */
  saveNewCustomFilter(): void {
    // set form as valid
    this._zFormValidationSrv.setFormAsValid(this.newCustomFilterForm);

    // required fields
    const requiredFields =
      this.newCustomFilterFields
        .filter(elem => !!elem.entityComponentFormConfig.validator && elem.entityComponentFormConfig.validator.includes('required'))
        .map(elem => elem.name);

    // check validity of the specific fields
    for(let field in this.newCustomFilterForm){
      this._zFormValidationSrv.checkRequireValueValidity(field, this.newCustomFilterForm.get(field)?.value.name);
    }

    this._zFormValidationSrv.checkFormValidity(this.newCustomFilterForm, this.properties);

    // check form is valid
    if (!(this.newCustomFilterForm.valid || (!this.newCustomFilterForm.valid && !this.newCustomFilterForm.invalid))) {
      // error
      this._zViewSrv.viewSnackBar('error', FAIL_ERROR_ADD_NEW_CUSTOM_FILTER);
      return;
    }

    // get fitlers from the store
    const filters: IEntitysFilters = this._zStoreSrv.getEntitysState(this.entityName);
    let idFilter = !!this.editModeFilterId ? this.editModeFilterId : this._zClientSrv.generateIdFilter(!!filters ? cloneDeep(filters.search) : undefined);

    // get operator
    const operator = this.newCustomFilterForm.controls.operator.value.name;
    const customValuesFields = ['firstValue'];
    if (operator === '=gle=') {
      customValuesFields.push('secondValue');
    }

    // new filters
    let newFilters: IFilter | string | Array<IFilter | string> = [];

    for (const [index, cvField] of customValuesFields.entries()) {
      const newCustomFilter = {} as IFilter;
      newCustomFilter.id = idFilter;
      newCustomFilter.type = 'custom';
      newCustomFilter.rsqlPF = this.newCustomFilterForm.controls.entityProp.value.name;

      // x operator
      if (operator === '=gle=') {
        if (index === 0) {
          newCustomFilter.operator = '=ge=';
        } else {
          newCustomFilter.operator = '=le=';
        }
      } else {
        newCustomFilter.operator = operator;
      }

      // x sf & label
      // if field is date
      if (this.entityFieldsConfig[this.newCustomFilterForm.controls[requiredFields[0]].value.name].type === 'datetime') {
        newCustomFilter.rsqlSF = this._datePipe.transform(this.newCustomFilterForm.controls[cvField].value, LOCALE_DATE_FORMATS.uts);
        newCustomFilter.labelDataMultilingual = this.setLabelMultilingualFilter(
            newCustomFilter.operator,
            this.entityFieldsConfig[this.newCustomFilterForm.controls[requiredFields[0]].value.name].entityComponentTableConfig.labelMultilingual,
          {
            it: this._zFormValidationSrv.getFieldValue( this._datePipe.transform(this.newCustomFilterForm.controls[cvField].value, LOCALE_DATE_FORMATS['it-IT'])) as string,
            en: this._zFormValidationSrv.getFieldValue( this._datePipe.transform(this.newCustomFilterForm.controls[cvField].value, LOCALE_DATE_FORMATS['en-GB'])) as string
          }
        );
      }
      else {
        newCustomFilter.rsqlSF = this.newCustomFilterForm.controls[cvField].value;
        newCustomFilter.labelDataMultilingual = this.setLabelMultilingualFilter(
            newCustomFilter.operator,
            this.entityFieldsConfig[this.newCustomFilterForm.controls[requiredFields[0]].value.name].entityComponentTableConfig.labelMultilingual,
            {
              it: this._zFormValidationSrv.getFieldValue(this.newCustomFilterForm.controls[cvField].value) as string,
              en: this._zFormValidationSrv.getFieldValue(this.newCustomFilterForm.controls[cvField].value) as string
            }
        );
      }

      newFilters.push(newCustomFilter);
      // add logic operator
      if (index < customValuesFields.length - 1) {
        newFilters.push('AND');
      }
      // set idFilter when editModeFilterId is valorise -> get next available value for idFilter
      if (!!this.editModeFilterId) {
        idFilter = this._zClientSrv.generateIdFilter(!!filters ? cloneDeep(filters.search) : undefined);
      } else { // default set next id
        idFilter++;
      }
    }

    // biuld filter
    if (newFilters.length === 1) {
      newFilters = newFilters[0];
    }

    if (filters.search.length > 0) {
      if (!!this.editModeFilterId) {
        // update filters -> replace filter based on id
          this.updateFilters(filters.search, newFilters);
      } else {
        filters.search = filters.search.concat(['AND', newFilters]);
      }
    }
    else {
      if (!!this.editModeFilterId) {
        // update filters -> replace filter based on id
        this.updateFilters(filters.search, newFilters);
      } else {
        filters.search = filters.search.concat(newFilters);
      }
    }

    // reset editModeFilterId
    this.editModeFilterId = null;

    // set filters in the store (only in the store) local list will be get list from the store bt subscribers
    this._zStoreSrv.setEntitysState(this.entityName, filters);

    // hide secondValue field
    this.properties.firstValue.permissions.visible = false;
    this.properties.secondValue.permissions.visible = false;
    // @ts-ignore
    this.properties.secondValue.validators = [];
    // reset form
    this.newCustomFilterForm.reset();
  }

  /**
   * Checks if the new custom filter form field is valid
   * @param {string} field
   */
  isValid(field: string): boolean {
    if (!!this.newCustomFilterForm) {
      return this.newCustomFilterForm.get(field).valid ||
              (!this.newCustomFilterForm.get(field).valid && !this.newCustomFilterForm.get(field).invalid);
    }
    return true;
  }

  /**
   * For confirm delete custom filter
   * @param {number} id
   */
  confirmRemoveCustomFilter(id: number): void {
    this.cancelButtonFilter[id] = true;
  }

  // Custom Filters //////////////////////////////////////////////////////
  /**
   * Method for combobox compareWith
   * @param {any} listElem
   * @param {any} selectedElem
   */
  comboboxCompareWith(listElem: any, selectedElem: any): boolean {
    return listElem.filterDataCatalog.rsql === selectedElem?.filterDataCatalog?.rsql;
  }

  /**
   * Set configuration for entity's filter
   */
  setEntityFilterConfig(): void {
    this._buildFilterableFieldSet();

    // init form on base of the filter's keys
    this.initializeForm('general');
    // init form for new custom filters
    this.initializeForm('custom');
  }

  /**
   * Builds the list of fields the user can filter on ("Colonna" dropdown) and the lookup used to
   * resolve the type/widget of the selected one. Kept separate from {@link setEntityFilterConfig}
   * because it can be re-run on its own, without re-creating the forms.
   */
  private _buildFilterableFieldSet(): void {
    this.customFilterOptionsList.operator = CUSTOM_FILTER_OPTIONS_LISTS.operator.concat();

    let entityComponentList = cloneDeep(this.entityConfig.entityComponentList);

    // In global search mode, aggregate searchable fields from all known entities so
    // that entity-specific fields (e.g. "titolo") appear in the filter panel.
    if (this.entityName === NAME_ENTITY_SEARCH_RESULT && this.lookupTargets !== null) {
      // lookup panel: scope is the property's verified targets, not every known entity
      entityComponentList = this._mergeSearchableFieldsFromLookupTargets(entityComponentList);
    }
    else if (this.entityName === NAME_ENTITY_SEARCH_RESULT) {
      entityComponentList = this._mergeSearchableFieldsFromEntities(entityComponentList);
    }
    // Folder-tree list only: the folder entity itself (e.g. "Archivio") rarely has any
    // filterable field of its own, so the dropdown would otherwise be empty. Merge in the
    // searchable columns of the entity types actually found under the SELECTED folder, scoped
    // to that folder's real content (never its `contents` config, which can be stale/partial).
    // This branch never runs outside folder mode, so normal entity/searchResults filters are
    // completely unaffected.
    else if (this.entityConfig?.sinergiaFolder === true) {
      entityComponentList = this._mergeSearchableFieldsFromFolderContent(entityComponentList);
    }

    // view al properties with searchable === '1'
    // da quanto definito nella call con L.DiRome e E. strada il 16/03/2022 eliminata la condizione su visible === '1' (vedere email FIP: stima requisito modifica filtro)
    this.customFilterOptionsList.entityProp =
      entityComponentList
        .filter(elem =>
          elem.entityComponentTableConfig !== null &&
          elem.entityComponentTableConfig.entityTableColumn === '1' &&
          elem.searchable === '1'
        )
        .map(elem => {
          if (!!elem.entityComponentRelated) {
            // @ts-ignore
            elem.name = elem.entityComponentRelated.name + '_' + elem.name;
          }
          return elem;
        });

    this.entityFieldsConfig = keyBy(this.customFilterOptionsList.entityProp, 'name');
  }

  /**
   * Folder-tree list only. Rebuilds the filterable field set after a folder change WITHOUT
   * re-creating the forms: the valueChanges subscriptions that reveal the "Valore" field (and
   * restrict the operator list) are bound to the current FormGroup instance, are set up only
   * when the entity configuration is (re)published, and this component survives the navigation
   * between pages. Re-creating the form here would therefore leave the new-filter form
   * unresponsive for the rest of the session, on this page and on the other entity pages too.
   */
  private _refreshFolderFilterableFields(): void {
    const selectedField = this.newCustomFilterForm?.get('entityProp')?.value;

    this._buildFilterableFieldSet();

    if (!selectedField) {
      return;
    }

    const stillAvailable = this.entityFieldsConfig[selectedField.name];
    if (!stillAvailable) {
      // the column being used in the form does not exist in this folder: clear the half-written
      // filter instead of leaving a selection that resolves to nothing
      this.newCustomFilterForm.reset();
      this.properties.firstValue.permissions.visible = false;
      this.properties.secondValue.permissions.visible = false;
      return;
    }

    // the selection survives: restore the operator list restricted to its type, which
    // _buildFilterableFieldSet has just reset to the full one
    this.customFilterOptionsList.operator =
      CUSTOM_FILTER_OPTIONS_LISTS.operator
        .filter(operator => operator.types.includes(stillAvailable.type));
  }

  /**
   * Folder-tree list only. After a folder change rebuilds the filterable field set, drops any
   * currently applied CUSTOM filter whose field no longer belongs to that set: a filter valid
   * for one folder's content (e.g. "descrizione" of a Documento) must never silently keep
   * applying to a different folder whose items don't have that field, which would just return an
   * empty result with no explanation. The permanent/system filters are never touched.
   */
  private _invalidateFiltersOutOfFolderScope(): void {
    // A null scope means the content of the folder could not be resolved, an empty one that the
    // folder has no children: neither says that a field the user filtered on is illegitimate here,
    // so in both cases the applied filters are left alone.
    if (!this.folderContentTypes?.length && !this.lookupTargets?.length) {
      return;
    }

    const filters: IEntitysFilters = this._zStoreSrv.getEntitysState(this.entityName);
    if (!filters?.search) {
      return;
    }

    const flatFilters: IFilter[] = flattenDeep(filters.search);
    const obsoleteIds = flatFilters
      .filter(elem => typeof elem !== 'string' && elem.type === 'custom' && !this.entityFieldsConfig[elem.rsqlPF])
      .map(elem => elem.id);

    if (obsoleteIds.length === 0) {
      return;
    }

    // one filter at a time, by id: removing them by type would also delete the custom filters that
    // are still valid here, and would leave the AND/OR separators of the deleted ones behind
    for (const id of obsoleteIds) {
      this.delFilter(id, filters.search);
    }

    this._zStoreSrv.setEntitysState(this.entityName, filters);
    this._zViewSrv.viewSnackBar('done', NOTICE_FILTERS_REMOVED_ON_FOLDER_CHANGE, []);
  }

  /**
   * Folder-tree list only. Aggregates searchable table columns (entityTableColumn='1',
   * searchable='1') from the entity types actually present under the currently selected folder
   * ({@link folderContentTypes}, resolved server-side from the same scope used to build the
   * table rows) and merges them into baseList (the folder entity's own, typically empty, fields),
   * deduplicating by field name (first occurrence wins) exactly like
   * {@link _mergeSearchableFieldsFromEntities} does for global search.
   *
   * The field name is kept as-is, never namespaced by entity: the engine applies a filter's field
   * name literally (as {@code data.<field>}) to every entity collection in the folder's fan-out
   * scope, matching whichever of them happen to have that field. Renaming it here would make the
   * engine look for a field that exists nowhere, silently breaking the filter.
   */
  private _mergeSearchableFieldsFromFolderContent(baseList: any[]): any[] {
    if (!this.folderContentTypes?.length) {
      return baseList;
    }

    const seenNames = new Set<string>(baseList.map(c => c.name));
    const merged: any[] = [...baseList];

    for (const contentType of this.folderContentTypes) {
      // the configuration travels with the content type: it is resolved by the list component and
      // deliberately kept out of the shared entity store (see IFolderContentType)
      const config: IEntityData = contentType.entityConfig || this._zStoreSrv.getEntityConfig(contentType.entityName);
      if (!config?.entityComponentList) continue;

      for (const comp of config.entityComponentList) {
        if (
          comp.entityComponentTableConfig?.entityTableColumn === '1' &&
          comp.searchable === '1' &&
          !seenNames.has(comp.name)
        ) {
          seenNames.add(comp.name);
          merged.push(cloneDeep(comp));
        }
      }
    }

    return merged;
  }

  /**
   * Lookup panel only: merges the searchable columns of the verified linkable types into the
   * widget fields. A field name that appears with different types (among targets, or conflicting
   * with the widget field) is ambiguous for a single operator set, so the target's version is not
   * proposed; the widget field, when present, is kept as is.
   */
  private _mergeSearchableFieldsFromLookupTargets(baseList: any[]): any[] {
    const baseNames = new Set<string>(baseList.map(c => c.name));
    const baseTypes = new Map<string, string>(baseList.map(c => [c.name, c.type] as [string, string]));
    const candidates = new Map<string, any>();
    const conflicting = new Set<string>();

    for (const target of this.lookupTargets || []) {
      for (const comp of target.entityConfig?.entityComponentList || []) {
        if (comp.entityComponentTableConfig?.entityTableColumn !== '1' || comp.searchable !== '1') continue;
        if (baseNames.has(comp.name)) {
          continue;
        }
        const seen = candidates.get(comp.name);
        if (!seen) {
          candidates.set(comp.name, comp);
        }
        else if (seen.type !== comp.type) {
          conflicting.add(comp.name);
        }
      }
    }

    const merged: any[] = [...baseList];
    candidates.forEach((comp, name) => {
      if (!conflicting.has(name) && !baseTypes.has(name)) {
        merged.push(cloneDeep(comp));
      }
    });
    return merged;
  }

  /**
   * Lookup panel only: rebuilds the field list after the targets changed, clearing a half-written
   * filter whose column disappeared or changed type.
   */
  private _refreshLookupFilterableFields(): void {
    const selectedField = this.newCustomFilterForm?.get('entityProp')?.value;
    this._buildFilterableFieldSet();
    if (!selectedField) {
      return;
    }
    const current = this.entityFieldsConfig[selectedField.name];
    if (!current || current.type !== selectedField.type) {
      this.newCustomFilterForm.reset();
      this.properties.firstValue.permissions.visible = false;
      this.properties.secondValue.permissions.visible = false;
      return;
    }
    this.customFilterOptionsList.operator =
      CUSTOM_FILTER_OPTIONS_LISTS.operator.filter(operator => operator.types.includes(current.type));
  }

  /**
   * Aggregates searchable table columns (entityTableColumn='1', searchable='1') from
   * all entities known in the store and merges them into baseList, deduplicating by
   * field name (first occurrence wins). Used in global search mode so that
   * entity-specific fields (e.g. "titolo") appear as options in the filter panel.
   */
  private _mergeSearchableFieldsFromEntities(baseList: any[]): any[] {
    const seenNames = new Set<string>(baseList.map(c => c.name));
    const entityRefs: any[] = this._zStoreSrv.getClientInitConfig('entities') || [];

    for (const entityRef of entityRefs) {
      const config: IEntityData = this._zStoreSrv.getEntityConfig(entityRef.key);
      if (!config?.entityComponentList) continue;

      for (const comp of config.entityComponentList) {
        if (
          comp.entityComponentTableConfig?.entityTableColumn === '1' &&
          comp.searchable === '1' &&
          !seenNames.has(comp.name)
        ) {
          seenNames.add(comp.name);
          baseList.push(cloneDeep(comp));
        }
      }
    }

    return baseList;
  }

  /**
   * Event for close sidenav filters
   */
  closeSideNav(): void {
    this.closeFilterSidenav.emit(true);
  }

  /**
   * Open filter in update mode
   * @param {IFilter} filter
   */
  updateFilter(filter: IFilter): void {
    // set editModeFilterId with filter selected
    this.editModeFilterId = filter.id;
    // set flag for view form & initialize form
    this.hideNewFilterForm = false;
    this.newCustomFilterForm = this._zViewSrv.initializeFormGroup(this.newCustomFilterFields);

    if (!!this.subscriptionCollection.entityProp){
      this.subscriptionCollection.entityProp.unsubscribe();
    }
    // set subscription for entityProp valueChanges
    this.entityPropValueChanges();

    if (!!this.subscriptionCollection.operator) {
      this.subscriptionCollection.operator.unsubscribe();
    }
    // set subscription for operator valueChanges
    this.operartorValueChange();

    // set entityProp by filter
    this.newCustomFilterForm.get('entityProp').setValue(this.entityFieldsConfig[filter.rsqlPF]);

    // set visible field firstValue
    this.properties.firstValue.permissions.visible = true;

    // set unvisible field secondValue and remove validators
    // @ts-ignore
    this.properties.secondValue.validators = [];
    this.properties.secondValue.permissions.visible = false;

    // update operators list by selected field type
    const propType = this.entityFieldsConfig[filter.rsqlPF].type;
    this.customFilterOptionsList.operator =
      CUSTOM_FILTER_OPTIONS_LISTS.operator
        .filter(operator => operator.types.includes(propType));

    if (propType === 'datetime') {
      this.properties.firstValue.entityComponentWidget = this.entityFieldsConfig[filter.rsqlPF].entityComponentWidget;
      this.properties.secondValue.entityComponentWidget = this.entityFieldsConfig[filter.rsqlPF].entityComponentWidget;
      this.properties.firstValue.entityComponentWidget.datePattern = ONLY_VIEW_DATE;
      this.properties.secondValue.entityComponentWidget.datePattern = ONLY_VIEW_DATE;
    }
    else if (propType === 'boolean') { // use boolean for type checkbox and switch
      this.properties.firstValue.entityComponentWidget = {type: 'boolean'};
      this.properties.secondValue.entityComponentWidget = {type: 'boolean'};
    }
    else { // use texbox for all other types: lookup, autocomplete
      this.properties.firstValue.entityComponentWidget = {type: 'textbox'};
      this.properties.secondValue.entityComponentWidget = {type: 'textbox'};
    }
    // set operator by filter
    this.newCustomFilterForm.get('operator').setValue(this.customFilterOptionsList.operator.filter(el => el.name === filter.operator)[0]);
    // set firstValue by filter
    this.newCustomFilterForm.get('firstValue').setValue(filter.rsqlSF);
    this.getFieldList();
  }

  /**
   * Replace filter based on id
   * @param {any[]} filters
   * @param {Array<IFilter | string> | IFilter | string} newFilters
   * @return any[]
   */
  updateFilters(filters: any[], newFilters: Array<IFilter | string> | IFilter | string): any[] {
    for (let i = 0; i < filters.length; i++) {
      if (Array.isArray(filters[i])) {
        filters[i] = this.updateFilters(filters[i], newFilters);
      } else {
        if (!!filters[i].id && filters[i].id === this.editModeFilterId) {
          filters[i] = newFilters;
        }
      }
    }
    return filters;
  }

  /**
   * Method to populate filed list combobox
   */
  getFieldList(): void {
    for (let elem in this.customFilterOptionsList) {
      this.optionList[elem] = [];

      // get filterDataList of all fields
      let array = this.customFilterOptionsList[elem];
      for (let item in array) {
      //   // populate list
        this.optionList[elem].push({value: array[item].entityComponentTableConfig.labelMultilingual, key: array[item]})
      }
    }
  }

  /**
   * Method to populate boolean combobox list
   */
  getBooleanValueList(): void {
    this.booleanList = cloneDeep(this.valueCombo);
    this.booleanList.map(elem => {
      elem.value = elem.labelMultilingual;
      delete elem.labelMultilingual;
    });
  }

  /**
   * Method to complete filter on entityProp field
   */
  entityPropValueChanges(): void {
    // set subscription for entityProp valueChanges
    this.subscriptionCollection.entityProp =
    this.newCustomFilterForm?.get('entityProp')?.valueChanges
      .subscribe({
        next: (res) => {
          if (!res) { // null selected
            this.properties.firstValue.permissions.visible = false;
            this.properties.secondValue.permissions.visible = false;
            this.customFilterOptionsList.operator = CUSTOM_FILTER_OPTIONS_LISTS.operator.concat();
          }
          else {
            this.properties.firstValue.permissions.visible = true;

            // update operators list by selected field type
            const propType = this.entityFieldsConfig[res.name].type;
            this.customFilterOptionsList.operator =
              CUSTOM_FILTER_OPTIONS_LISTS.operator
                .filter(operator => operator.types.includes(propType));
            this.getFieldList();


            if (propType === 'datetime') {
              this.properties.firstValue.entityComponentWidget = this.entityFieldsConfig[res.name].entityComponentWidget;
              this.properties.secondValue.entityComponentWidget = this.entityFieldsConfig[res.name].entityComponentWidget;
              this.properties.firstValue.entityComponentWidget.datePattern = ONLY_VIEW_DATE;
              this.properties.secondValue.entityComponentWidget.datePattern = ONLY_VIEW_DATE;
            }
            else if (propType === 'boolean') { // use boolean for type checkbox and switch
              this.properties.firstValue.entityComponentWidget = {type: 'boolean'};
              this.properties.secondValue.entityComponentWidget = {type: 'boolean'};
            }
            else { // use texbox for all other types: lookup, autocomplete
              this.properties.firstValue.entityComponentWidget = {type: 'textbox'};
              this.properties.secondValue.entityComponentWidget = {type: 'textbox'};
            }

            let operatorValue = this.newCustomFilterForm.get('operator').value;
            const operators = this.customFilterOptionsList.operator.map(operator => operator.name);
            if (!operators.includes(operatorValue)) {
              this.newCustomFilterForm.get('operator').setValue(null);
              operatorValue = null;
            }

            if (operatorValue === '=gle=') {
              this.properties.secondValue.permissions.visible = true;
            }
          }
          this.properties.firstValue.multeplicity = 1;
          this.properties.secondValue.multeplicity = 1;
        }
      })
  }

  /**
   * Method to complete filter on operator field
   */
  operartorValueChange(): void {
    // set subscription for operator valueChanges
    this.subscriptionCollection.operator =
    this.newCustomFilterForm.get('operator')?.valueChanges
      .subscribe({
        next: (res) => {
          if (res) {
            if (res.name === '=gle=') {
              // visualizzo il campo epr il secondo valore
              // @ts-ignore
              this.properties.secondValue.validators = ['required'];
              this.properties.secondValue.permissions.visible = true;
            } else {
              // @ts-ignore
              this.properties.secondValue.validators = [];
              this.properties.secondValue.permissions.visible = false;
            }
          }
        }
      })
  }
}
