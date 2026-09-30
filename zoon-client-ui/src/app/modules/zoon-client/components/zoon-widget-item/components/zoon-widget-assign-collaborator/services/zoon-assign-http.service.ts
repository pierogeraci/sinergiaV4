import { Injectable } from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// services
import {ZoonLocaleService} from '../../../../../../../services/zoon-locale.service';
import {ZoonAssignPathService} from './zoon-assign-path.service';
import {ZoonUtilitiesService} from '../../../../../../zoon-common/services/zoon-utilities.service';

// ext lib
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// models
import {IResultResponse} from '../../../../../../../models';

@Injectable()
export class ZoonAssignHttpService {

  /**
   * Rest services of Zoon Widget Assign collaborator
   * @constructor
   * @param {HttpClient} _http
   * @param {ZoonAssignPathService} _zAssignPathSrv
   * @param {ZoonLocaleService} _zLocaleSrv
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   */
  constructor(private _http: HttpClient,
              private _zAssignPathSrv: ZoonAssignPathService,
              private _zLocaleSrv: ZoonLocaleService,
              private _zUtilitiesSrv: ZoonUtilitiesService) { }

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
      // @ts-ignore
      headers = headers.append(key, value);
    }

    return this._http.post<any>(url, {}, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response;
        }),
        catchError(err => {
          if (!!err.error && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Get collaborators list
   * @param {string} itemJCRUUID
   * @return {Observable<any>} Observable rest of getCollaborators
   */
  getCollaborators(itemJCRUUID: string): Observable<any> {
    const url = this._zAssignPathSrv.getItemCollaborator();

    // add params to the header
    let headers = new HttpHeaders();
      // @ts-ignore
    headers = headers.append('itemJCRUUID', itemJCRUUID);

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
   * @param {string} itemJCRUUID
   * @param {string} structuredJcrUUID
   * @return {Observable<any>} Observable rest of removeCollaborators
   */
  removeCollaborators(itemJCRUUID: string, structuredJcrUUID: string): Observable<any> {
    const url = this._zAssignPathSrv.getItemCollaborator();

    // add params to the header
    let headers = new HttpHeaders();
    // @ts-ignore
    headers = headers.append('itemJCRUUID', itemJCRUUID);
    headers = headers.append('structuredJcrUUID', structuredJcrUUID);

    return this._http.delete<any>(url, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          if (!!err.error && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }
}
