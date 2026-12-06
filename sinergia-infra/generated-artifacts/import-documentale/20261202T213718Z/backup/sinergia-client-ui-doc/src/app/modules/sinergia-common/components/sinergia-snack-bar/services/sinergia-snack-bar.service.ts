import {Injectable} from '@angular/core';
import {Observable, Subject} from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class SinergiaSnackBarService {

  private snackBar: Subject<any>;

  /**
   * @constructor
   */
  constructor( ) {
    this.snackBar = new Subject<any>();
  }

  /**
   * Get Observable of snackbar
   * @returns {Observable} Returns Observable to which it is possible to .subscribe
   */
  getSnackBar$(): Observable<any> {
    return this.snackBar.asObservable();
  }

  /**
   * Propagate info to snackbar subscriber
   * @param {boolean} value
   */
  setSnackbar(value: any): void {
    this.snackBar.next(value);
  }
}
