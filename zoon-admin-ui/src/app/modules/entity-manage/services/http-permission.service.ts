import {Injectable} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {catchError, Observable, tap, throwError} from 'rxjs';

// services
import {PathPermissionService} from './path-permission.service';
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service';

// interfaces
import {IPermission} from '../models/interfaces';

@Injectable({
  providedIn: 'root'
})

/**
 * Constructor permission services
 * @param _http {HttpClient}
 * @param _pathPermissionSrv {PathPermissionService}
 * @param _snackbarSrv {SnackbarService}
 */
export class PermissionHttpService {
  constructor(
    private _http: HttpClient,
    private _pathPermissionSrv: PathPermissionService,
    private _snackbarSrv: SnackbarService) {
  }


  /**
   * Method call WsRest for get permission by id
   * @param {string} entityId
   * @param {string} id
   * @return {Observable<IPermission>} Observable rest of getPermission
   */
  getPermission(entityId: string, id: string): Observable<IPermission> {
    const url = this._pathPermissionSrv.getPermission(entityId, id);
    return this._http.get<IPermission>(url).pipe(
      catchError(err => {
        // view snackbar for error
        this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error)
      })
    );
  }

  /**
   * Method call WsRest for new permission
   * @param {string} entityId
   * @param {IPermission} payload
   * @return {Observable<IPermission>} Observable rest of saveNewPermission
   */
  saveNewPermission(entityId: string, payload: IPermission): Observable<IPermission> {
    const url = this._pathPermissionSrv.newPermission(entityId);
    return this._http.post<IPermission>(url, payload).pipe(
      tap((res: IPermission) => {
        this._snackbarSrv.viewNotice('done', 'PERMISSION_CREATED');
      }),
      catchError(err => {
        this._snackbarSrv.viewNotice('error', err?.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error);
      })
    );
  }

  /**
   * Method call WsRest for update permission
   * @param {string} entityId
   * @param {string} id
   * @param {IPermission} payload
   * @return {Observable<IPermission>} Observable rest of updatePermission
   */
  updatePermission(entityId: string, id: string, payload: IPermission): Observable<IPermission> {
    const url = this._pathPermissionSrv.updatePermission(entityId, id);
    return this._http.put<IPermission>(url, payload).pipe(
      tap((res: IPermission) => {
        this._snackbarSrv.viewNotice('done', 'PERMISSION_UPDATED');
      }),
      catchError(err => {
        // view snackbar for error
        this._snackbarSrv.viewNotice('error', err?.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error)
      })
    );
  }

  /**
   * Method call WsRest for delete permission
   * @param {string} entityId
   * @param {string} id
   * @return {Observable<void>} Observable rest of deletePermission
   */
  deletePermission(entityId: string, id: string): Observable<void> {
    const url = this._pathPermissionSrv.deletePermission(entityId, id);
    return this._http.delete<void>(url).pipe(
      tap((res: void) => {
        this._snackbarSrv.viewNotice('done', 'PERMISSION_DELETED');
      }),
      catchError(err => {
        // view snackbar for error
        this._snackbarSrv.viewNotice('error', err?.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error)
      })
    );
  }

  /**
   * Method call WsRest for get all permission
   * @return {Observable<IPermission[]>} Observable rest of getAllPermission
   */
  getAllPermission(): Observable<IPermission[]> {
    const url = this._pathPermissionSrv.getAllPermission();
    return this._http.get<IPermission[]>(url).pipe(
      catchError(err => {
        // view snackbar for error
        this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error)
      })
    );
  }
}
