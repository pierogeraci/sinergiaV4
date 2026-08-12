import { Injectable } from '@angular/core';
import {BehaviorSubject, Observable} from 'rxjs';

// interface
import {ISecondLineHeader} from '../../../models/general-interface';

@Injectable({
  providedIn: 'root'
})
export class SecondHeaderService {
  private displaySecondLineHeader$: BehaviorSubject<ISecondLineHeader>;

  constructor( ) {
    this.displaySecondLineHeader$ = new BehaviorSubject<ISecondLineHeader>(null);
  }

  /**
   * Get Observable of the display of the second line header
   * @returns {Observable} Retorna Observable alla quale è possibile effettuare .subscribe
   */
  getDisplaySecondLineHeader$(): Observable<ISecondLineHeader> {
    // return observable
    return this.displaySecondLineHeader$.asObservable();
  }

  /**
   * Propagate to subscribers for display of the second line header
   * @param {ISecondLineHeader} value
   */
  setDisplaySecondLineHeader$(value: ISecondLineHeader): void {
    // push the data to subscribers
    this.displaySecondLineHeader$.next(value);
  }
}

