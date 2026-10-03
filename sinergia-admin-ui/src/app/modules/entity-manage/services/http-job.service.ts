import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import {catchError, Observable, tap, throwError} from 'rxjs';

// services
import { PathJobService } from './path-job.service';
import { SnackbarService } from '../../shared/components/widget-snackbar/services/snackbar.service';

// interfaces
import {IJob} from '../models/interfaces';

@Injectable({
  providedIn: 'root'
})

/**
 * Constructor job services
 * @param _http {HttpClient}
 * @param _pathJobSrv {PathJobService}
 * @param _snackbarSrv {SnackbarService}
 */
export class JobHttpService {
  constructor(
    private _http: HttpClient,
    private _pathJobSrv: PathJobService,
    private _snackbarSrv: SnackbarService ) {}


  /**
   * Method call WsRest for get job by id
   * @param {string} entityId
   * @param {string} id
   * @return {Observable<IJob>} Observable rest of getJob
   */
  getJob(entityId: string, id: string): Observable<IJob> {
    const url = this._pathJobSrv.getJob(entityId, id);
    return this._http.get<IJob>(url).pipe(
      catchError(err => {
        // view snackbar for error
        this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error)
      })
    );
  }

  /**
   * Method call WsRest for new job
   * @param {string} entityId
   * @param {IJob} payload
   * @return {Observable<IJob>} Observable rest of saveNewJob
   */
  saveNewJob(entityId: string, payload: IJob): Observable<IJob> {
    const url = this._pathJobSrv.newJob(entityId);
    return this._http.post<IJob>(url, payload).pipe(
      tap((res: IJob) => {
        this._snackbarSrv.viewNotice('done', 'JOB_CREATED');
      }),
      catchError(err => {
        this._snackbarSrv.viewNotice('error', err?.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error);
      })
    );
  }

  /**
   * Method call WsRest for update job
   * @param {string} entityId
   * @param {string} id
   * @param {IJob} payload
   * @return {Observable<IJob>} Observable rest of updateJob
   */
  updateJob(entityId: string, id: string, payload: IJob): Observable<IJob> {
    const url = this._pathJobSrv.updateJob(entityId, id);
    return this._http.put<IJob>(url, payload).pipe(
      tap((res:IJob) => {
        this._snackbarSrv.viewNotice('done', 'JOB_UPDATED');
      }),
      catchError(err => {
        // view snackbar for error
        this._snackbarSrv.viewNotice('error', err?.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error)
      })
    );
  }

  /**
   * Method call WsRest for delete job
   * @param {string} entityId
   * @param {string} id
   * @return {Observable<void>} Observable rest of deleteJob
   */
  deleteJob(entityId: string, id: string): Observable<void> {
    const url = this._pathJobSrv.deleteJob(entityId, id);
    return this._http.delete<void>(url).pipe(
      tap((res: void) => {
        this._snackbarSrv.viewNotice('done', 'JOB_DELETED');
      }),
      catchError(err => {
        // view snackbar for error
        this._snackbarSrv.viewNotice('error', err?.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error)
      })
    );
  }

  /**
   * Method call WsRest for get all jobs
   * @return {Observable<IJob[]>} Observable rest of getAllJobs
   */
  getAllJobs(): Observable<IJob[]> {
    const url = this._pathJobSrv.getAllJob();
    return this._http.get<IJob[]>(url).pipe(
      catchError(err => {
        // view snackbar for error
        this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err.error)
      })
    );
  }
}
