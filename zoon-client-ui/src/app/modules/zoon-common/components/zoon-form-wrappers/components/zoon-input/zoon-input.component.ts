import {Component, OnChanges, SimpleChanges} from '@angular/core';

// Base Field Component
import {ZoonBaseFieldComponent} from '../zoon-base-field/zoon-base-field.component';

// ext lib
import {isEqual} from 'lodash';

@Component({
  selector: 'zoon-input',
  templateUrl: './zoon-input.component.html',
  styleUrls: ['./zoon-input.component.scss']
})
export class ZoonInputComponent extends ZoonBaseFieldComponent implements OnChanges {

  /**
   * @constructor
   */
  constructor() {
    super();
  }

  /**
   * @param changes
   */
  ngOnChanges(changes: SimpleChanges) {
    if (!!changes?.attributes?.currentValue) {
      if (!isEqual(changes.attributes.previousValue, changes.attributes.currentValue)) {
        this.setAttributes();
      }
    }
  }

  /**
   * Set settings
   */
  setAttributes(): void {
    if (!!this.attributes?.floatLabel) {
      this.attr.floatLabel = this.attributes.floatLabel; // TODO Alex, se non viene preso il valore di default di floatLabel, settarlo
    }

    if (!!this.attributes?.inputType) {
      this.attr.inputType = !!this.attributes?.inputType ? this.attributes.inputType : 'text';
    } else {
      this.attr.inputType = 'text'
    }
  }
}
