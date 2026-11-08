import {Injectable} from '@angular/core';

import {EnvironmentService} from '../../shared/services/environment.service';

@Injectable({
  providedIn: 'root'
})
export class PathWorkflowService {

  constructor(private _environmentSrv: EnvironmentService) { }

  private readonly baseUrl = 'api/workflow';
  private readonly baseUrlSinergiaworkflow = 'api/sinergiaworkflow';

  /**
   * @param containerId - ID of the container (KIE project)
   * @param processId - ID of the specific process
   * @returns Full API endpoint for workflow nodes
   */
  getWorkflowNodes(): string {
    return this._environmentSrv.basePath + `${this.baseUrl}/nodes`;
  }

  /**
   * @param nodeId - ID of the workflow node
   * @returns Full API endpoint for node policies
   */
  getPoliciesByNode(nodeId: string): string {
    return this._environmentSrv.basePath + `${this.baseUrl}/nodes/${nodeId}/policies`;//TODO controllare ocn il BE
  }

  /**.
   * @returns Full API endpoint for fetching workflow diagram image
   */
  getWorkflowDiagram(): string {
    return this._environmentSrv.basePath + `${this.baseUrl}/processes/image`;
  }

  /**
   * @returns Full API endpoint for fetching containers
   */
  getAllContainers(): string {
    return this._environmentSrv.basePath + `${this.baseUrl}/containers`;
  }

  /**
   * @returns Full API endpoint for fetching processes by container
   */
  getProcessesByContainerId(): string {
    return this._environmentSrv.basePath + `${this.baseUrl}/processes`;
  }

  /**
   * @param entityId - ID of the entity
   * @param workflowId - ID of the workflow
   * @returns Full API endpoint for retrieving a workflow
   */
  getWorkflowById(entityId: string, workflowId: string): string {
    return this._environmentSrv.basePath + `${this.baseUrlSinergiaworkflow}/${entityId}/workflow/${workflowId}`;
  }

  /**
   * @returns Full API endpoint for create new workflow
   * @param entityId - ID of the entity
   */
  saveNewWorkflow(entityId: string): string {
    return this._environmentSrv.basePath + `${this.baseUrlSinergiaworkflow}/${entityId}/workflow`;
  }

  /**
   * @returns Full API endpoint for update workflow
   * @param entityId - ID of the entity
   */
  saveWorkflow(entityId: string): string {
    return this._environmentSrv.basePath + `${this.baseUrlSinergiaworkflow}/${entityId}/workflow`;
  }

  /**
   * @returns Full API endpoint for update workflow
   * @param entityId - ID of the entity
   * @param workflowId - ID of the workflow
   */
  deleteWorkflow(entityId: string, workflowId: string ): string {
    return this._environmentSrv.basePath + `${this.baseUrlSinergiaworkflow}/${entityId}/workflow/${workflowId}`;
  }


}
