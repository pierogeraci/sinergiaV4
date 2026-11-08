import {Component, Inject} from '@angular/core';
import {TranslateModule} from '@ngx-translate/core';
import {DEFAULT_IMPORTS} from '../../models/imports';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

// interface
import {IConfirmDialog} from '../../models/general-interface';

// services
import {I18nService} from '../../services/i18n.service';

@Component({
  selector: 'app-widget-confirm-dialog',
  imports: [TranslateModule,
    ...DEFAULT_IMPORTS],
  standalone: true,
  templateUrl: './widget-confirm-dialog.component.html',
  styleUrl: './widget-confirm-dialog.component.scss'
})
export class WidgetConfirmDialogComponent {
  // current language
  language: string;

  /**
   * Sinergia Common - Confirm dialog
   * @constructor
   * @param _zI18nSrv
   * @param {MatDialogRef} matDialogRef
   * @param data
   */
  constructor(private _zI18nSrv: I18nService,
              private matDialogRef: MatDialogRef<WidgetConfirmDialogComponent>,
              @Inject(MAT_DIALOG_DATA) public data: IConfirmDialog) {
    // set current language
    this.language = this._zI18nSrv.getCurrentLanguage();


    // check labelButtonConfim label
    if(!data.labelButtonConfim) {
      data.labelButtonConfim = 'dialog.confirm-dialog.accept-label';
    }
  }

  /**
   * Method for close dialog for reject
   */
  rejectDialog(): void {
    this.matDialogRef.close(false);
  }

  /**
   * Method for close dialog for accept
   */
  acceptDialog(): void {
    this.matDialogRef.close(true);
  }
}
