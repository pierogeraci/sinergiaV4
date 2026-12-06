import {Injectable} from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {SinergiaService} from '../../../../../services/sinergia.service';

@Injectable({
  providedIn: 'root'
})
export class SinergiaWidgetProfilePathService {

  logoutPath = '/authenticate/logout';
  logoutTokenPath = '/clients/authenticate/logout/token';
  usedProfilePath = '/clients/users/profiles/currentlyUsed';
  profilesListPath = '/clients/users/profiles';

  /**
   * Provides paths for rest services for SinergiaWidgetProfile
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * The paths
   */
  private _PROFILES = (CONFIG.MOCK.profiles ?  CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.profilesListPath + (CONFIG.MOCK.profiles ? '.json' : '/');
  private _LOGOUT = (CONFIG.MOCK.logout ?  CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.logoutPath + (CONFIG.MOCK.logout ? '.json' : '/');
  private _USED_PROFILE = (CONFIG.MOCK.userProfile ?  CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.usedProfilePath + (CONFIG.MOCK.userProfile ? '.json' : '/');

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
