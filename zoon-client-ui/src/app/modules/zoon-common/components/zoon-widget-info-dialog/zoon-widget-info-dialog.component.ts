import {Component, Inject, OnDestroy, OnInit} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

// models
import {IConfirmDialog} from "../../../../models";

// services
import {ZoonLocaleService} from "../../../../services/zoon-locale.service";

@Component({
  selector: 'zoon-zoon-widget-info-dialog',
  templateUrl: './zoon-widget-info-dialog.component.html',
  styleUrls: ['./zoon-widget-info-dialog.component.scss']
})
export class ZoonWidgetInfoDialogComponent implements OnInit, OnDestroy {
  // current language
  language: string;

  /**
   * Zoon Common - Info dialog
   *
   * @constructor
   * @param {MatDialogRef} _matDialogRef
   * @param data
   * @param {ZoonLocaleService} _zLocaleSrv
   */
  constructor(private _matDialogRef: MatDialogRef<ZoonWidgetInfoDialogComponent>,
              @Inject(MAT_DIALOG_DATA) public data: IConfirmDialog,
              private _zLocaleSrv: ZoonLocaleService
  ) {
    // set current language
    this.language = this._zLocaleSrv.getCurrentLanguage();

    // check labelButtonConfim label
    if(!data.labelButtonConfim) {
      data.labelButtonConfim = 'zoon-info-dialog.close';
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
