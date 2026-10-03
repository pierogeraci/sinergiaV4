import { Injectable } from '@angular/core';
import {HttpClient} from '@angular/common/http';

// services
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service';
import {PathPropertyService} from './path-property.service';

// ext libs
import {catchError, map, Observable, of, throwError} from 'rxjs';

// interface
import {IProperty, IPropertyFormConfig, IStructuredProperty} from '../models/interfaces';

@Injectable({
  providedIn: 'root'
})
export class HttpPropertyService {
  /**
   * Constructor property service
   * @param _http {HttpClient}
   * @param _pathPropertySrv {PathPropertyService}
   * @param _snackbarSrv {SnackbarService}
   */
  constructor(private _http: HttpClient,
              private _pathPropertySrv: PathPropertyService,
              private _snackbarSrv: SnackbarService) { }

  /**
   * Method call WsRest for get property configuration
   * @return {Observable<IPropertyFormConfig[]>} Observable rest of getEntity
   */
  getPropertyConfig(): Observable<IPropertyFormConfig[]> {
    const url = this._pathPropertySrv.getConfigProperty();
    return this._http.get<IPropertyFormConfig[]>(url)
      .pipe(
        map((response: IPropertyFormConfig[]) => {
          return response;
        }),
        catchError(err => {
              this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
              return throwError(() => err);
        })
      );
  }

  /**
   * Method call WsRest for get property by id
   * @param {string} idEntity
   * @param {string} idProperty
   * @return {Observable<IProperty>} Observable rest of getProperty
   */
  getProperty(idEntity: string, idProperty: string): Observable<IProperty> {
    let url = this._pathPropertySrv.getProperty().replace('{entityId}', idEntity);
    url = url.replace('{id}', idProperty);
    return this._http.get<IProperty>(url)
      .pipe(
        map((response: IProperty) => {
          return response;
        }),
        catchError(err => {
              this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
              return throwError(() => err);
        })
      );
  }

  /**
   * Save changes of the Property
   * @param {string} idEntity
   * @param {string} idProperty
   * @param {any} payload
   * @return {Observable<IProperty>}
   */
  saveChangesProperty(idEntity: string, idProperty: string, payload: any): Observable<IProperty> {
    let url = this._pathPropertySrv.saveProperty().replace('{entityId}', idEntity);
    url = url.replace('{id}', idProperty);

    return this._http.put<IProperty>(url, payload)
      .pipe(
        map((response: IProperty) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'PROPERTY_UPDATED');
          return response;
        }),
        catchError(err => {
             this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
             return throwError(() => err);
        })
      );
  }

  /**
   * Save new Property
   * @param {string} idEntity
   * @param {any} payload
   * @returns {Observable<IProperty>}
   */
  saveNewProperty(idEntity: string, payload: any): Observable<IProperty> {
    let url = this._pathPropertySrv.newProperty().replace('{entityId}', idEntity);

    return this._http.post<IProperty>(url, payload)
      .pipe(
        map((response: IProperty) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'PROPERTY_SAVED');
          return response;
        }),
        catchError(err => {
             this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
             return throwError(() => err);
        })
      );
  }

  /**
   * Method that delete Property
   * @param {string} idEntity
   * @param {string} idProperty
   * @returns {Observable<any>} Observable del rest di removeFavorites
   */
  deleteProperty(idEntity: string, idProperty: string): Observable<any> {
    let url = this._pathPropertySrv.deleteProperty().replace('{entityId}', idEntity);
    url = url.replace('{id}', idProperty);

    return this._http.delete<any>(url)
      .pipe(
        map((response: any) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'PROPERTY_DELETED');
        }),
        catchError(err => {
             this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
             return throwError(() => err);
        })
      );
  }

  /**
   * Save new SUB Property
   * @param {string} idEntity
   * @param {string} structuredId
   * @param {IProperty} payload
   * @returns {Observable<IProperty>}
   */
  saveNewSubProperty(idEntity: string, structuredId: string, payload: IProperty): Observable<IProperty> {
    let url = this._pathPropertySrv.newSubProperty().replace('{entityId}', idEntity).replace('{structuredId}', structuredId);

    return this._http.post<IProperty>(url, payload)
      .pipe(
        map((response: IProperty) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'PROPERTY_SAVED');
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Save changes of the SUB Property
   * @param {string} idEntity
   * @param {string} structuredId
   * @param {IProperty} payload
   * @return {Observable<IProperty>}
   */
  saveChangesSubProperty(idEntity: string, structuredId: string, payload: IProperty): Observable<IProperty> {
    let url = this._pathPropertySrv.saveSubProperty().replace('{entityId}', idEntity).replace('{structuredId}', structuredId).replace('{id}', payload.id);

    return this._http.put<IProperty>(url, payload)
      .pipe(
        map((response: IProperty) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'PROPERTY_UPDATED');
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Method that delete Sub Property
   * @param {string} idEntity
   * @param {string} structuredId
   * @param {string} idProperty
   * @returns {Observable<any>} Observable del rest di removeFavorites
   */
  deleteSubProperty(idEntity: string,structuredId: string, idProperty: string): Observable<any> {
    let url = this._pathPropertySrv.deleteSubProperty().replace('{entityId}', idEntity).replace('{structuredId}', structuredId).replace('{id}', idProperty);

    return this._http.delete<any>(url)
      .pipe(
        map((response: any) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'PROPERTY_DELETED');
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Save new Structured Property
   * @param {string} idEntity
   * @param {IStructuredProperty} payload
   * @returns {Observable<IStructuredProperty>}
   */
  saveNewStructuredProperty(idEntity: string, payload: IStructuredProperty): Observable<IStructuredProperty> {
    let url = this._pathPropertySrv.newStructuredProperty().replace('{entityId}', idEntity);

    return this._http.post<IStructuredProperty>(url, payload)
      .pipe(
        map((response: IStructuredProperty) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'PROPERTY_SAVED');
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Save changes of the structured Property
   * @param {string} idEntity
   * @param {string} idProperty
   * @param {any} payload
   * @return {Observable<IStructuredProperty>}
   */
  saveChangesStructuredProperty(idEntity: string, idProperty: string, payload: IStructuredProperty): Observable<IStructuredProperty> {
    let url = this._pathPropertySrv.saveStructuredProperty().replace('{entityId}', idEntity);
    url = url.replace('{id}', idProperty);

    return this._http.put<IStructuredProperty>(url, payload)
      .pipe(
        map((response: IStructuredProperty) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'PROPERTY_UPDATED');
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Method that delete Property
   * @param {string} idEntity
   * @param {string} idProperty
   * @returns {Observable<any>} Observable del rest di removeFavorites
   */
  deleteStructuredProperty(idEntity: string, idProperty: string): Observable<any> {
    let url = this._pathPropertySrv.deleteStructuredProperty().replace('{entityId}', idEntity);
    url = url.replace('{id}', idProperty);

    return this._http.delete<any>(url)
      .pipe(
        map((response: any) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'PROPERTY_DELETED');
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Method call WsRest for get Structured property by id
   * @param {string} idEntity
   * @param {string} idProperty
   * @return {Observable<IStructuredProperty>} Observable rest of getProperty
   */
  getStructuredProperty(idEntity: string, idProperty: string): Observable<IStructuredProperty> {
    let url = this._pathPropertySrv.getStructuredProperty().replace('{entityId}', idEntity);
    url = url.replace('{id}', idProperty);
    return this._http.get<IStructuredProperty>(url)
      .pipe(
        map((response: IStructuredProperty) => {
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }
}
