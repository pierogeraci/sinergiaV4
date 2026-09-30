import {Component, OnChanges, SimpleChanges} from '@angular/core';
import {isEqual} from "lodash";
import {ZoonBaseFieldComponent} from "../zoon-base-field/zoon-base-field.component";

@Component({
  selector: 'zoon-input-password',
  templateUrl: './zoon-input-password.component.html',
  styleUrls: ['./zoon-input-password.component.scss']
})
export class ZoonInputPasswordComponent extends ZoonBaseFieldComponent implements OnChanges {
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
