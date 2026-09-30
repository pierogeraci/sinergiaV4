import {Component, SimpleChanges} from '@angular/core';

// Base Field Component
import {ZoonBaseFieldComponent} from '../zoon-base-field/zoon-base-field.component';

// ext lib
import {isEqual} from 'lodash';

@Component({
  selector: 'zoon-switch',
  templateUrl: './zoon-switch.component.html',
  styleUrls: ['./zoon-switch.component.scss']
})
export class ZoonSwitchComponent extends ZoonBaseFieldComponent {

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
