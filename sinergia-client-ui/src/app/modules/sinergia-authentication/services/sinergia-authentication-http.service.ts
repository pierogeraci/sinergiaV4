import {Injectable} from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// ext lib
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// services
import {SinergiaAuthenticationPathService} from './sinergia-authentication-path.service';
import {SinergiaLocaleService} from '../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../sinergia-common/services/sinergia-utilities.service';

// const
import {ERROR_CODE} from '../../sinergia-common/config/config';

// models
import {IAuthenticationPayload, IChangePasswordPayload, ILoginResponse, IResultResponse} from '../../../models';

// utils
import {ILoginError, normalizeLoginError} from '../utils/login-error.util';

@Injectable()
export class SinergiaAuthenticationHttpService {

  /**
   * Rest services of Authentication
   * @constructor
   * @param {HttpClient} http
   * @param {SinergiaAuthenticationPathService} zaPathSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   */
  constructor(private http: HttpClient,
              private zaPathSrv: SinergiaAuthenticationPathService,
              private zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService) {
  }

  /**
   * Method call WsRest for login
   * @param {IAuthenticationPayload} payload
   * @return {Observable<ILoginResponse>} Observable rest of getLogin
   */
  getLogin(payload: IAuthenticationPayload): Observable<ILoginResponse> {
    const url = this.zaPathSrv.getLogin();

    // @ts-ignore
    // return this.http.get<any>(url, payload)
    return this.http.post<ILoginResponse>(url, payload)
      .pipe(
        map((response: ILoginResponse) => {
          return response;
        }),
        catchError(err => {
          // il corpo dell'errore può essere assente o non strutturato (es. 401 senza body):
          // viene normalizzato per avere sempre codice e messaggio localizzato
          const loginError: ILoginError = normalizeLoginError(err, this.zLocaleSrv.getCurrentLanguage());

          // 409 (sessione concorrente) e 403 (password scaduta) sono gestiti dal componente di login
          if (loginError.code !== ERROR_CODE.code409 && loginError.code !== ERROR_CODE.code403) {
            this._zUtilitiesSrv.viewSnackBar('error', loginError.messageMultilingual);
          }
          return throwError(loginError);
        })
      );
  }

  /**
   * Method call WsRest for logout
   * @param {any} authData
   * @return {Observable<any>} Observable rest of getLogout
   */
  getLogout(authData: any): Observable<any> {

    const url = this.zaPathSrv.getLogout();

    return this.http.put<any>(url, authData)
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
   * Method call WsRest for Password recovery
   * @param {string} emailAddress
   * @return {Observable<any>} Observable rest of getPasswordRecovery
   */
  getPasswordRecovery(emailAddress: string): Observable<any> {
    // set header parameter emailAddress
    let headers = new HttpHeaders();
    headers = headers.set('emailAddress', emailAddress);
    headers = headers.append('language', this.zLocaleSrv.getCurrentLanguage());
    const url = this.zaPathSrv.getPasswordRecovery();

    return this.http.put<IResultResponse>(url, null, {headers})
      .pipe(
        map((response: IResultResponse) => {
          // view snackbar for success
            if (!!response.messageMultilingual) {
              this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
            }
        }),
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
   * Method call WsRest for Password recovery
   * @param {string} token
   * @return {Observable<any>} Observable rest of getConfirmPasswordRecovery
   */
  getConfirmPasswordRecovery(token: string): Observable<any> {
    // set header parameter emailAddress
    let headers = new HttpHeaders();
    headers = headers.set('tokenRecovery', token);
    const url = this.zaPathSrv.getConfirmPasswordRecovery();

    return this.http.put<IResultResponse>(url, null, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response;
        }),
        catchError(
          err => {
            return throwError(err.error);
          }
        )
      );
  }

  /**
   * Method call WsRest for PasswordChange
   * @param {IChangePasswordPayload} payload
   * @return {Observable<any>} Observable rest of getPasswordChange
   */
  getPasswordChange(payload: IChangePasswordPayload): Observable<any> {
    const url = this.zaPathSrv.getPasswordChange();

    return this.http.put<any>(url, payload)
      .pipe(
        map((response: IResultResponse) => {
          // view snackbar for success
          if (!!response.messageMultilingual) {
            this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
          }
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]){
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

    const url = this.zaPathSrv.getMessageValidatePassword();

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
}
