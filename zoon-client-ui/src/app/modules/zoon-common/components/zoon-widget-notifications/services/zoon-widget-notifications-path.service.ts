import {Injectable} from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {ZoonService} from '../../../../../services/zoon.service';

@Injectable({
  providedIn: 'root'
})
export class ZoonWidgetNotificationsPathService {

  notificationsPagedPath = '/clients/users/profiles/notifications/paged';
  notificationsReadsAllPath = '/clients/users/profiles/notifications/reads/all';
  notificationReadsPath = '/clients/users/profiles/notifications/reads';
  notificationUnreadsPath = '/clients/users/profiles/notifications/unreads';

  /**
   * Provides paths for rest services for ZoonWidgetNotifications
   * @constructor
   * @param {ZoonService} _zoonSvr
   */
  constructor(private _zoonSvr: ZoonService) { }

  /**
   * The paths
   */
  private _NOTIFICATIONS_PAGED = (CONFIG.MOCK.notifications ?  CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.notificationsPagedPath + (CONFIG.MOCK.notifications ? '.json' : '/');
  private _NOTIFICATIONS_READS_ALL = (CONFIG.MOCK.notifications ?  CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.notificationsReadsAllPath + (CONFIG.MOCK.notifications ? '.json' : '/');
  private _NOTIFICATION_READS = (CONFIG.MOCK.notifications ?  CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.notificationReadsPath + (CONFIG.MOCK.notifications ? '.json' : '/');
  private _NOTIFICATION_UNREADS = (CONFIG.MOCK.notifications ?  CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.notificationUnreadsPath + (CONFIG.MOCK.notifications ? '.json' : '/');

  /**
   * Provide path to notifications list
   * @return {string} return path
   */
  getNotificationsPaged(): string {
    return this._NOTIFICATIONS_PAGED;
  }

  /**
   * Provide path to reads all notifications
   * @return {string} return path
   */
  getNotificationsReadsAll(): string {
    return this._NOTIFICATIONS_READS_ALL;
  }

  /**
   * Provide path to read notification
   * @return {string} return path
   */
  getNotificationReads(): string {
    return this._NOTIFICATION_READS;
  }

  /**
   * Provide path to read notification
   * @return {string} return path
   */
  getNotificationUnread(): string {
    return this._NOTIFICATION_UNREADS;
  }
}
