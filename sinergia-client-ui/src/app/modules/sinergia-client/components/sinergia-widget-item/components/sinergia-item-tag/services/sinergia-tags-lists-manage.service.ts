import { Injectable } from '@angular/core';

// ext lib
import {Observable, Subject} from 'rxjs';

@Injectable()
export class SinergiaTagsListsManageService {

  private itemTagsList: Subject<any>;

  constructor( ) {
    this.itemTagsList = new Subject<any>();
  }

  /**
   * Get Observable of update item's tags list
   * @returns {Observable} Retorna Observable alla quale è possibile effettuare .subscribe
   */
  getItemTagsList$(): Observable<any> {
    // return observable
    return this.itemTagsList.asObservable();
  }

  /**
   * Propagate to subscribers for item's tags list
   */
  setItemTagsList(): void {
    // push the data to subscribers
    this.itemTagsList.next(null);
  }
}
