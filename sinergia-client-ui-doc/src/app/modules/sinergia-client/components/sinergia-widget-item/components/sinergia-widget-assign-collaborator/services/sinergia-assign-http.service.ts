import { Injectable } from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// services
import {SinergiaLocaleService} from '../../../../../../../services/sinergia-locale.service';
import {SinergiaAssignPathService} from './sinergia-assign-path.service';
import {SinergiaUtilitiesService} from '../../../../../../sinergia-common/services/sinergia-utilities.service';

// ext lib
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// models
import {IResultResponse} from '../../../../../../../models';

@Injectable()
export class SinergiaAssignHttpService {

  /**
   * Rest services of Sinergia Widget Assign collaborator
   * @constructor
   * @param {HttpClient} _http
   * @param {SinergiaAssignPathService} _zAssignPathSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   */
  constructor(private _http: HttpClient,
              private _zAssignPathSrv: SinergiaAssignPathService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService) { }

  /**
   * Add a new collaborator to an Item
   * @param {any} headerParameters
   * @return {Observable<any>} Observable rest of addNewCollaborator
   */
  addNewCollaborator(headerParameters: any): Observable<any> {
    const url = this._zAssignPathSrv.getItemCollaborator();

    // add params to the header
    let headers = new HttpHeaders();
    for (const [key, value] of Object.entries(headerParameters)) {
      if (value == null) continue; // guard: skip null/undefined
      // @ts-ignore
      headers = headers.append(key, String(value));
    }

    return this._http.post<any>(url, {}, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response;
        }),
        catchError(err => {
          if (!!err.error && !!err.error.messageMultilingual?.[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Get collaborators list
   * @param {string} itemId
   * @param {string} collectionName collection delle istanze (es. 'entryProtocolInstances')
   * @return {Observable<any>} Observable rest of getCollaborators
   */
  /**
   * Profili attivi con cui il record può essere condiviso (escluso il profilo corrente).
   */
  getShareableProfiles(itemId: string, collectionName: string): Observable<any[]> {
    const url = `${this._zAssignPathSrv.getItemCollaborator()}profiles/`;

    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemId);
    headers = headers.append('collectionName', collectionName);

    return this._http.get<any>(url, {headers})
      .pipe(map((response: IResultResponse) => response.data || []));
  }

  getCollaborators(itemId: string, collectionName: string): Observable<any> {
    const url = this._zAssignPathSrv.getItemCollaborator();

    // header richiesti dal servizio sinergia-client-doc
    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemId);
    headers = headers.append('collectionName', collectionName);

    return this._http.get<any>(url, {headers})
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
   * Remove collaborator
   * @param {string} itemId
   * @param {string} structuredId
   * @param {string} collectionName
   * @return {Observable<any>} Observable rest of removeCollaborators
   */
  removeCollaborators(itemId: string, structuredId: string, collectionName: string): Observable<any> {
    const url = this._zAssignPathSrv.getItemCollaborator();

    // header richiesti dal servizio sinergia-client-doc
    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemId);
    headers = headers.append('structuredId', structuredId);
    headers = headers.append('collectionName', collectionName);

    return this._http.delete<any>(url, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          if (!!err.error && !!err.error.messageMultilingual?.[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }
}
