import {Component} from '@angular/core';

// Base Field Component
import {SinergiaBaseFieldComponent} from '../sinergia-base-field/sinergia-base-field.component';

@Component({
  selector: 'sinergia-empty',
  templateUrl: './sinergia-empty.component.html',
  styleUrls: ['./sinergia-empty.component.scss']
})
export class SinergiaEmptyComponent extends SinergiaBaseFieldComponent {

  /**
   * @constructor
   */
  constructor() {
    super();
  }
}
