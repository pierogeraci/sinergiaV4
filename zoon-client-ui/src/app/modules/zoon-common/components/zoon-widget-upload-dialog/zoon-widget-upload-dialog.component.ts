import {Component, Inject, OnInit} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from "@angular/material/dialog";

// models
import {IConfirmDialog} from "../../../../models";

// services
import {ZoonLocaleService} from "../../../../services/zoon-locale.service";

@Component({
  selector: 'zoon-zoon-widget-upload-dialog',
  templateUrl: './zoon-widget-upload-dialog.component.html',
  styleUrls: ['./zoon-widget-upload-dialog.component.scss']
})
export class ZoonWidgetUploadDialogComponent implements OnInit {
  // current language
  language: string;

  // files attached
  file: any;

  /**
   * Zoon Common - upload dialog
   *
   * @constructor
   * @param {MatDialogRef} _matDialogRef
   * @param data
   * @param {ZoonLocaleService} _zLocaleSrv
   */
  constructor(private _matDialogRef: MatDialogRef<ZoonWidgetUploadDialogComponent>,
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
   * Method for close dialog for send file
   */
  doAcceptDialog(): void {
    this._matDialogRef.close(this.file);
  }

  /**
   * Method for close dialog
   */
  doCloseDialog(): void {
    this._matDialogRef.close(null);
  }

  /**
   * Upload file
   * @param event
   */
  doUploadFile(event): void {
    this.file = event[0];
  }
}
