import {Component} from '@angular/core';

// Base Field Component
import {ZoonBaseFieldComponent} from '../zoon-base-field/zoon-base-field.component';

@Component({
  selector: 'zoon-empty',
  templateUrl: './zoon-empty.component.html',
  styleUrls: ['./zoon-empty.component.scss']
})
export class ZoonEmptyComponent extends ZoonBaseFieldComponent {

  /**
   * @constructor
   */
  constructor() {
    super();
  }
}
