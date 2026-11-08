import { Injectable } from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// ext lib
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// services
import {SinergiaSettingsPathService} from './sinergia-settings-path.service';
import {SinergiaLocaleService} from '../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../sinergia-common/services/sinergia-utilities.service';

// models
import {IChangePasswordPayload, IResultResponse} from '../../../models';

@Injectable()
export class SinergiaSettingsHttpService {

  /**
   * Rest services of Sinergia-Settings
   * @constructor
   * @param {HttpClient} _http
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaSettingsPathService} _zSettingsPathServ
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   */
  constructor(private _http: HttpClient,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zSettingsPathServ: SinergiaSettingsPathService,
              private _zUtilitiesSrv: SinergiaUtilitiesService) { }

  /**
   * Method call WsRest for get configuration current user
   * @return {Observable<any>} Observable rest of getConfigUser
   */
  getConfigUser(): Observable<any> {
    const url = this._zSettingsPathServ.getConfigUser();

    return this._http.get<any>(url)
      .pipe(
        map((response: IResultResponse) => {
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
   * Method call WsRest for get configuration current user languages
   * @param {string} language
   * @return {Observable<any>} Observable rest of getUserLanguages
   */
  getUserLanguages(language: string): Observable<any> {
    // set header parameter language
    let headers = new HttpHeaders();
    headers = headers.set('language', language);
    const url = this._zSettingsPathServ.getUserLanguages();

    return this._http.put<any>(url, null, {headers})
      .pipe(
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
   * Method call WsRest for get configuration user notifications
   * @param {number} notificationQuantityMax
   * @param {number} notificationQuantityValidity
   * @return {Observable<any>} Observable rest of getUserNotifications
   */
  getUserNotifications(notificationQuantityMax: number, notificationQuantityValidity: number): Observable<any> {
    // set header parameter notifications config
    let headers = new HttpHeaders();
    headers = headers.set('notificationQuantityMax', notificationQuantityMax.toString());
    headers = headers.set('notificationQuantityValidity', notificationQuantityValidity.toString());
    const url = this._zSettingsPathServ.geUserNotifications();

    return this._http.put<any>(url, null, {headers})
      .pipe(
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
   * Method call WsRest for upload new avatar
   * @param {any} avatar
   * @return {Observable<any>} Observable rest of getUserNotifications
   */
  getUserAvatar(avatar: any): Observable<any> {
    const url = this._zSettingsPathServ.geUserAvatar();
    const formData: FormData = new FormData();
    formData.append('file', avatar);

    return this._http.put<any>(url, formData)
      .pipe(map((response: IResultResponse) => {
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
   * Method call WsRest for PasswordChange
   * @param {IChangePasswordPayload} payload
   * @return {Observable<any>} Observable rest of getPasswordChange
   */
  getPasswordChange(payload: IChangePasswordPayload): Observable<any> {

    const url = this._zSettingsPathServ.getPasswordChange();

    return this._http.put<any>(url, payload)
      .pipe(
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]){
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Method that makes the rest call to receive the list of tags
   * @return {Observable<any>} Observable rest of getTagsAll
   */
  getTagsAll(): Observable<any> {
    const url = this._zSettingsPathServ.getTagsAll();

    return this._http.get<any>(url)
      .pipe(
        map((response: IResultResponse) => {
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
   * Method that makes the call rest insert a new tag
   * @param {string} tag
   * @return {Observable<any>} Observable rest of getPostTags
   */
  getPostTags(tag: string): Observable<any> {
    const url = this._zSettingsPathServ.getTags();
    // set header parameter tag
    let headers = new HttpHeaders();
    headers = headers.append('tag', tag);

    return this._http.post<any>(url, null, {headers})
      .pipe(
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
   * @param {string} tagJcrUUID
   * @return {Observable<any>} Observable rest of getTagRemove
   */
  getTagRemove(tagJcrUUID: string): Observable<any> {

    const url = this._zSettingsPathServ.getTags();
    // set header parameter tag
    let headers = new HttpHeaders();
    headers = headers.append('tagJcrUUID', tagJcrUUID);

    return this._http.delete<any>(url, {headers})
      .pipe(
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
   * Method call WsRest for get message validate password
   * @return {Observable<any>} Observable rest of getMessageValidatePassword
   */
  getMessageValidatePassword(): Observable<any> {

    const url = this._zSettingsPathServ.getMessageValidatePassword();

    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }
}
