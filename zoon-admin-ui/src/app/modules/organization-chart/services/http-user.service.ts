import {Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';

// services
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service'
import {PathModuleService} from './path-module.service';

// ext libs
import {catchError, map, Observable, throwError} from 'rxjs';

// interfaces
import {IUser} from '../models/interfaces';
import {ISearchCriteria, SearchResults} from '../../shared/models/general-interface';

@Injectable({
  providedIn: 'root'
})
export class HttpUserService {

  /**
   * Constructor User service
   * @param _http {HttpClient}
   * @param _pathSrv {PathModuleService}
   * @param _snackbarSrv {SnackbarService}
   */
  constructor(private _http: HttpClient,
              private _pathSrv: PathModuleService,
              private _snackbarSrv: SnackbarService) {
  }

  /**
   * Method call WsRest for get User by id
   * @param {string} idUser
   * @return {Observable<IUser>} Observable rest of getUser
   */
  getUser(idUser: string): Observable<IUser> {
    const url = this._pathSrv.getUser().replace('{id}', idUser);
    return this._http.get<IUser>(url)
      .pipe(
        map((response: IUser) => {
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Save changes of the User
   * @param {string} idUser
   * @param {any} payload
   * @return {Observable<IUser>}
   */
  saveChangesUser(idUser: string, payload: any): Observable<IUser> {
    const url = this._pathSrv.getUser().replace('{id}', idUser);

    return this._http.put<IUser>(url, payload)
      .pipe(
        map((response: any) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'SUCCESS');
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Save new User
   * @param {IUser} payload
   * @returns {Observable<IUser>}
   */
  saveNewUser(payload: IUser): Observable<IUser> {
    const url = this._pathSrv.newUser();

    return this._http.post<IUser>(url, payload)
      .pipe(
        map((response: any) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'SUCCESS');

          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Method that delete User
   * @param {string} idUser
   * @returns {Observable<any>} Observable del rest di deleteUser
   */
  deleteUser(idUser: string): Observable<any> {
    const url = this._pathSrv.getUser().replace('{id}', idUser);
    return this._http.delete<any>(url).pipe(
      map((response: any) => {
        // view snackbar for success
        this._snackbarSrv.viewNotice('done', 'SUCCESS');
        return response;
      }),
      catchError(err => {
        this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err);
      })
    );
  }

  /**
   * Users list page
   * @param {ISearchCriteria} payload
   * @returns {Observable<SearchResults<IUser>>}
   */
  getUsersList(payload: ISearchCriteria): Observable<SearchResults<IUser>> {
    const url = this._pathSrv.searchUser();

    return this._http.post<SearchResults<IUser>>(url, payload)
      .pipe(
        map((response: SearchResults<IUser>) => {
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Username list
   * @returns {Observable<SearchResults<IUser>>}
   */
  getAllUsers(): Observable<IUser[]> {
    const url = this._pathSrv.getAllUsers();
    return this._http.get<IUser[]>(url).pipe(
      catchError(err => {
        this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err);
      })
    );
  }


  /**
   * Save changes of the User
   * @param {string} userId
   * @param {string} newPassword
   * @return {Observable<IUser>}
   */
  resetPassword(userId: string, newPassword: string): Observable<IUser> {
    const url = this._pathSrv.resetPassword().replace('{userId}', userId);
    const params = new HttpParams().set('newPassword', newPassword);

    return this._http.put<IUser>(url, null, {params})
      .pipe(
        map((response: any) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'RESET_PASSWORD_SUCCESFULLY');
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }


}
