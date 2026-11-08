import {Component, OnChanges, OnInit, SimpleChanges} from '@angular/core';

// Base Field Component
import {SinergiaBaseFieldComponent} from '../sinergia-base-field/sinergia-base-field.component';

// Ext lib
import {isEqual} from 'lodash';

@Component({
  selector: 'sinergia-checkbox',
  templateUrl: './sinergia-checkbox.component.html',
  styleUrls: ['./sinergia-checkbox.component.scss']
})
export class SinergiaCheckboxComponent extends SinergiaBaseFieldComponent implements OnChanges, OnInit {

  /**
   * @constructor
   */
  constructor() {
    super();
  }

  // Lifecycle hooks  (start)
  ngOnInit(): void {
    this.formCtl.setErrors(null); // TODO Virgy verificare se serve, nel vecchio codice c'era (stava in ngAfterViewInit)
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
  // Lifecycle hooks  (end)

  /**
   * Set settings
   */
  setAttributes(): void {
    if (!!this.attributes?.color) {
      this.attr.color = this.attributes.color;
    }
  }
}
