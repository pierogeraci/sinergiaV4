import {Component, OnDestroy, OnInit} from '@angular/core';

// services
import {SinergiaSnackBarService} from './services/sinergia-snack-bar.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';

// models
import {ISnackbarNotice, ISubscriptionCollection} from '../../../../models';
import {SNACKBAR_POSITION} from '../../../../config/config';

// lib
import {filter} from 'rxjs/operators';

@Component({
  selector: 'sinergia-snack-bar',
  templateUrl: './sinergia-snack-bar.component.html',
  styleUrls: ['./sinergia-snack-bar.component.scss']
})
export class SinergiaSnackBarComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // class position
  snackbarPosition: string;
  // language
  language: string;
  // notices list
  notices: any[];

  /**
   * @constructor
   * @param {SinergiaSnackBarService} zSnackBarSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   */
  constructor(private zSnackBarSrv: SinergiaSnackBarService,
              private zLocaleSrv: SinergiaLocaleService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.snackbarPosition = SNACKBAR_POSITION;
    this.notices = [];
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {

    // subscrive to service
    this.subscriptionCollection.getSnackbar =
      this.zSnackBarSrv.getSnackBar$()
        .pipe(
          filter(value => value !== null)
        )
        .subscribe((notice: ISnackbarNotice) => {
          // get current language
          this.language = this.zLocaleSrv.getCurrentLanguage();

          const length = this.notices.length;
          notice.id = length > 0 ? ++this.notices[length - 1].id : 0;

          // set timeout
          const self = this;
          notice.timeoutID = setTimeout(() =>  self.onClose(notice) , notice.timeOut);

          this.notices.push(notice);
        });
  }

  ngOnDestroy(): void {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Close specific notice
   * @param {any} notice
   */
  onClose(notice: any): void {
    const index = this.notices.findIndex((elem) => {
      return notice.id === elem.id;
    });

    // cancel timeout
    clearTimeout(notice.timeoutID);

    // emit event for close snackbar
    notice.afterDismissed.next(true);
    notice.afterDismissed.complete();

    // cancel notice
    this.notices.splice(index, 1);
  }

  /**
   * execute passsed action
   * @param {ISnackbarNotice} notice
   * @param {any} action
   */
  onExecuteAction(notice: ISnackbarNotice, action: any): void {
    // execute action
    action.callback();
    // close notification
    this.onClose(notice);
  }
}
