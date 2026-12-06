import {Component, Inject, OnInit} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

// models
import {IMultilingual} from "../../../../../../../../models";
import {MAJOR, MESSAGE_RESTORE_DIALOG, MINOR} from "../../../../../../../../config/config";

// service
import {SinergiaLocaleService} from "../../../../../../../../services/sinergia-locale.service";

@Component({
  selector: 'sinergia-sinergia-restore-version-dialog',
  templateUrl: './sinergia-restore-version-dialog.component.html',
  styleUrls: ['./sinergia-restore-version-dialog.component.scss']
})
export class SinergiaRestoreVersionDialogComponent implements OnInit {

  // var for type restore
  increaseType: string
  // message to view
  message: IMultilingual;
  // current language
  language: string;
  //
  minor = MINOR;
  major = MAJOR;

  /**
   * Sinergia Client- Restore version dialod
   *
   * @constructor
   * @param {MatDialogRef} matDialogRef
   * @param data
   * @param {SinergiaLocaleService} _zLocaleSrv
   */
  constructor(private matDialogRef: MatDialogRef<SinergiaRestoreVersionDialogComponent>,
              @Inject(MAT_DIALOG_DATA) public data: any,
              private _zLocaleSrv: SinergiaLocaleService) {
    // init var
    this.increaseType = this.minor;
    this.message = MESSAGE_RESTORE_DIALOG;
    this.message.it = this.message.it.replace('{number-version}', data.asset.version);
    this.message.en = this.message.en.replace('{number-version}', data.asset.version);

    // set language
    this.language = this._zLocaleSrv.getCurrentLanguage();
  }

  ngOnInit(): void {
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Method for close dialog for reject
   */
  doRejectDialog() {
    this.matDialogRef.close(false);
  }

  /**
   * Method for close dialog for accept restore
   */
  doAcceptDialog() {
    this.matDialogRef.close(this.increaseType);
  }
}
