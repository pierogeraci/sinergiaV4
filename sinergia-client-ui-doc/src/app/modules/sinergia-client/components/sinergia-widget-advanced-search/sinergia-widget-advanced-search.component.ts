import {Component, Inject, OnDestroy, OnInit, Optional, ViewEncapsulation} from '@angular/core';
import {DatePipe} from '@angular/common';
import {DateAdapter} from '@angular/material/core';
import {UntypedFormBuilder, UntypedFormGroup} from '@angular/forms';
import {Router} from '@angular/router';

// services
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaClientService} from '../../services';
import {SinergiaCommonService} from '../../../sinergia-common/services/sinergia-common.service';
import {SinergiaService} from '../../../../services/sinergia.service';

// models
import {
  ISubscriptionCollection,
  IFormControlNames,
  IFilter,
  IMultilingual,
  IResearchConfig,
  IEntitiesConfig,
  IEntity,
  IFilterDataList,
} from '../../../../models';

// const
import {
  ADDITIONAL_DATE_FILTER,
  COND_SEARCH_MULTILINGUAL,
  NAME_ENTITY_SEARCH_RESULT, SEARCH_ACTION,
  SINERGIA_FILTER_GENERAL_ASSET_TYPE,
  SINERGIA_FILTER_GENERAL_TAG_TYPE,
  SINERGIA_FILTER_SELECT_DEFAULT_VALUE
} from '../../config/config';
import {DEFAULT_ENTITYS_FILTERS, LOCALE_DATE_FORMATS} from '../../../../config/config';
import {OVERLAY_PANEL_DATA} from '../../../sinergia-common/config/config';

// ext lib
import {cloneDeep, flattenDeep} from 'lodash';
import {OverlayPanelRef} from '../../../sinergia-common/models/overlay-panel-ref';

@Component({
  selector: 'sinergia-widget-advanced-search',
  templateUrl: './sinergia-widget-advanced-search.component.html',
  styleUrls: ['./sinergia-widget-advanced-search.component.scss'],
  encapsulation: ViewEncapsulation.None  // Disabilita l'incapsulamento
})
export class SinergiaWidgetAdvancedSearchComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // From search header
  sinergiaForm: UntypedFormGroup;

  // object advanced filter form wsRest
  filters: IResearchConfig[];
  // array of field form
  fields: string[];
  // array for additional filters for range date
  additional: any;
  // current language
  language: string;
  // all entities list
  entities: IEntity[];
  // widgets config
  widgets: IEntitiesConfig;
  // list for combobox
  optionList: any;

  /**
   * Widget Advanced Search
   * @constructor
   * @param {FormBuilder} fb
   * @param {Router} router
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {DatePipe} datePipe
   * @param {DateAdapter<Date>} _adapter
   * @param {SinergiaClientService} zClientSrv
   * @param {SinergiaCommonService} _zCommonSrv
   * @param {SinergiaService} _sinergiaSrv
   * @param @Inject(OverlayPanelRef) _dialogRef: OverlayPanelRef
   * @param @Inject(OVERLAY_PANEL_DATA) public data: any
   */
  constructor(private fb: UntypedFormBuilder,
              private router: Router,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private zLocaleSrv: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private datePipe: DatePipe,
              private _adapter: DateAdapter<Date>,
              private zClientSrv: SinergiaClientService,
              private _zCommonSrv: SinergiaCommonService,
              private _sinergiaSrv: SinergiaService,
              @Inject(OverlayPanelRef) public _dialogRef: OverlayPanelRef,
              @Inject(OVERLAY_PANEL_DATA) public data: any
              ) {

    // init variables
    this.optionList = {};
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.additional = {};

    // init Form
    this.sinergiaForm = this.fb.group({});

    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();
    this._adapter.setLocale(this.language);

    // get entities on path config
    this.entities = this._zStoreSrv.getClientInitConfig('searchableEntities');
    this.widgets = this._zStoreSrv.getClientConfig('widgets');

    // read the list of filters
    this.getFilterList();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // get complete list for combobox
   this.getFilterValues()
  }

  ngOnDestroy(): void {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }

  // Lifecycle hooks - Angular  (fine)

  /**
   * Read from the BE the list of filters
   */
  getFilterList(): void {
    // get filters configuration
    this.filters = cloneDeep(this._zStoreSrv.getClientConfig('research'));

    // additional field for range date
    for (const elem of Object.keys(this.filters)) {
      if (this.filters[elem].filterDataList.filter(filter => filter.filterDataCatalog.rsql.includes('dateFrom') && filter.filterDataCatalog.rsql.includes('dateTo')).length > 0) {
        this.additional[this.filters[elem].filterName] = cloneDeep(ADDITIONAL_DATE_FILTER);
        for (const field of this.additional[this.filters[elem].filterName].fields) {
          field.key += '_' + this.filters[elem].filterName;
          field.name += '_' + this.filters[elem].filterName;
        }
      }
    }
    this.fields = Object.values(this.filters).filter(elem => !(elem.type === 'checkbox')).map(elem => elem.filterName);

    for (let filter of Object.values(this.filters).filter(elem => elem.type === 'checkbox')) {
      // @ts-ignore
      for (const voice of filter.filterDataList) {
        this.fields.push(filter.filterName + '_' + voice.filterDataCatalog.key);
      }
    }

    // init form on base of the filter's keys
    this.initializeForm();
  }

  /**
   * Method for initialize Form
   */
  initializeForm(restoreAppliedFilters: boolean = true): void {
    const formFields: IFormControlNames[] = [];
    for (const field of this.fields) {
      formFields.push({
        type: !!Object.keys(this.filters).includes(field) ? this.filters[field].type : this.filters[field.split('_')[0]].type,
        name: !!Object.keys(this.filters).includes(field) ? this.filters[field].filterName  : field,
        permissions: {writable: true},
        entityComponentWidget: {type: !!Object.keys(this.filters).includes(field) ? this.filters[field].type  : this.filters[field.split('_')[0]].type},
      });

      // if there are additional fields
      if (!!this.additional[field]) {
        for (const cv of this.additional[field].fields) {
          formFields.push(cv
          );
        }
      }
    }

    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup(formFields);
    this.sinergiaForm.addControl('searchText', this.fb.control(''));
    // set default selected element [0] for combobox
    for (const field of Object.keys(this.filters)) {
      if (this.filters[field].type === 'checkbox') {

          for (const voice of this.filters[field].filterDataList) {
            // @ts-ignore
            let value = voice.filterDataCatalog.selected === '1';
            this.sinergiaForm.get(this.filters[field].filterName + '_' + voice.filterDataCatalog.key).setValue(value);
          }
      }
      else {
        const valueDefault = this.filters[field].filterDataList.find(elem => elem.filterDataCatalog.selected === '1')
          || (field === 'entity'
            ? this.filters[field].filterDataList.find(elem => elem.filterDataCatalog.rsql === '==0')
            : undefined);
        this.sinergiaForm.get(this.filters[field].filterName).setValue(valueDefault);
      }
    }

    if (restoreAppliedFilters) {
      const entityName = this._zStoreSrv.getCurrentStateProperty('entityName') as string;
      const savedSettings = entityName === NAME_ENTITY_SEARCH_RESULT
        ? this._zStoreSrv.getAdvancedSearchSettings(entityName)
        : undefined;
      if (savedSettings) {
        this.sinergiaForm.patchValue(savedSettings);
      } else {
        this.restoreAppliedFilterValues();
      }
      const currentFilters = entityName ? this._zStoreSrv.getEntitysState(entityName) : undefined;
      const appliedText = this.zClientSrv.getGeneralFilteredValue(currentFilters?.search);
      const headerText = typeof this.data === 'string' ? this.data.trim() : '';
      this.sinergiaForm.get('searchText').setValue(
        headerText || appliedText || this.sinergiaForm.get('searchText').value || ''
      );
    }
  }

  /**
   * Restore controls from the currently applied search where its query can be
   * mapped back to configured options. The saved query remains authoritative;
   * this only makes the advanced-search UI reflect it.
   */
  private restoreAppliedFilterValues(): void {
    const entityName = this._zStoreSrv.getCurrentStateProperty('entityName') as string;
    if (entityName !== NAME_ENTITY_SEARCH_RESULT) {
      return;
    }
    const entityFilters = entityName ? this._zStoreSrv.getEntitysState(entityName) : undefined;
    if (!entityFilters?.search?.length) {
      return;
    }

    const appliedFilters = flattenDeep(entityFilters.search)
      .filter((filter: any) => !!filter && typeof filter === 'object') as IFilter[];
    const regex = /(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g;

    for (const field of Object.keys(this.filters)) {
      const filter = this.filters[field];
      const options = filter.filterDataList as any[];
      if (filter.type === 'checkbox') {
        for (const option of options) {
          const catalog = option.filterDataCatalog;
          const found = catalog.rsql.match(regex);
          const prefix = catalog.rsql.split(found[0])[0];
          const isGeneral = catalog.rsql.includes(SINERGIA_FILTER_GENERAL_TAG_TYPE) ||
            catalog.rsql.includes(SINERGIA_FILTER_GENERAL_ASSET_TYPE);
          const selected = appliedFilters.some(applied =>
            isGeneral
              ? applied.type === 'general' && applied.rsqlPF === prefix && applied.operator === found[0]
              : applied.type === 'system' && applied.rsqlPF === filter.rsql &&
                applied.operator === found[0] && applied.rsqlSF === catalog.rsql.split(found[0])[1]
          );
          this.sinergiaForm.get(this.getFcnCheckbox(field, option)).setValue(selected);
        }
        continue;
      }

      const matchingOption = options.find(option => {
        const catalog = option.filterDataCatalog;
        const found = catalog.rsql.match(regex);
        if (!found) {
          return false;
        }
        const suffix = catalog.rsql.split(found[0])[1];
        return appliedFilters.some(applied =>
          applied.type === 'system' && applied.rsqlPF === filter.rsql &&
          applied.operator === found[0] && applied.rsqlSF === suffix
        );
      });

      let selectedOption = matchingOption;
      const dateOptions = this.additional[field]?.fields;
      if (!selectedOption && dateOptions) {
        const appliedDates = dateOptions.map(dateField => appliedFilters.find(applied =>
          applied.type === 'system' && applied.rsqlPF === filter.rsql &&
          applied.operator === dateField.operator
        ));
        if (appliedDates.every(date => !!date)) {
          selectedOption = options.find(option =>
            option.filterDataCatalog.rsql.includes('dateFrom') &&
            option.filterDataCatalog.rsql.includes('dateTo')
          );
          if (selectedOption) {
            for (let index = 0; index < dateOptions.length; index++) {
              const dateValue = appliedDates[index].rsqlSF;
              this.sinergiaForm.get(dateOptions[index].key).setValue(`${dateValue}T00:00:00.000Z`);
            }
          }
        }
      }

      // The all-entities option is represented by an OR group of individual
      // entity filters, rather than by the option's ==0 query itself.
      if (field === 'entity' && entityName === NAME_ENTITY_SEARCH_RESULT && this.entities?.length) {
        const includesEveryEntity = this.entities.every(entity => appliedFilters.some(applied =>
          applied.type === 'system' && applied.rsqlPF === filter.rsql &&
          applied.operator === '==' && applied.rsqlSF === entity.key
        ));
        if (includesEveryEntity) {
          selectedOption = options.find(option => option.filterDataCatalog.rsql === '==0') || selectedOption;
        }
      }

      if (selectedOption) {
        this.sinergiaForm.get(filter.filterName).setValue(selectedOption);
      }
    }
  }

  /**
   * View custom set if selected key value is 'custom'
   * @param {any} field
   * @return boolean
   */
  doViewAdditionalField(field: any): boolean {
    return !(!!this.sinergiaForm.controls[field].value &&
      this.sinergiaForm.controls[this.filters[field].rsql].value.filterDataCatalog.rsql.includes('dateFrom') &&
      this.sinergiaForm.controls[this.filters[field].rsql].value.filterDataCatalog.rsql.includes('dateTo'));
  }

  /**
   * Check if filter has custom values config
   * @params {any} field
   * @returns {boolean} Outcome of the check
   */
  doSetAdditionalField(field: any): boolean {
    return !!this.additional[field];
  }

  /**
   * Close filter dialog for 'searchAction'
   */
  closeFilter(): void {
      this._dialogRef.close(SEARCH_ACTION);
  }

  /**
   * Reset search Filter Form
   */
  resetFormFilter(): void {
    this.initializeForm(false);
  }

  /**
   * Metod for set filters for search
   */
  getEntitySearchPaged(): void {
    if (!this.sinergiaForm.get('entity')?.value?.filterDataCatalog || !this.entities?.length) {
      this._zUtilitiesSrv.viewSnackBar('error', {
        it: 'Seleziona un’entità prima di avviare la ricerca.',
        en: 'Select an entity before searching.'
      });
      return;
    }
    // store current
    this._zStoreSrv.bufferCurrentState();

    const filtersParameters = cloneDeep(DEFAULT_ENTITYS_FILTERS);
    filtersParameters.search = [];

    // The selected entity limits the query; it never changes the destination.
    // Folder and ordinary entity pages are navigation views, not search results.
    const entityName = NAME_ENTITY_SEARCH_RESULT;
    const path = this.widgets[entityName].path;

    // get updated id for myItems filters
    const filtersEntitySelected = this._zStoreSrv.getEntitysState(entityName);
    let idFilter = this.zClientSrv.generateIdFilter( !!filtersEntitySelected ? cloneDeep(filtersEntitySelected.search) : undefined);

    for (const field of Object.keys(this.filters)) {
      let search = {} as IFilter;
      if (this.filters[field].type === 'checkbox') {
        const regex = /(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g;
        for (const voice of this.filters[field].filterDataList) {
          const fcn = this.getFcnCheckbox(field, voice);
          // exclude general filter - insert in OR
          if (voice.filterDataCatalog.rsql.includes(SINERGIA_FILTER_GENERAL_TAG_TYPE) ||
            voice.filterDataCatalog.rsql.includes(SINERGIA_FILTER_GENERAL_ASSET_TYPE)) {
            continue;
          }
          if (!!this.sinergiaForm.get(fcn).value) {
              const found = voice.filterDataCatalog.rsql.match(regex)[0];
              search.id = idFilter;
              search.type =  'system';
              search.rsqlPF = this.filters[field].rsql;
              search.rsqlSF = voice.filterDataCatalog.rsql.split(found)[1];
              search.operator = found;
              search.labelDataMultilingual =  {
                it: this.filters[field].labelMultilingual.it + COND_SEARCH_MULTILINGUAL[found].it +  voice.filterDataCatalog.labelDataMultilingual.it,
                en: this.filters[field].labelMultilingual.en + COND_SEARCH_MULTILINGUAL[found].en +  voice.filterDataCatalog.labelDataMultilingual.en
              };
              if (filtersParameters.search.length > 0) {
                filtersParameters.search = filtersParameters.search.concat(['AND', search]);
              }
              else {
                filtersParameters.search = filtersParameters.search.concat(search);
              }
          }
        }
      }
      else if (!this.sinergiaForm.get(field).value) {
        continue;
      }
      else if (this.sinergiaForm.get(field).value.filterDataCatalog.key === SINERGIA_FILTER_SELECT_DEFAULT_VALUE && field === 'entity') {
        // entity == 0 insert all entities
        const entitiesFiters: Array<IFilter | string> = [];
        for (const [index, entity] of this.entities.entries()) {
            search.id = idFilter;
            search.type =  'system';
            search.rsqlPF = this.filters[field].rsql;
            search.rsqlSF = entity.key;
            search.operator = '==';
            search.labelDataMultilingual = this.setLabelMultilingualFilter(search.operator + search.rsqlSF, field, entity.labelMultilingual);
            entitiesFiters.push(cloneDeep(search));

            // add logic operator
            if (index < this.entities.length - 1) {
              entitiesFiters.push('OR');
            }
        }

        if (filtersParameters.search.length > 0) {
          filtersParameters.search = filtersParameters.search.concat(['AND', [entitiesFiters]]);
        }
        else {
          filtersParameters.search = filtersParameters.search.concat([entitiesFiters]);
        }
      }
      else if (this.sinergiaForm.get(field).value.filterDataCatalog.rsql.includes('dateFrom') &&
        this.sinergiaForm.get(field).value.filterDataCatalog.rsql.includes('dateTo')) {
        // additional filters
        if (this.sinergiaForm.get(this.additional[field].fields[0].key).value !== '' && this.sinergiaForm.get(this.additional[field].fields[1].key).value !== '') {
          const dataFilter = [];
          for (let i = 0; i < this.additional[field].fields.length; i++ ) {
            search = {} as IFilter;

            // date from
            search.id = idFilter;
            search.type =  'system';
            search.rsqlPF = this.filters[field].rsql;
            search.rsqlSF = this.sinergiaForm.get(this.additional[field].fields[i].key).value.substr(0,10);
            search.operator = this.additional[field].fields[i].operator;
            search.labelDataMultilingual = {
              it: this.filters[field].labelMultilingual.it
                + COND_SEARCH_MULTILINGUAL[this.additional[field].fields[i].operator].it
                + this.datePipe.transform(this.sinergiaForm.get(this.additional[field].fields[i].key).value, LOCALE_DATE_FORMATS['it-IT']),
              en: this.filters[field].labelMultilingual.en
                + COND_SEARCH_MULTILINGUAL[this.additional[field].fields[i].operator].en
                + this.datePipe.transform(this.sinergiaForm.get(this.additional[field].fields[i].key).value, LOCALE_DATE_FORMATS['en-GB'])
            };

            dataFilter.push(search);

            // add logic operator
            if (i < this.additional[field].fields.length - 1) {
              dataFilter.push('AND');
            }
          }

          if (filtersParameters.search.length > 0) {
            filtersParameters.search = filtersParameters.search.concat(['AND', dataFilter]);
          }
          else {
            filtersParameters.search = filtersParameters.search.concat(dataFilter);
          }
        }
      }
      else {
        const regex = /(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g;
        const found = this.sinergiaForm.get(field).value.filterDataCatalog.rsql.match(regex)[0];
        // others
        search.id = idFilter;
        search.type =  'system';
        search.rsqlPF = this.filters[field].rsql;

        search.rsqlSF = this.sinergiaForm.get(field).value.filterDataCatalog.rsql.split(found)[1];
        search.operator = found;
        if (field === 'entity') {
          search.labelDataMultilingual = this.setLabelMultilingualFilter(
                                                      this.sinergiaForm.get(field).value.filterDataCatalog.rsql,
                                                      field,
                                                      this.sinergiaForm.get(field).value.filterDataCatalog.labelMultilingual);
        }
        else {
          search.labelDataMultilingual = this.setLabelMultilingualFilter(this.sinergiaForm.get(field).value.filterDataCatalog.rsql, field);
        }

        if (filtersParameters.search.length > 0) {
          filtersParameters.search = filtersParameters.search.concat(['AND', search]);
        }
        else {
          filtersParameters.search = filtersParameters.search.concat(search);
        }
      }
      ++idFilter;
    }

    // The dialog has its own text field because the header is not editable while
    // the overlay is open. Text is optional: advanced filters work on their own.
    let generalSearch = [];
    const searchText = (this.sinergiaForm.get('searchText').value || '').trim();
    if (searchText) {
      let search = {} as IFilter;
      search.id = idFilter;
      search.type =  'general';
      search.rsqlPF = 'general';
      search.rsqlSF = searchText;
      search.operator = '==';
      search.labelDataMultilingual = {} as IMultilingual;
      search.labelDataMultilingual.it = searchText;
      search.labelDataMultilingual.en = searchText;
      generalSearch.push(search);

      const checkboxGeneralFilters =  flattenDeep(
        Object.values(this.filters)
          .filter(elem => elem.type === 'checkbox')
            .map(elem => {
              return elem.filterDataList
                // @ts-ignore
                .filter(voice => voice.filterDataCatalog.rsql.includes(SINERGIA_FILTER_GENERAL_TAG_TYPE) ||
                    voice.filterDataCatalog.rsql.includes(SINERGIA_FILTER_GENERAL_ASSET_TYPE))
                      .map(returned => ({ filterDataCatalog: returned.filterDataCatalog, filterName: elem.filterName}));
            })
      );

      const regex = /(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g;
      // filters only filter with 'general...' into rsql
      for (const field of checkboxGeneralFilters) {
          if (!!this.sinergiaForm.get(this.getFcnCheckbox(field.filterName, field)).value) {
            const found = field.filterDataCatalog.rsql.match(regex);
            search = {} as IFilter;
            search.id = idFilter;
            search.type = 'general';
            search.rsqlPF = field.filterDataCatalog.rsql.split(found)[0];
            search.rsqlSF = searchText;
            search.operator = found[0];
            generalSearch = generalSearch.concat(['OR', search]);
          }
      }
      if (filtersParameters.search.length > 0) {
        filtersParameters.search = filtersParameters.search.concat(['AND', generalSearch]);
      }
      else {
        filtersParameters.search = filtersParameters.search.concat(generalSearch);
      }
    }

    // Keep the applied selections available if the user opens the panel again.
    this._zStoreSrv.setAdvancedSearchSettings(entityName, this.sinergiaForm.getRawValue());

    // set entity's filters
    this._zStoreSrv.setCurrentStateProperty('searchPageResults', null);
    this._zStoreSrv.setEntitysState(entityName, filtersParameters);

    // set entity name
    this._zStoreSrv.setCurrentStateProperty('entityName', entityName);

    // close dialog
    this.closeFilter();

    // navigate to the shared results list
    this._sinergiaSrv.executeNavigate(path);
  }

  /**
   *
   * @param {any} listElem
   * @param {any} selectedElem
   */
  doSelectCompare(listElem: any, selectedElem: any): boolean {
    return listElem.filterDataCatalog.id === selectedElem.filterDataCatalog.id;
  }

  /**
   * Method for set label multilingual of filters applied
   * @param {string} rsql
   * @param {string} field
   * @param {IMultilingual} entityName - only for entity
   * @return {IMultilingual}
   */
  setLabelMultilingualFilter(rsql: string, field: string, entityName?: IMultilingual): IMultilingual {
    const label: IMultilingual = { it: '', en: ''};
    const regex = /(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g;
    const found = rsql.match(regex)[0];
    if (!!entityName) {
      label.it = this.filters[field].labelMultilingual.it + COND_SEARCH_MULTILINGUAL[found].it + entityName.it;
      label.en = this.filters[field].labelMultilingual.en + COND_SEARCH_MULTILINGUAL[found].en + entityName.en;
    } else {
      label.it = this.filters[field].labelMultilingual.it + COND_SEARCH_MULTILINGUAL[found].it + this.sinergiaForm.get(field).value.filterDataCatalog.labelDataMultilingual.it;
      label.en = this.filters[field].labelMultilingual.en + COND_SEARCH_MULTILINGUAL[found].en + this.sinergiaForm.get(field).value.filterDataCatalog.labelDataMultilingual.en;
    }
    return label;
  }

  /**
   * Method for set exclusive choise for checkbox
   * @param {string} actualField
   * @param {IFilterDataList} selectedCheck
   */
  doExclusiveChoice(actualField: string, selectedCheck: any): void {
    if (this.filters[actualField].grouped === '1') {
      const fieldList = this.filters[actualField].filterDataList;
      const actualFieldChecked = actualField + '_' + selectedCheck.filterDataCatalog.key;
      const otherCheckbox = fieldList.filter(el => (actualField + '_' + el.filterDataCatalog.key) !== (actualFieldChecked))[0];
      if(!this.sinergiaForm.get(actualFieldChecked)?.value){
        this.sinergiaForm.get(actualField + '_' + otherCheckbox.filterDataCatalog.key).setValue(this.sinergiaForm.get(actualFieldChecked).value);
      }
    }
  }

  /**
   * Method for checking the formal validity of fields
   * @param {string} field name of FormControlName
   * @return {boolean}
   */
  isInvalid(field: string): boolean {
    return this.sinergiaForm.get(field).invalid;
  }

  /**
   * get form control name of checkbox
   * @param {string} field
   * @param {any }check
   * @return {string[]} - fcn
   */
  getFcnCheckbox(field: string, check: any): string {
    return this.filters[field].filterName + '_' + check.filterDataCatalog.key;
  }

  /**
   * Get key of fields form
   * @return {string[]}
   */
  getKeysFields(): string[] {
    return Object.keys(this.filters);
  }

  /**
   * Method to get complete list for combobox
   */
  getFilterValues(){
    for (let elem in this.filters) {
      this.optionList[elem] = [];

      // get filterDataList of all fields
      let array = this.filters[elem].filterDataList;

        for (let item in array) {
          // create list's structure
          array[item].entityComponentFormConfig = {};
          array[item].entityComponentFormConfig.labelMultilingual =  array[item].filterDataCatalog.labelDataMultilingual

          // populate list
          this.optionList[elem].push({value: array[item].filterDataCatalog.labelDataMultilingual, key: array[item]})
        }
    }
  }
}
