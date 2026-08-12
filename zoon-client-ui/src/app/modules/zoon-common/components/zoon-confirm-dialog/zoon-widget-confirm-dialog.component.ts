import {Component, Inject, OnDestroy, OnInit} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

// models
import {IConfirmDialog} from '../../../../models';

// services
import {ZoonLocaleService} from '../../../../services/zoon-locale.service';

@Component({
  selector: 'zoon-widget-confirm-dialog',
  templateUrl: './zoon-widget-confirm-dialog.component.html',
  styleUrls: ['./zoon-widget-confirm-dialog.component.scss']
})
export class ZoonWidgetConfirmDialogComponent implements OnInit, OnDestroy {
  // current language
  language: string;

  /**
   * Zoon Common - Confirm dialog
   *
   * @constructor
   * @param {MatDialogRef} _matDialogRef
   * @param data
   * @param {ZoonLocaleService} _zLocaleSrv
   */
  constructor(private _matDialogRef: MatDialogRef<ZoonWidgetConfirmDialogComponent>,
              @Inject(MAT_DIALOG_DATA) public data: IConfirmDialog,
              private _zLocaleSrv: ZoonLocaleService
              ) {
    // set current language
    this.language = this._zLocaleSrv.getCurrentLanguage();

    // check labelButtonConfim label
    if(!data.labelButtonConfim) {
      data.labelButtonConfim = 'zoon-confirm-dialog.accept.label';
    }
  }

  ngOnInit(): void {
  }

  ngOnDestroy(): void {
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Method for close dialog for reject
   */
  doRejectDialog(): void {
    this._matDialogRef.close(false);
  }

  /**
   * Method for close dialog for accept
   */
  doAcceptDialog(): void {
    this._matDialogRef.close(true);
  }
}
