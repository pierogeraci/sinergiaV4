import {Component, Input, OnInit, SimpleChanges, ViewChild} from '@angular/core';
import {ENTER} from '@angular/cdk/keycodes';
import {UntypedFormControl} from '@angular/forms';
import {MatOptionSelectionChange} from '@angular/material/core';
import {MatAutocompleteTrigger} from '@angular/material/autocomplete';

// services
import {SinergiaFormValidationService} from '../../../../services/sinergia-form-validation.service';

// components
import {SinergiaBaseFieldComponent} from '../sinergia-base-field/sinergia-base-field.component';

// ext lib
import {asyncScheduler} from 'rxjs';
import {isEqual} from 'lodash';
import {startWith} from 'rxjs/operators';

// models
import {ISubscriptionCollection} from '../../../../../../models';

@Component({
  selector: 'sinergia-autocomplete',
  templateUrl: './sinergia-autocomplete.component.html',
  styleUrls: ['./sinergia-autocomplete.component.scss']
})
export class SinergiaAutocompleteComponent extends SinergiaBaseFieldComponent implements OnInit {
  @ViewChild('triggerAutocompleteInput', {static: false}) triggerAutocompleteInput: any;
  @ViewChild('inputFieldAutocomplete', {static: false}) inputFieldAutocomplete: any;

  // autocomplete suggested list
  @Input() suggestedList: any[];
  // list to view into autocomplete panel
  autocompleteListToView: any[];

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // autocomplete form control
  autocompleteFormCtl: UntypedFormControl;

  readonly separatorKeysCodes: number[] = [ENTER];

  /**
   * @constructor
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   */
  constructor(private _zFormValidationSrv: SinergiaFormValidationService) {
    super();

    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;

    // lookup input form control
    this.autocompleteFormCtl = new UntypedFormControl('');
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void { }

  /**
   * @param changes
   */
  ngOnChanges(changes: SimpleChanges) {
    // if (!!changes?.config?.currentValue) {
    //   if (!isEqual(changes.config.previousValue, changes.config.currentValue)) {
    //
    //   }
    // }

    if (!!changes?.formCtl?.currentValue) {
      if (!isEqual(changes.formCtl.previousValue, changes.formCtl.currentValue)) {
        this.autocompleteFormCtl.setValue(this.formCtl.value);

        if (!!this.subscriptionCollection.formCtl) {
          this.subscriptionCollection.formCtl.unsubscribe();
        }
        // set subscription for formCtl valueChanges
        this.subscriptionCollection.formCtl =
          this.formCtl.valueChanges
            .pipe(startWith(''))
            .subscribe(response => {
              if (!response && !!this.suggestedList) {
                this.autocompleteListToView = this.suggestedList.concat();
              }
            });
      }
    }

    if (!!changes?.suggestedList?.currentValue) {
      if (!isEqual(changes.suggestedList.previousValue, changes.suggestedList.currentValue)) {
        this.autocompleteListToView = this.suggestedList;

        if (!!this.subscriptionCollection.autocompleteValueChanges) {
          this.subscriptionCollection.autocompleteValueChanges.unsubscribe();
        }
        // set subscription for autocompleteValueChanges
        this.subscriptionCollection.autocompleteValueChanges =
          this.autocompleteFormCtl.valueChanges
            .pipe(startWith(''))
            .subscribe(response => {
              if ((!!response || response === '') && !!this.suggestedList) {
                this.autocompleteListToView =
                  this.suggestedList
                    .filter(
                      elem => !!elem.value[this.language] &&
                        elem.value[this.language]?.toLowerCase().indexOf(!!response ? response.toString().toLowerCase() : response) !== -1);
              }
            });
      }
    }
  }

  ngOnDestroy(): void {
    // .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Check if selected value exist
   * @returns (boolean) verification result
   */
  isSelectedElements(): boolean {
    if (!!this.formCtl) {
      return !!this.formCtl.value;
    }
    return false;
  }

  /**
   * View info in switchDefault case (simple string, string[], and obj with key title)
   * @param value - value of the item to show
   */
  viewAsText(value: any): string | boolean | number {
    return this._zFormValidationSrv.getFieldValue(value);
  }

  /**
   * Remove element from aufocomplete field
   * @param {any} elem - elem to remove
   */
  removeItemFormAutocomplete(elem: any): void {
    // multiplicity =  1 set value null in form
    if (this.config.multeplicity === 1) {
      this.formCtl.setValue(null);
    }
    // multiplicity > 1 delete elem into array
    else if (this.config.multeplicity > 1) {
      this.formCtl.setValue(
        this.formCtl.value
          .filter(item => item.key !== elem.key)
      );
    }
    // close autocomplete panel
    this.closePanel(this.triggerAutocompleteInput, this.inputFieldAutocomplete.nativeElement);

    this.formCtl.markAsDirty();

  }

  /**
   * Clear Input for MatChip
   * @param {any} input
   */
  clearInputForMatChip(input: any): void {
    if (!!input) {
      input.value = '';
      this.autocompleteFormCtl.setValue('');
    }
  }

  /**
   * Event closed autocomplete reset initial list
   * @param {any} inputFieldAutocomplete
   */
  closeAutocomplete(inputFieldAutocomplete: any): void {
    inputFieldAutocomplete.value = '';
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
   * Add selected element into autocomplete Multiple
   * @param {MatOptionSelectionChange} event
   * @param {any} elem - elem to remove
   */
  selectItemForAutocomplete(event: MatOptionSelectionChange, elem: any): void {
    if (!!event.isUserInput) {
      // reset velue of input field
      this.autocompleteFormCtl.setValue('');
      // close autocomplete panel
      this.closePanel(this.triggerAutocompleteInput, this.inputFieldAutocomplete.nativeElement);

      // mark elem 'isNew'
      elem.isNew = true;

      // molteplicity === 1
      if (this.config.multeplicity === 1) {

        // set value into itemDetails form
        this.formCtl.setValue([elem]);
      }

      // molteplicity === n
      else if (this.config.multeplicity > 1) {
        // if not already selected add elem
        let list = this.formCtl.value;
        for (const record of list) {
          // elem already selected
          if (isEqual(record.key, elem.key)) {
            return;
          }
        }

        // set value into datasource table lookup
        list = list.concat(elem);
        // set value into itemDetails form
        this.formCtl.setValue(list);
      }
      this.formCtl.markAsDirty();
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

