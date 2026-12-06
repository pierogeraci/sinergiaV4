import {Component, Inject, OnDestroy} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';
import {TranslateService} from '@ngx-translate/core';
import {Subject} from 'rxjs';
import {takeUntil} from 'rxjs/operators';

// services
import {SinergiaClientHttpService} from '../../../../services';

// models
import {IFolderMutationError, IFolderNode} from '../../sinergia-folders.models';

export interface IFolderDeleteDialogData {
  folder: IFolderNode;
  /** Percorso leggibile della cartella, se noto. */
  pathText: string;
}

/**
 * Conferma di «Cancella cartella». Si cancellano solo cartelle vuote: l'azione Elimina della
 * cartella è eseguita dal server, che rifiuta se esiste anche un solo contenuto.
 */
@Component({
  selector: 'sinergia-folder-delete-dialog',
  templateUrl: './sinergia-folder-delete-dialog.component.html',
  styleUrls: ['./sinergia-folder-delete-dialog.component.scss']
})
export class SinergiaFolderDeleteDialogComponent implements OnDestroy {

  saving = false;
  saveError: string | null = null;

  private destroy$ = new Subject<void>();

  constructor(@Inject(MAT_DIALOG_DATA) public data: IFolderDeleteDialogData,
              private _dialogRef: MatDialogRef<SinergiaFolderDeleteDialogComponent, boolean>,
              private _zClientHttpSrv: SinergiaClientHttpService,
              private _translate: TranslateService) {
  }

  confirm(): void {
    if (this.saving) {
      return;
    }
    this.saving = true;
    this.saveError = null;
    this._zClientHttpSrv.deleteEmptyHierarchyFolder(this.data.folder.id, this.data.folder.entityName)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => this._dialogRef.close(true),
        error: (err: IFolderMutationError) => {
          this.saving = false;
          this.saveError = err?.status === 409
            ? this._translate.instant('sinergia-client.folders.delete.error-409')
            : this._translate.instant('sinergia-client.folders.delete.error');
        }
      });
  }

  close(): void {
    if (!this.saving) {
      this._dialogRef.close(false);
    }
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }
}
