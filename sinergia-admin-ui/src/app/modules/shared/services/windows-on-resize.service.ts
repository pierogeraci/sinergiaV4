import { Injectable } from '@angular/core';
import {Observable, Subject} from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class WindowsOnResizeService {
  private windowOnResize: Subject<any>;

  /**
   * @constructor
   */
  constructor() {
    this.windowOnResize = new Subject<any>();
  }

  /**
   * Get Observable of windowOnResize
   * @returns {Observable} Returns Observable to which it is possible to .subscribe
   */
  getWindowOnResize$(): Observable<any> {
    return this.windowOnResize.asObservable();
  }

  /**
   * Propagate value
   * @param {any} value
   */
  setWindowOnResize$(value: any): void {
    this.windowOnResize.next(value);
  }
}
