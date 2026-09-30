import {Injectable} from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {ZoonService} from '../../../../../services/zoon.service';

@Injectable({
  providedIn: 'root'
})
export class ZoonWidgetProfilePathService {

  logoutPath = '/authenticate/logout';
  logoutTokenPath = '/clients/authenticate/logout/token';
  usedProfilePath = '/clients/users/profiles/currentlyUsed';
  profilesListPath = '/clients/users/profiles';

  /**
   * Provides paths for rest services for ZoonWidgetProfile
   * @constructor
   * @param {ZoonService} _zoonSvr
   */
  constructor(private _zoonSvr: ZoonService) { }

  /**
   * The paths
   */
  private _PROFILES = (CONFIG.MOCK.profiles ?  CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.profilesListPath + (CONFIG.MOCK.profiles ? '.json' : '/');
  private _LOGOUT = (CONFIG.MOCK.logout ?  CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.logoutPath + (CONFIG.MOCK.logout ? '.json' : '/');
  private _USED_PROFILE = (CONFIG.MOCK.userProfile ?  CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.usedProfilePath + (CONFIG.MOCK.userProfile ? '.json' : '/');

  /**
   * Provide path to user profiles
   * @return {string} return path
   */
  getProfiles(): string {
    return this._PROFILES;
  }

  /**
   * Provide path to logout
   * @return {string} return path
   */
  getLogout(): string {
    return this._LOGOUT;
  }

  /**
   * Provide path to user profile
   * @return {string} return path
   */
  getUsedProfile(): string {
    return this._USED_PROFILE;
  }
}
