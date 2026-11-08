import {Component, EventEmitter, Input, OnChanges, OnDestroy, OnInit, Output, SimpleChanges} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';

// services
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaCommonHttpService} from '../../services/sinergia-common-http.service';
import {SinergiaLookupHttpService} from '../sinergia-form-wrappers/components/sinergia-lookup/services/sinergia-lookup-http.service';
import {SinergiaClientService} from '../../../sinergia-client/services';
import {SinergiaService} from '../../../../services/sinergia.service';
import {SinergiaUtilitiesService} from '../../services/sinergia-utilities.service';
import {SinergiaSdkService} from '../../services/sinergia-sdk.service';

// models
import {IDataForm, IFilter, IGeneralBooleanType, IItemsPermissions, ILookupSearchEvent, IMultilingual,
  ISubscriptionCollection} from '../../../../models';

// const
import {
  DEFAULT_ENTITYS_FILTERS, LOOKUP_ADVANCED_SEARCH_PATH, LOOKUP_CREATE_NEW_PATH, SINERGIA_ITEM_REFERENCE_LIMIT_FILTER,
  ZW_ACTION_ASSET_COL_CONFIG, ZW_CHECKIN_ASSET_COL_CONFIG, ZW_UPDATE_ICON_ACTION_COL_CONFIG} from '../../../../config/config';
import {ERROR_MESSAGE_CREATE_NEW_LOOKUP, GENERAL_ENTITY_FILTER, NAME_ENTITY_SEARCH_RESULT} from '../../../sinergia-client/config/config';
import {AVAILABLE_VALUE_FORM_ERROR} from '../../config/config';

// ext lib
import {cloneDeep} from 'lodash';
import {noop} from 'rxjs';

@Component({
  selector: 'sinergia-form',
  templateUrl: './sinergia-form.component.html',
  styleUrls: ['./sinergia-form.component.scss']
})
export class SinergiaFormComponent implements OnInit, OnChanges, OnDestroy {
  // id of the form
  @Input() id?: number;
  // form
  @Input() sinergiaForm: UntypedFormGroup;
  // properties config
  @Input() properties: any;
  // fields list to view
  @Input() fieldsList: string[];
  // row-break classes computed from the layout style tokens
  private readonly rowBreakCache = new Map<string, string>();
  private readonly orderStyleCache = new Map<string, { [key: string]: string }>();
  // fields permissions
  @Input() permissions: any;// xAsset
  // data of the fields
  @Input() data?: IDataForm;
  // structure/asset parent name
  @Input() parentField?: string;
  // is asset form
  @Input() assetForm?: boolean;
  // actions received from the form
  @Output() action?: EventEmitter<any> = new EventEmitter();

  collections: any;
  // used language
  language: string;
  propetiesSubscriptionCollection: ISubscriptionCollection;

  /**
   * @constructor
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaClientService} _zClientSrv
   * @param {SinergiaService} _sinergiaSrv
   * @param {SinergiaCommonHttpService} _zCommonHttpSrv
   * @param {SinergiaLookupHttpService} _zLookupHttpSrv
   * @param {SinergiaSdkService} _zSdkSrv
   */
  constructor(private _zStoreSrv: SinergiaStoreService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zClientSrv: SinergiaClientService,
              private _sinergiaSrv: SinergiaService,
              private _zCommonHttpSrv: SinergiaCommonHttpService,
              private _zLookupHttpSrv: SinergiaLookupHttpService,
              protected _zSdkSrv: SinergiaSdkService) {

    this.collections = {
      // combobox, autocomplete, lookup, times sugested lists
      suggestedLists: {},
      // date time settings lists
      datetimeSettings: {},
      // asset settings
      assetSettings: {},
      // states of the assets spinners
      assetLoadingStatesCollection: {},
    }

    // get used language
    this.language = this._zLocaleSrv.getCurrentLanguage();

    this.propetiesSubscriptionCollection = {} as ISubscriptionCollection;
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void { }

  /**
   * Classes of the row-break element placed before a field laid out by the entity layout.
   * The generated style carries one token per placed device (zs-rb-xs|sm|md|lg-1|0);
   * devices without a token inherit the smaller breakpoint (Bootstrap mobile-first).
   * Returns null when the style has no tokens (form without layout): no element is rendered.
   */
  rowBreakClass(style: string): string | null {
    if (!style || style.indexOf('zs-rb-') < 0) {
      return null;
    }
    if (!this.rowBreakCache.has(style)) {
      const classes: string[] = [];
      const tokens = style.split(/\s+/);
      if (!tokens.some(token => /^zs-rb-xs-[01]$/.test(token))) {
        classes.push('d-none');
      }
      for (const token of tokens) {
        const match = /^zs-rb-(xs|sm|md|lg)-([01])$/.exec(token);
        if (!!match) {
          const infix = match[1] === 'xs' ? '' : `-${match[1]}`;
          classes.push(`d${infix}-${match[2] === '1' ? 'block' : 'none'}`);
        }
      }
      this.rowBreakCache.set(style, classes.join(' '));
    }
    return this.rowBreakCache.get(style);
  }

  /**
   * CSS variables with the per-breakpoint order (tokens zs-ord-xs|sm|md|lg-N of the generated style).
   * Returns null when the layout has the same order on every device.
   */
  orderStyle(style: string): { [key: string]: string } | null {
    if (!style || style.indexOf('zs-ord-') < 0) {
      return null;
    }
    if (!this.orderStyleCache.has(style)) {
      const vars: { [key: string]: string } = {};
      for (const token of style.split(/\s+/)) {
        const match = /^zs-ord-(xs|sm|md|lg)-(\d+)$/.exec(token);
        if (!!match) {
          vars[`--zs-order-${match[1]}`] = match[2];
        }
      }
      this.orderStyleCache.set(style, vars);
    }
    return this.orderStyleCache.get(style);
  }

  ngOnChanges(changes: SimpleChanges) {
    if (!!this.sinergiaForm && !!this.properties && !!this.fieldsList && !!this.permissions && (!!changes.sinergiaForm || !!this.properties || !!this.fieldsList)) {
      const conditionSetValue = !changes.properties?.previousValue && !!changes.properties?.currentValue;
      this.processConfig(conditionSetValue);
    }
  }

  ngOnDestroy(): void {
    for (const key of Object.keys(this.propetiesSubscriptionCollection)) {
      this.propetiesSubscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Process configuration
   */
  processConfig(conditionSetValue: boolean): void {
    let propertyNameAvailableValuesList = '';

    this.action.emit({action: 'executeImportedPreLoading', id: this.id, status: false});

    /** add controll and set disables for fieldList (considered the fields structure & asset) */
    for (const field of this.fieldsList) {
      const fieldConfig =  this.properties[field];
      let disabled =
        fieldConfig.multeplicity > 1 ? !fieldConfig.permissions.addable : !fieldConfig.permissions.writable;

      // add form-control-name to the form
      // TODO: nel sinergia-form.component al momento dell'addControl:
      //  se form control già esiste non aggiungere alla form
      //  eliminare eventuali formcontrol per i quali non si ha più il permesso 'visible'
      if (!this.sinergiaForm.get(field)) {
        this._zUtilitiesSrv.addFormControl(this.sinergiaForm, field, disabled
          // , TODO da finire - Per adesso non gestisco
          // (config as IEntityComponent).entityComponentFormConfig.validator
        );
      }
      else {// if exist change status enable/disable
        if (disabled) {
          if (this.sinergiaForm.get(field).enabled) {
            this.sinergiaForm.get(field).disable();
          }
        } else {
          if (this.sinergiaForm.get(field).disabled) {
            this.sinergiaForm.get(field).enable();
          }
        }
      }

      /** get list for combobox, date - timesSuggestedList, autocomplete available list in case valuesFromList === '1' */
      if (fieldConfig.entityComponentFormConfig?.valuesFromList === '1') {
        // list passed by additionalFieldsConfig.optionsList
        if (!!fieldConfig.additionalFieldsConfig?.optionsList) {
          this.collections.suggestedLists[fieldConfig.name] = fieldConfig.additionalFieldsConfig?.optionsList;
        }
        else { // call wsRest for suggestedList
          let fieldName = '';
          // manage structure name
          if (!!this.parentField) {
            fieldName = this.parentField + '_' + field;
          } else {
            fieldName = field;
          }

          propertyNameAvailableValuesList += (propertyNameAvailableValuesList?.length > 0 ? ',' + fieldName : fieldName);
        }
      }
    }

    /** process settings for date-time, asset ..... */
    for (const field of this.fieldsList) {
      const fieldConfig =  this.properties[field];

      /** Date-Time-Picker settings */
      if (fieldConfig.entityComponentWidget.type === 'datetime') {
        this.collections.datetimeSettings[field] = {locale: this.language};

        if(!!fieldConfig.entityComponentWidget.datePattern) {
          this.collections.datetimeSettings[field].datePattern = fieldConfig.entityComponentWidget.datePattern;
        }

        // set label
        this.collections.datetimeSettings[field].date = {
          labels: {
            input: fieldConfig.entityComponentFormConfig.labelMultilingual
          }
        }

        // set disabled di data e ora
        if(!fieldConfig.permissions.writable) {
          this.collections.datetimeSettings[field].date['disabled'] = {
              input: true,
              picker: true
          };
          this.collections.datetimeSettings[field].time = {
            disabled: {
              input: true,
              picker: true
            }
          }
        }

        // set source list (default internal)
        if (fieldConfig.entityComponentFormConfig?.valuesFromList === '1') {
          if (!this.collections?.datetimeSettings[field]?.time) {
            this.collections.datetimeSettings[field].time = {};
          }
          this.collections.datetimeSettings[field].time['timesList'] = {source: 'external'};
        }
      }

      /** asset */ // TODO Alex: valutare il spostamento in item details
      else if (fieldConfig.componentType === 'containedEntity' && fieldConfig.type === 'asset' && !!fieldConfig.entityComponentFormConfig) {
        // add asset type to entityComponentWidget (it is null)
        fieldConfig.entityComponentWidget = {type: fieldConfig.type};

        this.collections.assetSettings[field] = {
          permissions: {
            asset: {} as IGeneralBooleanType, // important only addable, removable, visible (asset entity level)
            form: {} as IItemsPermissions,    // important only visible, writable on the asset's form
            table: {} as IItemsPermissions    // important only visible the asset's table list
          },
          tableConfig: {},
          formConfig: {},
          displayedColumns: [],
          labelMultilingual: fieldConfig.labelMultilingual

        };

        // The configuration of the asset entity can be stored either among the widget
        // configurations or among the entity ones, depending on how it was loaded.
        const assetConfig = this._zStoreSrv.getWidgetConfig(field) || this._zStoreSrv.getEntityConfig(field);

        // Without the asset entity configuration the panel cannot be built: drop it
        // instead of rendering an empty and unusable section.
        if (!assetConfig) {
          delete this.collections.assetSettings[field];
          continue;
        }

        const idsEntityComponent = assetConfig.entityFieldsetList?.length ? assetConfig.entityFieldsetList[0].entityFieldsetComponentList.map(elem => elem.idEntityComponent) : [];

        /** get asset permissions */
        const assetPermisisons = {} as IItemsPermissions;
        const keyAssetName = field + '_';
        const keyAssetResourcesName = field + '_resources_';
        for (const [key, value] of Object.entries(this.permissions)) {
          assetPermisisons[key] =
            value
              // @ts-ignore
              .filter(elem => elem.includes(field));

          // asset type permissions
          this.collections.assetSettings[field].permissions.asset[key] =
            assetPermisisons[key]
              // Depending on the permission source, an embedded component can
              // be returned either as "DocumentoAsset" or as
              // "Documento_DocumentoAsset". Both identify the same component.
              .some(elem => elem === field || elem.endsWith('_' + field));

          // asset form permissions
          this.collections.assetSettings[field].permissions.form[key] =
            assetPermisisons[key]
              .filter(elem => elem.includes(keyAssetName) && !elem.includes(keyAssetResourcesName)) // nella form non vanno i campi con _resources_
              .map(elem => elem.slice(keyAssetName.length))
              .filter(elem => elem !== 'resources');

          // asset table permissions
          this.collections.assetSettings[field].permissions.table[key] =
            assetPermisisons[key]
              .filter(elem => elem.includes(keyAssetName))
              .map(elem => {
                if (elem.includes(keyAssetResourcesName)) {
                  return elem.slice(keyAssetResourcesName.length);
                } else {
                  return elem.slice(keyAssetName.length);
                }
              });
        }

        /** asset's form property */
        // Layout scelto nella configurazione del contenuto: i suoi campi, nel suo ordine.
        // Senza scelta (o con un layout non più esistente) la prima sezione del layout effettivo.
        const chosenFields = this.chosenLayoutFields(fieldConfig);
        const assetProps = chosenFields
          ? chosenFields
            .map(name => assetConfig.entityComponentList.find(elem => elem.name === name && !elem.idComponentRelated))
            .filter(elem =>
              !!elem &&
              !!elem.entityComponentFormConfig &&
              this.collections.assetSettings[field].permissions.form.visible.includes(elem.name)
            )
            // le interruzioni di riga appartengono al layout effettivo, non a quello scelto
            .map(elem => ({
              ...elem,
              entityComponentFormConfig: {
                ...elem.entityComponentFormConfig,
                style: (elem.entityComponentFormConfig.style ?? '').split(/\s+/)
                  .filter(token => !!token && !token.startsWith('zs-rb-')).join(' ')
              }
            }))
          : assetConfig.entityComponentList
            .filter(elem =>
              idsEntityComponent.includes(elem.id) &&
              !!elem.entityComponentFormConfig &&
              this.collections.assetSettings[field].permissions.form.visible.includes(elem.name)
            );

        // table cols
        for (const component of assetConfig.entityComponentList) {
          if (!!component.entityComponentTableConfig && component.entityComponentTableConfig.entityTableColumn === '1' && this.collections.assetSettings[field].permissions.table.visible.includes(component.name)) {
            this.collections.assetSettings[field].tableConfig[component.name] = component.entityComponentTableConfig;
            this.collections.assetSettings[field].tableConfig[component.name].datePattern = component.entityComponentWidget.datePattern;
            // for property related
            if (!!component.entityComponentRelated) {
              // @ts-ignore
              this.collections.assetSettings[field].tableConfig[component.name].componentRelatedName = component.entityComponentRelated.name;
            }
            this.collections.assetSettings[field].displayedColumns.push(component.name);
          }
        }

        this.collections.assetSettings[field].formConfig = {
          // TODO: quando si avranno asset in altre form (ex structure) parametro containerJcrUUID deve essere inseriti nell'iterfaccia IDataForm
          containerJcrUUID: this.data.data?.containerJcrUUID,
          itemJCRUUID: this.data.itemJCRUUID,
          name: field,
          labelMultilingual: fieldConfig.labelMultilingual,
          fields: assetProps,
          permissions: this.collections.assetSettings[field].permissions.form,
          required: this.properties[field].requiredAsset,
          multeplicity: this.properties[field].multeplicity
        };

        // add version col config on the table
        if (assetConfig?.versionable === '1') {
          this.collections.assetSettings[field].tableConfig.sinergiaAssetVersion = ZW_UPDATE_ICON_ACTION_COL_CONFIG;
          this.collections.assetSettings[field].displayedColumns.push('sinergiaAssetVersion');
        }

        // add LOCK asset col config
        this.collections.assetSettings[field].tableConfig.check_in = ZW_CHECKIN_ASSET_COL_CONFIG;
        this.collections.assetSettings[field].displayedColumns.push('check_in');

        // add actions col config
        this.collections.assetSettings[field].tableConfig.multiple_icon_actions = ZW_ACTION_ASSET_COL_CONFIG;
        this.collections.assetSettings[field].displayedColumns.push('multiple_icon_actions');

        // initialize spinner for asset field
        this.collections.assetLoadingStatesCollection[field] = false;
      }
    }

    /** set form field values, execute changeEventListenerCode */
    for (const field of this.fieldsList) {

      const fieldConfig =  this.properties[field];

      /** set form field's values only for first load */
      if(conditionSetValue) {
        if (fieldConfig.componentType === 'containedEntity') { // assets
          // An item saved before the asset existed (or with no file yet) has no entry
          // in sinergiaFileAsset: the control must still start from an empty list.
          const assetList = this.data?.data?.sinergiaFileAsset?.[field]?.assetList;
          this.sinergiaForm.controls[field].setValue(Array.isArray(assetList) ? cloneDeep(assetList) : []);
        }
        else if(fieldConfig.entityComponentWidget.type === 'lookupSingleCopy') { // trasformare i record dell'array in oggetti {repr:, isNew} per conformità con la lookupSingle
          let value;
          if (!this.data?.data || !this.data?.data[field]) {
            value = [];
          } else if (!Array.isArray(this.data.data[field])) {
            value = [{repr: this.data.data[field], isNew: false}];
          } else { //
            value =
                this.data.data[field]
                    .map(elem => {
                      if(typeof elem === 'string') {
                        return {repr: elem, isNew: false}
                      } else {
                        return elem;
                      }
                    });
          }
          this.sinergiaForm.controls[field].setValue(cloneDeep(value));
        }
        else if (fieldConfig.entityComponentWidget.type.includes('lookup') || fieldConfig.entityComponentWidget.type === 'autocomplete') {
          let value;
          if (!this.data?.data || !this.data?.data[field]) {
            value = [];
          } else if (!Array.isArray(this.data.data[field])) {
            value = [this.data.data[field]]; // todo test ALEX & VIRGY verificare se sinergia store current (senza modifica del form) ha il valore aggiornato, perche per creazione del payload prendo store.current
          } else {
            value = this.data.data[field];
          }

          this.sinergiaForm.controls[field].setValue(cloneDeep(value));
        }
        else if(fieldConfig.type === 'boolean') {
          this.sinergiaForm.controls[field].setValue(!(!this.data.data || !this.data.data[field] || this.data.data[field] === '0'));
        }
        else {
          if (!this.data?.data) {
            this.sinergiaForm.controls[field].setValue('');
          } else {
            this.sinergiaForm.controls[field].setValue(cloneDeep(this.data.data[field]));
          }
        }
      }

      /** subscribe to changeEventListenerCode (imported code)*/ // todo !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
      if (!!fieldConfig.entityComponentFormConfig.changeEventListenerCode && typeof fieldConfig.entityComponentFormConfig.changeEventListenerCode === 'function') {
        if (!!this.propetiesSubscriptionCollection[fieldConfig.name]) {
          this.propetiesSubscriptionCollection[fieldConfig.name].unsubscribe();
        }

        this.propetiesSubscriptionCollection[fieldConfig.name] =
          this.sinergiaForm.get(fieldConfig.name).valueChanges
              .subscribe(value => {
                try {
                  fieldConfig.entityComponentFormConfig.changeEventListenerCode();
                } catch (error) {
                  noop();
                }
              });
      }
    }

    /** Get suggested props list*/
    this.getSuggestedPropertyList(propertyNameAvailableValuesList);
  }

  /**
   * Get available props list
   * @param {string} properties
   * @param {boolean} emitAction Default value true - emit 'executeImportedPreLoading' event
   * @example this.getSuggestedPropertyList('location, postazioni')
   */
  getSuggestedPropertyList(properties: string, emitAction: boolean = true): void {
    if (properties?.length > 0) {
      // set payload
      const payload = {} as any;
      payload.entityType = !this.assetForm ?  this.data.entityJcrName : this.parentField;
      const parentFieldString = this.parentField + '_';
      payload.propertyNameList = !this.assetForm ? properties : properties.replaceAll(parentFieldString,'');

      // Il form di un nuovo asset appartiene all'entità dell'asset, non all'item ospite: inviare l'id
      // dell'ospite con la collection dell'asset fa cercare l'item nella collection sbagliata (404).
      payload.itemJCRUUID = !this.assetForm && !!this.data.itemJCRUUID ? this.data.itemJCRUUID : null;

      this._zCommonHttpSrv.getComboPropertiesAvailableValues(payload)
        .subscribe(responce => {
          for (let [key, value] of Object.entries(responce)) {
            // manage structure name
            if (key.includes('_')) {
              key = key.split('_')[1];
            }
            this.collections.suggestedLists[key] = value;
          }

          if (emitAction) {
            this.action.emit({action: 'executeImportedPreLoading', id: this.id, status: true});
          }
        },
          error => {
            if (emitAction) {
              this.action.emit({action: 'executeImportedPreLoading', id: this.id, status: true});
            }

            // view snackbar  for error load from wsrest available value of form
            this._zUtilitiesSrv.viewSnackBar('error', AVAILABLE_VALUE_FORM_ERROR);
          });
    }
    else {
      if (emitAction) {
        this.action.emit({action: 'executeImportedPreLoading', id: this.id, status: true});
      }
    }
  }

  /**
   * Event emit for view tab asset by button
   */
  /**
   * Campi del layout scelto per un contenuto incorporato (formConfig.additionalData, separati
   * da virgola), o null se il contenuto usa il layout effettivo dell'entità contenuta.
   */
  private chosenLayoutFields(fieldConfig: any): string[] | null {
    const raw = fieldConfig?.entityComponentFormConfig?.additionalData;
    if (typeof raw !== 'string' || !raw.trim()) {
      return null;
    }
    const names = raw.split(',').map(name => name.trim()).filter(name => !!name);
    return names.length ? names : null;
  }

  viewTabAsset(tab: number): void {
    this.action.emit({action: 'viewTabAsset', data: tab})
  }

  /**
   * Update Lookup Suggested List
   * @param {ILookupSearchEvent} event
   */
  updateLookupSuggestedElemsList(event: ILookupSearchEvent): void {

    // default BE filters for lookup (filter type: base)
    let filters = [];
    if (!!this.properties[event.fieldName]?.filters && this.properties[event.fieldName].filters.length !== 0) {
      filters = this.properties[event.fieldName].filters;
    }

    // filter imported by JS (type: base)
    if (!!this.properties[event.fieldName] && this.properties[event.fieldName].length !== 0) {
      if (!!this._zSdkSrv.getAdditionalFieldFilter(event.fieldName)) {
        if (filters.length !== 0) {
          filters = filters.concat('AND', [this._zSdkSrv.getAdditionalFieldFilter(event.fieldName)]);
        } else {
          filters = filters.concat([this._zSdkSrv.getAdditionalFieldFilter(event.fieldName)]);
        }
      }
    }

    // Rest lookup suggested list
    this._zLookupHttpSrv.getItemReferenceSearch(event.search, this.data.entityJcrName, event.fieldName, SINERGIA_ITEM_REFERENCE_LIMIT_FILTER, filters)
      .subscribe(responce => {
          this.collections.suggestedLists[event.fieldName] = responce;
        },
        error => {
          this.collections.suggestedLists[event.fieldName] = null;
        });
  }

  /**
   *
   * @param {any} event
   */
  executeLookupAction(event: any): void {
    switch (event.action.name) {
      case 'createItemLookup':
        // TODO ALEX: spostare (provare) gestione dello stato oin item-details
        const currentState = this._zStoreSrv.getClientState('current');

        // se activePath === 'lookup-create-new' visualizza snackbar con blocco
        if (currentState?.activePath.includes(LOOKUP_CREATE_NEW_PATH))  {
          this._zUtilitiesSrv.viewSnackBar('error', ERROR_MESSAGE_CREATE_NEW_LOOKUP);
          return;
        }

        // buffer the state
        this._zStoreSrv.bufferCurrentState();

        // set jcrUUIDOrigin parent in state item
        this._zStoreSrv.setItemStateParentItem('jcrUUIDOrigin', !!this.data.itemJCRUUID ? this.data.itemJCRUUID : null);
        // set textOrigin parent in state item
        this._zStoreSrv.setItemStateParentItem('textOrigin', event.search);
        // set entityName parent in state item
        this._zStoreSrv.setItemStateParentItem('entityName', this.data.entityJcrName);
        // set property name parent in state item
        this._zStoreSrv.setItemStateParentItem('property', event.fieldName);
        // set multeplicitu of poperty parent in state item
        this._zStoreSrv.setItemStateParentItem('multeplicity', this.properties[event.fieldName].multeplicity);

        // set store item = 'new'
        this._zStoreSrv.setItemState('id', 'create_new');
        // save entityName of Item in store
        this._zStoreSrv.setItemState('entityName', event.action.entityName);
        // go to create new item lookup
        this._sinergiaSrv.executeNavigate(LOOKUP_CREATE_NEW_PATH);
        break;
      case 'searchLookup':
        // buffer the state
        this._zStoreSrv.bufferCurrentState();

        // save entityName of Item in store
        this._zStoreSrv.setItemState('lookupEntityName', this.data.entityJcrName);
        this._zStoreSrv.setItemState('lookupPropertyName', event.fieldName);

        // emtities related to selected lookup
        const entities = this.properties[event.fieldName].entityComponentFormConfig.additionalData.split(',');

        // set entityName lookup
        // per singola entity entityName = propertyLookup_entityNameItem
        // per multiple entities entityName = propertyLookup_searchResult
        // The server may add published descendants not present in additionalData.
        const entityNameLookup = event.fieldName + '_' + NAME_ENTITY_SEARCH_RESULT;

        // set entityName in store
        this._zStoreSrv.setCurrentStateProperty('entityName', entityNameLookup);

        // build filters
        const filtersParameters = cloneDeep(DEFAULT_ENTITYS_FILTERS);
        filtersParameters.search = [];
        const entitiesFiters: Array<IFilter | string> = [];
        let search: IFilter;

        // generate filter for lookup
        for (const [index, entity] of entities.entries()) {
          // save filters rsql
          search = {} as IFilter;
          // entity filter
          search.id = 0;
          search.type = 'base';
          search.rsqlPF = 'entity';
          search.rsqlSF = entity;
          search.operator = '==';

          search.labelDataMultilingual = {} as IMultilingual;

          entitiesFiters.push(cloneDeep(search));
          // add logic operator
          if (index < entities.length - 1) {
            entitiesFiters.push('OR');
          }
        }

        filtersParameters.search = filtersParameters.search.concat([entitiesFiters] , 'AND');

        // add item default filter
        this._zClientSrv.generateDefaultFilterItem(filtersParameters);

        // Configured restrictions are read from the current property by the engine,
        // not copied into the editable sidebar (where they could be removed).

        // add filters from imported js type base
        if (!!this._zSdkSrv.getAdditionalFieldFilter(event.fieldName) && this._zSdkSrv.getAdditionalFieldFilter(event.fieldName).length !== 0) {
          filtersParameters.search = filtersParameters.search.concat('AND', [this._zSdkSrv.getAdditionalFieldFilter(event.fieldName)]);
        }

        // add genearl filter
        const filtersEntitySelected = this._zStoreSrv.getEntitysState(entityNameLookup);

        const idFilter = this._zClientSrv.generateIdFilter( !!filtersEntitySelected ? cloneDeep(filtersEntitySelected.search) : undefined);
        if (!!event.search) {
          search.id = idFilter;
          search.type =  GENERAL_ENTITY_FILTER;
          search.rsqlPF = GENERAL_ENTITY_FILTER;
          search.rsqlSF = event.search;
          search.operator = '==';
          search.labelDataMultilingual = {} as IMultilingual;
          filtersParameters.search = filtersParameters.search.concat('AND', [search]);
        }

        // set filter in store
        this._zStoreSrv.setEntitysState(entityNameLookup, filtersParameters);

        // navigate to lookup advanced search
        this._sinergiaSrv.executeNavigate(LOOKUP_ADVANCED_SEARCH_PATH);
        break;
    }
  }
}
