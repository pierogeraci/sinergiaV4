import {Component, Inject} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';
import {SIMPLE_PROPERTY_TYPE, STRUCTURED_PROPERTY_TYPE} from '../../../../models/settings';

@Component({
  selector: 'app-widget-select-property-type',
  standalone: false,
  templateUrl: './widget-select-property-type.component.html',
  styleUrl: './widget-select-property-type.component.scss'
})
export class WidgetSelectPropertyTypeComponent {
  simpleProperty = SIMPLE_PROPERTY_TYPE;
  structuredProperty = STRUCTURED_PROPERTY_TYPE;

  /**
   * Constructor dialog select property type
   * @param dialogRef
   * @param data
   */
  constructor(
    public dialogRef: MatDialogRef<WidgetSelectPropertyTypeComponent>,
    @Inject(MAT_DIALOG_DATA) public data: any
  ) {}

  /**
   * On select
   * @param {string} type
   */
  onSelect(type: string): void {
    this.dialogRef.close(type);
  }
}
