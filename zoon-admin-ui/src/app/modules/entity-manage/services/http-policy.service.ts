import {Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {catchError, Observable, of, tap, throwError} from 'rxjs';

// interfaces
import {IPolicy, IReference} from '../models/interfaces';

// services
import {PathPolicyService} from './path-policy.service';
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service';

@Injectable({
  providedIn: 'root'
})
export class HttpPolicyService {

  /**
   * Constructor policy service
   * @param {HttpClient} _http
   * @param {PathPolicyService} _pathPolicySrv
   * @param {SnackbarService} _snackbarSrv
   */
  constructor(
    private _http: HttpClient,
    private _pathPolicySrv: PathPolicyService,
    private _snackbarSrv: SnackbarService
  ) {}

  private handleError(err: any): Observable<never> {
    this._snackbarSrv.viewNotice('error', err?.error || 'INTERNAL_SERVER_ERROR');
    return throwError(() => err);
  }

  /**
   * Method call WsRest for get policy by id
   * @param {string} entityId
   * @param {string} id
   * @return {Observable<IPolicy>} Observable rest of getPolicy
   */
  getPolicyById(entityId: string, id: string): Observable<IPolicy> {
    const url = this._pathPolicySrv.getPolicy(entityId, id);
    return this._http.get<IPolicy>(url).pipe(
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Method call WsRest for new policy
   * @param {string} entityId
   * @param {IPolicy} payload
   * @return {Observable<IPolicy>} Observable rest of saveNewJob
   */
  saveNewPolicy(entityId: string, payload: IPolicy): Observable<IPolicy> {
    const url = this._pathPolicySrv.createPolicy(entityId);
    return this._http.post<IPolicy>(url, payload).pipe(
      tap((res: IPolicy) => {
        this._snackbarSrv.viewNotice('done', 'POLICY_CREATED');
      }),
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Method call WsRest for update policy
   * @param {string} entityId
   * @param {IPolicy} payload
   * @return {Observable<IPolicy>} Observable rest of updatePolicy
   */
  updatePolicy(entityId: string, payload: IPolicy): Observable<IPolicy> {
    const url = this._pathPolicySrv.updatePolicy(entityId);
    return this._http.put<IPolicy>(url, payload).pipe(
      tap((res:IPolicy) => {
        this._snackbarSrv.viewNotice('done', 'POLICY_UPDATED');
      }),
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Method call WsRest for delete policy
   * @param {string} entityId
   * @param {string} id
   * @return {Observable<void>} Observable rest of deleteJob
   */
  deletePolicy(entityId: string, id: string): Observable<void> {
    const url = this._pathPolicySrv.deletePolicy(entityId, id);
    return this._http.delete<void>(url).pipe(
      tap((res: void) => {
        this._snackbarSrv.viewNotice('done', 'POLICY_DELETED');
      }),
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Method call WsRest for get principal type
   * @return {Observable<strjing[]>} Observable rest of getPrincipalType
   */
  getPrincipalType(): Observable<string[]> {
    // todo @stefano pirone creare liquidbase
    return of([
      'Chiunque',
      'Definizione di ruolo',
      'Gruppo',
      'Ruolo',
      'Principal generico'
    ])
    const url = '';
    return this._http.get<string[]>(url).pipe(
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Method call WsRest for get principal type
   * @return {Observable<string[]>} Observable rest of getSourceType
   */
  getSourceType(): Observable<string[]> {
    // todo @stefano pirone creare liquidbase
    return of([
      'da lista',
      'da componente',
      'da regola'
    ])
    const url = '';
    return this._http.get<string[]>(url).pipe(
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Method call WsRest for get referecence by source e principal type
   * @param {string} entityId
   * @param {string} principalType
   * @param {string} policySourceType
   * @return {Observable<IPolicy>} Observable rest of saveNewJob
   */
  getReferencesBySourceType(entityId: string, principalType: string, policySourceType: string): Observable<IReference[]> {
    const url = this._pathPolicySrv.getReferencesBySourceType(entityId);
    let params = new HttpParams()
      .set('principalType', principalType);

    if (policySourceType) {
      params = params.set('policySourceType', policySourceType);
    }

    return this._http.post<IReference[]>(url, null , {params}).pipe(
      tap((res: IReference[]) => {
        return res;
      }),
      catchError(err => this.handleError(err))
    );
  }
}
