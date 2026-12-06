import { Injectable } from '@angular/core';
import {BehaviorSubject, Observable} from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class SinergiaCheckViewSpinnerFullPageService {

  private viewSpinnerFullPage$: BehaviorSubject<any>;

  constructor( ) {
    this.viewSpinnerFullPage$ = new BehaviorSubject<any>(false);
  }

  /**
   * Get Observable of the updated full page spinner
   * @returns {Observable} Retorna Observable alla quale è possibile effettuare .subscribe
   */
  getViewSpinnerFullPage$(): Observable<any> {
    // return observable
    return this.viewSpinnerFullPage$.asObservable();
  }

  /**
   * Propagate to subscribers for full page spinner
   * @param {boolean} value
   */
  setViewSpinnerFullPage$(value: boolean): void {
    // push the data to subscribers
    this.viewSpinnerFullPage$.next(value);
  }
}
