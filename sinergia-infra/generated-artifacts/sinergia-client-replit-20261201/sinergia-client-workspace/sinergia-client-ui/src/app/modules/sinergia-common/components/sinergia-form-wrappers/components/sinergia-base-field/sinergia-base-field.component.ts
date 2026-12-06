import {Component, Input, OnDestroy} from '@angular/core';
import {UntypedFormControl} from '@angular/forms';

// models
import {IAttributes, IEntityComponent, ISubscriptionCollection} from '../../../../../../models';

@Component({
  selector: 'sinergia-base-field',
  templateUrl: './sinergia-base-field.component.html',
  styleUrls: ['./sinergia-base-field.component.scss']
})
export class SinergiaBaseFieldComponent implements OnDestroy {
  // membership form
  @Input() language: string;
  // membership form
  @Input() formCtl: UntypedFormControl;
  // field config
  @Input() config: IEntityComponent;
  // attributes for the components (material components in our case)
  @Input() attributes?: IAttributes;

  // subscriber collecctions
  subscriptionCollection: ISubscriptionCollection;
  // attributes
  attr: IAttributes;

  /**
   * @constructor
   */
  constructor() {
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.attr = {};
  }

  // Lifecycle hooks  (start)
  ngOnDestroy(): void {
    // .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks  (end)

  /**
   * Checks if the field is valid
   * @returns {boolean} Returns the result of the field check - is valid?
   */
  isValid(): boolean {
    if (!!this.formCtl) {
      return this.formCtl.valid || (!this.formCtl.valid && !this.formCtl.invalid);
    }
    return true;
  }

  /**
   * Set settings
   * @param {IAttributes} attributes
   */
  setAttributes(attributes: IAttributes): void { }; // TODO Alex, Virgy - verificare se con att.porp settato a null componente material prende il valore di default
}
