import {inject, Injectable} from '@angular/core';
import {HttpClient, HttpHeaders, HttpParams} from '@angular/common/http';

// ext lib
import {Observable, Subject, throwError} from 'rxjs';
import {catchError, map, shareReplay, tap} from 'rxjs/operators';

// services
import {SinergiaStoreService} from '../../../services/sinergia-store.service';
import {SinergiaClientPathService} from './sinergia-client-path.service';
import {SinergiaLocaleService} from '../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../sinergia-common/services/sinergia-utilities.service';
import {IEntity, IResultResponse} from "../../../models";
import {
  FolderPlacement,
  IFolderPathNode,
  IFolderRemoveResponse,
  IFolderChildrenResponse,
  IFolderContentItem,
  IFolderInsertCandidatesResponse,
  IFolderItem,
  IFolderMutationError,
  IFolderMutationResponse,
  IFolderRootsResponse,
  IFolderSearchResponse
} from '../containers/sinergia-folders-page/sinergia-folders.models';

@Injectable()
export class SinergiaClientHttpService {

  /**
   * Rest services of Sinergia client
   * @constructor
   * @param {HttpClient} _http
   * @param {SinergiaClientPathService} _zcPathSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   */
  constructor(private _http: HttpClient,
              private _zcPathSrv: SinergiaClientPathService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService) {
  }

  /**
   * Method call WsRest for get user profile
   * @return {Observable<any>} Observable rest of getProfile
   */
  getUsedProfile(): Observable<any> {
    const url = this._zcPathSrv.getUsedProfile();

    // let params = new HttpParams();
    // params = params.append( 'name param', value );

    // return this.http.get<any>(url, params)
    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for get entities list
   * @param {string} entityTypes
   * @return {Observable<any>} Observable rest of getEntities
   */
  getEntities(entityTypes: string): Observable<any> {
    const url = this._zcPathSrv.getEntities();

    let headers = new HttpHeaders();
    headers = headers.append('entityTypes', entityTypes);

    return this._http.get<any>(url, {headers})
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for get entities list
   * @param {string} entityType
   * @return {Observable<any>} Observable rest of getEntitiesAction
   */
  getEntitiesAction(entityType: string): Observable<any> {
    const url = this._zcPathSrv.getEntitiesAction();

    let headers = new HttpHeaders();
    headers = headers.append('entityType', entityType);

    return this._http.get<any>(url, {headers})
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for get get widgets config
   * @return {Observable<any>} Observable rest of getEntities
   */
  getWidgetsConfig(): Observable<any> {
    const url = this._zcPathSrv.getWidgetsConfig();

    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for get filters config
   * @return {Observable<any>} Observable del rest di getFiltersConfig
   */
  getFiltersConfig(): Observable<any> {
    const url = this._zcPathSrv.getFiltersConfig();
    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for get all entities for logged profile
   * @return {Observable<any>} Observable rest of getAllEntities
   */
  getAllEntities(): Observable<any> {
    const url = this._zcPathSrv.getAllEntities();

    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for get entities searchable by the logged profile
   * @return {Observable<any>} Observable rest of getSearchableEntities
   */
  getSearchableEntities(): Observable<any> {
    const url = this._zcPathSrv.getSearchableEntities();

    return this._http.get<any>(url)
      .pipe(
        map((response: any) => response.data),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  /**
   * Entità che il profilo può scegliere come destinazione della ricerca per referenza.
   * L'elenco è deciso dal server: nessun parametro.
   * @return {Observable<any>} Observable rest of getReferenceSearchEntities
   */
  getReferenceSearchEntities(): Observable<any> {
    return this._http.get<any>(this._zcPathSrv.getReferenceSearchEntities())
      .pipe(
        map((response: any) => response.data),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for get all apps for logged profile
   * @return {Observable<any>} Observable rest of getAllApps
   */
  getAllApps(): Observable<any> {
    const url = this._zcPathSrv.getAllApps();

    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  /**
   * Add new tag associated to item
   * @param {any} payload
   * @param {string} code
   * @returns {Observable<any>} Observable del rest di updateUserApp
   */
  updateUserApp(payload: any, code: string): Observable<any> {
    // get path
    const url = this._zcPathSrv.getApp();

    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('code', code);

    return this._http.put<any>(url, payload, {headers})
      .pipe(
        map((response: any) => {
          if (!!response.messageMultilingual) {
            this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
          }
          return response;
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Method call WsRest for get all apps for logged profile
   * @param {string} code
   * @return {Observable<any>} Observable rest of getAllApps
   */
  updateLastAppOpen(code: string): Observable<any> {
    const url = this._zcPathSrv.getLastAppOpen();

    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('code', code);

    return this._http.put<any>(url, null, {headers})
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  // /** TODO non eliminare, per adesso non vienne utilizzato
  //  * Method call WsRest for get translation
  //  */
  // getDynamicTranslation(lang: string): Observable<any> {
  //   const url = this.zcPathSrv.getTraslations(lang);
  //
  //   // parametri per ?lang=it/en/blablabla
  //   // let params = new HttpParams();
  //   // params = params.append( 'name param', value );
  //
  //   // return this.http.get<any>(url, params)
  //   return this.http.get<any>(url)
  //     .pipe(
  //       catchError(err => {
  //         // operazioni di visualizzazione dei messagi nella snackBar
  //         return throwError(err);
  //       })
  //     );
  //
  // }

  /**
   * Method call WsRest for execute entity's action
   * @param {string} entityType
   * @param {string} actionName
   * @param {any} body
   * @return {Observable<any>} Observable rest of executeAction
   */
  executeAction(entityType: string, actionName: string, body: any): Observable<any> {
    const url = this._zcPathSrv.getEntitiesActionExecute();

    let headers = new HttpHeaders();
    headers = headers.append('entityType', entityType);
    headers = headers.append('actionName', actionName);

    if(!body) {
      body = {};
    }

    return this._http.post<any>(url, body,{headers})
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          } else {
            // regola di validazione dell'entità: il messaggio arriva annidato nel corpo dell'errore
            this._zUtilitiesSrv.viewValidationErrors(err.error);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for check password expired
   * @param {any} payload
   * @return {Observable<{validation: boolean, navigation: {jcrUUIDItem: string, entityJcrName: string}}>} Observable rest of getPasswordExpired
   */
  getExecuteRule(payload: any): Observable<{validation: boolean, navigation: {jcrUUIDItem: string, entityJcrName: string}}> {

    const url = this._zcPathSrv.getExecuteRule();

    return this._http.post<any>(url, payload)
      .pipe(
        map((response: IResultResponse) => {
          return response.data.result;
        }),
        catchError(err => {
          return throwError(err);
        })
      );
  }

  /**
   * Method call WsRest for get root items (no parent) of a folder entity
   * @param {string} entityName
   * @return {Observable<any>} Observable rest of getHierarchyRoots
   */
  getHierarchyRoots(entityName: string): Observable<any> {
    const url = this._zcPathSrv.getHierarchyRoots(entityName);

    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  private _store = inject(SinergiaStoreService);
  /** Ultime radici lette, legate al token dell'utente: un altro utente non le vede mai. */
  private _rootsSnapshot: {token: string; response: IFolderRootsResponse} | null = null;

  /**
   * Ultime radici lette in questa sessione dallo stesso utente, da mostrare subito mentre si
   * rileggono dal server; null se non ce ne sono o se sono state invalidate.
   */
  getCachedFolderRoots(): IFolderRootsResponse | null {
    const token = this._store.getAuth('access_token') as string | undefined;
    return token && this._rootsSnapshot?.token === token ? this._rootsSnapshot.response : null;
  }

  /** Restituisce le radici di tutte le entità cartella visibili nel Client. */
  getHierarchyRootsAll(pageSize = 50): Observable<IFolderRootsResponse> {
    const token = this._store.getAuth('access_token') as string | undefined;
    return this._http.get<IResultResponse>(this._zcPathSrv.getHierarchyRootsAll(), {
      params: {pageSize}
    }).pipe(
      map(response => response.data as IFolderRootsResponse),
      tap(response => this._rootsSnapshot = token ? {token, response} : null),
      catchError(err => {
        this._rootsSnapshot = null;
        return throwError(() => err.error ?? err);
      })
    );
  }

  /** Restituisce le entità cartella visibili nel Client, anche senza istanze. */
  getHierarchyRootEntities(): Observable<IEntity[]> {
    return this._http.get<IResultResponse>(this._zcPathSrv.getHierarchyRootEntities()).pipe(
      map(response => (response.data || []) as IEntity[]),
      catchError(err => throwError(() => err.error ?? err))
    );
  }

  /** Vita massima di una risposta dei figli riutilizzata; oltre, si rilegge dal server. */
  private static readonly FOLDER_CHILDREN_TTL_MS = 30_000;
  private _folderChanges = new Subject<void>();
  /** Emette a ogni modifica delle cartelle (sposta, rinomina, cancella): cache derivate da svuotare. */
  readonly folderChanges$: Observable<void> = this._folderChanges.asObservable();
  private _folderChildren = new Map<string, {at: number; request: Observable<IFolderChildrenResponse>}>();

  /**
   * Restituisce i figli diretti di una cartella e i conteggi per le sottocartelle.
   * Albero e pannello chiedono lo stesso nodo: le richieste in corso sono condivise e una
   * risposta riuscita si riusa per poco tempo. Gli errori non restano in cache, e ogni
   * modifica alle cartelle (sposta, cancella, invalidateFolderChildren) la svuota.
   */
  getHierarchyChildrenWithCounts(parentId: string, pageSize = 50): Observable<IFolderChildrenResponse> {
    const key = `${parentId}|${pageSize}`;
    const cached = this._folderChildren.get(key);
    if (cached && Date.now() - cached.at < SinergiaClientHttpService.FOLDER_CHILDREN_TTL_MS) {
      return cached.request;
    }
    const entry = {
      at: Date.now(),
      request: this._http.get<IResultResponse>(this._zcPathSrv.getHierarchyChildrenWithCounts(parentId), {
        params: {pageSize}
      }).pipe(
        map(response => response.data as IFolderChildrenResponse),
        tap({error: () => this.dropFolderChildren(key, entry)}),
        shareReplay({bufferSize: 1, refCount: false})
      )
    };
    this._folderChildren.set(key, entry);
    return entry.request;
  }

  /** Dimentica i figli già letti: da chiamare quando il contenuto delle cartelle può essere cambiato. */
  invalidateFolderChildren(keepRoots = false): void {
    this._folderChildren.clear();
    this._folderChanges?.next();
    if (!keepRoots) {
      this._rootsSnapshot = null;
    }
  }

  private dropFolderChildren(key: string, entry: unknown): void {
    if (this._folderChildren.get(key) === entry) {
      this._folderChildren.delete(key);
    }
  }

  /**
   * Una pagina del contenuto diretto di una cartella con tutti i campi degli item, letta con la
   * stessa ricerca della lista risultati: il server applica il filtro sul padre a tutte le
   * entità ammesse nelle cartelle, con gli stessi permessi e la stessa visibilità dei campi.
   */
  searchFolderContent(parentId: string, collectionName: string, pageNumber: number,
                      pageSize = 100): Observable<IFolderContentItem[]> {
    const headers = new HttpHeaders({collectionName});
    const body = {
      filters: [{fieldName: 'sinergiaParentSearch', operationType: 'EQ', logicalCondition: 'AND', value: parentId}],
      pageNumber,
      pageSize
    };
    return this._http.post<IResultResponse>(this._zcPathSrv.getFolderContentSearch(), body, {headers}).pipe(
      map(response => {
        if (!Array.isArray(response?.data)) {
          throw new Error('Unexpected folder content response');
        }
        return response.data as IFolderContentItem[];
      }),
      catchError(err => throwError(() => err.error ?? err))
    );
  }

  /** Cerca cartelle e restituisce il percorso di ciascun risultato. */
  searchHierarchyFolders(query: string): Observable<IFolderSearchResponse> {
    return this._http.get<IResultResponse>(this._zcPathSrv.getHierarchySearchFolders(), {
      params: {q: query}
    }).pipe(
      map(response => response.data as IFolderSearchResponse),
      catchError(err => throwError(() => err.error ?? err))
    );
  }

  /**
   * Legge una cartella con i suoi dati e i permessi del profilo. Gli errori sono
   * restituiti al chiamante senza messaggi a comparsa: la pagina li mostra al suo interno.
   */
  getFolderItem(itemId: string, collectionName: string): Observable<IFolderItem> {
    const headers = new HttpHeaders({itemId, collectionName});
    return this._http.get<IResultResponse>(this._zcPathSrv.getFolderItem(), {headers}).pipe(
      map(response => response.data as IFolderItem),
      catchError(err => throwError(() => err.error ?? err))
    );
  }

  /**
   * Sposta un item nella cartella indicata; parent assente significa radice.
   * expectedParentId è la cartella in cui l'utente vede l'item (stringa vuota = radice):
   * se nel frattempo è cambiata, il server rifiuta con 409. L'errore conserva lo status HTTP.
   */
  moveHierarchyItem(itemId: string, collectionName: string, newParentId?: string,
                    expectedParentId?: string | null): Observable<IFolderMutationResponse> {
    let params = new HttpParams();
    if (newParentId) {
      params = params.set('newParentId', newParentId);
    }
    if (expectedParentId !== undefined) {
      params = params.set('expectedParentId', expectedParentId ?? '');
    }
    const headers = new HttpHeaders().set('collectionName', collectionName);
    return this._http.post<IResultResponse>(this._zcPathSrv.getHierarchyMove(itemId), null, {headers, params}).pipe(
      tap({next: () => this.invalidateFolderChildren(), error: () => this.invalidateFolderChildren()}),
      map(response => response.data as IFolderMutationResponse),
      catchError(err => throwError((): IFolderMutationError => ({status: err?.status ?? 0, body: err?.error ?? null})))
    );
  }

  /**
   * Collega un documento alla cartella senza toglierlo dalla sua cartella principale.
   * L'errore conserva lo status HTTP.
   */
  linkHierarchyItem(itemId: string, folderId: string): Observable<IFolderMutationResponse> {
    const params = new HttpParams().set('folderId', folderId);
    return this._http.post<IResultResponse>(this._zcPathSrv.getHierarchyLinks(itemId), null, {params}).pipe(
      tap({next: () => this.invalidateFolderChildren(), error: () => this.invalidateFolderChildren()}),
      map(response => response.data as IFolderMutationResponse),
      catchError(err => throwError((): IFolderMutationError => ({status: err?.status ?? 0, body: err?.error ?? null})))
    );
  }

  /**
   * «Togli dalla cartella». expected è ciò che l'utente ha confermato: PRIMARY = il documento
   * resta senza cartella principale, LINK = si rimuove solo il collegamento. Se nel frattempo la
   * situazione è cambiata il server rifiuta con 409. L'errore conserva lo status HTTP.
   */
  removeFromHierarchyFolder(itemId: string, collectionName: string, folderId: string,
                            expected: FolderPlacement): Observable<IFolderRemoveResponse> {
    const params = new HttpParams().set('folderId', folderId).set('expected', expected);
    const headers = new HttpHeaders().set('collectionName', collectionName);
    return this._http.post<IResultResponse>(this._zcPathSrv.getHierarchyRemove(itemId), null, {headers, params}).pipe(
      tap({next: () => this.invalidateFolderChildren(), error: () => this.invalidateFolderChildren()}),
      map(response => response.data as IFolderRemoveResponse),
      catchError(err => throwError((): IFolderMutationError => ({status: err?.status ?? 0, body: err?.error ?? null})))
    );
  }

  /** Altre cartelle, visibili al profilo, in cui il documento è presente oltre alla principale. */
  getHierarchyLinkedFolders(itemId: string): Observable<IFolderPathNode[]> {
    return this._http.get<IResultResponse>(this._zcPathSrv.getHierarchyLinkedFolders(itemId)).pipe(
      map(response => {
        if (!Array.isArray(response?.data)) {
          throw new Error('Unexpected linked folders response');
        }
        return (response.data as IFolderPathNode[]).filter(folder => !!folder?.id);
      })
    );
  }

  /** Istanze esistenti inseribili nella cartella, per titolo o id esatto. */
  searchHierarchyInsertCandidates(parentId: string, query: string): Observable<IFolderInsertCandidatesResponse> {
    return this._http.get<IResultResponse>(this._zcPathSrv.getHierarchyInsertCandidates(parentId), {
      params: {q: query}
    }).pipe(
      map(response => response.data as IFolderInsertCandidatesResponse),
      catchError(err => throwError(() => err.error ?? err))
    );
  }

  /** Cancella una cartella vuota autorizzata per il profilo corrente. L'errore conserva lo status HTTP. */
  deleteEmptyHierarchyFolder(itemId: string, collectionName: string): Observable<IFolderMutationResponse> {
    const headers = new HttpHeaders().set('collectionName', collectionName);
    return this._http.delete<IResultResponse>(this._zcPathSrv.getHierarchyDeleteFolder(itemId), {headers}).pipe(
      tap({next: () => this.invalidateFolderChildren(), error: () => this.invalidateFolderChildren()}),
      map(response => response.data as IFolderMutationResponse),
      catchError(err => throwError((): IFolderMutationError => ({status: err?.status ?? 0, body: err?.error ?? null})))
    );
  }

  /**
   * Method call WsRest for get direct children of an item in the folder hierarchy
   * @param {string} parentId
   * @return {Observable<any>} Observable rest of getHierarchyChildren
   */
  getHierarchyChildren(parentId: string): Observable<any> {
    const url = this._zcPathSrv.getHierarchyChildren(parentId);

    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for get the whole subtree rooted at an item in the folder hierarchy
   * @param {string} nodeId
   * @return {Observable<any>} Observable rest of getHierarchySubtree
   */
  getHierarchySubtree(nodeId: string): Observable<any> {
    const url = this._zcPathSrv.getHierarchySubtree(nodeId);

    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for get the breadcrumb (root to item) of an item in the folder hierarchy
   * @param {string} itemId
   * @return {Observable<any>} Observable rest of getHierarchyBreadcrumb
   */
  getHierarchyBreadcrumb(itemId: string): Observable<any> {
    const url = this._zcPathSrv.getHierarchyBreadcrumb(itemId);

    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for get the entity types the current user can create as direct children
   * of an item in the folder hierarchy
   * @param {string} parentId
   * @return {Observable<any>} Observable rest of getHierarchyCreationOptions
   */
  getHierarchyCreationOptions(parentId: string): Observable<any> {
    const url = this._zcPathSrv.getHierarchyCreationOptions(parentId);

    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for get the entity types actually present among the direct children
   * of a folder, with counts. Used only by the folder-tree list's filter panel, to know which
   * columns/fields to propose instead of relying on the folder entity's own (often empty)
   * filterable fields.
   * @param {string} parentId
   * @return {Observable<any>} Observable rest of getHierarchyContentTypes
   */
  getHierarchyContentTypes(parentId: string): Observable<any> {
    const url = this._zcPathSrv.getHierarchyContentTypes(parentId);

    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }
}
