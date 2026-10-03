import {Injectable} from '@angular/core';

// models
import {ISubscriptionCollection} from '../../../../../models';

//ext libs
import {Observable, Subject, Subscription} from 'rxjs';

@Injectable()
export class WidgetItemService {

  private itemFormSubscriptionCollection: ISubscriptionCollection;
  private selectedTab$: Subject<any>;

  /**
   * @constructor
   */
  constructor() {
    this.selectedTab$ = new Subject<any>();
    this.itemFormSubscriptionCollection = {} as ISubscriptionCollection;
  }

  /**
   * Get Observable of update item's  selected tab
   * @returns {Observable} Retorna Observable alla quale è possibile effettuare .subscribe
   */
  getselectedTab$(): Observable<any> {
    // return observable
    return this.selectedTab$.asObservable();
  }

  /**
   * Propagate to subscribers for item's selected tab
   * @param {string} value
   */
  setselectedTab$(value: number): void {
    // push the data to subscribers
    this.selectedTab$.next(value);
  }

  /**
   * Set item form subscription
   * @param {string} key
   * @param {Subscription} subscription
   */
  setItemFormSubscription(key: string, subscription: Subscription): void {
    if (!!key && !!subscription) {
      if (!!this.itemFormSubscriptionCollection[key]) {
        this.itemFormSubscriptionCollection[key].unsubscribe();
      }
      this.itemFormSubscriptionCollection[key] = subscription;
    }
  }

  /**
   * Unsubscribe item form subscription and delete prop (form's key)
   * @param {string} key
   */
  unsubscribeItemForm(key: string): void {
    if (!!key && !!this.itemFormSubscriptionCollection[key]) {
      this.itemFormSubscriptionCollection[key].unsubscribe();
      delete this.itemFormSubscriptionCollection[key];
    }
  }

  /**
   * Check if form has subscription
   * @param {string} key
   */
  isItemFormSubscribed(key: string): boolean {
    return !!this.itemFormSubscriptionCollection[key];
  }
}
