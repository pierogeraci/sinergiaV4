import {Component} from '@angular/core';

// Base Field Component
import {ZoonBaseFieldComponent} from '../zoon-base-field/zoon-base-field.component';

@Component({
  selector: 'zoon-text-area',
  templateUrl: './zoon-text-area.component.html',
  styleUrls: ['./zoon-text-area.component.scss']
})
export class ZoonTextAreaComponent extends ZoonBaseFieldComponent {

  /**
   * @constructor
   */
  constructor() {
    super();
  }
}
