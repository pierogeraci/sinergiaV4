import {Component, Input, OnChanges, OnDestroy, OnInit, QueryList, SimpleChanges, ViewChildren} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';

// services
import {SinergiaStoreService} from '../../../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../../../../sinergia-common/services/sinergia-utilities.service';
import {WidgetItemService} from '../../services/widget-item.service';
import {SinergiaFormValidationService} from '../../../../../sinergia-common/services/sinergia-form-validation.service';
import {SinergiaSdkService} from '../../../../../sinergia-common/services/sinergia-sdk.service';
import {SinergiaFormCollectionService} from '../../../../../sinergia-common/services/sinergia-form-collection.service';

// components
import {SinergiaFormComponent} from '../../../../../sinergia-common/components/sinergia-form/sinergia-form.component';

// models
import {IEntityComponent, IEntityComponentCollection, IItem, ISubscriptionCollection} from '../../../../../../models';
import {IMPORTED_PRE_LOADING} from '../../../../config/config';

// ext lib
import {isEqual, keyBy, sortBy} from 'lodash';
import {reflowStylesForHiddenFields} from '../../../../../sinergia-common/utils/layout-hidden-fields';
import {noop} from 'rxjs';

@Component({
  selector: 'sinergia-item-details',
  templateUrl: './sinergia-item-details.component.html',
  styleUrls: ['./sinergia-item-details.component.scss']
})
export class SinergiaItemDetailsComponent implements OnChanges, OnInit, OnDestroy  {
  // item data
  @Input() itemData: IItem;
  @Input() sinergiaForm: UntypedFormGroup;

  @ViewChildren(SinergiaFormComponent) sinergiaFormsCmt!: QueryList<SinergiaFormComponent>;

  // subscriber collections
  subscriptionCollection: ISubscriptionCollection;
  // used language
  language: string;
  // item info: entityName, structured, asset....
  item: any;

  private itemPropertiesTmp: IEntityComponentCollection;

  // Lifecycle hooks - Angular  (fine)
  /**
   * Item details
   * @constructor
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {WidgetItemService} _zItemSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaFormCollectionService} _zFormCollectionSrv
   * @param {SinergiaSdkService} _zSdkSrv
   */
  constructor(private _zStoreSrv: SinergiaStoreService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zItemSrv: WidgetItemService,
              private _zFormValidationSrv: SinergiaFormValidationService,
              private _zFormCollectionSrv: SinergiaFormCollectionService,
              private _zSdkSrv: SinergiaSdkService) { // importedcode in preload e eventChangeListner

    this.subscriptionCollection = {} as ISubscriptionCollection;
    // get used language
    this.language = this._zLocaleSrv.getCurrentLanguage();
    // item's info
    this.item = {
      entityName: undefined, // id entity
      fieldsetList: undefined,
      fieldsetListStatus: undefined, // status of the panels
      properties: undefined, // IEntityComponentCollection prop config -> key: value
      formPreLoading: undefined
    };
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void { }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes?.itemData?.currentValue !== undefined) {
      if (!isEqual(changes.itemData.previousValue, changes.itemData.currentValue)) {
        this.processItemData();
      }
    }

    if(changes?.sinergiaForm?.currentValue !== undefined ) {
      if (!isEqual(changes.sinergiaForm.previousValue, changes.sinergiaForm.currentValue) && !!this.itemData) {
        const itemFormSubKey = 'item_' + this.itemData.data.jcrUUID;
        this._zItemSrv.unsubscribeItemForm(itemFormSubKey);
      }
    }
  }

  ngOnDestroy(): void {
    // .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  ///////////////////////////////////////////////////////////////////


  /**
   * Process item data and generate form
   */
  async processItemData(permissions = null): Promise<void> {
    if (!!permissions) {
      this.itemData.permissions = permissions;
    }
    // get item config
    this.item.entityName = this.itemData.data.entityJcrName;
    const entityConfig = this._zStoreSrv.getEntityConfig(this.item.entityName);

    const itemFormSubKey = 'item_' + this.itemData.data.jcrUUID;
    if (this._zItemSrv.isItemFormSubscribed(itemFormSubKey)) { // todo verificare se serve qui questo controllo o no
      this._zItemSrv.unsubscribeItemForm(itemFormSubKey);
    }

    /** expansion panels */
    this.item.fieldsetList =
      entityConfig.entityFieldsetList
        .map(elem => {
          const fields =
            elem.entityFieldsetComponentList
              .map(field => field.idEntityComponent);

          return {
            id: elem.id,
            name: elem.name,
            labelMultilingual: elem.labelMultilingual,
            fields: entityConfig.entityComponentList
              .filter(prop => fields.includes(prop.id) && this.itemData.permissions.visible.includes(prop.name)),
            expanded: true // default expanded -> set into js exapand or collapse accordion by sdkService
          };
        })
        .filter(elem => elem.fields.length !== 0)

        // todo ALEX & VIRGY testare se cosi sort funziona
        // sort by entityComponentFormConfig.order for fields of accordion
        .map(accordion => {
          // @ts-ignore
          accordion.fields =
            sortBy(accordion.fields, 'entityComponentFormConfig.order')
              .map(prop => prop.name);

          return accordion;
        });

    this.item.fieldsetListStatus =
      keyBy(this.item.fieldsetList
        .map(elem => {
          return {
            id: elem.id,
            status: false
          }
        }), 'id');

    // properties of the form, have no related properties and are visible
    // parent prop: simple, structured, asset and lookup (containedEntity <- gli asset)
    const formProperties: any =
      entityConfig.entityComponentList
        .filter(elem =>
            (elem.componentType === 'property' || elem.componentType === 'containedEntity') &&
            this.itemData.permissions.visible.includes(elem.name) &&
            (!!elem.entityComponentFormConfig || elem.name === 'title') &&
            elem.idComponentRelated === null // they are only father property
          // for test specific field/property
          // && elem.name==='dataora'
        );

    for (const property of formProperties) {
      if ((property.type === 'structure' || property.type === 'asset') && !property.entityComponentWidget) {
        property.entityComponentWidget = {type: property.type};
      }

      if (property.type === 'asset') {
        property.requiredAsset = this.itemData.requiredAsset[property.name];
      }
    }

    // set permission of the all form fields (simple, structured, asset, lookup)
    for (const prop of formProperties) {
      prop.permissions = this._zFormValidationSrv.setPropertyPermissions(prop.name, this.itemData.permissions);
    }

    // set item properties
    const properties = keyBy(formProperties, 'name');

    // excludes from the set the fields not present in the config for given status
    const propKeys = Object.keys(properties);
    for (const fieldset of this.item.fieldsetList) {
      fieldset.fields =
        fieldset.fields
          .filter(elem => propKeys.includes(elem));
    }

    /** for structure get entityComponentRelated list */
    formProperties
      .filter(prop =>
        prop.componentType === 'property' &&
        !!prop.entityComponentFormConfig &&
        prop.type === 'structure' &&
        !prop.entityComponentWidget?.type.includes('lookup') // excludes lookup fields
      )
      // get all related properties ( get all children )
      .map(structure => {
        structure.entityComponentRelated =
          entityConfig.entityComponentList
            .filter(prop =>
              prop.componentType === 'property' &&
              prop.idComponentRelated === structure.id
            )
            // add persmissions to structure's fields
            .map(prop => {
              prop.permissions = this._zFormValidationSrv.setPropertyPermissions((prop.entityComponentRelated as IEntityComponent).name + '_' + prop.name, this.itemData.permissions);
              return prop;
            });
        return structure;
      });

    /** for lookup (lookupMultipleCopy) get entityComponentRelated list */
    formProperties
      .filter(elem => elem.entityComponentWidget.type.includes('lookupMultipleCopy'))
      .map(lookup => {
          lookup.entityComponentRelated =
            entityConfig.entityComponentList
              .filter(prop =>
                prop.componentType === 'property' &&
                prop.idComponentRelated === lookup.id
              )
              .map(prop => {
                prop.permissions = this._zFormValidationSrv.setPropertyPermissions(lookup.name + '_' + prop.name, this.itemData.permissions);
                return prop;
              })
        })

   // campi nascosti dai permessi: i visibili scorrono senza buchi (D3). Le copie evitano di
   // modificare la configurazione condivisa nello store.
   for (const elem of entityConfig.entityFieldsetList) {
      const ids = elem.entityFieldsetComponentList.map(field => field.idEntityComponent);
      const ordered = sortBy(entityConfig.entityComponentList.filter(prop => ids.includes(prop.id)
        && (prop.componentType === 'property' || prop.componentType === 'containedEntity')
        && prop.idComponentRelated === null && !!prop.entityComponentFormConfig),
        'entityComponentFormConfig.order');
      const reflowed = reflowStylesForHiddenFields(
        ordered.map(prop => ({name: prop.name, style: prop.entityComponentFormConfig.style})),
        new Set(Object.keys(properties)));
      reflowed.forEach((style, name) => {
        if (!!properties[name]) {
          properties[name] = {...properties[name],
            entityComponentFormConfig: {...properties[name].entityComponentFormConfig, style}};
        }
      });
    }
   this.itemPropertiesTmp = properties;

    // TODO ALEX : valutare spostamento di elaborazione del asset qui

    /** Process imported changeEventListenerCode */
    for (const config of formProperties) {
      if (!!config.entityComponentFormConfig?.changeEventListenerCode) {
        config.entityComponentFormConfig.changeEventListenerCode = new Function(config.entityComponentFormConfig.changeEventListenerCode).bind(this);
      }
    }

    /** process preloading code */
    if (!!entityConfig[IMPORTED_PRE_LOADING]) {
      let AsyncFunction = Object.getPrototypeOf(async function(){}).constructor;
      this.item.formPreLoading = new AsyncFunction('args', entityConfig[IMPORTED_PRE_LOADING]).bind(this);
    }

    this.item.properties = this.itemPropertiesTmp;

    // check permissions for field title
    if (!!this.sinergiaForm.get('title')) {
      let disabled =
        properties['title'].multeplicity > 1 ? !properties['title'].permissions.addable : !properties['title'].permissions.writable;

      if (disabled) {
        if (this.sinergiaForm.get('title').enabled) {
          this.sinergiaForm.get('title').disable();
        }
      } else {
        if (this.sinergiaForm.get('title').disabled) {
          this.sinergiaForm.get('title').enable();
        }
      }
    }

    /** RECORD FORM & CONFIG in validation service */
    const key = 'item_' + (!!this.itemData.data.jcrUUID ?  this.itemData.data.jcrUUID : this.itemData.data.entityJcrName);
    this._zFormCollectionSrv.setForm(key, this.sinergiaForm);
    this._zFormCollectionSrv.setConfig(key, this.item.properties);
  }

  /**
   * Execute form's action
   * @param {any} event
   */
  async executeFormActions(event: any): Promise<void> {
    switch (event.action) {
      case 'viewTabAsset':
        this._zItemSrv.setselectedTab$(event.data);
        break;
      case 'executeImportedPreLoading':
        const itemFormSubKey = 'item_' + this.itemData.data.jcrUUID;
        if (this._zItemSrv.isItemFormSubscribed(itemFormSubKey) || !event.id) {
          return;
        }

        this.item.fieldsetListStatus[event.id].status = event.status;
        if (!event.status && this._zItemSrv.isItemFormSubscribed(itemFormSubKey)) {
          this._zItemSrv.unsubscribeItemForm(itemFormSubKey);
        }

        let numStatusFalse = 0;
        for (const [key, value] of Object.entries(this.item.fieldsetListStatus)) {
          if (!(value as any).status) {
            numStatusFalse++;
          }
        }

        if (numStatusFalse === 0) {
          // delete hidden FormControl
          for (const key of Object.keys(this.sinergiaForm.controls)) {
            if (!this.item.properties[key]) {
              this.sinergiaForm.removeControl(key);
            }
          }

          // Normalize the saved baseline before custom preloading code runs.
          // Initial widget values must not be confused with restored/user edits.
          this.initializePristineFormSnapshot();

          // execute preloadingForm code
          if (!!this.item.formPreLoading) {
            if (typeof this.item.formPreLoading === 'function') {
              try {
                await this.item.formPreLoading();
                // set current form values in the store after preloading execution
                this.storeCurrentFormValues();
              } catch (error) {
                noop();
              }
            }
          }

          // subscription to form value changes for store current item
          const itemFormSubscription =
            this.sinergiaForm.valueChanges
              .subscribe(event => {
                this.storeCurrentFormValues();
              });

          this._zItemSrv.setItemFormSubscription(itemFormSubKey, itemFormSubscription);

          /** check validation */
          // verify validation form for execute single action from entity
          const validationexEcuteSingleAction = this._zStoreSrv.getBuffer('executeSingleAction');
          // get required fields, exclude the property of the item header form
          if (validationexEcuteSingleAction !== undefined) {

            // check required
            if (!!validationexEcuteSingleAction && validationexEcuteSingleAction?.required?.length > 0) {
              let outcome = this._zFormValidationSrv.checkReqFormFieldValidity(this.sinergiaForm, this.item.properties, validationexEcuteSingleAction.required);

              if (!outcome.result) {
                if (!!outcome.description.message) {
                  this._zUtilitiesSrv.viewSnackBar('info', outcome.description.message);
                }

                // manage structure error list
                if (!!outcome.description.structureErrorList) {
                  for (let prop of Object.keys(outcome.description.structureErrorList)) {
                    if (outcome.description.structureErrorList[prop].length > 0) {
                        const key = 'item_' + (!!this.itemData.data.jcrUUID ?  this.itemData.data.jcrUUID : this.itemData.data.entityJcrName);
                      this._zFormCollectionSrv.setStructureErrorList(key + '_' + prop, outcome.description.structureErrorList[prop]);
                    }
                  }
                }
              }
            }

            this._zFormValidationSrv.checkFormValidity(this.sinergiaForm, this.item.properties);
          }
        }
        break;
    }
  }

  /**
   * Update changes of the form in the store current
   */
  private initializePristineFormSnapshot(): void {
    const original = this._zStoreSrv.getItemStore('original');
    const current = this._zStoreSrv.getItemStore('current');
    const wasUnmodified = !this.sinergiaForm.dirty && !!original && !!current &&
      isEqual(original.data, current.data);

    this.storeCurrentFormValues();
    if (wasUnmodified) {
      this._zStoreSrv.setItemStore('original', this._zStoreSrv.getItemStore('current'));
    }
  }

  storeCurrentFormValues(): void {
    // set form values
    for (const [key, formControl] of Object.entries(this.sinergiaForm.controls)) {
      if (this.item.properties[key]?.componentType === 'containedEntity' && this.item.properties[key]?.type === 'asset') {
        // an item with no asset yet has no entry in sinergiaFileAsset: create it
        if (!this.itemData.data.sinergiaFileAsset) {
          this.itemData.data.sinergiaFileAsset = {};
        }
        if (!this.itemData.data.sinergiaFileAsset[key]) {
          this.itemData.data.sinergiaFileAsset[key] = {
            assetList: [],
            entityJcrName: key,
            entityLabelMultilingual: this.item.properties[key]?.labelMultilingual
          };
        }
        this.itemData.data.sinergiaFileAsset[key].assetList = formControl.value
      } else {
        this.itemData.data[key] = formControl.value;
      }
    }

    this._zStoreSrv.setItemStore('current', this.itemData);
  }
}
