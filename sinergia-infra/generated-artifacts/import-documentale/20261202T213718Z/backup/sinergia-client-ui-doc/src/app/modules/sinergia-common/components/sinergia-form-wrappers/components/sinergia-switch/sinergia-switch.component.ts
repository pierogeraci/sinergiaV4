import {Component, SimpleChanges} from '@angular/core';

// Base Field Component
import {SinergiaBaseFieldComponent} from '../sinergia-base-field/sinergia-base-field.component';

// ext lib
import {isEqual} from 'lodash';

@Component({
  selector: 'sinergia-switch',
  templateUrl: './sinergia-switch.component.html',
  styleUrls: ['./sinergia-switch.component.scss']
})
export class SinergiaSwitchComponent extends SinergiaBaseFieldComponent {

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

// TODO Virgy - qui non c'è mat-error. SERVE?
