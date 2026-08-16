import {Injectable} from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// service
import {ZoonWidgetEntityPathService} from './zoon-widget-entity-path.service';
import {ZoonLocaleService} from '../../../../../services/zoon-locale.service';
import {ZoonClientService} from '../../../services';

// models
import {IConfigProperty, IEntitysFilters, IFilter, IResultResponse} from '../../../../../models';
import {ZoonUtilitiesService} from '../../../../zoon-common/services/zoon-utilities.service';

@Injectable()
export class ZoonWidgetEntityHttpService {

  /**
   * Rest services of Widget-Entity
   * @constructor
   * @param {HttpClient} http
   * @param {ZoonWidgetEntityPathService} zwEntityPathSrv
   * @param {ZoonLocaleService} zLocaleSrv
   * @param {ZoonClientService} zClientSrv
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   */
  constructor(private http: HttpClient,
              private zwEntityPathSrv: ZoonWidgetEntityPathService,
              private zLocaleSrv: ZoonLocaleService,
              private zClientSrv: ZoonClientService,
              private _zUtilitiesSrv: ZoonUtilitiesService) {
  }

  /** Method that makes the rest call to read the items according to the filters passed
   * @param {IEntitysFilters} parameters
   * @returns {Observable<any>} Observable del rest di postSearchPaged
   */
  postSearchPaged(parameters: IEntitysFilters, collectionName?: string): Observable<any> {
    // get path
    const url = this.zwEntityPathSrv.getSearchPaged();

    let filters = [];
    // add params to the header
    let headers = new HttpHeaders();
    for (let [key, value] of Object.entries(parameters)) {
      if (key === 'search') {
        filters = parameters.search;
      } else {
        if (value == null) {
          continue;
        }
        headers = headers.append(key, value);
      }
    }

    // add collectionName header (required by the backend)
    if (collectionName) {
      headers = headers.append('collectionName', collectionName);
    }

    // Flatten and sanitize filters before sending to the backend.
    // The Angular model allows IFilter[][] (grouped arrays) and mixes:
    //   - string literals like "AND" / "OR" as logical-operator separators
    //   - RSQL-format objects (with rsqlPF/rsqlSF/operator fields) representing
    //     system/sidebar filters that are NOT compatible with the engine's SearchFilter
    //     schema (which requires fieldName/operationType/logicalCondition/value).
    // Only objects that carry a non-null "fieldName" are valid SearchFilter DTOs;
    // everything else is dropped before sending to the backend to prevent NPE on
    // SearchFilter.getFieldName().equals(...) in ItemService.
    const flatFilters = (filters as any[]).reduce((acc: any[], item: any) => {
      if (Array.isArray(item)) {
        // Flatten nested group, keep only valid SearchFilter objects
        return acc.concat(
          item.filter((f: any) => f !== null && typeof f === 'object' && f.fieldName != null)
        );
      } else if (item !== null && typeof item === 'object' && item.fieldName != null) {
        // Keep only valid SearchFilter objects (with fieldName)
        return acc.concat([item]);
      }
      // Skip: string separators ("AND"/"OR") and RSQL-format UI-model objects
      return acc;
    }, []);

    return this.http.post<any>(url, {filters: flatFilters}, {headers})
      .pipe(
        map((response: IResultResponse) => {
          // Two backend contracts exist:
          //  - JCR flow: data = { searchId } -> caller continues with count/paged by searchId
          //  - engine-native flow: data = direct list of items (no searchId)
          // Return data as-is; the caller distinguishes by presence of searchId.
          return response ? response.data : null;
        }),
        catchError(err => {
          return throwError(err);
        })
      );
  }

  /** Method that makes the rest call to read the count according to the filters passed
   * @param {string} searchId
   * @returns {Observable<any>} Observable del rest di getSearchCount
   */
  getSearchCount(searchId: string): Observable<any> {
    // get path
    const url = this.zwEntityPathSrv.getSearchCount();
    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('searchId', searchId);

    return this.http.get<any>(url, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err);
        })
      );
  }

  /** Method that makes the rest call to read the count according to the filters passed
   * @param {string} searchId
   * @returns {Observable<any>} Observable del rest di getSearchPaged
   */
  getSearchPaged(searchId: string): Observable<any> {
    // get path
    const url = this.zwEntityPathSrv.getSearchPaged();
    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('searchId', searchId);

    return this.http.get<any>(url, {headers})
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
   * Call wsRest for execute action from item list
   * @param {string[]} actionName
   * @param {string} jcrUUID
   * @returns {Observable<any>} Observable del rest di getEntitiesAction
   */
  getEntitiesAction(actionName: string, jcrUUID: string[]): Observable<any> {
    // get path
    const url = this.zwEntityPathSrv.getEntitiesAction();

    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('actionName', actionName);

    return this.http.post<any>(url, jcrUUID, {headers})
      .pipe(
        map((response: IResultResponse) => {
          if (!!response.messageMultilingual) {
            this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
          }
        }),
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Call wsRest for send table configuration
   * @param {IConfigProperty[]} payload
   * @param {string} entityType
   * @returns {Observable<any>} Observable del rest di getConfigProperties
   */
  getConfigProperties(payload: IConfigProperty[], entityType: string): Observable<any> {
    // get path
    const url = this.zwEntityPathSrv.getConfigProperties();

    let headers = new HttpHeaders();
    headers = headers.append('entityType', entityType);

    return this.http.post<any>(url, payload, {headers})
      .pipe(
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }
}
