import {Injectable} from '@angular/core';

// Consts
import * as CONFIG from '../../../config/config';

// servies
import {ZoonService} from '../../../services/zoon.service';

@Injectable()
export class ZoonAuthenticationPathService {

  loginPath = CONFIG.AUTH_LOGIN_ENDPOINT;
  logoutPath = '/authenticate/logout';
  passwordRecoveryPath = '/authenticate/password/recovery/request';
  confirmPasswordRecoveryPath = '/authenticate/password/recovery';
  passwordChangePath = '/clients/authenticate/password/expired';
  messagePasswordValidatePath = '/clients/authenticate/password/regex/info';

  /**
   * Provides paths for rest services for ZoonAuthentication
   * @constructor
   * @param {ZoonService} _zoonSvr
   */
  constructor(private _zoonSvr: ZoonService) { }

  /**
   * The paths
   */
  private _LOGIN = (CONFIG.MOCK.login ?  CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.loginPath + (CONFIG.MOCK.login ? '.json' : '/');
  private _LOGOUT = (CONFIG.MOCK.logoutNoToken ?  CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.logoutPath + (CONFIG.MOCK.logoutNoToken ? '.json' : '/');
  private _PASSWORD_RECOVERY = (CONFIG.MOCK.passwRecovery ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.passwordRecoveryPath + (CONFIG.MOCK.passwRecovery ? '.json' : '/');
  private _CONFIRM_PASSWORD_RECOVERY = (CONFIG.MOCK.confirmPasswRecovery ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.confirmPasswordRecoveryPath + (CONFIG.MOCK.confirmPasswRecovery ? '.json' : '/');
  private _PASSWORD_CHANGE = (CONFIG.MOCK.passwChange ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.passwordChangePath + (CONFIG.MOCK.passwChange ? '.json' : '/');
  private _MESSAGE_PASSWORD_VALIDATE = (CONFIG.MOCK.passwChange ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.messagePasswordValidatePath + (CONFIG.MOCK.passwChange ? '.json' : '/');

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
