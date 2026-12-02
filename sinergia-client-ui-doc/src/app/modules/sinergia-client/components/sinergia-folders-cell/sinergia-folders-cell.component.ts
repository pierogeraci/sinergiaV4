import {ChangeDetectionStrategy, Component, Input, OnChanges} from '@angular/core';
import {BehaviorSubject, Observable, of} from 'rxjs';
import {switchMap} from 'rxjs/operators';

import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaService} from '../../../../services/sinergia.service';
import {FOLDERS_PATH} from '../../../../config/config';
import {FolderPath, IFolderCrumb, SinergiaFolderPathService} from '../../services/sinergia-folder-path.service';

/** Nome del campo di sistema "Cartelle" nelle colonne di tabella e nei permessi di policy. */
export const FOLDERS_FIELD_NAME = 'folders';

/** Tipo di cella delle colonne "Cartelle" (`entityComponentTableConfig.type`). */
export const FOLDERS_COLUMN_TYPE = 'folders';

/**
 * Colonna "Cartelle": percorso completo della cartella dell'istanza, un link per ogni livello
 * (il clic apre quella cartella nella pagina Cartelle). Senza cartella la cella è vuota. Se la
 * policy non elenca il campo (o i permessi mancano), la cella è vuota e non viene letto nulla dal server.
 */
@Component({
  selector: 'sinergia-folders-cell',
  templateUrl: './sinergia-folders-cell.component.html',
  styleUrls: ['./sinergia-folders-cell.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class SinergiaFoldersCellComponent implements OnChanges {
  /** Elemento della lista (con `sinergiaParentId` e `permissions`). */
  @Input() item: any;
  @Input() language = 'it';

  path$: Observable<FolderPath> = of([]);
  private retry$ = new BehaviorSubject<void>(undefined);
  private parentId$ = new BehaviorSubject<string | null>(null);
  private ancestors: unknown;

  constructor(private _zFolderPathSrv: SinergiaFolderPathService,
              private _zStoreSrv: SinergiaStoreService,
              private _sinergiaSrv: SinergiaService) {
    this.path$ = this.parentId$.pipe(
      switchMap(parentId => this.retry$.pipe(switchMap(() => this._zFolderPathSrv.pathFor(parentId, this.ancestors))))
    );
  }

  ngOnChanges(): void {
    this.ancestors = this.item?.sinergiaAncestors;
    this.parentId$.next(this.allowed() ? (this.item?.sinergiaParentId || null) : null);
  }

  /** Visibile solo se la policy elenca esplicitamente `folders`; permessi assenti o malformati negano. */
  private allowed(): boolean {
    const visible = this.item?.permissions?.visible;
    return Array.isArray(visible) && visible.includes(FOLDERS_FIELD_NAME);
  }

  reload(): void {
    this.retry$.next();
  }

  open(folder: IFolderCrumb, event: Event): void {
    event.preventDefault();
    this._zStoreSrv.bufferCurrentState();
    this._zStoreSrv.setCurrentStateProperty('foldersPage', {
      folderId: folder.id,
      entityName: folder.entityName,
      title: folder.title,
      tab: 'detail'
    });
    this._sinergiaSrv.executeNavigate(FOLDERS_PATH);
  }

  trackById(_: number, folder: IFolderCrumb): string {
    return folder.id;
  }
}
