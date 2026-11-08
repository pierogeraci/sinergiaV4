import { Injectable } from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// ext lib
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// services
import {SinergiaWidgetNotificationsPathService} from './sinergia-widget-notifications-path.service';
import {SinergiaLocaleService} from '../../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../../services/sinergia-utilities.service';

// models
import {IEntitysFilters} from '../../../../../models';

@Injectable({
  providedIn: 'root'
})
export class SinergiaWidgetNotificationsHttpService {

  /**
   * Rest services of Widget-Notification
   * @constructor
   * @param {HttpClient} http
   * @param {SinergiaWidgetNotificationsPathService} zwNotificationsPathServ
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   */
  constructor(private http: HttpClient,
              private zwNotificationsPathServ: SinergiaWidgetNotificationsPathService,
              private zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService) { }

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
          this.viewErrorSnackBar(err);
          return throwError(() => err);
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
            this.viewErrorSnackBar(err);
            return throwError(() => err);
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
            this.viewErrorSnackBar(err);
            return throwError(() => err);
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
            this.viewErrorSnackBar(err);
            return throwError(() => err);
          }
        )
      );
  }

  /**
   * The notification endpoints can fail without a response body. Keep the
   * snackbar best-effort and let the component show its persistent error state.
   */
  private viewErrorSnackBar(err: any): void {
    const messageMultilingual = err?.error?.messageMultilingual;
    const language = this.zLocaleSrv.getCurrentLanguage();
    if (!!messageMultilingual && !!messageMultilingual[language]) {
      this._zUtilitiesSrv.viewSnackBar('error', messageMultilingual);
    }
  }
}
