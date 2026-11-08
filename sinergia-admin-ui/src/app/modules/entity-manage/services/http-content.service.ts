import { Injectable } from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {catchError, map, Observable, throwError} from 'rxjs';

// interfaces
import {IContent, IEntity, IReference} from '../models/interfaces';

// services
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service';
import {PathContentService} from './path-content.service';

@Injectable({
  providedIn: 'root'
})
export class HttpContentService {

  /**
   * Constructor content service
   * @param _http
   * @param _snackbarSrv
   * @param _pathContentSrv
   */
  constructor(
    private _http: HttpClient,
    private _snackbarSrv: SnackbarService,
    private _pathContentSrv: PathContentService
  ) {}

  /**
   * Return error message
   * @param err
   * @private
   */
  private handleError(err: any): Observable<never> {
    this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
    return throwError(() => err);
  }

  /**
   * Creates a new content for a specific entity.
   * @ params {entityId} string
   * @ params {IContent} content
   * @returns {Observable<IContent>}
   */
  createContent(entityId: string, content: IContent): Observable<IContent> {
    const url = this._pathContentSrv.createContent(entityId);
    return this._http.post<IContent>(url, content).pipe(
      map((res: IContent) => {
        this._snackbarSrv.viewNotice('done', 'CONTENT_CREATED');
        return res;
      }),
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Retrieves a specific Content by its ID.
   * @ params {entityId} string
   * @ params {string} id
   * @returns {Observable<IContent>}
   */
  getContentById(entityId: string, id: string): Observable<IContent> {
    const url = this._pathContentSrv.getContent(entityId, id);
    return this._http.get<IContent>(url).pipe(
      map((res:IContent) => res),
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Updates an existing Content for a specific entity.
   * @ params {entityId} string
   * @ params {IContent} content
   * @returns {Observable<IContent>}
   */
  updateContent(entityId: string, content: IContent): Observable<IContent> {
    const url = this._pathContentSrv.updateContent(entityId);
    return this._http.put<IContent>(url, content).pipe(
      map((res: IContent) => {
        this._snackbarSrv.viewNotice('done', 'CONTENT_UPDATED');
        return res;
      }),
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Deletes an existing Content by its ID.
   * @ params {entityId} string
   * @ params {string} id
   * @returns {Observable<any>}
   */
  deleteContent(entityId: string, id: string): Observable<any> {
    const url = this._pathContentSrv.deleteContent(entityId, id);
    return this._http.delete<any>(url).pipe(
      map(res => {
        this._snackbarSrv.viewNotice('done', 'CONTENT_DELETED');
        return res;
      }),
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Retrieves all Sinergia for Entity ID
   * @returns {Observable<IEntity[]>}
   */
  getAllContentsByEnitytId(): Observable<IEntity[]> {
    const url = this._pathContentSrv.getAllContents();
    return this._http.get<IEntity[]>(url).pipe(
      map((res:IEntity[]) => res),
      catchError(err => this.handleError(err))
    );
  }
}
