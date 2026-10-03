import { Injectable } from '@angular/core';
import {Observable, Subject} from 'rxjs';
import {OrganizationChartMenuEvent} from '../models/interfaces';

@Injectable({
  providedIn: 'root'
})

export class ManageOrganizationChartMenuService {
  /**
   * interfaccia prevista per value propagato
   * value {type, data}
   * action: azioni previste:
   * refresh: ricaricato il menu tramite nuova chiamata rest  {action: 'refresh', data: null}
   * update: aggiunta manuale di un record temporaneo {action: 'update', data: IOrganizationChart[]}
   * selected-node: selezione di un nodo dell'albero {action: 'selected-node', data: string (jcruuid del nodo)}
   * navigate-to-node: selezione di un nodo dell'albero {action: 'navigate-to-node', data: {jcrUUID|null, path}}
   */

  private organizationChartMenuManage$: Subject<OrganizationChartMenuEvent>;

  /**
   * Constructor organization chart menu
   */
  constructor() {
    this.organizationChartMenuManage$ = new Subject<any>();
  }

  /**
   * Get Observable of update organization chart menu
   * @returns {Observable}
   */
  getOrganizationChartMenu$(): Observable<OrganizationChartMenuEvent> {
    // return observable
    return this.organizationChartMenuManage$.asObservable();
  }

  /**
   * Propagate to subscribers for organization chart menu
   * @param {any} value
   */
  setOrganizationChartMenu$(value: OrganizationChartMenuEvent): void {
    // push the data to subscribers
    this.organizationChartMenuManage$.next(value);
  }
}
