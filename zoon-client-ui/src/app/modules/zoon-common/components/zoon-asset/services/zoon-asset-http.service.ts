import {Injectable} from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// sevices
import {ZoonLocaleService} from '../../../../../services/zoon-locale.service';
import {ZoonAssetPathService} from './zoon-asset-path.service';
import {ZoonUtilitiesService} from '../../../services/zoon-utilities.service';

// const
import {IResultResponse} from '../../../../../models';

// extr libs
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

@Injectable()
export class ZoonAssetHttpService {

  /**
   * Rest services of item asset
   * @constructor
   * @param {HttpClient} _http
   * @param {ZoonAssetPathService} _zAssetPathSrv
   * @param {ZoonLocaleService} _zLocaleSrv
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   */
  constructor(private _http: HttpClient,
              private _zAssetPathSrv: ZoonAssetPathService,
              private _zLocaleSrv: ZoonLocaleService,
              private _zUtilitiesSrv: ZoonUtilitiesService) { }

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
  getUpdateVersionAsset(file: any, assetJcrUUID: string, increaseType: string): Observable<any> {
    const url = this._zAssetPathSrv.getUpdateVersionAsset();

    const formData: FormData = new FormData();
    formData.append('file', file, file.name);

    let headers = new HttpHeaders();
    headers = headers.append('assetJcrUUID', assetJcrUUID);
    headers = headers.append('increaseType', increaseType);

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
    headers = headers.append('itemJCRUUID', itemJCRUUID);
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
   * Lock asset document
   * @param {string} jcrUUID
   * @return {Observable<any>} Observable del rest di getAssetLock
   */
  getAssetLock(jcrUUID: string): Observable<any> {
    // get path
    const url = this._zAssetPathSrv.getAssetLock();

    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('jcrUUID', jcrUUID);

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
   * @param {string} jcrUUID
   * @return {Observable<any>} Observable del rest di getAssetUnlock
   */
  getAssetUnlock(jcrUUID: string): Observable<any> {
    // get path
    const url = this._zAssetPathSrv.getAssetUnlock();

    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('jcrUUID', jcrUUID);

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
   * @return {Observable<any>} Observable rest of getRemoveAssets
   */
  getRemoveAssets(asset: any, itemJCRUUID: string): Observable<any> {
    const url = this._zAssetPathSrv.getAssets();
    // set header parameter multi asset
    let headers = new HttpHeaders();

    headers = headers.append('assetJcrUUID', asset.jcrUUID);
    headers = headers.append('itemJCRUUID', itemJCRUUID);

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
   * @return {Observable<any>} Observable rest of getRemoveAssetsMulti
   */
  getRemoveAssetsMulti(assetJcrUUIDList: any, itemJCRUUID: string): Observable<any> {
    const url = this._zAssetPathSrv.getAssetsMulti();
    // set header parameter multi asset
    let headers = new HttpHeaders();

    headers = headers.append('assetJcrUUIDList', assetJcrUUIDList);
    headers = headers.append('itemJCRUUID', itemJCRUUID);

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
    headers = headers.append('itemJCRUUIDList', itemJCRUUIDList);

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
  getRemoveItemAssetVersions(version: string, assetJcrUUID: string): Observable<any> {
    const url = this._zAssetPathSrv.getItemAssetVersionsRemove();
    // set header parameter multi asset
    let headers = new HttpHeaders();

    headers = headers.append('version', version);
    headers = headers.append('assetJcrUUID', assetJcrUUID);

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
  getRestoreVersion(assetJcrUUID: string, version: string, increaseType: string): Observable<any> {
    const url = this._zAssetPathSrv.getRestoreVersion();
    // set header parameter multi asset
    let headers = new HttpHeaders();

    headers = headers.append('version', version);
    headers = headers.append('assetJcrUUID', assetJcrUUID);
    headers = headers.append('increaseType', increaseType);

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
  getItemAssetVersions(itemJcrUUID: string): Observable<any> {
    const url = this._zAssetPathSrv.getItemAssetVersions();
    let headers = new HttpHeaders();
    headers = headers.append('itemJcrUUID', itemJcrUUID);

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
