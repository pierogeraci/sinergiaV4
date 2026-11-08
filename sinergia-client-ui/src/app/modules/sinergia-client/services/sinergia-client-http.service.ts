import {Injectable} from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// ext lib
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// services
import {SinergiaClientPathService} from './sinergia-client-path.service';
import {SinergiaLocaleService} from '../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../sinergia-common/services/sinergia-utilities.service';
import {IResultResponse} from "../../../models";

@Injectable()
export class SinergiaClientHttpService {

  /**
   * Rest services of Sinergia client
   * @constructor
   * @param {HttpClient} _http
   * @param {SinergiaClientPathService} _zcPathSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   */
  constructor(private _http: HttpClient,
              private _zcPathSrv: SinergiaClientPathService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService) {
  }

  /**
   * Method call WsRest for get user profile
   * @return {Observable<any>} Observable rest of getProfile
   */
  getUsedProfile(): Observable<any> {
    const url = this._zcPathSrv.getUsedProfile();

    // let params = new HttpParams();
    // params = params.append( 'name param', value );

    // return this.http.get<any>(url, params)
    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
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
   * Method call WsRest for get entities list
   * @param {string} entityTypes
   * @return {Observable<any>} Observable rest of getEntities
   */
  getEntities(entityTypes: string): Observable<any> {
    const url = this._zcPathSrv.getEntities();

    let headers = new HttpHeaders();
    headers = headers.append('entityTypes', entityTypes);

    return this._http.get<any>(url, {headers})
      .pipe(
        map((response: any) => {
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
   * Method call WsRest for get entities list
   * @param {string} entityType
   * @return {Observable<any>} Observable rest of getEntitiesAction
   */
  getEntitiesAction(entityType: string): Observable<any> {
    const url = this._zcPathSrv.getEntitiesAction();

    let headers = new HttpHeaders();
    headers = headers.append('entityType', entityType);

    return this._http.get<any>(url, {headers})
      .pipe(
        map((response: any) => {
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
   * Method call WsRest for get get widgets config
   * @return {Observable<any>} Observable rest of getEntities
   */
  getWidgetsConfig(): Observable<any> {
    const url = this._zcPathSrv.getWidgetsConfig();

    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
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
   * Method call WsRest for get filters config
   * @return {Observable<any>} Observable del rest di getFiltersConfig
   */
  getFiltersConfig(): Observable<any> {
    const url = this._zcPathSrv.getFiltersConfig();
    return this._http.get<any>(url)
      .pipe(
        map((response: any) => {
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
   * Method call WsRest for get all entities for logged profile
   * @return {Observable<any>} Observable rest of getAllEntities
   */
  getAllEntities(): Observable<any> {
    const url = this._zcPathSrv.getAllEntities();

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

  /**
   * Method call WsRest for get entities searchable by the logged profile
   * @return {Observable<any>} Observable rest of getSearchableEntities
   */
  getSearchableEntities(): Observable<any> {
    const url = this._zcPathSrv.getSearchableEntities();

    return this._http.get<any>(url)
      .pipe(
        map((response: any) => response.data),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for get all apps for logged profile
   * @return {Observable<any>} Observable rest of getAllApps
   */
  getAllApps(): Observable<any> {
    const url = this._zcPathSrv.getAllApps();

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

  /**
   * Add new tag associated to item
   * @param {any} payload
   * @param {string} code
   * @returns {Observable<any>} Observable del rest di updateUserApp
   */
  updateUserApp(payload: any, code: string): Observable<any> {
    // get path
    const url = this._zcPathSrv.getApp();

    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('code', code);

    return this._http.put<any>(url, payload, {headers})
      .pipe(
        map((response: any) => {
          if (!!response.messageMultilingual) {
            this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
          }
          return response;
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Method call WsRest for get all apps for logged profile
   * @param {string} code
   * @return {Observable<any>} Observable rest of getAllApps
   */
  updateLastAppOpen(code: string): Observable<any> {
    const url = this._zcPathSrv.getLastAppOpen();

    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('code', code);

    return this._http.put<any>(url, null, {headers})
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  // /** TODO non eliminare, per adesso non vienne utilizzato
  //  * Method call WsRest for get translation
  //  */
  // getDynamicTranslation(lang: string): Observable<any> {
  //   const url = this.zcPathSrv.getTraslations(lang);
  //
  //   // parametri per ?lang=it/en/blablabla
  //   // let params = new HttpParams();
  //   // params = params.append( 'name param', value );
  //
  //   // return this.http.get<any>(url, params)
  //   return this.http.get<any>(url)
  //     .pipe(
  //       catchError(err => {
  //         // operazioni di visualizzazione dei messagi nella snackBar
  //         return throwError(err);
  //       })
  //     );
  //
  // }

  /**
   * Method call WsRest for execute entity's action
   * @param {string} entityType
   * @param {string} actionName
   * @param {any} body
   * @return {Observable<any>} Observable rest of executeAction
   */
  executeAction(entityType: string, actionName: string, body: any): Observable<any> {
    const url = this._zcPathSrv.getEntitiesActionExecute();

    let headers = new HttpHeaders();
    headers = headers.append('entityType', entityType);
    headers = headers.append('actionName', actionName);

    if(!body) {
      body = {};
    }

    return this._http.post<any>(url, body,{headers})
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          } else {
            // regola di validazione dell'entità: il messaggio arriva annidato nel corpo dell'errore
            this._zUtilitiesSrv.viewValidationErrors(err.error);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Method call WsRest for check password expired
   * @param {any} payload
   * @return {Observable<{validation: boolean, navigation: {jcrUUIDItem: string, entityJcrName: string}}>} Observable rest of getPasswordExpired
   */
  getExecuteRule(payload: any): Observable<{validation: boolean, navigation: {jcrUUIDItem: string, entityJcrName: string}}> {

    const url = this._zcPathSrv.getExecuteRule();

    return this._http.post<any>(url, payload)
      .pipe(
        map((response: IResultResponse) => {
          return response.data.result;
        }),
        catchError(err => {
          return throwError(err);
        })
      );
  }

  /**
   * Method call WsRest for get root items (no parent) of a folder entity
   * @param {string} entityName
   * @return {Observable<any>} Observable rest of getHierarchyRoots
   */
  getHierarchyRoots(entityName: string): Observable<any> {
    const url = this._zcPathSrv.getHierarchyRoots(entityName);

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

  /**
   * Method call WsRest for get direct children of an item in the folder hierarchy
   * @param {string} parentId
   * @return {Observable<any>} Observable rest of getHierarchyChildren
   */
  getHierarchyChildren(parentId: string): Observable<any> {
    const url = this._zcPathSrv.getHierarchyChildren(parentId);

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

  /**
   * Method call WsRest for get the whole subtree rooted at an item in the folder hierarchy
   * @param {string} nodeId
   * @return {Observable<any>} Observable rest of getHierarchySubtree
   */
  getHierarchySubtree(nodeId: string): Observable<any> {
    const url = this._zcPathSrv.getHierarchySubtree(nodeId);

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

  /**
   * Method call WsRest for get the breadcrumb (root to item) of an item in the folder hierarchy
   * @param {string} itemId
   * @return {Observable<any>} Observable rest of getHierarchyBreadcrumb
   */
  getHierarchyBreadcrumb(itemId: string): Observable<any> {
    const url = this._zcPathSrv.getHierarchyBreadcrumb(itemId);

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

  /**
   * Method call WsRest for get the entity types the current user can create as direct children
   * of an item in the folder hierarchy
   * @param {string} parentId
   * @return {Observable<any>} Observable rest of getHierarchyCreationOptions
   */
  getHierarchyCreationOptions(parentId: string): Observable<any> {
    const url = this._zcPathSrv.getHierarchyCreationOptions(parentId);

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

  /**
   * Method call WsRest for get the entity types actually present among the direct children
   * of a folder, with counts. Used only by the folder-tree list's filter panel, to know which
   * columns/fields to propose instead of relying on the folder entity's own (often empty)
   * filterable fields.
   * @param {string} parentId
   * @return {Observable<any>} Observable rest of getHierarchyContentTypes
   */
  getHierarchyContentTypes(parentId: string): Observable<any> {
    const url = this._zcPathSrv.getHierarchyContentTypes(parentId);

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
