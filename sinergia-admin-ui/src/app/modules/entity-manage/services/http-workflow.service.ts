import {Injectable} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {catchError, map, Observable, tap, throwError} from 'rxjs';

// services
import {PathWorkflowService} from './path-workflow.service';
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service';
import {workflowError} from './workflow-error';

// interfaces
import {
  IContainerDefinition,
  INodeDefinition,
  IProcesDefinition,
  IWorkflow,
  IWorkflowRequest
} from '../models/interfaces';

@Injectable({
  providedIn: 'root'
})
export class HttpWorkflowService {

  /**
   * Constructor workflow http service
   * @param _http
   * @param _pathWorkflowSrv
   * @param _snackbarSrv
   */
  constructor(
    private _http: HttpClient,
    private _pathWorkflowSrv: PathWorkflowService,
    private _snackbarSrv: SnackbarService
  ) {
  }

  /**
   * Generic HTTP error handling
   */
  private handleError(err: any): Observable<never> {
    this._snackbarSrv.viewNotice('error', workflowError(err));
    return throwError(() => err);
  }

  /**
   * Gets the nodes of a process based on the containerId and processId
   * @param containerId - Container ID
   * @param processId - Process ID
   * @returns Node list observable
   */
  getWorkflowNodes(containerId: string, processId: string): Observable<INodeDefinition[]> {
    const url = this._pathWorkflowSrv.getWorkflowNodes();
    const body = {containerId, processId};
    return this._http.post<INodeDefinition[]>(url, body).pipe(
      map(response => response),
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Retrieves the base64-encoded SVG diagram for a given process.
   * @param containerId - The ID of the container (KIE project)
   * @param processId - The ID of the process definition
   * @returns Observable emitting the base64 image string
   */
  getWorkflowDiagramByRequest(containerId: string, processId: string): Observable<string> {
    const url = this._pathWorkflowSrv.getWorkflowDiagram();
    const body = {containerId, processId};
    return this._http
      .post(url, body, {responseType: 'text'})
      .pipe(
        map((res: string) => `data:image/svg+xml;base64,${res}`)
      );
  }

  /**
   * Retrieves all available workflow containers from the backend.
   * @returns Observable emitting an array of container definitions
   */
  getAllContainers(): Observable<IContainerDefinition[]> {
    const url = this._pathWorkflowSrv.getAllContainers();
    return this._http.get<IContainerDefinition[]>(url).pipe(
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Retrieves all process definitions within a given container.
   * @param payload - The workflow request containing containerId
   * @returns Observable emitting an array of process definitions
   */
  getProcessesByContainerId(payload: IWorkflowRequest): Observable<IProcesDefinition[]> {
    const url = this._pathWorkflowSrv.getProcessesByContainerId();
    return this._http.post<IProcesDefinition[]>(url, payload).pipe(
        catchError(err => this.handleError(err))
      );
  }

  /**
   * Method call WsRest for get Workflow by id
   * @param {string} idEntity
   * @param {string} idWorkflow
   * @return {Observable<IUser>} Observable rest of getUser
   */
  getWorkflow(idEntity: string, idWorkflow: string): Observable<IWorkflow> {
    const url = this._pathWorkflowSrv.getWorkflowById(idEntity, idWorkflow);
    return this._http.get<IWorkflow>(url)
      .pipe(
        map((response: IWorkflow) => {
          return response;
        }),
        catchError(err => this.handleError(err))
      );
  }

  /**
   * Save new User
   * @param {IWorkflow} payload
   * @param {string} idEntity
   * @returns {Observable<IWorkflow>}
   */
  saveNewWorkflow(payload: IWorkflow, idEntity: string): Observable<IWorkflow> {
    const url = this._pathWorkflowSrv.saveNewWorkflow(idEntity);

    return this._http.post<IWorkflow>(url, payload)
      .pipe(
        map((response: any) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'WORKFLOW_CREATED');

          return response;
        }),
        catchError(err => this.handleError(err))
      );
  }

  /**
   * Method call WsRest for update permission
   * @param {string} entityId
   * @param {string} id
   * @param {IPermission} payload
   * @return {Observable<IPermission>} Observable rest of updatePermission
   */
  updateWorkflow(entityId: string, payload: IWorkflow): Observable<IWorkflow> {
    const url = this._pathWorkflowSrv.saveWorkflow(entityId);
    return this._http.put<IWorkflow>(url, payload).pipe(
      tap((res: IWorkflow) => {
        this._snackbarSrv.viewNotice('done', 'WORKFLOW_UPDATED');
      }),
      catchError(err => this.handleError(err))
    );
  }

  /**
   * Method that delete User
   * @param {string} entityId
   * @param {string} workflowId
   * @returns {Observable<any>} Observable del rest di deleteUser
   */
  deleteWorkflow(entityId: string, workflowId: string): Observable<any> {
    const url = this._pathWorkflowSrv.deleteWorkflow(entityId, workflowId);
    return this._http.delete<any>(url).pipe(
      map((response: any) => {
        // view snackbar for success
        this._snackbarSrv.viewNotice('done', 'WORKFLOW_DELETED');
        return response;
      }),
      catchError(err => this.handleError(err))
    );
  }
}
