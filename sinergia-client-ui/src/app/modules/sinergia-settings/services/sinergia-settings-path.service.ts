import { Injectable } from '@angular/core';

// const
import * as CONFIG from '../../../config/config';

// services
import {SinergiaService} from '../../../services/sinergia.service';

@Injectable()
export class SinergiaSettingsPathService {
  configUsersPath = '/clients/config/users';
  userLanguagesPath = '/clients/config/users/languages';
  userNotificationsPath = '/clients/config/users/notifications';
  userAvatarPath = '/clients/users/profiles/avatar';
  userPasswordPath = '/clients/authenticate/password/change';
  tagsAllPath = '/clients/users/profiles/tags/all';
  tagsPath = '/clients/users/profiles/tags';
  messagePasswordValidatePath = '/clients/authenticate/password/regex/info';

  /**
   * Provides paths for rest services for oon Settings
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) {
  }

  /**
   * The paths
   */
  private CONFIG_USER = (CONFIG.MOCK.configUsers ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.configUsersPath + (CONFIG.MOCK.configUsers ? '.json' : '/');
  private USER_LANGUAGES = (CONFIG.MOCK.userLanguages ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.userLanguagesPath + (CONFIG.MOCK.userLanguages ? '.json' : '/');
  private USER_NOTIFICATIONS = (CONFIG.MOCK.userNotifications ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.userNotificationsPath + (CONFIG.MOCK.userNotifications ? '.json' : '/');
  private USER_AVATAR = (CONFIG.MOCK.userAvatar ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.userAvatarPath + (CONFIG.MOCK.userAvatar ? '.json' : '/');
  private USER_PASSWORD = (CONFIG.MOCK.userPassword ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.userPasswordPath + (CONFIG.MOCK.userPassword ? '.json' : '/');
  private _TAGS_ALL = (CONFIG.MOCK.tag ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.tagsAllPath + (CONFIG.MOCK.tag ? '.json' : '/');
  private _TAGS = (CONFIG.MOCK.tag ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.tagsPath + (CONFIG.MOCK.tag ? '.json' : '/');
  private _MESSAGE_PASSWORD_VALIDATE = (CONFIG.MOCK.passwChange ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.messagePasswordValidatePath + (CONFIG.MOCK.passwChange ? '.json' : '/');

  /**
   * Provide path to config users
   * @return {string} return path
   */
  getConfigUser(): string {
    return this.CONFIG_USER;
  }

  /**
   * Provide path to config users languages
   * @return {string} return path
   */
  getUserLanguages(): string {
    return this.USER_LANGUAGES;
  }

  /**
   * Provide path to config users notifications
   * @return {string} return path
   */
  geUserNotifications(): string {
    return this.USER_NOTIFICATIONS;
  }

  /**
   * Provide path to config users avatar
   * @return {string} return path
   */
  geUserAvatar(): string {
    return this.USER_AVATAR;
  }

  /**
   * Provide path to config users password
   * @return {string} return path
   */
  getPasswordChange(): string {
    return this.USER_PASSWORD;
  }

  /**
   * Provide path to tags list
   * @return {string} return path
   */
  getTagsAll(): string {
    return this._TAGS_ALL;
  }

  /**
   * Provide path to tags
   * @return {string} return path
   */
  getTags(): string {
    return this._TAGS;
  }

  /**
   * Provide path to message validate password
   * @return {string} return path
   */
  getMessageValidatePassword(): string {
    return this._MESSAGE_PASSWORD_VALIDATE;
  }
}
