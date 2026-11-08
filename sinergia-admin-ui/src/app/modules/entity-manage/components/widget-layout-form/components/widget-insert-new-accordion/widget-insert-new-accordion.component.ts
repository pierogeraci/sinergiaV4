import {Component, Inject, Optional} from '@angular/core';
import {FormBuilder, FormGroup, Validators} from '@angular/forms';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

/** Valori iniziali quando il dialogo modifica una sezione esistente. */
export interface AccordionDialogData {
  name: string;
  labelIT: string;
  labelEN: string;
}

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

  /** Vero se il dialogo modifica una sezione esistente */
  readonly editing: boolean;

  /**
   * Constructor insert new accordion
   * @param fb - FormBuilder to construct the reactive form.
   * @param dialogRef - Reference to the current dialog, used to close it and optionally return data.
   */
  constructor(
    private fb: FormBuilder,
    private dialogRef: MatDialogRef<WidgetInsertNewAccordionComponent>,
    @Optional() @Inject(MAT_DIALOG_DATA) data: AccordionDialogData | null
  ) {
    this.editing = !!data;
    this.form = this.fb.group({
      name: [data?.name ?? '', Validators.required],
      labelIT: [data?.labelIT ?? '', Validators.required],
      labelEN: [data?.labelEN ?? '', Validators.required]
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
