import {Injectable} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {catchError, map, Observable, throwError} from 'rxjs';

// services
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service';
import {PathActionService} from './path-action-service';

//interfaces
import {IAction} from '../models/interfaces';

@Injectable({
  providedIn: 'root'
})
export class HttpActionService {

  /**
   * Constructor action service
   * @param _http
   * @param _snackbarSrv
   * @param _pathActionSrv
   */
  constructor(
    private _http: HttpClient,
    private _snackbarSrv: SnackbarService,
    private _pathActionSrv: PathActionService
  ) {}

  /**
   * Return error message
   * @param err
   * @private
   */
  private handleError(err: any): Observable<never> {
    this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
    return throwError(() => err);
  }

  /**
   * Creates a new action for a specific entity.
   * @ params {entityId} string
   * @ params {IAction} action
   * @returns {Observable<IAction>}
   */
  createAction(entityId: string, action: IAction): Observable<IAction> {
    const url = this._pathActionSrv.createAction(entityId);
    return this._http.post<IAction>(url, action).pipe(
        map((res: IAction) => {
          this._snackbarSrv.viewNotice('done', 'ACTION_SAVED');
          return res;
        }),
        catchError(err => this.handleError(err))
    );
  }

  /**
   * Retrieves a specific action by its ID.
   * @ params {entityId} string
   * @ params {string} id
   * @returns {Observable<IAction>}
   */
  getActionById(entityId: string, id: string): Observable<IAction> {
    const url = this._pathActionSrv.getAction(entityId, id);
    return this._http.get<IAction>(url).pipe(
      map((res:IAction) => res),
      catchError(err => this.handleError(err))
    );
  }

/**
 * Updates an existing action for a specific entity.
 * @ params {entityId} string
 * @ params {IAction} action
 * @returns {Observable<IAction>}
 */
updateAction(entityId: string, action: IAction): Observable<IAction> {
  const url = this._pathActionSrv.updateAction(entityId);
  return this._http.put<IAction>(url, action).pipe(
      map((res: IAction) => {
        this._snackbarSrv.viewNotice('done', 'ACTION_UPDATED');
        return res;
      }),
      catchError(err => this.handleError(err))
  );
}

  /**
   * Deletes an existing action by its ID.
   * @ params {entityId} string
   * @ params {string} id
   * @returns {Observable<any>}
   */
  deleteAction(entityId: string, id: string): Observable<any> {
    const url = this._pathActionSrv.deleteAction(entityId, id);
    return this._http.delete<any>(url).pipe(
        map(res => {
          this._snackbarSrv.viewNotice('done', 'ACTION_DELETED');
          return res;
        }),
        catchError(err => this.handleError(err))
    );
  }
}
