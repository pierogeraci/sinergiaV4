import {Injectable} from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {SinergiaService} from '../../../../../services/sinergia.service';

@Injectable({
  providedIn: 'root'
})
export class SinergiaWidgetNotificationsPathService {

  notificationsPagedPath = '/clients/users/profiles/notifications/paged';
  notificationsReadsAllPath = '/clients/users/profiles/notifications/reads/all';
  notificationReadsPath = '/clients/users/profiles/notifications/reads';
  notificationUnreadsPath = '/clients/users/profiles/notifications/unreads';

  /**
   * Provides paths for rest services for SinergiaWidgetNotifications
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * The paths
   */
  private _NOTIFICATIONS_PAGED = (CONFIG.MOCK.notifications ?  CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.notificationsPagedPath + (CONFIG.MOCK.notifications ? '.json' : '/');
  private _NOTIFICATIONS_READS_ALL = (CONFIG.MOCK.notifications ?  CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.notificationsReadsAllPath + (CONFIG.MOCK.notifications ? '.json' : '/');
  private _NOTIFICATION_READS = (CONFIG.MOCK.notifications ?  CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.notificationReadsPath + (CONFIG.MOCK.notifications ? '.json' : '/');
  private _NOTIFICATION_UNREADS = (CONFIG.MOCK.notifications ?  CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.notificationUnreadsPath + (CONFIG.MOCK.notifications ? '.json' : '/');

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
