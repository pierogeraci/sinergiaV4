import { Injectable } from '@angular/core';
import {Observable, Subject} from 'rxjs';

@Injectable({
  providedIn: 'root'
})

/**
 * interfaccia prevista per value propagato
 * value {action, data}
 * action: azioni previste:
 * refresh: ricaricato il menu tramite nuova chiamata rest  {action: 'refresh', data: null}
 * update: aggiunta manuale di un record temporaneo {action: 'update', data: IOrganizationChart[]}
 * selected-node: selezione di un nodo dell'albero {action: 'selected-node', data: string (jcruuid del nodo)}
 * navigate-to-node: selezione di un nodo dell'albero {action: 'navigate-to-node', data: {jcrUUID|null, path}}
 */

export class ManageEntityMenuService {
  private entityMenuManage$: Subject<any>;

  /**
   * Constructor manage entity menu
    */
  constructor() {
    this.entityMenuManage$ = new Subject<any>();
  }

  /**
   * Get Observable of update entity menu
   * @returns {Observable}
   */
  getEntityMenu$(): Observable<any> {
    // return observable
    return this.entityMenuManage$.asObservable();
  }

  /**
   * Propagate to subscribers for entity menu
   * @param {any} value
   */
  setEntityMenu$(value: any): void {
    // push the data to subscribers
    this.entityMenuManage$.next(value);
  }
}
