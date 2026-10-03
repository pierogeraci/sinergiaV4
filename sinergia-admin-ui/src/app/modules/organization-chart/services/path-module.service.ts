import {Injectable} from '@angular/core';

import {EnvironmentService} from '../../shared/services/environment.service';

@Injectable({
  providedIn: 'root'
})
export class PathModuleService {
  private _id = '{id}';
  private _user = 'api/users';
  private _group = 'api/groups/';
  private _searchUser = '/searchUser';
  private _resetPassword = '/{userId}/reset';
  private _search = 'search';
  private _rootGroup = 'root';
  private _excludeGroupId = 'exclude/{id}';
  private _allGroups = '/';
  private _applicationRole = 'api/applicationrole';
  private _profile = 'api/profiles';
  private _update_profile = 'api/identity/profiles';
  private _identity = 'api/identity';
  private _identity_profile = '/profiles/{profileId}';
  private _identity_profile_by_user = '/profiles/user/{userId}';
  private _identity_profile_by_role = '/profiles/role/{roleId}';
  private _associatedProfileToRole = '/roles/assign';
  private _api = 'api';

  constructor(private _environmentSrv: EnvironmentService) { }

  /**
   * The paths
   */

  // user path
  private _GET_USER = this._user + '/' + this._id;
  private _RESET_PASSWORD = this._user + this._resetPassword;
  private _NEW_USER = this._user;
  private _SEARCH_USER = this._user + this._searchUser;

  // GROUP paths
  private _GET_GROUP = this._group + this._id;
  private _DELETE_GROUP = this._group + this._id;
  private _UPDATE_GROUP = this._group + this._id;
  private _NEW_GROUP = this._group;
  private _ROOT_GROUPS = this._group + this._rootGroup;
  private _EXCLUDE_GROUP_ID = this._group + this._excludeGroupId;
  private _ALL_GROUPS = this._group ;

  // APPLICATION ROLE paths
  private _GET_APPLICATION_ROLE = this._applicationRole + "/" + this._id;
  private _NEW_APPLICATION_ROLE = this._applicationRole + '/';
  private _SEARCH_APPLICATION_ROLE = this._applicationRole + '/' + this._search;

  // PROFILE paths
  private _ALL_USERS = this._user;
  private _ALL_PROFILES_BY_USER = this._identity + this._identity_profile_by_user;
  private _ALL_PROFILES_BY_ROLE = this._identity + this._identity_profile_by_role;
  private _GET_PROFILE = this._profile + '/' + this._id;
  private _IDENTITY_PROFILE_BY_ID_NO_API = this._update_profile + '/' + this._id;
  private _ASSOCIATE_PROFILE_TO_ROLE = this._identity + this._associatedProfileToRole;
  private _DELETE_PROFILE = this._identity + this._identity_profile;


  /**
   * Provide path to user by id
   */
  getUser(): string {
    return this._environmentSrv.basePath + this._GET_USER;
  }

  /**
   * Provide path to create new user
   */
  newUser(): string {
    return this._environmentSrv.basePath + this._NEW_USER;
  }

  /**
   * Provide path to users list
   */
  searchUser(): string {
    return this._environmentSrv.basePath + this._SEARCH_USER;
  }

  /**
   * Provide path to reset user password
   */
  resetPassword(): string {
    return this._environmentSrv.basePath + this._RESET_PASSWORD;
  }

  /**
   * Provide path to get gorup
   */
  getGroup(): string {
    return this._environmentSrv.basePath + this._GET_GROUP;
  }

  /**
   * Provide path to new grop
   */
  newGroup(): string {
    return this._environmentSrv.basePath + this._NEW_GROUP;
  }

  /**
   * Provide path to put group
   */
  updateGroup(): string {
    return this._environmentSrv.basePath + this._UPDATE_GROUP;
  }

  /**
   * Provide path to delete group
   */
  deleteGroup(): string {
    return this._environmentSrv.basePath + this._DELETE_GROUP;
  }

  /**
   * Provide path to root groups
   */
  getRootGroups(): string {
    return this._environmentSrv.basePath + this._ROOT_GROUPS;
  }

  /**
   * Provide path to all groups exclude id
   * FIX (Piero Geraci): se l'id non è valorizzato l'URL risultante ("…/exclude/")
   * non corrisponde ad alcuna rotta del backend e produce un 500
   * (NoResourceFoundException). In tal caso si usa la rotta di elenco gruppi.
   */
  getAllGroupsExcludeId(id?: string): string {
    // FIX (Piero Geraci): senza id valido si ricade sull'elenco completo dei gruppi.
    if (!id) {
      return this.getAllGroups();
    }
    return this._environmentSrv.basePath + this._EXCLUDE_GROUP_ID.replace('{id}', id);
  }

  /**
   * Provide path to all groups
   */
  getAllGroups(): string {
    return this._environmentSrv.basePath + this._ALL_GROUPS;
  }

  /**
   * Provide path to application role by id
   */
  getApplicationRole(): string {
    return this._environmentSrv.basePath + this._GET_APPLICATION_ROLE;
  }

  /**
   * Provide path to create new application role
   */
  newApplicationRole(): string {
    return this._environmentSrv.basePath + this._NEW_APPLICATION_ROLE;
  }

  /**
   * Provide path to application role list
   */
  searchApplicationRole(): string {
    return this._environmentSrv.basePath + this._SEARCH_APPLICATION_ROLE;
  }

  /**
   * Provide path to users list no paged
   */
  getAllUsers(): string {
    return this._environmentSrv.basePath + this._ALL_USERS;
  }

  /**
   * Provide path to profile list by user no paged
   */
  getAllProfilesByUser(): string {
    return this._environmentSrv.basePath + this._ALL_PROFILES_BY_USER;
  }

  /**
   * Provide path to profile list by role no paged
   */
  getAllProfilesByRole(): string {
    return this._environmentSrv.basePath + this._ALL_PROFILES_BY_ROLE;
  }

  /**
   * Provide path to profile by id
   */
  getProfileById(): string {
    return this._environmentSrv.basePath + this._GET_PROFILE;
  }

  /**
   * Provide path to profile by id senza api
   */
  getIdentityProfileByIdNoApi(): string {
    return this._environmentSrv.basePath + this._IDENTITY_PROFILE_BY_ID_NO_API;
  }
  /**
   * Provide path to profile by id
   */
  assignProfileToRole(): string {
    return this._environmentSrv.basePath + this._ASSOCIATE_PROFILE_TO_ROLE;
  }

  /**
   * Provide path to delete profile by id
   */
  deleteProfile(): string {
    return this._environmentSrv.basePath + this._DELETE_PROFILE;
  }

  /**
   * Path to get all roles of a group
   * @param groupId string
   * @returns string
   */
  getRolesByGroup(groupId: string): string {
    return this._environmentSrv.basePath + `${this._api}/identity/roles/group/${groupId}`;
  }

  /**
   * Path to assign a role to a group
   * @param groupId string
   * @returns string
   */
  assignRoleToGroup(groupId: string): string {
    return this._environmentSrv.basePath + `${this._api}/identity/assign/group/${groupId}`;
  }



  /**
   * Path to update a role of a group
   * @param groupId string
   * @param idRole
   * @returns string
   */
  updateRole(groupId: string, idRole: string): string {
    return this._environmentSrv.basePath + `${this._api}/groups/${idRole}/roles`;
  }


  /**
   * Path to delete a global role
   * @param roleId string
   * @param _groupId
   * @returns string
   */
  deleteRole(roleId: string, _groupId: string): string {
    return this._environmentSrv.basePath + `${this._api}/identity/roles/${roleId}`;
  }

  /**
   *  @param id - Unique identifier of the role to retrieve.
   *  @returns The complete endpoint URL to fetch the role.
   */
  getRoleById(id: string): string {
    return this._environmentSrv.basePath + `${this._api}/identity/roles/${id}`;
  }
}
