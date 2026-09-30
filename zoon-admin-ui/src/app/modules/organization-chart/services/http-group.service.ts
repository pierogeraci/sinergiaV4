import {Injectable} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {catchError, map, Observable, throwError} from 'rxjs';

// services
import {PathModuleService} from './path-module.service';
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service';

// interfaces
import {IGroup} from '../models/interfaces';

@Injectable({
  providedIn: 'root'
})
export class HttpGroupService {

  /**
   * Constructor Group service
   * @param _http {HttpClient}
   * @param _pathSrv {PathModuleService}
   * @param _snackbarSrv {SnackbarService}
   */
  constructor(
    private _http: HttpClient,
    private _pathSrv: PathModuleService,
    private _snackbarSrv: SnackbarService
  ) {}

  /**
   * Get group by ID
   * @param {string} idGroup
   * @returns {Observable<IGroup>}
   */
  getGroup(idGroup: string): Observable<IGroup> {
    const url = this._pathSrv.getGroup().replace('{id}', idGroup);
    return this._http.get<IGroup>(url)
      .pipe(
        map((response: IGroup) => {
          return response;
        }),
        catchError(err => {
            this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
            return throwError(() => err);
        })
      );
  }

  /**
   * Create new group
   * @param {IGroup} payload
   * @returns {Observable<IGroup>}
   */
  createGroup(payload: IGroup): Observable<IGroup> {
    const url = this._pathSrv.newGroup();

    return this._http.post<IGroup>(url, payload)
      .pipe(
        map((response: IGroup) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'GROUP_CREATED');
          return response;
        }),
        catchError(err => {
              this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
              return throwError(() => err);
        })
      );
  }

  /**
   * Update group by ID
   * @param {string} idGroup
   * @param {IGroup} payload
   * @returns {Observable<IGroup>}
   */
  updateGroup(idGroup: string, payload: IGroup): Observable<IGroup> {
    const url = this._pathSrv.updateGroup().replace('{id}', idGroup);

    return this._http.put<IGroup>(url, payload)
      .pipe(
        map((response: IGroup) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'GROUP_UPDATED');
          return response;
        }),
        catchError(err => {
               this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
               return throwError(() => err);
        })
      );
  }

  /**
   * Delete group by ID
   * @param {string} idGroup
   * @returns {Observable<any>}
   */
  deleteGroup(idGroup: string): Observable<any> {
    const url = this._pathSrv.deleteGroup().replace('{id}', idGroup);

    return this._http.delete<any>(url)
      .pipe(
        map((response: any) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'GROUP_DELETED');
        }),
        catchError(err => {
             this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
             return throwError(() => err);
        })
      );
  }

  /**
   * Get all groups root
   * @returns {Observable<IGroup[]>}
   */
  getRootGroups(): Observable<IGroup[]> {
    const url = this._pathSrv.getRootGroups();

    return this._http.get<IGroup[]>(url)
      .pipe(
        map((response: IGroup[]) => {

          return response;
        }),
        catchError(err => {
              this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
              return throwError(() => err);
        })
      );
  }

  /**
   * Get all groups root
   * @param {string} id
   * @returns {Observable<IGroup[]>}
   */
  geAllGroupsExcludeId(id: string): Observable<IGroup[]> {
    const url = !!id ? this._pathSrv.getAllGroupsExcludeId().replace('{id}', id) : this._pathSrv.getAllGroups();

    return this._http.get<IGroup[]>(url)
      .pipe(
        map((response: IGroup[]) => {

          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }
}
