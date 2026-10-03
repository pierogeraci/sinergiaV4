import { Component, Inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';

// interfaces
import { IConfirmDialog } from '../../../../../shared/models/general-interface';

@Component({
  selector: 'app-widget-reset-password',
  standalone: false,
  templateUrl: './widget-reset-password.component.html',
  styleUrl: './widget-reset-password.component.scss'
})
export class WidgetResetPasswordComponent {
  newPassword: string = '';

  /**
   * Constructor for reset password dialog
   * @param matDialogRef
   * @param data
   */
  constructor(
    private matDialogRef: MatDialogRef<WidgetResetPasswordComponent>,
    @Inject(MAT_DIALOG_DATA) public data: IConfirmDialog
  ) {
    // init var
    this.newPassword = '';
  }

  /**
   * Reject request
   */
  rejectDialog(): void {
    this.matDialogRef.close(false);
  }

  /**
   * Accept reset password
   */
  acceptDialog(): void {
    // Passo la nuova password come valore al close
    this.matDialogRef.close(this.newPassword);
  }
}
