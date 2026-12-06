import {Component, EventEmitter, Input, Output, SimpleChanges} from '@angular/core';
import {UntypedFormControl} from '@angular/forms';
import {MatOptionSelectionChange} from '@angular/material/core';
import {MatAutocompleteTrigger} from '@angular/material/autocomplete';

// Base Field Component
import {SinergiaBaseFieldComponent} from '../../../sinergia-base-field/sinergia-base-field.component';

// services
import {SinergiaLookupUtilityService} from '../../services/sinergia-lookup-utility.service';
import {SinergiaFormValidationService} from '../../../../../../services/sinergia-form-validation.service';

// ext lib
import {asyncScheduler, of} from 'rxjs';
import {debounceTime, distinctUntilChanged, startWith, switchMap} from 'rxjs/operators';
import {isEqual} from 'lodash';

// models
import {IEntityData, ILookupAction, ILookupSearchEvent} from '../../../../../../../../models';
import {ADVANCED_SEARCH_LOOKUP} from '../../../../../../../sinergia-client/config/config';

@Component({
  selector: 'sinergia-lookup',
  templateUrl: './sinergia-lookup.component.html',
  styleUrls: ['./sinergia-lookup.component.scss']
})
export class SinergiaLookupComponent  extends SinergiaBaseFieldComponent {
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

  /**
   * @constructor
   * @param {SinergiaLookupUtilityService} _zLookupUtilitySrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   */
  constructor(private _zLookupUtilitySrv: SinergiaLookupUtilityService,
              private _zFormValidationSrv: SinergiaFormValidationService) {
    super();

    // lookup spinner
    this.spinnerStatus = true;
    // lookup input form control
    this.lookupFormCtl = new UntypedFormControl('');
    // action for view advanced seach
    this.avancedSearchLookupAction = ADVANCED_SEARCH_LOOKUP;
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
    // init suggestedList
    this.createSubscriptionLookup();

    // process actions
    if (this.config.permissions.writable) {

      // initialize lookupActionCollection for field
      this.lookupActions = [];

      // add action insert new for autocomplete COPY (copia per valore)
      if (this.config.entityComponentWidget.type === 'lookupSingleCopy') {

        if (!this.config.additionalFieldsConfig?.hiddenInsertAction) {
          // multeplicity = 1 add action insertValueLookup base writable permission
          if (this.config.multeplicity === 1) {
            this.lookupActions.push(
              {
                name: 'insertValueLookup',
                labelMultilingual: {
                  it: 'Inserisci ',
                  en: 'Insert '
                },
                entityName: null
              });
          }
          else if (this.config.permissions.addable) { // multeplicity > 1 add action insertValueLookup base addable permission
            this.lookupActions.push(
              {
                name: 'insertValueLookup',
                labelMultilingual: {
                  it: 'Inserisci ',
                  en: 'Insert '
                },
                entityName: null
              });
          }
        }
      }
      else { // lookupSingle
        // add action create new for autocomplete reference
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
      }
    }
  }

  /**
   * Create subscription for lookup input
   */
  createSubscriptionLookup(): void {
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
          this.spinnerStatus = true;
          // emit search event
          this.search.emit({fieldName: this.config.name, search: responce as string});
        }
        else {
          this.suggestedList = null;
          this.lookupFormCtl.setValue(null);
        }
      });
  }

  // Actions - start /////////////////////////////////////////////////////
  /**
   * Insert 'create new' action into lookupActions
   * @param {IEntityData} entityConfig
   */
  addCreateActionToLookupCollection(entityConfig: IEntityData): void {
    // verifico se ho il permesso di creare quella entity.
    if (!entityConfig || entityConfig.creatable !== '1')  {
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
   * Execute action from lookup
   * @param {MatOptionSelectionChange} event
   * @param {ILookupAction} action
   */
  executeLookupAction(event: MatOptionSelectionChange, action: ILookupAction): void {
    if (!!event.isUserInput) {
      switch (action.name) {
        case 'createItemLookup':
          this.action.emit({fieldName: this.config.name, action, search: !!this.lookupFormCtl.value ? this.lookupFormCtl.value : null})
          break;
        case 'insertValueLookup': // insert value of the selected
          this.insertNewItemLookup();
          break;
        case 'searchLookup':
          this.action.emit({fieldName: this.config.name, action, search: this.lookupFormCtl.value});
          break;
      }
    }
  }

  /**
   * Forced insert new value for lookup field for copy
   */
  insertNewItemLookup(): void {
    const value = this.lookupFormCtl.value;

    if (typeof value === 'string' && !!value) {
      // create object to add a lookup
      const data = {
        repr: value,
        isNew: true
      };

      if (this.config.multeplicity === 1) {
        this.formCtl.setValue([data]);
      }
      else {
        let tmpList = this.formCtl.value;
        if (!tmpList) {
          tmpList = [];
        }

        // verify exist duplicates
        for (const tmpElem of tmpList) {
          // check for copy
          if (isEqual(tmpElem.repr, data.repr)) {
            return;
          }
        }
        tmpList.push(data);
        this.formCtl.setValue(tmpList);
      }
    }
  }
  // Action - end ////////////////////////////////////////////////////////

  /**
   * Remove element from aufocomplete field
   * @param {any} elem - elem to remove
   * @param {MatAutocompleteTrigger} triggerAutocomplete - for close autocomplete panel
   * @param {any} inputFieldAutocomplete - for close autocomplete panel
   */
  removeSelectedItem(elem: any, triggerAutocomplete: MatAutocompleteTrigger, inputFieldAutocomplete: any): void {
    // multiplicity =  1 set value null in form
    if (this.config.multeplicity === 1) {
      this.formCtl.setValue(null);
    }
    else { // multiplicity > 1 delete elem into array
      // lookup copy
      if (this.config.entityComponentWidget.type.includes('Copy')) {
        this.formCtl.setValue(
          this.formCtl.value
            .filter(item => item.repr !== elem.repr)
        );
      }
      else { // lookup reference
        this.formCtl.setValue(
          this.formCtl.value
            .filter(item => item.jcrUUID !== elem.jcrUUID)
        );
      }

    }

    // close autocomplete panel
    this.closePanel(triggerAutocomplete, inputFieldAutocomplete);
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
   * View info in switchDefault case (simple string, string[], and obj with key title)
   * @param value - value of the item to show
   */
  viewAsText(value: any): string | boolean | number {
    return this._zFormValidationSrv.getFieldValue(value);
  }

  /**
   * Add selected element into autocomplete
   * @param {MatOptionSelectionChange} event
   * @param {any} elem - elem to remove
   */
  selectItem(event: MatOptionSelectionChange, elem: any): void {
    if (!!event.isUserInput) {
      // set property for new item
      elem.isNew = true;

      // molteplicity === 1
      if (this.config.multeplicity === 1) {

        // lookup per copy copia il valore del campo repr nel locale corrente + isNew
        if (this.config.entityComponentWidget.type === 'lookupSingleCopy') {
          this.formCtl.setValue([{
            repr: elem.repr[this.language],
            isNew: elem.isNew
          }]);
        }
        else { // lookup per riferimento copia l'oggetto
          this.formCtl.setValue([elem]);
        }
      }
      else if (this.config.multeplicity > 1) {  // molteplicity === n
        let tmpList = this.formCtl.value;
        if (!tmpList) {
          tmpList = [];
        }
        // lookup per copy copia il valore del campo repr nel locale corrente
        if (this.config.entityComponentWidget.type === 'lookupSingleCopy') {
          elem = {
            repr: elem.repr[this.language],
            isNew: elem.isNew
          };
        }

        // Check if there are any duplicates
        for (const tmpElem of tmpList) {
          // check for reference copy
          if (this.config.entityComponentWidget.type !== 'lookupSingleCopy' && isEqual(tmpElem.jcrUUID, elem.jcrUUID)) {
            return;
          }
          else { // check for value copy
            if (isEqual(tmpElem.repr, elem.repr)) {
              return;
            }
          }
        }

        // elem added to the list
        tmpList.push(elem);
        this.formCtl.setValue(tmpList);
      }
    }
  }

  /**
   * Close panel of autocomplete component
   * @param {MatAutocompleteTrigger} triggerAutocomplete
   * @param {any} inputFieldAutocomplete
   */
  closePanel(triggerAutocomplete: MatAutocompleteTrigger, inputFieldAutocomplete: any): void {
    asyncScheduler.schedule(() => {
      inputFieldAutocomplete.blur();
      triggerAutocomplete.closePanel();
    });
  }
}
