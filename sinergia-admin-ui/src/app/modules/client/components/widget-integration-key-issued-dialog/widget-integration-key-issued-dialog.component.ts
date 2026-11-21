import {Component, Inject} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

import {DEFAULT_IMPORTS} from '../../../shared/models/imports';

export interface IIssuedKeyDialogData {
  /** Key in clear text: lives only in this dialog and is discarded when it closes. */
  key: string;
  name: string;
  rotated: boolean;
}

/**
 * Mostra una sola volta la chiave appena emessa o ruotata, con il pulsante per copiarla.
 */
@Component({
  selector: 'app-widget-integration-key-issued-dialog',
  standalone: true,
  imports: [...DEFAULT_IMPORTS],
  templateUrl: './widget-integration-key-issued-dialog.component.html',
  styleUrl: './widget-integration-key-issued-dialog.component.scss'
})
export class WidgetIntegrationKeyIssuedDialogComponent {
  copied = false;
  copyFailed = false;

  constructor(@Inject(MAT_DIALOG_DATA) public data: IIssuedKeyDialogData,
              private _dialogRef: MatDialogRef<WidgetIntegrationKeyIssuedDialogComponent>) {
  }

  async copy(field: HTMLInputElement): Promise<void> {
    this.copyFailed = false;
    try {
      await navigator.clipboard.writeText(this.data.key);
      this.copied = true;
    } catch {
      // Clipboard API unavailable (non-secure context): select the text and use the legacy command.
      field.focus();
      field.select();
      this.copied = document.execCommand('copy');
      this.copyFailed = !this.copied;
    }
  }

  close(): void {
    this.data.key = '';
    this._dialogRef.close();
  }
}
