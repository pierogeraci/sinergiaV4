import {IPropertySelectionModel} from './sinergia-general.interface';
import {SelectionModel} from '@angular/cdk/collections';

/**
 * Classes
 */
export class PropertySelectionModel implements IPropertySelectionModel {
  initialSelection: any[];
  allowMultiSelect: boolean;
  selection: SelectionModel<any>;

  constructor(initialSelection = [], allowMultiSelect = false) {
    this.initialSelection = initialSelection;
    this.allowMultiSelect = allowMultiSelect;
    this.selection = new SelectionModel<any>(this.allowMultiSelect, this.initialSelection);
  }
}
