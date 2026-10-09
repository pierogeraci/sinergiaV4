import {Injectable} from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// services
import {SinergiaLocaleService} from '../../../services/sinergia-locale.service';
import {SinergiaCommonPathService} from './sinergia-common-path.service';
import {IResultResponse} from '../../../models';
import {SinergiaUtilitiesService} from './sinergia-utilities.service';
import {SinergiaWidgetEntityPathService} from '../../sinergia-client/components/sinergia-widget-entity/services/sinergia-widget-entity-path.service';

@Injectable()
export class SinergiaCommonHttpService {

  /**
   * Rest services of common module
   * @constructor
   * @param {HttpClient} http
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaCommonPathService} _zCommonPathSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaWidgetEntityPathService} _zwEntityPathSrv
   */
  constructor(private http: HttpClient,
              private zLocaleSrv: SinergiaLocaleService,
              private _zCommonPathSrv: SinergiaCommonPathService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zwEntityPathSrv: SinergiaWidgetEntityPathService) { }

  /**
   * Method call WsRest for get notifications unreads count
   * @return {Observable<any>} Observable del rest di getNotificatiosUreadSCount
   */
  getNotificatiosUreadSCount(): Observable<any> {
    const url = this._zCommonPathSrv.getNotificatiosUreadSCount();
    return this.http.get<any>(url)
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
   * Method call WsRest for get combobox, date - timesSuggestedList, autocomplete list
   * @return {Observable<any>} Observable del rest di getComboPropertiesAvailableValues
   */
  getComboPropertiesAvailableValues(payload: any): Observable<any> {
    let url = this._zCommonPathSrv.getComboPropertiesAvailableValues();

    // headers info
    // entityType, itemJCRUUID, propertyNameList - 'prop1,prop2,pro3....'
    // @returns responce = {prop1: [], prop2:[], ....}

    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('itemId', payload.itemJCRUUID || '');
    headers = headers.append('collectionName', payload.entityType);
    headers = headers.append('entityType', payload.entityType);
    headers = headers.append('propertyNameList', payload.propertyNameList);

    return this.http.get<any>(url, {headers})
      .pipe(
        map((response: any) => {
          return response.data;
        })
      );
  }

  /**
   * Get list of identified data filtered for weakReference
   * @param {string} value
   * @param {string} weakReference
   * @param {string} limit
   * @return {Observable<any>} Observable del rest di getItemReference
   */
  getItemReference(value: string, weakReference: string, limit: number): Observable<any> {
    let url = this._zCommonPathSrv.getItemReference();
    url = url.replace('{weakReference}', weakReference);

    // set header parameter itemJCRUUID
    let headers = new HttpHeaders();
    headers = headers.append('search', value);
    headers = headers.append('limit', limit.toString());

    return this.http.get<any>(url, {headers})
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(error => {
            return throwError(error);
          }
        )
      );
  }

  /**
   * Method that remove favorite from list
   * @param {string} itemJCRUUID
   * @param {string} collectionName
   * @returns {Observable<any>} Observable del rest di removeFavorites
   */
  deleteRemoveFavorites(itemJCRUUID: string, collectionName: string): Observable<any> {
    // The client and core controllers expose this value as the itemId header.
    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemJCRUUID);
    headers = headers.append('collectionName', collectionName);
    // get path
    const url = this._zCommonPathSrv.getFavorite();

    return this.http.delete<any>(url, {headers})
      .pipe(
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Method that insert favorite from list
   * @param {string} itemJCRUUID
   * @param {string} collectionName
   * @returns {Observable<any>} Observable del rest di removeFavorites
   */
  postAddFavorites(itemJCRUUID: string, collectionName: string): Observable<any> {
    // The client and core controllers expose this value as the itemId header.
    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemJCRUUID);
    headers = headers.append('collectionName', collectionName);

    // get path
    const url = this._zCommonPathSrv.getFavorite();

    return this.http.post<any>(url, null, {headers})
      .pipe(
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Execute rest in imported js code
   */
  executeImportedRest(type: string, path: string, headers: any = null, body: any = null): Observable<any> {
    if (!type || !path) {
      return null;
    }

    // elaborazione header
    let httpHeaders = new HttpHeaders();
    for (const [key, value] of Object.entries(headers)) {
      if (typeof value === 'string') {
        httpHeaders = httpHeaders.append(key, value);
      } else {
        httpHeaders = httpHeaders.append(key, value.toString());
      }
    }

    switch (type) {
      case 'get':
        return this.http.get<any>(path, {headers: httpHeaders})
          .pipe(
            map((response: any) => {
              return response.data;
            }),
            catchError(err => {
              return throwError(err.error);
            })
          );
      case 'post':
        break;
      case 'put':
        break;
      case 'delete':
        break;
    }

    return null;
  }

  /**
   * Get Organization logo
   * @return {Observable<any>} Observable rest of getOrganizationLogo
   */
  getOrganizationLogo(): Observable<any> {
    const url = this._zCommonPathSrv.getOrganizationLogo();

    return this.http.get<any>(url)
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
   * Delete Items Notes
   * @param {string} searchId
   * @return {Observable<any>} Observable rest of getDeleteItemsNotes
   */
  getDeleteSearchPaged(searchId:string): Observable<any> {
    const url = this._zwEntityPathSrv.getSearchPaged();

    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('searchId', searchId);

    return this.http.delete<any>(url, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }
}
