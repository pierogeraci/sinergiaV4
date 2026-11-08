import {Injectable} from '@angular/core';

// Consts
import * as CONFIG from '../../../config/config';

// servies
import {SinergiaService} from '../../../services/sinergia.service';

@Injectable()
export class SinergiaAuthenticationPathService {

  loginPath = CONFIG.AUTH_LOGIN_ENDPOINT;
  logoutPath = '/authenticate/logout';
  passwordRecoveryPath = '/authenticate/password/recovery/request';
  confirmPasswordRecoveryPath = '/authenticate/password/recovery';
  passwordChangePath = '/clients/authenticate/password/expired';
  messagePasswordValidatePath = '/clients/authenticate/password/regex/info';

  /**
   * Provides paths for rest services for SinergiaAuthentication
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * The paths
   */
  private _LOGIN = (CONFIG.MOCK.login ?  CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.loginPath + (CONFIG.MOCK.login ? '.json' : '/');
  private _LOGOUT = (CONFIG.MOCK.logoutNoToken ?  CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.logoutPath + (CONFIG.MOCK.logoutNoToken ? '.json' : '/');
  private _PASSWORD_RECOVERY = (CONFIG.MOCK.passwRecovery ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.passwordRecoveryPath + (CONFIG.MOCK.passwRecovery ? '.json' : '/');
  private _CONFIRM_PASSWORD_RECOVERY = (CONFIG.MOCK.confirmPasswRecovery ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.confirmPasswordRecoveryPath + (CONFIG.MOCK.confirmPasswRecovery ? '.json' : '/');
  private _PASSWORD_CHANGE = (CONFIG.MOCK.passwChange ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.passwordChangePath + (CONFIG.MOCK.passwChange ? '.json' : '/');
  private _MESSAGE_PASSWORD_VALIDATE = (CONFIG.MOCK.passwChange ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.messagePasswordValidatePath + (CONFIG.MOCK.passwChange ? '.json' : '/');

  /**
   * Provide path to login
   * @return {string} return path
   */
  getLogin(): string {
    return this._LOGIN;
  }

  /**
   * Provide path to logout
   * @return {string} return path
   */
  getLogout(): string {
    return this._LOGOUT;
  }

  /**
   * Provide path to password recovery
   * @return {string} return path
   */
  getPasswordRecovery(): string {
    return this._PASSWORD_RECOVERY;
  }

  /**
   * Provide path to confirm password recovery
   * @return {string} return path
   */
  getConfirmPasswordRecovery(): string {
    return this._CONFIRM_PASSWORD_RECOVERY;
  }

  /**
   * Provide path to password change
   * @return {string} return path
   */
  getPasswordChange(): string {
    return this._PASSWORD_CHANGE;
  }

  /**
   * Provide path to message validate password
   * @return {string} return path
   */
  getMessageValidatePassword(): string {
    return this._MESSAGE_PASSWORD_VALIDATE;
  }
}
