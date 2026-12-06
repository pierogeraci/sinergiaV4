import {Component, Inject, OnDestroy, OnInit} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';
import {TranslateService} from '@ngx-translate/core';
import {of, Subject} from 'rxjs';
import {catchError, debounceTime, map, switchMap, takeUntil, tap} from 'rxjs/operators';

// services
import {SinergiaClientHttpService} from '../../../../services';

// models
import {
  IFolderInsertCandidate,
  IFolderInsertCandidatesResponse,
  IFolderMutationError,
  IFolderNode,
  IFolderPathNode
} from '../../sinergia-folders.models';

export interface IFolderInsertDialogData {
  folder: IFolderNode;
  /** Etichette dei tipi inseribili, per nome dell'entità. */
  typeLabels: Record<string, string>;
}

/** «Collega qui» (il documento resta anche dov'è) oppure «Sposta qui» (questa diventa la cartella principale). */
export type FolderInsertMode = 'link' | 'move';

/**
 * Esito: l'istanza inserita, come è stata inserita e la cartella da cui è stata tolta
 * (null se è stata collegata o se non era in una cartella).
 */
export interface IFolderInsertDialogResult {
  item: IFolderInsertCandidate;
  mode: FolderInsertMode;
  previousParentId: string | null;
}

type LocationState = 'none' | 'loading' | 'known' | 'unknown';

/**
 * Inserimento di un'istanza esistente nella cartella: ricerca fra i tipi ammessi, poi conferma.
 * Nella conferma si sceglie fra «Collega qui» (il documento resta nella sua cartella principale e
 * compare anche in questa) e «Sposta qui» (questa diventa la cartella principale: la conferma dice
 * da dove verrà tolto).
 */
@Component({
  selector: 'sinergia-folder-insert-dialog',
  templateUrl: './sinergia-folder-insert-dialog.component.html',
  styleUrls: ['./sinergia-folder-insert-dialog.component.scss']
})
export class SinergiaFolderInsertDialogComponent implements OnInit, OnDestroy {

  query = '';
  results: IFolderInsertCandidate[] | null = null;
  truncated = false;
  searching = false;
  searchError = false;

  /** Istanza scelta, in attesa di conferma. */
  chosen: IFolderInsertCandidate | null = null;
  /** Scelta fra collegare e spostare; proposta: collegare se il documento è già in una cartella. */
  mode: FolderInsertMode = 'move';
  location: LocationState = 'none';
  locationPath = '';

  saving = false;
  saveError: string | null = null;

  private query$ = new Subject<string>();
  private destroy$ = new Subject<void>();

  constructor(@Inject(MAT_DIALOG_DATA) public data: IFolderInsertDialogData,
              private _dialogRef: MatDialogRef<SinergiaFolderInsertDialogComponent, IFolderInsertDialogResult>,
              private _zClientHttpSrv: SinergiaClientHttpService,
              private _translate: TranslateService) {
  }

  ngOnInit(): void {
    this.query$
      .pipe(
        map(text => text.trim()),
        debounceTime(300),
        tap(text => {
          this.results = null;
          this.truncated = false;
          this.searchError = false;
          this.searching = text.length >= 2;
        }),
        switchMap(text => text.length < 2 ? of(null) :
          this._zClientHttpSrv.searchHierarchyInsertCandidates(this.data.folder.id, text).pipe(
            catchError(() => of('error' as const))
          )),
        takeUntil(this.destroy$)
      )
      .subscribe((response: IFolderInsertCandidatesResponse | 'error' | null) => {
        this.searching = false;
        if (response === null) {
          return;
        }
        if (response === 'error' || !Array.isArray(response?.results)) {
          this.searchError = true;
          return;
        }
        this.results = response.results.filter(result => !!result?.id && !!result.entityName);
        this.truncated = !!response.truncated;
      });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  onQuery(text: string): void {
    this.query = text;
    this.query$.next(text);
  }

  retrySearch(): void {
    this.query$.next(this.query);
  }

  queryTooShort(): boolean {
    return this.query.trim().length < 2;
  }

  typeLabel(entityName: string): string {
    return this.data.typeLabels?.[entityName] || entityName;
  }

  /** Sceglie l'istanza e legge dove si trova adesso, per dirlo prima della conferma. */
  choose(candidate: IFolderInsertCandidate): void {
    this.chosen = candidate;
    this.mode = candidate.currentParentId ? 'link' : 'move';
    this.saveError = null;
    this.locationPath = '';
    if (!candidate.currentParentId) {
      this.location = 'none';
      return;
    }
    this.location = 'loading';
    this._zClientHttpSrv.getHierarchyBreadcrumb(candidate.currentParentId).pipe(
      catchError(() => of(null)),
      takeUntil(this.destroy$)
    ).subscribe((path: IFolderPathNode[] | null) => {
      if (this.chosen !== candidate) {
        return;
      }
      const valid = Array.isArray(path) && path.length > 0 && path[path.length - 1]?.id === candidate.currentParentId;
      this.location = valid ? 'known' : 'unknown';
      this.locationPath = valid ? path.map(step => step.title).join(' › ') : '';
    });
  }

  back(): void {
    if (!this.saving) {
      this.chosen = null;
      this.saveError = null;
    }
  }

  confirm(): void {
    const item = this.chosen;
    if (!item || this.saving || this.location === 'loading') {
      return;
    }
    this.saving = true;
    this.saveError = null;
    const mode = this.mode;
    const request = mode === 'link'
      ? this._zClientHttpSrv.linkHierarchyItem(item.id, this.data.folder.id)
      : this._zClientHttpSrv.moveHierarchyItem(item.id, item.entityName, this.data.folder.id, item.currentParentId ?? '');
    request
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => this._dialogRef.close({item, mode, previousParentId: mode === 'move' ? item.currentParentId : null}),
        error: (err: IFolderMutationError) => {
          this.saving = false;
          const key = mode === 'link' ? 'link-error' : 'error';
          this.saveError = this._translate.instant(
            `sinergia-client.folders.insert.${key}${err?.status === 409 ? '-409' : ''}`);
        }
      });
  }

  setMode(mode: FolderInsertMode): void {
    if (!this.saving) {
      this.mode = mode;
      this.saveError = null;
    }
  }

  close(): void {
    if (!this.saving) {
      this._dialogRef.close();
    }
  }

  trackCandidate(_: number, candidate: IFolderInsertCandidate): string {
    return candidate.id;
  }
}
