import { Injectable } from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// services
import {SinergiaLocaleService} from '../../../../../../../services/sinergia-locale.service';
import {SinergiaWidgetItemPathService} from '../../../services/sinergia-widget-item-path.service';
import {SinergiaUtilitiesService} from '../../../../../../sinergia-common/services/sinergia-utilities.service';

// extr libs
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// models
import {IResultResponse} from '../../../../../../../models';

@Injectable()
export class SinergiaNotesAttachsHttpService {

  /**
   * Rest services of Sinergia ItemsNotes Attachs
   * @constructor
   * @param {HttpClient} http
   * @param {SinergiaWidgetItemPathService} zwItemPathSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   */
  constructor(private http: HttpClient,
              private zwItemPathSrv: SinergiaWidgetItemPathService,
              private zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService) { }

  /**
   * Upload Items Attachs
   * @param {any} payload
   * @param {any} file
   * @return {Observable<any>} Observable rest of uploadItemsAttachs
   */
  uploadItemsAttachs(payload: any, file: any): Observable<any> {
    const url = this.zwItemPathSrv.getItemsAttachs();

    const formData: FormData = new FormData();
    formData.append('file', file, file.name);

    // add params to the header
    let headers = new HttpHeaders();
    for (const [key, value] of Object.entries(payload)) {
      // @ts-ignore
      headers = headers.append(key, value);
    }

    return this.http.post<any>(url, formData, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response;
        }),
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Upload Items Attachs
   * @param {any} payload
   * @return {Observable<any>} Observable rest of getNotesAttachs
   */
  getNotesAttachs(payload: any): Observable<any> {
    const url = this.zwItemPathSrv.getItemNotesAttachs();

    // add params to the header
    let headers = new HttpHeaders();
    for (const [key, value] of Object.entries(payload)) {
      // @ts-ignore
      headers = headers.append(key, value);
    }

    return this.http.get<any>(url, {headers})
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
   * Insert Items Notes
   * @param {any} payload
   * @return {Observable<any>} Observable rest of getNewItemsNotes
   */
  getInsertNewItemsNotes(payload: any): Observable<any> {
    const url = this.zwItemPathSrv.getItemNotes();
    let headers = new HttpHeaders();
    headers = headers.append('itemId', payload.itemId);
    headers = headers.append('collectionName', payload.collectionName);
    const {itemId, collectionName, ...note} = payload;

    return this.http.post<any>(url, note, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response;
        }),
        catchError(err => {
          if (!!err.error?.messageMultilingual?.[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Delete Items Notes
   * @param {any} payload
   * @return {Observable<any>} Observable rest of getDeleteItemsNotes
   */
  getDeleteItemsNotes(payload): Observable<any> {
    const url = this.zwItemPathSrv.getItemNotes();

    // add params to the header
    let headers = new HttpHeaders();
    for (const [key, value] of Object.entries(payload)) {
      // @ts-ignore
      headers = headers.append(key, value);
    }

    return this.http.delete<any>(url, {headers})
      .pipe(
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Delete Items Notes
   * @param {any} payload
   * @return {Observable<any>} Observable rest of getDeleteItemsAttachs
   */
  getDeleteItemsAttachs(payload: any): Observable<any> {
    const url = this.zwItemPathSrv.getItemsAttachs();

    // add params to the header
    let headers = new HttpHeaders();
    for (const [key, value] of Object.entries(payload)) {
      // @ts-ignore
      headers = headers.append(key, value);
    }

    return this.http.delete<any>(url, {headers})
      .pipe(
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Download Items Attachs
   * @param {string} itemJCRUUID
   * @return {Observable<any>} Observable rest of getDownloadItemsAttach
   */
  getDownloadItemsAttach(itemId: string): Observable<any> {
    const url = this.zwItemPathSrv.getDownloadItemsAttach();

    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemId);

  // @ts-ignore
    return this.http.get<any>(url, {headers, responseType: 'blob'})
      .pipe(
        catchError(
          err => {
            return new Promise((resolve, reject) => {
              const reader = new FileReader();
              reader.onload = () => {
                // @ts-ignore
                err.error = JSON.parse(reader.result);
                resolve(Promise.reject(err));
              };
              reader.onerror = () => {
                reject(err);
              };
              reader.readAsText(err.error);
            });

            return Promise.reject(err.error);
          }
        ));
  }


  /**
   * Insert Items Notes
   * @param {any} payload
   * @return {Observable<any>} Observable rest of getNewItemsNotes
   */
  getUpdateItemsNotes(payload: any): Observable<any> {
    const url = this.zwItemPathSrv.getItemNotes();
    let headers = new HttpHeaders();
    headers = headers.append('itemId', payload.itemId);
    headers = headers.append('noteId', payload.jcrUUID);
    headers = headers.append('collectionName', payload.collectionName);
    const {itemId, collectionName, jcrUUID, ...note} = payload;

    return this.http.put<any>(url, note, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response;
        }),
        catchError(err => {
          if (!!err.error && !!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }
}
