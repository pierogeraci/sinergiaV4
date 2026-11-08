import { Injectable } from '@angular/core';
import {Observable, Subject} from 'rxjs';

@Injectable()
export class SinergiaClientManageViewHeaderService {

  private viewHeaderApp: Subject<any>;

  constructor( ) {
    this.viewHeaderApp = new Subject<any>();
  }

  /**
   * Get Observable of update item's tags list
   * @returns {Observable} Retorna Observable alla quale è possibile effettuare .subscribe
   */
  getViewHeaderApp$(): Observable<any> {
    // return observable
    return this.viewHeaderApp.asObservable();
  }

  /**
   * Propagate to subscribers for item's tags list
   * @param {boolean} value
   */
  setViewHeaderApp(value: boolean): void {
    // push the data to subscribers
    this.viewHeaderApp.next(value);
  }
}
