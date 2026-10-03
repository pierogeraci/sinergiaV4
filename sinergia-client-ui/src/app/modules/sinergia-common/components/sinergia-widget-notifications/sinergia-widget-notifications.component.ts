import {Component, OnDestroy, OnInit} from '@angular/core';
import {Router} from '@angular/router';
import {MatDialogRef} from '@angular/material/dialog';

// service
import {SinergiaWidgetNotificationsHttpService} from './services/sinergia-widget-notifications-http.service';
import {SinergiaUtilitiesService} from '../../services/sinergia-utilities.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaService} from '../../../../services/sinergia.service';

// models
import {IEntitysFilters, INotification, ISubscriptionCollection} from '../../../../models';

// const
import {DEFAULT_WIDGET_HEADER, ITEM_PATH, PAGE_STEP, SCROLL_BUFFER, SETTINGS_NOTIFICATIONS_PATH, SETTINGS_PATH} from '../../../../config/config';

// ext lib
import {cloneDeep} from 'lodash';

@Component({
  selector: 'sinergia-widget-notifications',
  templateUrl: './sinergia-widget-notifications.component.html',
  styleUrls: ['./sinergia-widget-notifications.component.scss']
})
export class SinergiaWidgetNotificationsComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // notification list
  notifications: INotification[];
  // current language
  language: string;
  // spinner flag
  isLoading: boolean;
  // request state
  loadError: boolean;
  actionError: boolean;
  private lastAction: 'notification' | 'all' | null;
  private lastNotificationAction: INotification;
  // pagination
  // last scroll left
  lastScrollLeft: number;
  listParams: any;
  // default filter obj
  entitysState: IEntitysFilters;
  // check in settings module
  isSettings: boolean;

  /**
   * Widget Notification
   * @constructor
   * @param {MatDialogRef} matDialogRef
   * @param {Router} router
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaWidgetNotificationsHttpService} zwNotificationsHttpSrv
   * @param {SinergiaUtilitiesService} zViewSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaService} _sinergiaSrv
   */
  constructor(private matDialogRef: MatDialogRef<SinergiaWidgetNotificationsComponent>,
              private router: Router,
              private _zStoreSrv: SinergiaStoreService,
              private zwNotificationsHttpSrv: SinergiaWidgetNotificationsHttpService,
              private zViewSrv: SinergiaUtilitiesService,
              private zLocaleSrv: SinergiaLocaleService,
              private _sinergiaSrv: SinergiaService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.notifications = [];
    this.isSettings = false;
    this.loadError = false;
    this.actionError = false;
    this.lastAction = null;
    this.lastNotificationAction = null;
    // set current language
    this.language = this.zLocaleSrv.getCurrentLanguage();

    this.lastScrollLeft = 0;
    // list params
    this.listParams = {
      offset: 0,          // from
      limit: PAGE_STEP,   // number of items required
      totalElements: 0    // tot elements
    };

    this.entitysState = cloneDeep(DEFAULT_WIDGET_HEADER);
    this.updateListParams('start');

    // get notifications list
    this.getNotificationsPaged();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    if (this.router.url.includes(SETTINGS_PATH)) {
      this.isSettings = true;
    }
  }

  ngOnDestroy(): void {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Get notifications list
   */
  getNotificationsPaged(): void {
    // set condition for view spinner
    this.isLoading = true;
    this.loadError = false;
    this.subscriptionCollection.getNotificationsPaged =
      this.zwNotificationsHttpSrv.getNotificationsPaged(this.entitysState)
        .subscribe(
          (response) => {
            // set condition for stop spinner
            this.listParams.totalPages = response.totalPages;
            this.listParams.totalElements = response.totalElements;
            // modify response for read or not read
            response = response.content.map((elem) => {
              // impostato il tootlip per icona mark read/unread
              elem.tooltip = (elem.read === '1') ? 'sinergia-client.w-notification.mark-as-read.tooltip' : 'sinergia-client.w-notification.mark-as-unread.tooltip';
              // impostate iniziali per la visualizzazione dell'imagine nel caso di avatar mancante
              // come concordato con Emanuela a seguito della mail del 8/03/2022 l'attività per l'inserimento delle iniziali del mittente nelle notifiche prevederà un'attivita di Be
              // che è stata messa a Gant. Come soluzione provvisoria è stato stabilito di visualizzare l'icona e il tooltip con l'indicazione dell'username del mittente.
              // TODO Virginia in attesa di ulteriori info da parte di Luca.
              // elem.userNotificationSender.userInitials = this.zViewSrv.initialNameSurname(elem.userNotificationSender.userFistName, elem.userNotificationSender.userSurname);
              // set avatar user sender
              if (elem.userNotificationSender) {
                elem.userNotificationSender.fileAvatar = elem.userNotificationSender.fileAvatar
                  ? 'data:image/gif;base64,' + elem.userNotificationSender.fileAvatar : null;
              }
              // impostata di defualt la visualizzazione troncata del messaggio della notifica
              elem.fullText = false;
              return elem;
            });

            if (this.entitysState.offset === '0') {
              this.notifications = response;
            } else {
              this.notifications = this.notifications.concat(response);
            }
            // set condition for stop spinner
            this.isLoading = false;
            this.loadError = false;
          },
          (err) => {
            // set condition for stop spinner
            this.isLoading = false;
            this.loadError = true;
          });
  }

  /**
   * Navigate to settings
   */
  doViewSettings(): void {
    this.matDialogRef.close();

    const current = this._zStoreSrv.getClientState('current');

    let urlParts = current.activePath.split('/');
    let uuid = urlParts[urlParts.length - 1];

    // buffer the state
    this._zStoreSrv.bufferCurrentState();

    if (!this.isSettings) {
      // set in store returnUuidStateFromSettings for last UUID navigation
      this._zStoreSrv.setCurrentStateProperty('returnUuidStateFromSettings', uuid);
    }

    // goto notification settings
    this._sinergiaSrv.executeNavigate(SETTINGS_NOTIFICATIONS_PATH);
  }

  /**
   * Navigate to item
   * @param {INotification} notification
   */
  doViewItemDetails(notification: INotification): void {

    this._zStoreSrv.bufferCurrentState();

    // set in the store id item & id entity to view
    this._zStoreSrv.setItemState('entityName', notification.entityJcrName);
    this._zStoreSrv.setItemState('id', notification.itemJcrUUID);

    this.matDialogRef.close();

    // navigate to item details
    this._sinergiaSrv.executeNavigate(ITEM_PATH);
  }

  /**
   * Method that mark read unread the notification
   * @param {INotification} notification
   */
  doMarkNotification(notification: INotification): void {
    this.actionError = false;
    this.lastAction = 'notification';
    this.lastNotificationAction = notification;

    // set as unread notification.read = '1'
    if (notification.read === '1') {
      this.subscriptionCollection.getNotificationUnread =
        this.zwNotificationsHttpSrv.getNotificationUnread(notification.id)
          .subscribe(
            (response) => {
              this.updateListParams('refresh');
              // call wsRest
              this.getNotificationsPaged();
            },
            (err) => {
              this.actionError = true;
            }
          );
    }
    else {
      // set as read notification.read = '0'
      this.subscriptionCollection.getNotificationReads =
        this.zwNotificationsHttpSrv.getNotificationReads(notification.id)
          .subscribe(
            (response) => {
              this.updateListParams('refresh');
              // call wsRest
              this.getNotificationsPaged();
            },
            (err) => {
              this.actionError = true;
            }
          );
    }
  }

  /**
   * Method that mark all notifications already load as read
   */
  doMarkAllNotifications(): void {
    this.actionError = false;
    this.lastAction = 'all';
    this.lastNotificationAction = null;

    this.subscriptionCollection.getNotificationsReadsAll =
      this.zwNotificationsHttpSrv.getNotificationsReadsAll()
        .subscribe(
          (response) => {
            this.updateListParams('refresh');
            // call wsRest
            this.getNotificationsPaged();
            },
            (err) => {
              this.actionError = true;
            }
        );
  }

  /**
   * Retry the last notification action after an error.
   */
  retryLastAction(): void {
    if (this.lastAction === 'notification' && !!this.lastNotificationAction) {
      this.doMarkNotification(this.lastNotificationAction);
    } else if (this.lastAction === 'all') {
      this.doMarkAllNotifications();
    }
  }

  /**
   * Method for view text message full text or not
   * @param {INotification} notification
   */
  doSetFullTextMessage(notification: INotification): void {
    notification.fullText = !notification.fullText;
  }

  /**
   * Method invoked by the entity table's onScroll event. The next page in the list is requested
   * @param {any} event
   */
  onTableScroll(event): void {
    if (this.lastScrollLeft === event.target.scrollLeft) {
      // if the whole list has been loaded, I will not make the call
      if (this.listParams.totalElements !== null && this.listParams.totalElements > this.notifications.length) {

        const tableViewHeight = event.target.offsetHeight; // viewport
        const tableScrollHeight = event.target.scrollHeight; // length of all table
        const scrollLocation = event.target.scrollTop; // how far user scrolled

        const bufferLimit = tableScrollHeight - tableViewHeight - SCROLL_BUFFER;
        if (scrollLocation > bufferLimit && !this.isLoading) {
          if (!this.updateListParams('next')) {
            return;
          }

          // call WRest
          this.getNotificationsPaged();
        }
      }
    }
    else {
      this.lastScrollLeft = event.target.scrollLeft;
    }
  }

  /**
   * Update list params
   * @param {'next' | 'start' | 'order' | 'refresh'} option - operation to do
   * @returns {boolean} check params and abort the rest
   */
  updateListParams(option: 'next' | 'start' | 'order' | 'refresh'): boolean {
    switch (option) {
      case 'next':
        if ((this.listParams.offset + 1) < this.listParams.totalPages) {
          this.listParams.offset++;
          this.listParams.limit = PAGE_STEP;
        } else {
          return false;
        }
        break;
      case 'start':
        this.listParams.offset = 0;
        this.listParams.limit = PAGE_STEP;
        break;
      case 'order':
        this.listParams.offset = 0;
        this.listParams.limit = PAGE_STEP;
        break;
      case 'refresh':
        this.listParams.limit = PAGE_STEP;
        this.listParams.offset = 0;
        break;
    }
    // update filters x wrest
    this.entitysState.offset = this.listParams.offset.toString(10);
    this.entitysState.limit = this.listParams.limit.toString(10);

    return true;
  }
}
