import {Component, Inject, OnDestroy} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';
import {TranslateService} from '@ngx-translate/core';
import {Subject} from 'rxjs';
import {takeUntil} from 'rxjs/operators';

// services
import {SinergiaClientHttpService} from '../../../../services';

// models
import {FolderPlacement, IFolderMutationError, IFolderNode} from '../../sinergia-folders.models';

export interface IFolderRemoveDialogData {
  folder: IFolderNode;
  item: IFolderNode;
  typeLabel: string;
  /** Come il documento sta nella cartella: principale oppure collegamento. */
  placement: FolderPlacement;
}

/**
 * Conferma di «Togli dalla cartella»: il documento non viene cancellato. Se la cartella è la
 * principale resta senza cartella principale; se è un collegamento si toglie solo il collegamento.
 * Il server esegue solo se la situazione è ancora quella mostrata.
 */
@Component({
  selector: 'sinergia-folder-remove-dialog',
  templateUrl: './sinergia-folder-remove-dialog.component.html',
  styleUrls: ['./sinergia-folder-remove-dialog.component.scss']
})
export class SinergiaFolderRemoveDialogComponent implements OnDestroy {

  saving = false;
  saveError: string | null = null;

  private destroy$ = new Subject<void>();

  constructor(@Inject(MAT_DIALOG_DATA) public data: IFolderRemoveDialogData,
              private _dialogRef: MatDialogRef<SinergiaFolderRemoveDialogComponent, boolean>,
              private _zClientHttpSrv: SinergiaClientHttpService,
              private _translate: TranslateService) {
  }

  confirm(): void {
    if (this.saving) {
      return;
    }
    this.saving = true;
    this.saveError = null;
    this._zClientHttpSrv.removeFromHierarchyFolder(this.data.item.id, this.data.item.entityName, this.data.folder.id, this.data.placement)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => this._dialogRef.close(true),
        error: (err: IFolderMutationError) => {
          this.saving = false;
          this.saveError = err?.status === 409
            ? this._translate.instant('sinergia-client.folders.remove.error-409')
            : this._translate.instant('sinergia-client.folders.remove.error');
        }
      });
  }

  isLink(): boolean {
    return this.data.placement === 'LINK';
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
