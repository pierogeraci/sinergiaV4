import {Injectable} from '@angular/core';
import {HttpClient, HttpHeaders, HttpParams} from '@angular/common/http';
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// services
import {ZoonWidgetProfilePathService} from './zoon-widget-profile-path.service';
import {ZoonLocaleService} from '../../../../../services/zoon-locale.service';
import {ZoonUtilitiesService} from '../../../services/zoon-utilities.service';

// models
import {IProfile, IResultResponse} from '../../../../../models';

@Injectable({
  providedIn: 'root'
})
export class ZoonWidgetProfileHttpService {

  /**
   * Rest services of Widget-Profile
   * @constructor
   * @param {HttpClient} http
   * @param {ZoonWidgetProfilePathService} zwProfilePathServ
   * @param {ZoonLocaleService} zLocaleSrv
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   */
  constructor(private http: HttpClient,
              private zwProfilePathServ: ZoonWidgetProfilePathService,
              private zLocaleSrv: ZoonLocaleService,
              private _zUtilitiesSrv: ZoonUtilitiesService) {
  }

  /**
   * Metodo che effettua la chiamata rest per leggere i profili dell'User
   * @return {Observable<any>} Observable del rest di getProfile
   */
  getProfiles(): Observable<any> {
    const url = this.zwProfilePathServ.getProfiles();
    return this.http.get<any>(url)
      .pipe(
        map((response: IResultResponse) => {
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
   * Method call WsRest for set used profile
   * @param {IProfile} profile
   * @return {Observable<any>} Observable rest of setUsedProfile
   */
  getUsedProfile(profile: IProfile): Observable<any> {
    // set header parameter idUserProfile
    let headers = new HttpHeaders();
    headers = headers.append('jcrUUID', profile.jcrUUID);

    const url = this.zwProfilePathServ.getUsedProfile();
    // return this.http.get<any>(url)
    return this.http.put<any>(url, null, {headers})
      .pipe(
        map((response: IResultResponse) => {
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
   * Method call WsRest for logout
   * @param {any} payload
   * @return {Observable<any>} Observable rest of getLogout
   */
  getLogout(payload:any): Observable<any> {
    const url = this.zwProfilePathServ.getLogout();

    // return this.http.get(url)
    return this.http.put(url, payload)
      .pipe(
        catchError(
          err => {
            // view snackbar for error
            if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
              this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
            }
            return throwError(err);
          }
        )
      );
  }
}
