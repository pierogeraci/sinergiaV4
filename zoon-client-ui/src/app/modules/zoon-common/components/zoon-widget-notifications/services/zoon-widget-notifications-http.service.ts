import { Injectable } from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// ext lib
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// services
import {ZoonWidgetNotificationsPathService} from './zoon-widget-notifications-path.service';
import {ZoonLocaleService} from '../../../../../services/zoon-locale.service';
import {ZoonUtilitiesService} from '../../../services/zoon-utilities.service';

// models
import {IEntitysFilters} from '../../../../../models';

@Injectable({
  providedIn: 'root'
})
export class ZoonWidgetNotificationsHttpService {

  /**
   * Rest services of Widget-Notification
   * @constructor
   * @param {HttpClient} http
   * @param {ZoonWidgetNotificationsPathService} zwNotificationsPathServ
   * @param {ZoonLocaleService} zLocaleSrv
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   */
  constructor(private http: HttpClient,
              private zwNotificationsPathServ: ZoonWidgetNotificationsPathService,
              private zLocaleSrv: ZoonLocaleService,
              private _zUtilitiesSrv: ZoonUtilitiesService) { }

  /**
   * Method call WsRest for get Notifications List
   * @params {IWidgetHeaders} httpheaderParam
   * @return {Observable<any>} Observable del rest di getNotifications
   */
  getNotificationsPaged(httpheaderParam: IEntitysFilters): Observable<any> {

    const url = this.zwNotificationsPathServ.getNotificationsPaged();
    // add params to the header
    let headers = new HttpHeaders();
    for (const [key, value] of Object.entries(httpheaderParam)) {
      if (value === null) {
        continue;
      }
      headers = headers.append(key, httpheaderParam[key]);
    }
    return this.http.get<any>(url, {headers})
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Method call WsRest mark as reads all notifications
   * @return {Observable<any>} Observable rest of getPasswordRecovery
   */
  getNotificationsReadsAll(): Observable<any> {
    const url = this.zwNotificationsPathServ.getNotificationsReadsAll();

    return this.http.put(url, null)
      .pipe(
        catchError(
          err => {
            // view snackbar for error
            if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
              this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
            }
            return throwError(err.error);
          }
        )
      );
  }

  /**
   * Method call WsRest for mark as unread a notification
   * @param {number} idUserProfileNotification
   * @return {Observable<any>} Observable rest of getNotificationUnread
   */
  getNotificationUnread(idUserProfileNotification: number): Observable<any> {
    // set header parameter emailAddress
    let headers = new HttpHeaders();
    headers = headers.set('idUserProfileNotification', idUserProfileNotification.toString());
    const url = this.zwNotificationsPathServ.getNotificationUnread();

    return this.http.put(url, null, {headers})
      .pipe(
        catchError(
          err => {
            // view snackbar for error
            if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
              this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
            }
            return throwError(err.error);
          }
        )
      );
  }

  /**
   * Method call WsRest for mark as read a notification
   * @param {number} idUserProfileNotification
   * @return {Observable<any>} Observable rest of getNotificationUnread
   */
  getNotificationReads(idUserProfileNotification: number): Observable<any> {
    // set header parameter emailAddress
    let headers = new HttpHeaders();
    headers = headers.set('idUserProfileNotification', idUserProfileNotification.toString());
    const url = this.zwNotificationsPathServ.getNotificationReads();

    return this.http.put(url, null, {headers})
      .pipe(
        catchError(
          err => {
            // view snackbar for error
            if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
              this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
            }
            return throwError(err.error);
          }
        )
      );
  }
}
