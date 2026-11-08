import { Injectable } from '@angular/core';
import {EnvironmentService} from '../../shared/services/environment.service';

@Injectable({
  providedIn: 'root'
})
export class PathJobService {

  constructor(private _environmentSrv: EnvironmentService) { }
  private readonly _job = 'api/sinergiajob';

  /**
   * Provide path to job by id
   */
  getJob(entityId: string, id: string): string {
    return this._environmentSrv.basePath + `${this._job}/${entityId}/${id}`;
  }

  /**
   * Provide path to new job
   */
  newJob(entityId: string): string {
    return this._environmentSrv.basePath + `${this._job}/${entityId}/`;
  }

  /**
   * Provide path to put job
   */
  updateJob(entityId: string, id: string): string {
    return this._environmentSrv.basePath + `${this._job}/${entityId}/${id}`;
  }

  /**
   * Provide path to delete job
   */
  deleteJob(entityId: string, id: string): string {
    return this._environmentSrv.basePath + `${this._job}/${entityId}/${id}`;
  }

  /**
   * Provide path to all jobs
   */
  getAllJob(): string {
    return this._environmentSrv.basePath + `${this._job}/`;
  }
}
