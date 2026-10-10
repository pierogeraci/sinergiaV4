import {Injectable} from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// services
import {SinergiaLookupPathService} from './sinergia-lookup-path.service';

// ext lib
import {defer, EMPTY, Observable, throwError} from 'rxjs';
import {expand, map, reduce} from 'rxjs/operators';

export interface LookupPage {
  items: any[];
  lastPage: boolean;
  searchId: string | null;
}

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
    return defer(() => {
      const effectiveLimit = Number.isInteger(limit) && limit > 0 ? Math.min(limit, 100) : limit;
      let collected = 0;
      const cursors = new Set<string>();
      return this.getItemReferencePage(search, entityType, propertyName, effectiveLimit, filters).pipe(
        // A scan-budget page can be empty while accessible rows still exist further on.
        // Continue only until the autocomplete limit is filled; unsubscription cancels the chain.
        expand(page => {
          collected += page.items.length;
          if (page.lastPage || collected >= effectiveLimit) {
            return EMPTY;
          }
          if (!page.searchId || cursors.has(page.searchId)) {
            return throwError(() => new Error('Lookup did not return a progressing cursor'));
          }
          cursors.add(page.searchId);
          return this.getItemReferencePage(search, entityType, propertyName,
            effectiveLimit - collected, filters, page.searchId);
        }, 1),
        reduce((items: any[], page: LookupPage) => items.concat(page.items), [])
      );
    });
  }

  /** Also exposes lastPage and continuation for paged lookup consumers. */
  getItemReferencePage(search: string, entityType: string, propertyName: string, limit: number,
                       filters: any[], cursor: string | null = null): Observable<LookupPage> {
    if (!Number.isInteger(limit) || limit < 1) {
      return throwError(() => new Error('Lookup limit must be a positive integer'));
    }
    const url = this._zLookupPathSrv.getItemReferenceSearch();

    // set header parameter itemJCRUUID
    let headers = new HttpHeaders();
    headers = headers.append('search', search);
    headers = headers.append('entityType', entityType);
    headers = headers.append('propertyName', propertyName);
    headers = headers.append('limit', limit.toString());
    // The body passes unchanged through Client/Core/Entity; the old limit header did not.
    return this._http.post<any>(url, {filters, limit: Math.min(limit, 100), cursor}, {headers})
      .pipe(
        map((response: any) => response.data as LookupPage)
      );
  }
}
