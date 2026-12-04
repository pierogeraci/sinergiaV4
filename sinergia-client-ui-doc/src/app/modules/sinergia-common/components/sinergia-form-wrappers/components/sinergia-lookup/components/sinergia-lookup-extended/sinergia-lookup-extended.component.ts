import {Component, EventEmitter, Input, Output, SimpleChanges} from '@angular/core';
import {UntypedFormControl} from '@angular/forms';
import {MatDialog} from "@angular/material/dialog";
import {MatTableDataSource} from "@angular/material/table";
import {MatOptionSelectionChange} from "@angular/material/core";

// components
import {SinergiaStructureFormComponent} from '../../../sinergia-structure/components/sinergia-structure-form/sinergia-structure-form.component';
import {SinergiaBaseFieldComponent} from '../../../sinergia-base-field/sinergia-base-field.component';

// services
import {SinergiaLookupUtilityService} from '../../services/sinergia-lookup-utility.service';
import {SinergiaFormValidationService} from '../../../../../../services/sinergia-form-validation.service';

// models
import {
  IEntityComponent, IEntityData, ILookupAction, ILookupSearchEvent, IStructureElement, StructureElement
} from '../../../../../../../../models';
import {ADVANCED_SEARCH_LOOKUP, NAME_ENTITY_SEARCH_RESULT} from '../../../../../../../sinergia-client/config/config';
import {sortByTableConfigOrder} from '../../../../../../../sinergia-client/components/sinergia-table-cell/sinergia-table-columns';
import {ZW_COMMON_ACTIONS_ICON_BUTTON_COL_CONFIG} from '../../../../config/config';

// ext lib
import {of} from 'rxjs';
import {debounceTime, distinctUntilChanged, startWith, switchMap} from 'rxjs/operators';
import {cloneDeep, isEqual, keyBy} from 'lodash';

@Component({
  selector: 'sinergia-lookup-extended',
  templateUrl: './sinergia-lookup-extended.component.html',
  styleUrls: ['./sinergia-lookup-extended.component.scss']
})

export class SinergiaLookupExtendedComponent extends SinergiaBaseFieldComponent {
  // autocomplete suggested list
  @Input() suggestedList: any[];
  // search event
  @Output() search: EventEmitter<ILookupSearchEvent> = new EventEmitter<ILookupSearchEvent>();
  // action event
  @Output() action: EventEmitter<any> = new EventEmitter<any>();

  // lookup actions
  lookupActions: ILookupAction[];
  // action for view advanced search
  avancedSearchLookupAction: ILookupAction;
  // lookup spinner status
  spinnerStatus: boolean;
  // lookup form control
  lookupFormCtl: UntypedFormControl;
  // lookup info: data, config & other
  lookup: IStructureElement;

  /**
   * @constructor
   * @param {MatDialog} _matDialog
   * @param {SinergiaLookupUtilityService} _zLookupUtilitySrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   */
  constructor(private _matDialog: MatDialog,
              private _zLookupUtilitySrv: SinergiaLookupUtilityService,
              private _zFormValidationSrv: SinergiaFormValidationService) {
    super();

    // lookup spinner
    this.spinnerStatus = true;
    // lookup input form control
    this.lookupFormCtl = new UntypedFormControl('');
    // action for view advanced seach
    this.avancedSearchLookupAction = ADVANCED_SEARCH_LOOKUP;

    // process structured config for form & table
    this.lookup = new StructureElement();
    this.lookup.source = new MatTableDataSource<any>();
  }

  // // Lifecycle hooks - Angular  (start)
  /**
   * @param changes
   */
  ngOnChanges(changes: SimpleChanges) {
    if (!!changes?.config?.currentValue) {
      if (!isEqual(changes.config.previousValue, changes.config.currentValue)) {
        this.processConfig();
      }
    }

    if (!!changes?.formCtl?.currentValue) {
      if (!isEqual(changes.formCtl.previousValue, changes.formCtl.currentValue)) {
        this.lookup.source.data = this.formCtl.value;

        // check formCtl status and set lookupFormCtl's status
        if(!!this.formCtl.disabled) {
          this.lookupFormCtl.disable();
        } else {
          this.lookupFormCtl.enable();
        }
      }

      if (!!this.subscriptionCollection['formCtrlStatusChanges']) {
        this.subscriptionCollection['formCtrlStatusChanges'].unsubscribe();
      }

      // set subscribe to status change of formCtrl
      this.subscriptionCollection['formCtrlStatusChanges'] =
        this.formCtl.statusChanges
          .subscribe(response => {
            // set input lookupFormCtl enable/disabled
            if(!!this.formCtl.disabled) {
              this.lookupFormCtl.disable();
            } else {
              this.lookupFormCtl.enable();
            }
          });
    }

    if (!!changes?.suggestedList) {
      this.spinnerStatus = false;
      this.suggestedList = changes?.suggestedList.currentValue;
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
  * Process config
  */
  processConfig(): void {
    /** Lookup */
    /* Identification of the lookups
    sing - copy:    elem.tyle = 'string'        && WC.type = 'lookupSingleCopy' (solo per copy ho voce nel mat-outocomplete inserisci per aggiungere chip con valore inserito nel campo di input)
    sing - rif:     elem.type = 'weakreference' && WC.type = 'lookupSingle'

    mult - copy     elem.tyle = 'structure'     && WC.type = 'lookupMultipleCopy' (solo per copy ho il pulsante(button sotto la tabella) inserisci per aprire matDialog con form)
    mult - rif      elem.tyle = 'weakreference' && WC.type = 'lookupMultiple'
    */
    // init suggestedList
    this.createSubscriptionLookup(this.config);

    // initialize lookupActionCollection for field
    this.lookupActions = [];

    // add action insert new for autocomplete COPY (copia per riferimento)
    if (this.config.entityComponentWidget.type === 'lookupMultiple') {

      if (this.config.entityComponentFormConfig.creatableAction === '1') {
        let entities = [];
        if (!!this.config.entityComponentFormConfig.additionalData && !this.config.additionalFieldsConfig?.hiddenCreateAction) {
          entities = this.config.entityComponentFormConfig.additionalData.split(',');
        }

        for (const entity of entities) {
          let entityConfig = this._zLookupUtilitySrv.getAdditionalConfig(entity);
          this.addCreateActionToLookupCollection(entityConfig);
        }
      }

      // get configuration
      this.setLookupRefConfig();

    } else {  // lookup multiple copy

      // get configuration
      // in the table display all those fields that are in entityComponentRelated
      // @ts-ignore
      this.lookup.tableConfig =
        keyBy(
         (this.config.entityComponentRelated as IEntityComponent[])
           .map(elem => ({
             name: elem.name,
             type: elem.type,
             labelMultilingual: elem.labelMultilingual,
             searchable: elem.searchable,
             order: elem.order,
             datePattern: elem.entityComponentWidget && elem.entityComponentWidget.datePattern ? elem.entityComponentWidget.datePattern : null
           })), 'name');

      this.lookup.displayedColumns =
        (this.config.entityComponentRelated as IEntityComponent[])
          .map(relprop => relprop.name);

      this.lookup.formConfig =
        (this.config.entityComponentRelated as IEntityComponent[])
          .filter(relProp => !!relProp.entityComponentFormConfig && relProp.permissions.visible);

      // check if need add del item col for lookupMultiple with multeplicity === 1 verify permission writable
      if ( this.config.multeplicity === 1 && this.config.permissions.writable) {
        const actionconfig = cloneDeep(ZW_COMMON_ACTIONS_ICON_BUTTON_COL_CONFIG);
        // @ts-ignore
        actionconfig.key = 'remove';
        // @ts-ignore
        actionconfig.icon = 'delete';
        // @ts-ignore
        actionconfig.type = 'actionIcon';
        // @ts-ignore
        this.lookup.tableConfig.remove = actionconfig;
        // @ts-ignore
        this.lookup.displayedColumns.push('remove');
      }

      // check if need add del item col for lookupMultiple with multeplicity === n verify permission addable & removable
      if ( this.config.multeplicity > 1 && (this.config.permissions.addable || this.config.permissions.removable)) {
        const actionconfig = cloneDeep(ZW_COMMON_ACTIONS_ICON_BUTTON_COL_CONFIG);
        // @ts-ignore
        actionconfig.key = 'remove';
        // @ts-ignore
        actionconfig.icon = 'delete';
        // @ts-ignore
        actionconfig.type = 'actionIcon';
        // @ts-ignore
        this.lookup.tableConfig.remove = actionconfig;
        // @ts-ignore
        this.lookup.displayedColumns.push('remove');
      }
    }
  }

  /**
  * Process lookup config for reference lookup
  */
  setLookupRefConfig(): void {
    // get property permissions for lookup multiple property
    let entityName = this.config.entityComponentFormConfig.additionalData.split(',');

    // se una sola entity recupero la configurazione
    if (entityName.length === 1) {
      const entityConfig = this._zLookupUtilitySrv.getAdditionalConfig(entityName[0]);
      this.setLookupMultipleReferenceTableConfiguration(entityConfig);
    }
    // se è più di una entity selezionata la config di searchResult
    else {
      // const entityConfig = this._zEntitySrv.getEntityConfiguration(NAME_ENTITY_SEARCH_RESULT);
      const entityConfig = this._zLookupUtilitySrv.getAdditionalConfig(NAME_ENTITY_SEARCH_RESULT);
      this.setLookupMultipleReferenceTableConfiguration(entityConfig);
    }
  }


   /**
    * Insert 'create new' action into lookupActions
    * @param {IEntityData} entityConfig
  */
  addCreateActionToLookupCollection(entityConfig: IEntityData): void {

   // verifico se ho il permesso di creare quella entity.
   if (entityConfig.creatable !== '1')  {
     return;
   }

  // per lookup con molteplicità > 1 per creare nuovo bisogna avere il permesso addable
   if (this.config.multeplicity > 1 &&  !this.config.permissions.addable) {
     return;
   }

   this.lookupActions.push(
     {
       name: 'createItemLookup',
       labelMultilingual: {
         it: 'Crea nuovo ' + entityConfig.labelMultilingual['it'],
         en: 'Create new ' + entityConfig.labelMultilingual['en']
       },
       entityName: entityConfig.name
     });
  }

  /**
   * Method that maps the value selected by autocomplete to be displayed in the input
   * @param {any} option Valore selezionato
   * @returns {string} Restituisce il valore della property desc del oggetto selezionato
   */
  displaySelectedValue = option => {
    if (typeof option === 'string') {
      return option;
    }
    else {
      return this._zFormValidationSrv.getFieldValue(option) as string;
    }
  }

  /**
   * Event closed autocomplete lookup call method createSubscriptionLookup for initialize subscription
   * @param {any} inputFieldAutocomplete
   */
  closeAutocompleteLookup(inputFieldAutocomplete: any): void {
    this.lookupFormCtl.setValue(null);
    inputFieldAutocomplete.value = '';
    inputFieldAutocomplete.blur();
  }

   /**
    * Create subscription for lookup input
    * @param {IEntityComponent} field
    */
   createSubscriptionLookup(field: IEntityComponent): void {
     this.lookupFormCtl.valueChanges
         .pipe(
           startWith(''),
            // delay emits
           debounceTime(500),
            // pass distinct value
           distinctUntilChanged(),
            // uso switch map cosi cancello evento subscribed precedente, prima di creare nuovo
           switchMap(search => of(search))
         )
       .subscribe(responce => {
         if (!!responce && typeof responce !== 'object') {
           // view spinner
           // this.spinnerStatus = true;
           // emit search event
           this.search.emit({fieldName: this.config.name, search: responce as string});
         }
         else {
           this.suggestedList = null;
           this.lookupFormCtl.setValue(null);
         }
       });
   }

  /**
   * View info in switchDefault case (simple string, string[], and obj with key title)
   * @param value - value of the item to show
   */
  viewAsText(value: any): string | boolean | number {
    return this._zFormValidationSrv.getFieldValue(value);
  }

  /**
   * Add selected element into autocomplete Multiple
   * @param {string} col
   * @param {any} item - elem to remove
   */
  executeTableIconAction(col: any, item: any): void {
    switch (col) {
      case 'remove':
        for (const [index, elem] of this.lookup.source.data.entries()) {
          if (isEqual(item, elem)) {
            const tmplist = this.lookup.source.data;
            tmplist.splice(index, 1);
            this.lookup.source.data = tmplist;
            this.formCtl.setValue(this.lookup.source.data);
          }
        }
        break;
    }
  }

  /**
   * execute autocomplete action
   * @param {MatOptionSelectionChange} event
   * @param {ILookupAction} action
   */
  executeLookupAction(event: MatOptionSelectionChange, action: ILookupAction): void {
    if (!!event.isUserInput) {
      switch (action.name) {
        case 'createItemLookup':
          this.action.emit({fieldName: this.config.name, action, search: !!this.lookupFormCtl.value ? this.lookupFormCtl.value : null})
          break;
        case 'searchLookup':
          this.action.emit({fieldName: this.config.name, action, search: this.lookupFormCtl.value});
          break;
      }
    }
  }

  /**
   * Set the configuration for multiple reference lookup
   * @param {IEntityData} entityConfig
   */
  setLookupMultipleReferenceTableConfiguration(entityConfig: IEntityData): void {
    this.lookup.tableConfig =
      keyBy(sortByTableConfigOrder(entityConfig.entityComponentList
        .filter(elem => elem.entityComponentTableConfig !== null &&
          elem.entityComponentTableConfig.lookupTableColumn === '1'))
        .map(
          elem => {
            const prop = {
              name: elem.name
            } as any;

            // NOTA!!!
            // esclusione: solo per il type date verra consultato 'entityComponentWidget' per prendere la property 'datePattern'
            if (elem.type === 'datetime') {
              if (elem.entityComponentWidget && elem.entityComponentWidget.datePattern) {
                prop.datePattern = elem.entityComponentWidget.datePattern;
              }
              else {
                prop.datePatter = null;
              }
            }

            // controllo if elem has related elem
            if (elem.idComponentRelated && !isNaN(elem.idComponentRelated)) {
              prop.componentRelatedName = elem.name;
              // get config of related property name
              prop.name = (elem.entityComponentRelated as IEntityComponent).name;
            }

            return Object.assign(prop, elem.entityComponentTableConfig);
          }), 'name');

    // A reference must remain identifiable even when no lookup columns are configured.
    if (Object.keys(this.lookup.tableConfig).length === 0) {
      this.lookup.tableConfig = {
        repr: {name: 'repr', type: 'string', labelMultilingual: {it: 'Riferimento', en: 'Reference'}}
      } as any;
    }
    this.lookup.displayedColumns =
      (Object.values(this.lookup.tableConfig) as any)
        .map(elem => elem.name);

    // check if need add del item col for lookupMultiple with multeplicity === 1 verify permission writable
    if ( this.config.multeplicity === 1 && this.config.permissions.writable) {
      const actionconfig = cloneDeep(ZW_COMMON_ACTIONS_ICON_BUTTON_COL_CONFIG);
      // @ts-ignore
      actionconfig.key = 'remove';
      // @ts-ignore
      actionconfig.icon = 'delete';
      // @ts-ignore
      actionconfig.type = 'actionIcon';
      // @ts-ignore
      this.lookup.tableConfig.remove = actionconfig;
      // @ts-ignore
      this.lookup.displayedColumns.push('remove');
    }

    // check if need add del item col for lookupMultiple with multeplicity === n verify permission addable & removable
    if ( this.config.multeplicity > 1 && (this.config.permissions.addable || this.config.permissions.removable)) {
      const actionconfig = cloneDeep(ZW_COMMON_ACTIONS_ICON_BUTTON_COL_CONFIG);
      // @ts-ignore
      actionconfig.key = 'remove';
      // @ts-ignore
      actionconfig.icon = 'delete';
      // @ts-ignore
      actionconfig.type = 'actionIcon';
      // @ts-ignore
      this.lookup.tableConfig.remove = actionconfig;
      // @ts-ignore
      this.lookup.displayedColumns.push('remove');
    }
  }

  /**
  * Add selected element into autocomplete Multiple
  * @param {MatOptionSelectionChange} event
  * @param {any} elem - elem to remove
  */
  selectItem(event: MatOptionSelectionChange, elem: any): void {
   if (!!event.isUserInput) {
     // clear input field '_autocomplete'
     this.lookupFormCtl.setValue('');
     // insert new element into lookupMultipleReference
     if (this.config.entityComponentWidget.type === 'lookupMultiple') {
       // mark elem 'isNew'
       elem.isNew = true;
       // molteplicity === 1
       if (this.config.multeplicity === 1) {
         this.lookup.source.data = [];
         // set value into datasource table lookup
         this.lookup.source.data = this.lookup.source.data.concat(elem);
         // set value into itemDetails form
         this.formCtl.setValue(this.lookup.source.data);
       }
       // molteplicity === n
       else if (this.config.multeplicity > 1) {
         // if not already selected add elem
         const list = this.lookup.source.data;
         for (const record of list) {
           // elem already selected
           if (isEqual(record.jcrUUID, elem.jcrUUID)) {
             return;
           }
         }
         // set value into datasource table lookup
         this.lookup.source.data = this.lookup.source.data.concat(elem);
         // set value into itemDetails form
         this.formCtl.setValue(this.lookup.source.data);
       }
     }
     // insert new element into lookupMultipleReference
     else if (this.config.entityComponentWidget.type === 'lookupMultipleCopy') {
       // costruisco nuovo oggetto mappato con key => entityFormConfig.additionalData se esiste
       // associo a value[formField.name] il valore dell'elemento selezionato del campo formField.entityComponentFormConfig.additionalData
       // se in additional data non c'è nulla non valorizzo quel campo.
       const value = {} as any;
       for (const formField of this.lookup.formConfig) {
         if (!!formField.entityComponentFormConfig?.additionalData) {
           if (typeof elem[formField.entityComponentFormConfig.additionalData] === 'object' &&
             !!elem[formField.entityComponentFormConfig.additionalData]?.repr) {
             value[formField.name] = elem[formField.entityComponentFormConfig.additionalData].repr[this.language];
           }
           else {
             value[formField.name] = elem[formField.entityComponentFormConfig.additionalData];
           }
         }
       }
       // molteplicity === 1
       if (this.config.multeplicity === 1) {
         // if not already selected add elem
         const elementList = cloneDeep(this.lookup.source.data);
         if (!!elementList) {
           if (!!elementList[0].structuredJcrUUID) {
             delete elementList[0].structuredJcrUUID;
           }
           if (!!elementList[0].isNew) {
             delete elementList[0].isNew;
           }
           if (isEqual(elementList[0], value)) {
             return;
           }
         }
         this.lookup.source.data = [];
         // mark elem 'isNew'
         value.isNew = true;
         // set value into datasource table lookup
         this.lookup.source.data = this.lookup.source.data.concat(value);
         // set value into itemDetails form
         this.formCtl.setValue(this.lookup.source.data);
       }
       // molteplicity === n
       else if (this.config.multeplicity > 1) {
         // if not already selected add elem
         const list = cloneDeep(this.lookup.source.data);
         for (const record of list) {
           // elem already selected
           if (!!record.structuredJcrUUID) {
             delete record.structuredJcrUUID;
           }
           if (!!record.isNew) {
             delete record.isNew;
           }
           if (isEqual(record, value)) {
             return;
           }
         }

         // mark elem 'isNew'
         value.isNew = true;
         // set value into datasource table lookup
         this.lookup.source.data = this.lookup.source.data.concat(value);
         // set value into itemDetails form
         this.formCtl.setValue(this.lookup.source.data);
       }
     }
   }
  }

  /**
  * Open dialog for new structured properties
  */
  addLookupMultileCopyData(): void {
    const lookupMultipleWritable =
      (this.config.entityComponentRelated as IEntityComponent[])
        .filter(prop => prop.permissions.visible)
        .map(prop => prop.name);

    const strPropFormRef = this._matDialog.open(SinergiaStructureFormComponent, {
       data: {
         title: this.config.labelMultilingual[this.language],
         properties: keyBy(this.lookup.formConfig, 'name'),
         entityName: null,
         itemJCRUUID: null,
         permissions: {writable: lookupMultipleWritable}
       }
    });

    // add new str data to list
    strPropFormRef.afterClosed()
      .subscribe(newStrElem => {
        if (newStrElem) {
          // initialize data table
          if (!this.lookup.source.data) {
            this.lookup.source.data = [];
          }

          // check for duplicates
          const tmpList = cloneDeep(this.lookup.source.data);
          for (const elem of tmpList) {
            if (!!elem.structuredJcrUUID) {
              delete elem.structuredJcrUUID;
            }
            if (!!elem.isNew) {
              delete elem.isNew;
            }
            if (isEqual(elem, newStrElem)) {
              return;
            }
          }
          newStrElem.isNew = true;

          // set value for boolean
          const booleanFields = this.lookup.formConfig.filter(elem => elem.type === 'boolean');
          if (!!booleanFields && booleanFields.length !== 0) {
            this._zFormValidationSrv.transformBooleanString(booleanFields, newStrElem, false);
          }

          // se non ci sono uguali aggiungo
          const list = this.lookup.source.data.concat(newStrElem);
          this.lookup.source.data = list;
          this.formCtl.setValue(this.lookup.source.data);
        }
      });
  }

  /**
   * Display button add lookup multiple copy
   */
  isAddableLookupMultipleCopy(): boolean {
    return this.config.entityComponentWidget.type === 'lookupMultipleCopy' &&
      (this.config.multeplicity > 1 && this.config.permissions.addable || this.config.multeplicity === 1 && this.config.permissions.writable);
  }
}
