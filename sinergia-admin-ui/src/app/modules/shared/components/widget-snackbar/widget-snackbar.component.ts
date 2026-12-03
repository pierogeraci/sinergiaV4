import {Component, OnDestroy, OnInit} from '@angular/core';

// models
import {ISnackbarNotice, ISubscriptionCollection} from '../../models/general-interface';

// settings
import {SNACKBAR_POSITION} from '../../models/settings';

// ext lib
import {filter} from 'rxjs';

// services
import {SnackbarService} from './services/snackbar.service';
import {DEFAULT_IMPORTS} from '../../models/imports';

@Component({
  selector: 'app-widget-snackbar',
  templateUrl: './widget-snackbar.component.html',
  styleUrl: './widget-snackbar.component.scss',
  standalone: true,
  imports: [
    DEFAULT_IMPORTS
  ]
})

export class WidgetSnackBarComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // class position
  snackbarPosition: string;
  // notices list
  notices: any[];

  /**
   * @constructor
   * @param {SnackbarService} _snackBarSrv
   */
  constructor(private _snackBarSrv: SnackbarService) {

    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.snackbarPosition = SNACKBAR_POSITION;
    this.notices = [];
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // subscrive to service
    this.subscriptionCollection['getSnackbar'] =
      this._snackBarSrv.getSnackBar$()
        .pipe(
          filter(value => value !== null)
        )
        .subscribe((notice: ISnackbarNotice) => {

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
   * Testo dell'avviso: la traduzione del codice o, se manca, il testo ricevuto dal server.
   * @param {ISnackbarNotice} notice
   * @param {string} translated risultato di `'outcome.' + notice.message | translate`
   */
  noticeLabel(notice: ISnackbarNotice, translated: string): string {
    return translated === 'outcome.' + notice.message && notice.text ? notice.text : translated;
  }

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
