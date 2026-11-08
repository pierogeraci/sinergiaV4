import { Injectable } from '@angular/core';
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// services
import {SinergiaNotePathService} from './sinergia-note-path.service';
import {HttpClient, HttpHeaders} from '@angular/common/http';
import {SinergiaUtilitiesService} from '../../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaLocaleService} from '../../../../../services/sinergia-locale.service';

// models
import {IEntitysFilters, IFilter, IResultResponse} from '../../../../../models';

@Injectable({
  providedIn: 'root'
})
export class SinergiaNoteHttpService {

  /**
   * Rest services of Sinergia manage notes
   * @constructor
   * @param {HttpClient} _http
   * @param {SinergiaNotePathService} _zNotePathSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   */
  constructor(private _http: HttpClient,
              private _zNotePathSrv: SinergiaNotePathService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zLocaleSrv: SinergiaLocaleService) { }

  /**
   * Method call WsRest for get list notes
   * @param {IEntitysFilters} entitysFilters
   * @return {Observable<any>} Observable rest of getSearchPaged
   */
  getSearchPaged(entitysFilters: IEntitysFilters): Observable<any> {
    const url = this._zNotePathSrv.getSearchPaged();
    let filters = [];
    // add params to the header
    let headers = new HttpHeaders();
    for (let [key, value] of Object.entries(entitysFilters)) {
      if (key === 'search') {
        filters = entitysFilters.search;
      }
      else {
        if (value == null) {   // also catches undefined (optional IEntitysFilters fields)
          continue;
        }
        headers = headers.append(key, value);
      }
    }

    return this._http.post<any>(url, {filters}, {headers})
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  /** Method that makes the rest call to read the count according to the filters passed
   * @param {IEntitysFilters} filters
   * @returns {Observable<any>} Observable del rest di getSearchCount
   */
  getSearchCount(filters: IFilter[]): Observable<any> {
    // get path
    const url = this._zNotePathSrv.getSearchCount();

    return this._http.post<any>(url, {filters})
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err);
        })
      );
  }

  /**
   * Method call WsRest for get note by jcrUUID
   * @param {string} jcrUUID
   * @return {Observable<any>} Observable rest of getNote
   */
  getNote(jcrUUID: string): Observable<any> {
    const url = this._zNotePathSrv.getNote();
    let headers = new HttpHeaders();
    headers = headers.append('jcrUUID', jcrUUID);

    return this._http.get<any>(url, {headers})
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
   * Method call WsRest for get note by jcrUUID
   * @param {any} payload
   * @return {Observable<any>} Observable rest of newNote
   */
  newNote(payload: any): Observable<any> {
    const url = this._zNotePathSrv.getNote();

    return this._http.post<any>(url, payload)
      .pipe(
        map((response: any) => {
          if (!!response.messageMultilingual && !!response.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
          }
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
   * Method call WsRest for get note by jcrUUID
   * @param {any} payload
   * @return {Observable<any>} Observable rest of updateNote
   */
  updateNote(payload: any): Observable<any> {
    const url = this._zNotePathSrv.getNote();
    let headers = new HttpHeaders();
    headers = headers.append('jcrUUID', payload.jcrUUID);

    return this._http.put<any>(url, payload, {headers})
      .pipe(
        map((response: any) => {
          if (!!response.messageMultilingual && !!response.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
          }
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
   * Method that makes the call rest delete selected tag
   * @param {string} jcrUUID
   * @return {Observable<any>} Observable rest of removeNote
   */
  removeNote(jcrUUID: string): Observable<any> {
    const url = this._zNotePathSrv.getNote();
    let headers = new HttpHeaders();
    headers = headers.append('jcrUUID', jcrUUID);

    return this._http.delete<any>(url, {headers})
      .pipe(
        map((response: any) => {
          if (!!response.messageMultilingual && !!response.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
          }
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
   * Method call WsRest for items suggested list
   * @param {string} search
   * @param {number} limit
   * @return {Observable<any>} Observable rest of getSuggestedListItem
   */
  getSuggestedListItem(search: string, limit: number): Observable<any> {
    const url = this._zNotePathSrv.getSuggestedListItem();
    let headers = new HttpHeaders();
    headers = headers.append('search', search);
    headers = headers.append('limit', limit.toString());

    return this._http.get<any>(url, {headers})
      .pipe(
        map((response: any) => {
          return response.data.items;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }
}
