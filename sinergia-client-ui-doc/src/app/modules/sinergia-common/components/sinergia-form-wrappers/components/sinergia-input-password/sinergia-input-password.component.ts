import {Component, OnChanges, SimpleChanges} from '@angular/core';
import {isEqual} from "lodash";
import {SinergiaBaseFieldComponent} from "../sinergia-base-field/sinergia-base-field.component";

@Component({
  selector: 'sinergia-input-password',
  templateUrl: './sinergia-input-password.component.html',
  styleUrls: ['./sinergia-input-password.component.scss']
})
export class SinergiaInputPasswordComponent extends SinergiaBaseFieldComponent implements OnChanges {
  // manage hide/view password
  viewPassword: boolean = false;

  // manage disable/enable field
  disabledField: boolean = false;

  /**
   * @constructor input password
   */
  constructor() {
    super();

    this.attr.inputType = 'password';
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

    if (!!changes?.formCtl?.currentValue) {
      if (!isEqual(changes.formCtl?.previousValue?.disabled, changes.formCtl?.currentValue?.disabled)) {
        this.verifyIsDisabled();
      }
    }
  }

  /**
   * Set settings
   */
  setAttributes(): void {
    if (!!this.attributes?.floatLabel) {
      this.attr.floatLabel = this.attributes.floatLabel;
    }
  }

  /**
   * Verify if formCtl is disabled
   */
  verifyIsDisabled(): void {
    this.disabledField = this.formCtl.disabled;
  }

  /**
   * Change inputType based viewPassword properties
   */
  changeVisibility(): void {
      this.viewPassword = !this.viewPassword;
      this.attr.inputType = this.viewPassword ? 'text' : 'password';
  }
}
