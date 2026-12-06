import {Component, Inject, OnDestroy, OnInit} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

// models
import {IConfirmDialog} from "../../../../models";

// services
import {SinergiaLocaleService} from "../../../../services/sinergia-locale.service";

@Component({
  selector: 'sinergia-sinergia-widget-info-dialog',
  templateUrl: './sinergia-widget-info-dialog.component.html',
  styleUrls: ['./sinergia-widget-info-dialog.component.scss']
})
export class SinergiaWidgetInfoDialogComponent implements OnInit, OnDestroy {
  // current language
  language: string;

  /**
   * Sinergia Common - Info dialog
   *
   * @constructor
   * @param {MatDialogRef} _matDialogRef
   * @param data
   * @param {SinergiaLocaleService} _zLocaleSrv
   */
  constructor(private _matDialogRef: MatDialogRef<SinergiaWidgetInfoDialogComponent>,
              @Inject(MAT_DIALOG_DATA) public data: IConfirmDialog,
              private _zLocaleSrv: SinergiaLocaleService
  ) {
    // set current language
    this.language = this._zLocaleSrv.getCurrentLanguage();

    // check labelButtonConfim label
    if(!data.labelButtonConfim) {
      data.labelButtonConfim = 'sinergia-info-dialog.close';
    }
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
  }

  ngOnDestroy(): void {
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Method for close dialog
   */
  doCloseDialog(): void {
    this._matDialogRef.close(null);
  }

}
