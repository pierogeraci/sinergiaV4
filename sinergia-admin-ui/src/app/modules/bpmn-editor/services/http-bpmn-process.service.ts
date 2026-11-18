import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { catchError, Observable, throwError } from 'rxjs';

import { EnvironmentService } from '../../shared/services/environment.service';
import { SnackbarService } from '../../shared/components/widget-snackbar/services/snackbar.service';
import {
  IBpmnDraftRequest, IBpmnIssue, IBpmnPackageContent, IBpmnPackageProcess, IBpmnProcessSummary, IBpmnProcessUsage,
  IBpmnProcessVersion, IBpmnRepublication
} from '../models/bpmn-process';

/** Chiamate alle API admin dei processi BPMN di sinergia-engine. Gli errori arrivano come codice e sono mostrati tradotti. */
@Injectable({ providedIn: 'root' })
export class HttpBpmnProcessService {
  private readonly baseUrl = 'api/bpmn-process';

  constructor(private _http: HttpClient,
              private _environmentSrv: EnvironmentService,
              private _snackbarSrv: SnackbarService) {}

  private url(path = ''): string {
    return this._environmentSrv.basePath + this.baseUrl + path;
  }

  private handle<T>() {
    return catchError<T, Observable<never>>(err => {
      const code = typeof err?.error === 'string' && err.error ? err.error : 'INTERNAL_SERVER_ERROR';
      this._snackbarSrv.viewNotice('error', code);
      return throwError(() => code);
    });
  }

  list(): Observable<IBpmnProcessSummary[]> {
    return this._http.get<IBpmnProcessSummary[]>(this.url()).pipe(this.handle());
  }

  versions(processKey: string): Observable<IBpmnProcessVersion[]> {
    return this._http.get<IBpmnProcessVersion[]>(this.url(`/by-key/${encodeURIComponent(processKey)}/versions`))
      .pipe(this.handle());
  }

  get(id: string): Observable<IBpmnProcessVersion> {
    return this._http.get<IBpmnProcessVersion>(this.url(`/${encodeURIComponent(id)}`)).pipe(this.handle());
  }

  /** Controllo senza effetti collaterali: usato dal designer mentre il BPMN è aperto. */
  validate(bpmn: string): Observable<IBpmnIssue[]> {
    return this._http.post<IBpmnIssue[]>(this.url('/validate'), { bpmn });
  }

  createDraft(request: IBpmnDraftRequest): Observable<IBpmnProcessVersion> {
    return this._http.post<IBpmnProcessVersion>(this.url(), request).pipe(this.handle());
  }

  saveDraft(id: string, request: IBpmnDraftRequest): Observable<IBpmnProcessVersion> {
    return this._http.put<IBpmnProcessVersion>(this.url(`/${encodeURIComponent(id)}`), request).pipe(this.handle());
  }

  /** Stato senza avvisi a video: usato dal polling durante la pubblicazione. */
  statusQuiet(id: string): Observable<IBpmnProcessVersion> {
    return this._http.get<IBpmnProcessVersion>(this.url(`/${encodeURIComponent(id)}/status`));
  }

  /**
   * Pubblica la bozza; la risposta arriva a pubblicazione conclusa (PUBLISHED o FAILED).
   * Senza avvisi automatici: se la connessione cade, il server continua e il chiamante segue lo stato.
   */
  publish(id: string): Observable<IBpmnProcessVersion> {
    return this._http.post<IBpmnProcessVersion>(this.url(`/${encodeURIComponent(id)}/publish`), null);
  }

  /** Workflow di entità correnti e istanze attive che usano una versione pubblicata. */
  usage(id: string): Observable<IBpmnProcessUsage> {
    return this._http.get<IBpmnProcessUsage>(this.url(`/${encodeURIComponent(id)}/usage`)).pipe(this.handle());
  }

  /** Ritira una versione pubblicata (rimuove il container dal server dei workflow). */
  unpublish(id: string): Observable<IBpmnProcessVersion> {
    return this._http.post<IBpmnProcessVersion>(this.url(`/${encodeURIComponent(id)}/unpublish`), null)
      .pipe(this.handle());
  }

  /**
   * Ripubblica una versione pubblicata o ritirata con lo stesso numero e lo stesso container.
   * Se è già pubblicata con il container attivo il server non fa nulla.
   */
  republish(id: string): Observable<IBpmnRepublication> {
    return this._http.post<IBpmnRepublication>(this.url(`/${encodeURIComponent(id)}/republish`), null)
      .pipe(this.handle());
  }

  /** Processi contenuti nel pacchetto già pubblicato (sinergia-workflows). */
  packageProcesses(): Observable<IBpmnPackageProcess[]> {
    return this._http.get<IBpmnPackageProcess[]>(this._environmentSrv.basePath + 'api/bpmn-package').pipe(this.handle());
  }

  packageContent(fileName: string): Observable<IBpmnPackageContent> {
    return this._http.get<IBpmnPackageContent>(this._environmentSrv.basePath + 'api/bpmn-package/content',
      { params: { file: fileName } }).pipe(this.handle());
  }
}
