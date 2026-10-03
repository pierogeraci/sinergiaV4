import { Injectable } from '@angular/core';
import {Observable, Subject} from 'rxjs';
import {ISnackbarAction, ISnackbarNotice, SnackbarNoticeTypes} from '../../../models/general-interface';
import {SNACKBAR_TIMEOUT} from '../../../models/settings';

@Injectable({
  providedIn: 'root'
})
export class SnackbarService {

  private _snackBar$: Subject<any>;

  /**
   * @constructor
   */
  constructor( ) {
    this._snackBar$ = new Subject<any>();
  }

  /**
   * Get Observable of snackbar
   * @returns {Observable} Returns Observable to which it is possible to .subscribe
   */
  getSnackBar$(): Observable<any> {
    return this._snackBar$.asObservable();
  }

  /**
   * Propagate info to snackbar subscriber
   * @param {boolean} value
   */
  private _setSnackbar$(value: any): void {
    this._snackBar$.next(value);
  }

  /**
   * Method for view snackbar
   * @param {SnackbarNoticeTypes} type
   * @param {string} message - message to view
   * @param {ISnackbarAction} actions
   * @param {number} timeOut
   * @param {boolean} closeButton
   * @return {Observable<boolean>} reference of the notice
   */
  viewNotice(type: SnackbarNoticeTypes = 'done',
             message: string,
             actions: ISnackbarAction[] = [],
             timeOut: number = SNACKBAR_TIMEOUT,
             closeButton: boolean = true): Observable<boolean> {
    const snackbar: ISnackbarNotice = {
      type,
      timeOut,
      closeButton,
      message,
      actions,
      afterDismissed: new Subject()
    };

    this._setSnackbar$(snackbar);
    return snackbar.afterDismissed.asObservable();
  }

}
