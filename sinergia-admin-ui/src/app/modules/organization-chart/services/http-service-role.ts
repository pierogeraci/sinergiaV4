import {Injectable} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {catchError, map, Observable, throwError} from 'rxjs';

// services
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service';
import {PathModuleService} from './path-module.service';

// interfaces
import {IRole} from '../models/interfaces';

@Injectable({
  providedIn: 'root'
})
export class HttpRoleService {

  /**
   * constructor role service
   * @param _http
   * @param _snackbarSrv
   * @param _pathModuleSrv
   */
  constructor(
    private _http: HttpClient,
    private _snackbarSrv: SnackbarService,
    private _pathModuleSrv: PathModuleService
  ) {}

  /**
   * Show error and rethrow
   * @params {any} err
   * returns Observable<never>
   */
  private handleError(err: any): Observable<never> {
    this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
    return throwError(() => err);
  }

  /**
   * Get all roles assigned to a group
   * params {string} groupId
   * returns {Observable<IRole[]>}
   */
  getRolesByGroup(groupId: string): Observable<IRole[]> {
    const url = this._pathModuleSrv.getRolesByGroup(groupId);
    return this._http.get<IRole[]>(url).pipe(
      map(res => res),
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Assign a role to a group
   * @params {string} groupId
   * @params {IRole} role
   * returns {Observable<IRole>}
   */
  assignRoleToGroup(groupId: string, role: IRole): Observable<IRole>{
    const url = this._pathModuleSrv.assignRoleToGroup(groupId);
    return this._http.post<IRole>(url, role).pipe(
      map(res => {
        this._snackbarSrv.viewNotice('done', 'ROLE_SAVED');
        return res;
      }),
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Update a role for a group
   * @params {string} groupId
   * @params {IRole} role
   * returns {Observable<IRole>}
   */
  updateRole(groupId: string, role: IRole): Observable<IRole> {
    const url = this._pathModuleSrv.updateRole(groupId,role.id);
    return this._http.put<IRole>(url, role).pipe(
      map(res => {
        this._snackbarSrv.viewNotice('done', 'ROLE_UPDATED');
        return res;
      }),
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Delete a global role by ID
   * @params {string} roleId
   * @params {string} groupId
   * returns {Observable<any>}
   */
  deleteRole(roleId: string , groupId: string): Observable<any> {
    const url = this._pathModuleSrv.deleteRole(roleId,groupId);
    return this._http.delete<any>(url).pipe(
      map(res => {
        this._snackbarSrv.viewNotice('done', 'ROLE_DELETED');
        return res;
      }),
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Get role by id
   * @params {string} id
   * returns {Observable<IRole>}
   */
  getRoleById(id: string): Observable<IRole> {
    const url = this._pathModuleSrv.getRoleById(id);
    return this._http.get<IRole>(url).pipe(
      map((response: IRole) => response),
      catchError(err => this.handleError(err))
    );
  }
}
