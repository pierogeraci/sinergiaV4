import {Injectable} from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// services
import {SinergiaLookupPathService} from './sinergia-lookup-path.service';

// ext lib
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

@Injectable()
export class SinergiaLookupHttpService {

  /**
   * @constructor
   * @param {HttpClient} _http
   * @param {SinergiaLookupPathService} _zLookupPathSrv
   */
  constructor(private _http: HttpClient,
              private _zLookupPathSrv: SinergiaLookupPathService) { }

  /**
   * Get list of identified data filtered for weakReference
   * @param {string} search
   * @param {string} entityType
   * @param {string} propertyName
   * @param {string} limit
   * @param {any[]} filters
   * @return {Observable<any>} Observable del rest di getItemReference
   */
  getItemReferenceSearch(search: string, entityType: string, propertyName: string, limit: number, filters: any[]): Observable<any> {
    const url = this._zLookupPathSrv.getItemReferenceSearch();

    // set header parameter itemJCRUUID
    let headers = new HttpHeaders();
    headers = headers.append('search', search);
    headers = headers.append('entityType', entityType);
    headers = headers.append('propertyName', propertyName);
    headers = headers.append('limit', limit.toString());
    return this._http.post<any>(url, {filters}, {headers})
      .pipe(
        map((response: any) => {
          return response.data.items;
        }),
        catchError(error => {
            return throwError(error);
          }
        )
      );
  }
}
