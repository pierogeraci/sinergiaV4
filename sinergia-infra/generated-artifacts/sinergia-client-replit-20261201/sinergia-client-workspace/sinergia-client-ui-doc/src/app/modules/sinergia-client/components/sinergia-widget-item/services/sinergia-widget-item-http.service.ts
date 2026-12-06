import { Injectable } from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// etx lib
import {Observable, throwError} from 'rxjs';
import {catchError, map, timeout} from 'rxjs/operators';

// services
import {SinergiaWidgetItemPathService} from './sinergia-widget-item-path.service';
import {SinergiaLocaleService} from '../../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaStoreService} from '../../../../../services/sinergia-store.service';

// Models
import {IItem, IResultResponse, ITag} from '../../../../../models';

// const
import {FAIL_ERROR_UNAUTHORIZED_GET_ITEM_NEW_LOOKUP} from '../../../../sinergia-common/config/config';
import {LOOKUP_CREATE_NEW_PATH} from '../../../../../config/config';

@Injectable()
export class SinergiaWidgetItemHttpService {

  /**
   * Rest services of Widget-Item
   * @constructor
   * @param {HttpClient} http
   * @param {SinergiaWidgetItemPathService} zwItemPathSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaStoreService} _zStoreSrv
   */
  constructor(private http: HttpClient,
              private zwItemPathSrv: SinergiaWidgetItemPathService,
              private zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zStoreSrv: SinergiaStoreService) {
  }

  /**
   * Method that makes the rest call for item data
   * @param {string} itemId
   * @return {Observable<any>} Observable del rest di getItemDetails
   */
  getItemDetails(itemId: string, collectionName: string): Observable<any> {
    const url = this.zwItemPathSrv.getItemDetails();

    // set header parameter itemId and collectionName
    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemId);
    headers = headers.append('collectionName', collectionName);

    return this.http.get<IItem>(url, {headers})
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          // Unauthorized get item for create new lookup
          if (this._zStoreSrv.getClientState('current')?.activePath === LOOKUP_CREATE_NEW_PATH) {
            // view snackbar for error into create new lookup
            this._zUtilitiesSrv.viewSnackBar('error', FAIL_ERROR_UNAUTHORIZED_GET_ITEM_NEW_LOOKUP);
          }
          else if (!!err?.error?.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            // view snackbar for other error
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Method that makes the rest call for the item tags
   * @param {string} itemId
   * @return {Observable<any>} Observable del rest di getItemDetails
   */
  getItemAllTags(itemId: string): Observable<any> {
    const url = this.zwItemPathSrv.getItemAllTags();

    // set header parameter itemId
    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemId);

    return this.http.get<IItem>(url, {headers})
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err?.error?.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Add new tag associated to item
   * @param {string} tag
   * @param {string} itemJCRUUID
   * @returns {Observable<any>} Observable del rest di getNewItemsTags
   */
  getNewItemsTags(tag: string, itemJCRUUID: string, collectionName?: string): Observable<any> {
    // get path
    const url = this.zwItemPathSrv.getItemTags();

    // add params to the header
    // Il controller Java legge gli header 'itemId'/'tag'/'collectionName':
    // usare 'itemJCRUUID' faceva fallire la richiesta prima di entrare nel metodo.
    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemJCRUUID);
    headers = headers.append('tag', tag);
    if (collectionName != null) headers = headers.append('collectionName', collectionName);

    return this.http.post<any>(url, null, {headers})
      .pipe(
        catchError(err => {
          // view snackbar for error
          if (!!err?.error?.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Add new tag associated to item
   * @param {ITag} tag
   * @param {string} itemJCRUUID
   * @returns {Observable<any>} Observable del rest di getAssociateItemTag
   */
  getAssociateItemTag(tag: ITag, itemJCRUUID: string, collectionName?: string): Observable<any> {
    // get path
    const url = this.zwItemPathSrv.getItemTags();

    // add params to the header
    // Il controller Java legge gli header 'itemId'/'tagId'/'collectionName'.
    // tag.jcrUUID è undefined per i tag restituiti da mapTagResponse (che usa itemId come chiave);
    // usare lo stesso fallback applicato in deleteItemTag.
    const tagId = tag.jcrUUID || (tag as any).itemId;
    if (!tagId) {
      return throwError('tagId non disponibile: impossibile associare il tag');
    }
    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemJCRUUID);
    headers = headers.append('tagId', tagId);
    if (collectionName != null) headers = headers.append('collectionName', collectionName);

    return this.http.put<any>(url, null, {headers})
      .pipe(
        catchError(err => {
          // view snackbar for error
          if (!!err?.error?.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Method that makes the rest call for the item's history data
   * @param {any} payload
   * @return {Observable<any>} Observable del rest di getItemHistory
   */
  getItemHistory(payload: any): Observable<any> {
    const url = this.zwItemPathSrv.getItemHistory();

    // add params to the header
    let headers = new HttpHeaders();
    for (const [key, value] of Object.entries(payload)) {
      if (value == null) continue; // guard: skip null/undefined
      // @ts-ignore
      headers = headers.append(key, value);
    }

    return this.http.get<any>(url, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err?.error?.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Build param value
   * @param {any} headerPayload
   * @param {IItem} itemPayload
   * @returns {Observable<any>} Observable del rest di getEntitiesAction
   */
  getItemsAction(headerPayload: any, itemPayload: IItem): Observable<any> {
    // get path
    const url = this.zwItemPathSrv.getItemsActions();

    // add params to the header
    let headers = new HttpHeaders();
    for (const [key, value] of Object.entries(headerPayload)) {
      if (value == null) continue; // guard: skip null/undefined (headers.append throws on them)
      // @ts-ignore
      headers = headers.append(key, value);
    }

    return this.http.post<any>(url, itemPayload, {headers})
      .pipe(
        map((response: IResultResponse) => {
          if (!!response.messageMultilingual) {
            this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
          }
          // Una regola di azione può restituire un messaggio per l'utente: oggetto con
          // `messageMultilingual` ({it, en}) e, facoltativo, `messageType` (done|info|warning|error).
          const ruleResponse = response?.data?.response;
          if (!!ruleResponse && typeof ruleResponse === 'object' && !!ruleResponse.messageMultilingual) {
            const type = ['done', 'info', 'warning', 'error'].includes(ruleResponse.messageType)
              ? ruleResponse.messageType : 'done';
            this._zUtilitiesSrv.viewSnackBar(type, ruleResponse.messageMultilingual);
          }
          return !!response.data ? response.data : null;
        }),
        catchError(err => {
          // view snackbar for error
          if (!!err?.error?.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          } else {
            // regola di validazione dell'entità: il messaggio arriva annidato nel corpo dell'errore
            this._zUtilitiesSrv.viewValidationErrors(err.error);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Method that makes the call rest delete selected tag
   * @param {ITag} tag
   * @param {string} itemJCRUUID
   * @return {Observable<any>} Observable rest of getTagRemove
   */
  deleteItemTag(tag: ITag, itemJCRUUID: string): Observable<any> {

    const url = this.zwItemPathSrv.getItemTags();
    // set header parameter tag
    // Il controller Java legge gli header 'itemId'/'tagId'.
    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemJCRUUID);
    // tag.jcrUUID è valorizzato dal dialog di selezione; tag.itemId (hex string) arriva
    // dalla risposta di getItemAllTags che usa mapTagResponse nel motore.
    const tagId = tag.jcrUUID || (tag as any).itemId;
    if (!tagId) {
      return throwError('Tag identifier not available');
    }
    headers = headers.append('tagId', tagId);

    return this.http.delete<any>(url, {headers})
      .pipe(
        catchError(err => {
          if (!!err?.error?.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Method that makes the rest call for the workflow chart
   * @param {string} itemId
   * @return {Observable<any>} Observable del rest di getItemWorkflow
   */
  getItemWorkflow(itemId: string, collectionName: string): Observable<string> {
    const url = this.zwItemPathSrv.getItemWorkflow();

    // Il controller richiede entrambi gli header con questi nomi esatti.
    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemId);
    headers = headers.append('collectionName', collectionName);

    return this.http.get<any>(url, {headers})
      .pipe(
        // Anche una risposta d'errore interrotta fra microservizi deve fermare lo spinner.
        timeout(15000),
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err);
        })
      );
  }

  // /**
  //  * Get list of identified data filtered for weakReference
  //  * @param {string} value
  //  * @param {string} weakReference
  //  * @param {string} limit
  //  * @return {Observable<any>} Observable del rest di getItemReference
  //  */
  // getItemReference(value: string, weakReference: string, limit: string): Observable<any> {
  //   let url = this.zwItemPathSrv.getItemReference();
  //   url = url.replace('{weakReference}', weakReference);
  //
  //   // set header parameter itemJCRUUID
  //   let headers = new HttpHeaders();
  //   headers = headers.append('search', value);
  //   headers = headers.append('limit', limit.toString());
  //   return this.http.get<any>(url, {headers})
  //     .pipe(
  //       map((response: any) => {
  //         return response.data;
  //       }),
  //       catchError(error => {
  //           return throwError(error);
  //         }
  //       )
  //     );
  // }

  /**
   * Method that makes the rest call to receive the list of tags
   * @return {Observable<any>} Observable rest of getTagsAll
   */
  getTagsAll(): Observable<any> {
    const url = this.zwItemPathSrv.getTagsAll();

    return this.http.get<any>(url)
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  /**
   * Get configuration for create new Item
   * @param {string} entityType
   * @param {string} containerJcrUUID
   * @param {any} headerParameterOrigin - jcrUUIDOrigin: id item origin (for new item lookup); textOrigin: text insert into input field; sinergiaParentId: id item padre nella gerarchia a cartelle
   * @return {Observable<any>} Observable rest of getNewItemPropertiesConfig
   */
  getNewItemPropertiesConfig(entityType: string, containerJcrUUID: string, headerParameterOrigin: any): Observable<any> {
    let url = this.zwItemPathSrv.getNewItemPropertiesConfig();

    url = url.replace('{entityType}', entityType);

    let headers = new HttpHeaders();
    if (!!containerJcrUUID) {
      headers = headers.append('containerId', containerJcrUUID);
    }

    if (!!headerParameterOrigin?.jcrUUIDOrigin) {
      headers = headers.append('jcrUUIDOrigin', headerParameterOrigin.jcrUUIDOrigin);
    }

    if (!!headerParameterOrigin?.textOrigin) {
      headers = headers.append('textOrigin', headerParameterOrigin.textOrigin);
    }

    if (!!headerParameterOrigin?.sinergiaParentId) {
      headers = headers.append('parentId', headerParameterOrigin.sinergiaParentId);
    }

    return this.http.get<any>(url, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err.error);
        })
      );
  }

  /**
   * Method that take item Related
   * @param {string} itemJCRUUID
   * @return {Observable<any>} Observable del rest di getItemRelated
   */
  getItemRelated(itemJCRUUID: string, collectionName: string): Observable<any> {
    const url = this.zwItemPathSrv.getItemRelated();

    // add params to the header
    let headers = new HttpHeaders();
    if (itemJCRUUID != null) headers = headers.append('itemId', itemJCRUUID);
    if (collectionName != null) headers = headers.append('collectionName', collectionName);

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
}
