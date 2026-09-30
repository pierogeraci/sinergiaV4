import { Component } from '@angular/core';
import {FormBuilder, FormGroup, Validators} from '@angular/forms';
import {MatDialogRef} from '@angular/material/dialog';

@Component({
  selector: 'app-widget-insert-new-accordion',
  standalone: false,
  templateUrl: './widget-insert-new-accordion.component.html',
  styleUrl: './widget-insert-new-accordion.component.scss'
})
export class WidgetInsertNewAccordionComponent {
  /**
   * Reactive form group for the dialog inputs.
   */
  form: FormGroup;

  /**
   * Constructor insert new accordion
   * @param fb - FormBuilder to construct the reactive form.
   * @param dialogRef - Reference to the current dialog, used to close it and optionally return data.
   */
  constructor(
    private fb: FormBuilder,
    private dialogRef: MatDialogRef<WidgetInsertNewAccordionComponent>
  ) {
    this.form = this.fb.group({
      name: ['', Validators.required],
      labelIT: ['', Validators.required],
      labelEN: ['', Validators.required]
    });
  }

  /**
   * Closes the dialog without returning any data.
   */
  onCancel(): void {
    this.dialogRef.close();
  }

  /**
   * Closes the dialog and returns the form data, if the form is valid.
   */
  onConfirm(): void {
    if (this.form.valid) {
      this.dialogRef.close(this.form.value);
    }
  }
}
