import {Injectable} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {catchError, Observable, throwError} from 'rxjs';
import {TranslateService} from '@ngx-translate/core';

import {EnvironmentService} from '../../shared/services/environment.service';
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service';
import {IGrantableRule, IIntegrationKey, IIntegrationKeyRequest, IIssuedIntegrationKey} from '../models/interface';

/**
 * Integration keys used by external systems on sinergia-api (engine store).
 * Keys in clear text only travel in the responses of issue and rotate.
 */
@Injectable({
  providedIn: 'root'
})
export class HttpIntegrationKeyService {

  private readonly _base = 'api/integration-keys';

  constructor(private _http: HttpClient,
              private _environmentSrv: EnvironmentService,
              private _translateSrv: TranslateService,
              private _snackbarSrv: SnackbarService) {
  }

  private url(suffix: string = '/'): string {
    return this._environmentSrv.basePath + this._base + suffix;
  }

  list(): Observable<IIntegrationKey[]> {
    return this._http.get<IIntegrationKey[]>(this.url()).pipe(catchError(err => this.handleError(err)));
  }

  grantableRules(): Observable<IGrantableRule[]> {
    return this._http.get<IGrantableRule[]>(this.url('/rules')).pipe(catchError(err => this.handleError(err)));
  }

  issue(request: IIntegrationKeyRequest): Observable<IIssuedIntegrationKey> {
    return this._http.post<IIssuedIntegrationKey>(this.url(), request).pipe(catchError(err => this.handleError(err)));
  }

  update(id: string, request: IIntegrationKeyRequest): Observable<IIntegrationKey> {
    return this._http.put<IIntegrationKey>(this.url('/' + encodeURIComponent(id)), request)
      .pipe(catchError(err => this.handleError(err)));
  }

  rotate(id: string): Observable<IIssuedIntegrationKey> {
    return this._http.post<IIssuedIntegrationKey>(this.url('/' + encodeURIComponent(id) + '/rotate'), null)
      .pipe(catchError(err => this.handleError(err)));
  }

  revoke(id: string): Observable<IIntegrationKey> {
    return this._http.post<IIntegrationKey>(this.url('/' + encodeURIComponent(id) + '/revoke'), null)
      .pipe(catchError(err => this.handleError(err)));
  }

  delete(id: string): Observable<void> {
    return this._http.delete<void>(this.url('/' + encodeURIComponent(id)))
      .pipe(catchError(err => this.handleError(err)));
  }

  /**
   * The engine answers {message: CODE, data}; the snackbar translates outcome.CODE.
   */
  private handleError(err: any): Observable<never> {
    const code: string = typeof err?.error?.message === 'string' && /^[A-Z][A-Z0-9_]*$/.test(err.error.message)
      ? err.error.message : 'INTERNAL_SERVER_ERROR';
    const known = this._translateSrv.instant('outcome.' + code) !== 'outcome.' + code;
    this._snackbarSrv.viewNotice('error', known ? code : 'INTERNAL_SERVER_ERROR');
    return throwError(() => err);
  }
}
