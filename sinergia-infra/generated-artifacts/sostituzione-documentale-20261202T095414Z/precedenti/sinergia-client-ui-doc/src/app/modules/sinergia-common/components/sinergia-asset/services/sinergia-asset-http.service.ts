import {Injectable} from '@angular/core';
import {HttpClient, HttpHeaders, HttpResponse} from '@angular/common/http';

// sevices
import {SinergiaLocaleService} from '../../../../../services/sinergia-locale.service';
import {SinergiaAssetPathService} from './sinergia-asset-path.service';
import {SinergiaUtilitiesService} from '../../../services/sinergia-utilities.service';

// const
import {IResultResponse} from '../../../../../models';

// extr libs
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

@Injectable()
export class SinergiaAssetHttpService {

  /**
   * Rest services of item asset
   * @constructor
   * @param {HttpClient} _http
   * @param {SinergiaAssetPathService} _zAssetPathSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   */
  constructor(private _http: HttpClient,
              private _zAssetPathSrv: SinergiaAssetPathService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService) { }

  /**
   * Upload Asset
   * @param {any} file
   * @return {Observable<any>} Observable del rest di uploadItemAsset
   */
  uploadItemAsset(file: any): Observable<any> {
    const url = this._zAssetPathSrv.getUploadItemAsset();

    const formData: FormData = new FormData();
    formData.append('file', file, file.name);

    return this._http.post<any>(url, formData)
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Update version Asset
   * @param {any} file
   * @param {string} assetJcrUUID
   * @param {string} increaseType
   * @return {Observable<any>} Observable del rest di uploadItemAsset
   */
  getUpdateVersionAsset(file: any, assetJcrUUID: string, increaseType: string, collectionName?: string): Observable<any> {
    const url = this._zAssetPathSrv.getUpdateVersionAsset();

    const formData: FormData = new FormData();
    formData.append('file', file, file.name);

    // backend expects 'assetId', 'increaseType', 'collectionName'
    let headers = new HttpHeaders();
    headers = headers.append('assetId', assetJcrUUID);
    headers = headers.append('increaseType', increaseType);
    if (collectionName) {
      headers = headers.append('collectionName', collectionName);
    }

    return this._http.post<any>(url, formData, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Method that makes the call rest download single asset
   * @param {string} itemJCRUUID
   * @param {string} version
   * @return {Observable<any>} Observable rest of getDownloadAssets
   */
  getDownloadAssets(itemJCRUUID: string, version?: string): Observable<any> {
    const url = this._zAssetPathSrv.getDownloadAssets();

    // set header parameter multi asset
    let headers = new HttpHeaders();
    // backend expects 'itemId' (not 'itemJCRUUID')
    headers = headers.append('itemId', itemJCRUUID);
    if (!!version) {
      headers = headers.append('version', !!version ? version : '');
    }

    // @ts-ignore
    return this._http.get<any>(url, {headers, responseType: 'blob'})
      .pipe(
        catchError(
          err => {
            return new Promise((resolve, reject) => {
              const reader = new FileReader();
              reader.onload = () => {
                // @ts-ignore
                err.error = JSON.parse(reader.result);
                resolve(Promise.reject(err));
              };
              reader.onerror = () => {
                reject(err);
              };
              reader.readAsText(err.error);
            });
          }
        ));
  }

  /**
   * Method that retrieves the original asset content of a version for the inline preview.
   * The response is observed in full so the caller can read the real MIME type
   * returned by the backend and choose the right viewer.
   * @param {string} itemId
   * @param {string} version
   * @return {Observable<HttpResponse<Blob>>} Observable rest of getPreviewAssetFile
   */
  getPreviewAssetFile(itemId: string, version?: string): Observable<HttpResponse<Blob>> {
    const url = this._zAssetPathSrv.getPreviewAsset();

    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemId);
    if (!!version) {
      headers = headers.append('version', version);
    }

    return this._http.get(url, {headers, responseType: 'blob', observe: 'response'});
  }

  /**
   * Imposta il documento principale del record: diventa il primo della lista.
   * @param {string} itemId - id del record che ospita i documenti
   * @param {string} assetId - id del documento da rendere principale
   * @param {string} collectionName - collezione Mongo del record
   */
  setAssetPrincipal(itemId: string, assetId: string, collectionName: string): Observable<any> {
    let headers = new HttpHeaders();
    headers = headers.append('itemId', itemId);
    headers = headers.append('assetId', assetId);
    headers = headers.append('collectionName', collectionName);
    return this._http.put<any>(this._zAssetPathSrv.getAssetPrincipal(), null, {headers});
  }

  /**
   * Lock asset document
   * The backend (`PUT /clients/users/profiles/items/assets/lock/`) declares `@RequestHeader()`
   * without an explicit name, so the header names must match the Java parameter names:
   * `assetId` and `collectionName`. Sending `jcrUUID` made the request fail binding.
   * Assets are embedded in the parent item, so `itemId` is the parent item id and
   * `collectionName` its Mongo collection: the engine sets `data.locked` on that document.
   * @param {string} itemId - id of the item owning the asset
   * @param {string} collectionName - Mongo collection of the item
   * @return {Observable<any>} Observable del rest di getAssetLock
   */
  getAssetLock(itemId: string, collectionName: string): Observable<any> {
    // get path
    const url = this._zAssetPathSrv.getAssetLock();

    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('assetId', itemId);
    headers = headers.append('collectionName', collectionName);

    return this._http.put<any>(url, null, {headers})
      .pipe(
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
   * Unlock asset document
   * Same header contract as {@link getAssetLock}: `assetId` + `collectionName`.
   * @param {string} itemId - id of the item owning the asset
   * @param {string} collectionName - Mongo collection of the item
   * @return {Observable<any>} Observable del rest di getAssetUnlock
   */
  getAssetUnlock(itemId: string, collectionName: string): Observable<any> {
    // get path
    const url = this._zAssetPathSrv.getAssetUnlock();

    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('assetId', itemId);
    headers = headers.append('collectionName', collectionName);

    return this._http.put<any>(url, null, {headers})
      .pipe(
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
   * Method call wsRest for call to receive the list of assets
   * @param {string} jcrUUID
   * @return {Observable<any>} Observable del rest di getAssetAll
   */
  getAssetAll(jcrUUID: string, collectionName?: string): Observable<any> {
    const url = this._zAssetPathSrv.getAssetAll();

    // set header parameter itemId and collectionName
    let headers = new HttpHeaders();
    if (jcrUUID != null) headers = headers.append('itemId', jcrUUID);
    if (collectionName != null) headers = headers.append('collectionName', collectionName);

    return this._http.get<any>(url, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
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
   * Method that makes the call rest delete single asset
   * @param {any} asset
   * @param {string} itemJCRUUID
   * @param {string} collectionName
   * @return {Observable<any>} Observable rest of getRemoveAssets
   */
  getRemoveAssets(asset: any, itemJCRUUID: string, collectionName?: string): Observable<any> {
    const url = this._zAssetPathSrv.getAssets();
    // set header parameter multi asset — backend expects 'assetId', 'itemId', 'collectionName'
    let headers = new HttpHeaders();

    headers = headers.append('assetId', asset.jcrUUID);
    headers = headers.append('itemId', itemJCRUUID);
    if (collectionName) {
      headers = headers.append('collectionName', collectionName);
    }

    return this._http.delete<any>(url, {headers})
      .pipe(
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Method that makes the call rest delete selected assets
   * @param {any} assetJcrUUIDList
   * @param {string} itemJCRUUID
   * @param {string} collectionName
   * @return {Observable<any>} Observable rest of getRemoveAssetsMulti
   */
  getRemoveAssetsMulti(assetJcrUUIDList: any, itemJCRUUID: string, collectionName?: string): Observable<any> {
    const url = this._zAssetPathSrv.getAssetsMulti();
    // set header parameter multi asset — backend expects 'assetIdList', 'itemId', 'collectionName'
    let headers = new HttpHeaders();

    headers = headers.append('assetIdList', assetJcrUUIDList);
    headers = headers.append('itemId', itemJCRUUID);
    if (collectionName) {
      headers = headers.append('collectionName', collectionName);
    }

    return this._http.delete<any>(url, {headers})
      .pipe(
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Method that makes the call rest download selected assets
   * @param {any} multiAsset
   * @return {Observable<any>} Observable rest of getRemoveAssetsMulti
   */
  getDownloadAssetsMulti(multiAsset: any): Observable<any> {
    const url = this._zAssetPathSrv.getFileMulti();
    // set header parameter multi asset
    let headers = new HttpHeaders();
    let itemJCRUUIDList = '';

    for (const asset of multiAsset.selection.selected) {
      itemJCRUUIDList = itemJCRUUIDList + asset.jcrUUID.toString() + ',';
    }
    itemJCRUUIDList = itemJCRUUIDList.slice(0, -1);
    // backend expects 'itemIdList' (not 'itemJCRUUIDList')
    headers = headers.append('itemIdList', itemJCRUUIDList);

    // @ts-ignore
    return this._http.get<any>(url, {headers, responseType: 'blob'})
      .pipe(
        catchError(
          err => {
            return new Promise((resolve, reject) => {
              const reader = new FileReader();
              reader.onload = () => {
                // @ts-ignore
                err.error = JSON.parse(reader.result);
                resolve(Promise.reject(err));
              };
              reader.onerror = () => {
                reject(err);
              };
              reader.readAsText(err.error);
            });

            return Promise.reject(err.error);
          }
        ));
  }

  /**
   * Method that makes the call rest delete version of asset
   * @param {string} version
   * @param {string} assetJcrUUID
   * @return {Observable<any>} Observable rest of getRemoveVersion
   */
  getRemoveItemAssetVersions(version: string, assetJcrUUID: string, collectionName?: string): Observable<any> {
    const url = this._zAssetPathSrv.getItemAssetVersionsRemove();
    // backend expects 'version', 'assetId', 'collectionName'
    let headers = new HttpHeaders();

    headers = headers.append('version', version);
    headers = headers.append('assetId', assetJcrUUID);
    if (collectionName) {
      headers = headers.append('collectionName', collectionName);
    }

    return this._http.delete<any>(url, {headers})
      .pipe(
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Method that makes the call rest restore version of asset
   * @param {string} assetJcrUUID
   * @param {string} version
   * @param {string} increaseType
   * @return {Observable<any>} Observable rest of getRestoreVersion
   */
  getRestoreVersion(assetJcrUUID: string, version: string, increaseType: string, collectionName?: string): Observable<any> {
    const url = this._zAssetPathSrv.getRestoreVersion();
    // backend expects 'version', 'assetId', 'increaseType', 'collectionName'
    let headers = new HttpHeaders();

    headers = headers.append('version', version);
    headers = headers.append('assetId', assetJcrUUID);
    headers = headers.append('increaseType', increaseType);
    if (collectionName) {
      headers = headers.append('collectionName', collectionName);
    }

    return this._http.put<any>(url, null, {headers})
      .pipe(
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }

  /**
   * Get verions for asset
   * @param {string} itemJcrUUID
   * @return {Observable<any>} Observable rest of getNewItemPropertiesConfig
   */
  getItemAssetVersions(itemJcrUUID: string, collectionName?: string): Observable<any> {
    const url = this._zAssetPathSrv.getItemAssetVersions();
    let headers = new HttpHeaders();
    // backend expects 'itemId' (not 'itemJcrUUID') and 'collectionName'
    headers = headers.append('itemId', itemJcrUUID);
    if (collectionName) {
      headers = headers.append('collectionName', collectionName);
    }

    return this._http.get<any>(url, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err.error);
        })
      );
  }
}
