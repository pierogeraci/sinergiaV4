import {Component, Input, SimpleChanges} from '@angular/core';
import {MatOptionSelectionChange} from '@angular/material/core';

// Base Field Component
import {SinergiaBaseFieldComponent} from '../sinergia-base-field/sinergia-base-field.component';

// models
import {IOption} from '../../../../../../models';

// ext lib
import {isEqual} from 'lodash';

@Component({
  selector: 'sinergia-select',
  templateUrl: './sinergia-select.component.html',
  styleUrls: ['./sinergia-select.component.scss']
})
export class SinergiaSelectComponent extends SinergiaBaseFieldComponent {
  // list of options
  @Input() optionsList: IOption[];

  // selected option
  selectedTrigger: any;

  /**
   * @constructor
   */
  constructor() {
    super();

    this.selectedTrigger = {};
  }

  // Lifecycle hooks  (start)
  ngOnChanges(changes: SimpleChanges) {
    if (!!changes?.optionsList?.currentValue) {
      if (!isEqual(changes.optionsList.previousValue, changes.optionsList.currentValue)) {
      }
    }

    if (!!changes?.attributes?.currentValue) {
      if (!isEqual(changes.attributes.previousValue, changes.attributes.currentValue)) {
        this.setAttributes();
      }
    }

  }
  // Lifecycle hooks  (end)

  /**
   * Set settings
   */
  setAttributes(): void {
    if (!!this.attributes?.disableOptionCentering) {
      this.attr.disableOptionCentering = this.attributes.disableOptionCentering;
    }
  }

  /**
   * Compare the option values with the selected values
   * @param {any} listElem
   * @param {any} selectedElem
   */
  selectCompare(listElem: any, selectedElem: any): boolean {
    return isEqual(listElem, selectedElem);
  }

  /**
   * Save selected option in selectedTrigger
   * @param {any} event
   * @param {IOption} option
   */
  getSelectedOptionValue(event: MatOptionSelectionChange, option: IOption): void {
    if (!!event.isUserInput) {
      this.selectedTrigger = {
        icon: option.icon,
        value: option.value
      };
    }
  }
}
