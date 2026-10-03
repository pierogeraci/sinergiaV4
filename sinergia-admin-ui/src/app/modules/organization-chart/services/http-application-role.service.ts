import {Injectable} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {catchError, map, Observable, throwError} from 'rxjs';

// services
import {PathModuleService} from './path-module.service';
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service';

// interfaces
import {IApplicationRole} from '../models/interfaces';
import {ISearchCriteria} from '../../shared/models/general-interface';

@Injectable({
  providedIn: 'root'
})
export class HttpApplicationRoleService {
  /**
   * Constructor applicationRole service
   * @param _http {HttpClient}
   * @param _pathSrv {PathModuleService}
   * @param _snackbarSrv {SnackbarService}
   */
  constructor(private _http: HttpClient,
              private _pathSrv: PathModuleService,
              private _snackbarSrv: SnackbarService) {
  }

  /**
   * Method call WsRest for get applicationRole by id
   * @param {string} idApplicationRole
   * @return {Observable<IApplicationRole>} Observable rest of getApplicationRole
   */
  getApplicationRole(idApplicationRole: string): Observable<IApplicationRole> {
    const url = this._pathSrv.getApplicationRole().replace('{id}', idApplicationRole);
    return this._http.get<IApplicationRole>(url)
      .pipe(
        map((response: IApplicationRole) => {
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(err.error);
        })
      );
  }

  /**
   * Save changes of the applicationRole
   * @param {string} idApplicationRole
   * @param {any} payload
   * @return {Observable<IApplicationRole>}
   */
  saveChangesApplicationRole(idApplicationRole: string, payload: any): Observable<IApplicationRole> {
    const url = this._pathSrv.getApplicationRole().replace('{id}', idApplicationRole);

    return this._http.put<IApplicationRole>(url, payload)
      .pipe(
        map((response: IApplicationRole) => {

          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'SUCCESS');
          return response;
        }),
        catchError(err => {
          // view snackbar for error
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(err.error);
        })
      );
  }

  /**
   * Save new applicationRole
   * @param {IApplicationRole} payload
   * @returns {Observable<IApplicationRole>}
   */
  saveNewapplicationRole(payload: IApplicationRole): Observable<IApplicationRole> {
    const url = this._pathSrv.newApplicationRole();

    return this._http.post<IApplicationRole>(url, payload)
      .pipe(
        map((response: IApplicationRole) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'SUCCESS');

          return response;
        }),
        catchError(err => {

          // view snackbar for error
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(err.error);
        })
      );
  }

  /**
   * Method that delete applicationRole
   * @param {string} idApplicationRole
   * @returns {Observable<any>} Observable del rest di deleteApplicationRole
   */
  deleteApplicationRole(idApplicationRole: string): Observable<any> {
    const url = this._pathSrv.getApplicationRole().replace('{id}', idApplicationRole);

    return this._http.delete<any>(url)
      .pipe(
        map((response: any) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'SUCCESS');
        }),
        catchError(err => {
          // view snackbar for error
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(err.error);
        })
      );
  }

  /**
   * Application Role list page
   * @param {ISearchCriteria} payload
   * @returns {Observable<any>}
   */
  getApplicationRolesList(payload: ISearchCriteria): Observable<any> {
    const url = this._pathSrv.searchApplicationRole();

    return this._http.post<any>(url, payload)
      .pipe(
        map((response: any) => {
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for getALL applicationRole by id
   * @param {string} idApplicationRole
   * @return {Observable<IApplicationRole[]>} Observable rest of getALLApplicationRole
   */
  getAllApplicationRole(): Observable<IApplicationRole[]> {
    const url = this._pathSrv.newApplicationRole();
    return this._http.get<IApplicationRole[]>(url)
      .pipe(
        map((response: IApplicationRole[]) => {
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(err.error);
        })
      );
  }
}
