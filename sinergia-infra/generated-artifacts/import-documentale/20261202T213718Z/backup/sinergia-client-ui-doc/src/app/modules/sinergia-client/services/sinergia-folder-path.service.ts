import {Injectable} from '@angular/core';
import {Observable, ReplaySubject, Subject, defer, of} from 'rxjs';
import {catchError, finalize, map, mergeMap, tap} from 'rxjs/operators';

import {SinergiaClientHttpService} from './sinergia-client-http.service';

/** Nodo del percorso di una cartella, come restituito da `hierarchy/breadcrumb`. */
export interface IFolderCrumb {
  id: string;
  entityName: string;
  title: string;
}

/** Percorso completo della cartella in cui risiede un'istanza; `null` se la lettura è fallita. */
export type FolderPath = IFolderCrumb[] | null;

/** Richieste breadcrumb contemporanee verso il server. */
export const FOLDER_PATH_PARALLEL_REQUESTS = 4;
/** Durata della cache: titoli e posizioni delle cartelle possono cambiare. */
export const FOLDER_PATH_CACHE_MS = 60000;

interface ICacheEntry {
  path: IFolderCrumb[];
  expires: number;
}

/**
 * Percorso della cartella in cui risiede un'istanza (colonna di sistema "Cartelle").
 * Un'istanza ha un solo genitore (`sinergiaParentId`): il percorso è la catena dalla radice al
 * genitore, letta con `hierarchy/breadcrumb`. Ogni genitore si legge una volta sola (cache a tempo
 * e richieste in corso condivise), con un massimo di richieste parallele; un errore non resta in
 * cache, così la lettura si può ripetere.
 */
@Injectable()
export class SinergiaFolderPathService {
  private cache = new Map<string, ICacheEntry>();
  private inflight = new Map<string, Observable<FolderPath>>();
  private queue = new Subject<Observable<unknown>>();

  constructor(private _zClientHttpSrv: SinergiaClientHttpService) {
    this.queue.pipe(mergeMap(request => request, FOLDER_PATH_PARALLEL_REQUESTS)).subscribe();
  }

  /** Dimentica i percorsi letti (dopo modifiche a cartelle o su richiesta di aggiornamento). */
  invalidate(): void {
    this.cache.clear();
  }

  /** Percorso dal genitore dell'istanza; vuoto se l'istanza non è in nessuna cartella. */
  pathFor(parentId: string | null | undefined): Observable<FolderPath> {
    if (typeof parentId !== 'string' || parentId === '') {
      return of([]);
    }
    const cached = this.cache.get(parentId);
    if (cached && cached.expires > Date.now()) {
      return of(cached.path);
    }
    const running = this.inflight.get(parentId);
    if (running) {
      return running;
    }
    const result = new ReplaySubject<FolderPath>(1);
    const shared = result.asObservable();
    this.inflight.set(parentId, shared);
    this.queue.next(defer(() => this._zClientHttpSrv.getHierarchyBreadcrumb(parentId)).pipe(
      map(response => this.validate(parentId, response)),
      tap(path => this.cache.set(parentId, {path, expires: Date.now() + FOLDER_PATH_CACHE_MS})),
      catchError(() => of(null as FolderPath)),
      tap(path => result.next(path)),
      finalize(() => {
        this.inflight.delete(parentId);
        result.complete();
      })
    ));
    return shared;
  }

  /** Il percorso deve essere un elenco non vuoto che termina con la cartella richiesta. */
  private validate(parentId: string, response: unknown): IFolderCrumb[] {
    if (!Array.isArray(response) || response.length === 0 || response[response.length - 1]?.id !== parentId) {
      throw new Error('Invalid folder path');
    }
    return response.map(node => {
      if (!node || typeof node.id !== 'string' || node.id === '') {
        throw new Error('Invalid folder path');
      }
      return {
        id: node.id,
        entityName: String(node.entityName ?? ''),
        title: typeof node.title === 'string' && node.title.trim() !== '' ? node.title : String(node.entityName ?? node.id)
      };
    });
  }
}
