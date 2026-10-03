import {Component} from '@angular/core';

// Base Field Component
import {SinergiaBaseFieldComponent} from '../sinergia-base-field/sinergia-base-field.component';

@Component({
  selector: 'sinergia-text-area',
  templateUrl: './sinergia-text-area.component.html',
  styleUrls: ['./sinergia-text-area.component.scss']
})
export class SinergiaTextAreaComponent extends SinergiaBaseFieldComponent {

  /**
   * @constructor
   */
  constructor() {
    super();
  }
}
