import { Injectable } from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {catchError, Observable, tap, throwError} from 'rxjs';

// interfaces
import {ILayout} from '../models/interfaces';

// services
import {PathLayoutService} from './path-layout.service';
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service';

@Injectable({
  providedIn: 'root'
})
export class HttpLayoutService {

  /**
   * Constructor layout services
   * @param _http {HttpClient}
   * @param _pathLayoutSrv {PathLayoutService}
   * @param _snackbarSrv {SnackbarService}
   */
  constructor(
    private _http: HttpClient,
    private _pathLayoutSrv: PathLayoutService,
    private _snackbarSrv: SnackbarService ) {}


  /**
   * Method call WsRest for get layout by id
   * @param {string} entityId
   * @param {string} id
   * @return {Observable<ILayout>} Observable rest of getLayout
   */
  getLayout(entityId: string, id: string): Observable<ILayout> {
    const url = this._pathLayoutSrv.getLayoutById(entityId, id);
    return this._http.get<ILayout>(url).pipe(
      catchError(err => {
        // view snackbar for error
        this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error)
      })
    );
  }

  /**
   * Method call WsRest for new layout
   * @param {string} entityId
   * @param {ILayout} payload
   * @return {Observable<ILayout>} Observable rest of saveNewLayout
   */
  saveNewLayout(entityId: string, payload: ILayout): Observable<ILayout> {
    const url = this._pathLayoutSrv.saveNewLayout(entityId);
    return this._http.post<ILayout>(url, payload).pipe(
      tap((res: ILayout) => {
        this._snackbarSrv.viewNotice('done', 'LAYOUT_CREATED');
      }),
      catchError(err => {
        this._snackbarSrv.viewNotice('error', err?.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error);
      })
    );
  }

  /**
   * Method call WsRest for update layout
   * @param {string} entityId
   * @param {ILayout} payload
   * @return {Observable<IJob>} Observable rest of updateLayout
   */
  updateLayout(entityId: string, payload: ILayout): Observable<ILayout> {
    const url = this._pathLayoutSrv.saveLayout(entityId);
    return this._http.put<ILayout>(url, payload).pipe(
      tap((res:ILayout) => {
        this._snackbarSrv.viewNotice('done', 'LAYOUT_UPDATED');
      }),
      catchError(err => {
        // view snackbar for error
        this._snackbarSrv.viewNotice('error', err?.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error)
      })
    );
  }

  /**
   * Method call WsRest for delete layout
   * @param {string} entityId
   * @param {string} id
   * @return {Observable<void>} Observable rest of deleteLayout
   */
  deleteLayout(entityId: string, id: string): Observable<void> {
    const url = this._pathLayoutSrv.deleteLayout(entityId, id);
    return this._http.delete<void>(url).pipe(
      tap((res: void) => {
        this._snackbarSrv.viewNotice('done', 'LAYOUT_DELETED');
      }),
      catchError(err => {
        // view snackbar for error
        this._snackbarSrv.viewNotice('error', err?.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error)
      })
    );
  }
}
