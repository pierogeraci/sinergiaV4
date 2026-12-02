import {Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';

// ext libs
import {catchError, map, Observable, throwError} from 'rxjs';

// services
import {PathEntityService} from "./path-entity.service";
import {SnackbarService} from "../../shared/components/widget-snackbar/services/snackbar.service";
// interfaces
import {IComponents, IEntity, IEntitySyncStatus} from '../models/interfaces';
import {SearchResults} from '../../shared/models/general-interface';

@Injectable({
  providedIn: 'root'
})
export class HttpEntityService {

  /**
   * Constructor entity service
   * @param _http {HttpClient}
   * @param _pathEntitySrv {PathEntityService}
   * @param _snackbarSrv {SnackbarService}
   */
  constructor(private _http: HttpClient,
              private _pathEntitySrv: PathEntityService,
              private _snackbarSrv: SnackbarService) { }

    /**
     * Method call WsRest for get entity by id
     * @param {string} idEntity
     * @return {Observable<IEntity>} Observable rest of getEntity
     */
  getEntity(idEntity: string): Observable<IEntity> {
    const url = this._pathEntitySrv.getEntity().replace('{id}', idEntity);
    return this._http.get<IEntity>(url)
      .pipe(
        map((response: IEntity) => {
          return response;
        }),
        catchError(err => {
           this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
           return throwError(() => err);
        })
      );
  }

  getEntitySyncStatus(idEntity: string): Observable<IEntitySyncStatus> {
    const url = this._pathEntitySrv.syncStatusEntity().replace('{id}', idEntity);
    return this._http.get<IEntitySyncStatus>(url).pipe(
      catchError(err => {
        this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err);
      })
    );
  }

  retryEntitySync(idEntity: string): Observable<IEntitySyncStatus> {
    const url = this._pathEntitySrv.retryEntitySync().replace('{id}', idEntity);
    return this._http.put<IEntitySyncStatus>(url, null).pipe(
      catchError(err => {
        this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err);
      })
    );
  }

    /**
     * Save changes of the Entity
     * @param {string} idEntity
     * @param {any} payload
     * @return {Observable<IEntity>}
     */
    saveChangesEntity(idEntity: string, payload: any): Observable<IEntity> {
        const url = this._pathEntitySrv.getEntity().replace('{id}', idEntity);

        return this._http.put<IEntity>(url, payload)
            .pipe(
                map((response: IEntity) => {
                  // view snackbar for success
                  this._snackbarSrv.viewNotice('done', 'ENTITY_UPDATED');
                  return response;
                }),
                catchError(err => {
                   this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
                   return throwError(() => err);
                })
            );
    }

    /**
     * Save new Entity
     * @param {any} payload
     * @returns {Observable<IEntity>}
     */
    saveNewEntity(payload: any): Observable<IEntity> {
        const url = this._pathEntitySrv.newEntity();

        return this._http.post<IEntity>(url, payload)
            .pipe(
                map((response: IEntity) => {
                  // view snackbar for success
                  this._snackbarSrv.viewNotice('done', 'ENTITY_CREATED');
                    return response;
                }),
                catchError(err => {
                     this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
                     return throwError(() => err);
                })
            );
    }

  /**
   * Method that delete Entity
   * @param {string} idEntity
   * @returns {Observable<any>} Observable del rest di removeFavorites
   */
  deleteEntity(idEntity: string, deleteInstances = false): Observable<any> {
    const url = this._pathEntitySrv.getEntity().replace('{id}', idEntity)
      + (deleteInstances ? '?deleteInstances=true' : '');

    return this._http.delete<any>(url)
      .pipe(
        map((response: any) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'ENTITY_DELETED');
        }),
        catchError(err => {
                this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
                return throwError(() => err);
        })
      );
  }

  /**
   * Number of instances of the entity (and of its child entities)
   * @param {string} idEntity
   * @returns {Observable<number>}
   */
  countEntityInstances(idEntity: string): Observable<number> {
    const url = this._pathEntitySrv.getEntity().replace('{id}', idEntity) + '/instances/count';
    return this._http.get<number>(url);
  }

  /**
   * Entities list page
   * @param {any} payload
   * @returns {Observable<SearchResults<IEntity>}
   */
  getEntitiesList(payload: any): Observable<SearchResults<IEntity>> {
    const url = this._pathEntitySrv.searchEntities();

    return this._http.post<SearchResults<IEntity>>(url, payload)
      .pipe(
        map((response: SearchResults<IEntity>) => {
          return response;
        }),
        catchError(err => {
               this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
               return throwError(() => err);
        })
      );
  }


  /**
   * Builds HTTP query parameters for filtering by delivery status.
   * Iterates over the provided array of status values and appends a
   * repeated query parameter named "deliveryStatus" for each value.
   * The resulting query string will look like: ?deliveryStatus=0&deliveryStatus=1
   * This format is compatible with Spring endpoints that accept an int[]
   * or List<Integer> using @RequestParam(name = "deliveryStatus")
   * @param status Array of delivery status values to include in the filter.
   * @returns {HttpParams} An HttpParams object containing the appended parameters.
   */

  private buildStatusParams(status: number[]): HttpParams {
    let params = new HttpParams();
    status?.forEach(s => {
      params = params.append('deliveryStatus', String(s));
    });
    return params;
  }


  /**
   * All Entities - no pagination
   * @param {number[]} status
   * @returns {Observable<any>}
   */
  getAllEntities(status: number[]): Observable<IEntity[]> {
    const url = this._pathEntitySrv.allEntities();
    return this._http.get<IEntity[]>(url, { params: this.buildStatusParams(status) })
      .pipe(
        map((response: IEntity[]) => response),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Method call WsRest for get all entity excluding id
   * @param {string} idEntity
   * @param {number[]} status
   * @return {Observable<IEntity[]>} Observable rest of getAllEntityExcludingId
   */
  getAllEntityExcludingId(idEntity: string, status: number[]): Observable<IEntity[]> {
    const url = this._pathEntitySrv.allEntitiesExcludingId().replace('{id}', idEntity);
    return this._http.get<IEntity[]>(url, { params: this.buildStatusParams(status) })
      .pipe(
        map((response: IEntity[]) => response),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Set Delivery status of entity
   * @param {string} idEntity
   * @param {number} deliveryStatus
   * @return {Observable<any>}
   */
  publishEntity(idEntity: string, deliveryStatus: number): Observable<any>{
    const url = this._pathEntitySrv.deliveryStatusEntity().replace('{id}', idEntity).replace('{devStatus}', deliveryStatus.toString());

    return this._http.put<any>(url, null)
      .pipe(
        map((response: any) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'ENTITY_PUBLISH');
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Fetches all available components
   * @params {string} idEntity
   * @returns Observable<IComponents[]> containing all component (simple property, structured property, content)
   */
  getAllComponents(idEntity: string): Observable<IComponents[]> {
    const url = this._pathEntitySrv.getAllComponents().replace('{id}', idEntity);
    return this._http.get<IComponents[]>(url)
      .pipe(
        map((response: IComponents[]) => {
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Fetches all available components read write permission
   * @params {string} idEntity
   * @returns Observable<IComponents[]> containing all component (simple property, structured property, content)
   */
  getAllComponentsReadWrite(idEntity: string, includeSystem = false, includeTableSystem = false): Observable<IComponents[]> {
    // Opt-in solo per i permessi: l'editor layout non deve offrire colonne calcolate.
    const url = this._pathEntitySrv.getAllComponents().replace('{id}', idEntity)
      + (includeSystem ? '?includeSystem=true' + (includeTableSystem ? '&includeTableSystem=true' : '') : '');
    return this._http.get<IComponents[]>(url)
      .pipe(
        map((response: IComponents[]) => {
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Fetches all available components addable removable permission
   * @params {string} idEntity
   * @returns Observable<IComponents[]> containing all component (simple property, structured property, content)
   */
  getAllComponentsAddRem(idEntity: string): Observable<IComponents[]> {
    const url = this._pathEntitySrv.getMultipleComponents().replace('{id}', idEntity);
    return this._http.get<IComponents[]>(url)
      .pipe(
        map((response: IComponents[]) => {
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }
}
