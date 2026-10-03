import {Injectable} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {catchError, map, Observable, throwError} from 'rxjs';

// interfaces
import {IProfile} from '../models/interfaces';

// services
import {PathModuleService} from './path-module.service';
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service';

@Injectable({
  providedIn: 'root'
})
export class HttpProfileService {

  /**
   * Costructor http profile service
   * @param _http
   * @param _pathModuleSrv
   * @param _snackbarSrv
   */
  constructor(private _http: HttpClient,
              private _pathModuleSrv: PathModuleService,
              private _snackbarSrv: SnackbarService) {
  }

  /**
   * Retrieves all profiles from the server.
   * @returns Observable emitting an array of profiles.
   * @param userId
   */
  getAllProfilesByUser(userId: string): Observable<IProfile[]> {
    const url = this._pathModuleSrv.getAllProfilesByUser().replace('{userId}', userId);
    return this._http.get<IProfile[]>(url);
  }

    /**
     * Retrieves profiles by roleId
     * @param roleId The unique profile ID.
     * @returns Observable emitting the requested profile.
     */
    getProfilesByRole(roleId: string): Observable<IProfile[]> {
        const url = this._pathModuleSrv.getAllProfilesByRole().replace('{roleId}', roleId);
        return this._http.get<IProfile[]>(url)
            .pipe(
                map((response: IProfile[]) => {
                    return response;
                }),
                catchError(err => {
                    this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
                    return throwError(() => err);
                })
            );
    }

  /**
   * Retrieves a single profile by its ID.
   * @param id The unique profile ID.
   * @returns Observable emitting the requested profile.
   */
  getProfileById(id: string): Observable<IProfile> {
    const url = this._pathModuleSrv.getProfileById().replace('{id}', id);
    return this._http.get<IProfile>(url)
      .pipe(
        map((response: IProfile) => {
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Associates a user with a role (creates a profile in backend terms).
   * This corresponds to the backend endpoint:
   * PUT /api/identity/roles/{roleId}/assign
   *
   * @param profile
   * @param roleId The ID of the role to assign the user to.
   * @returns Observable emitting the updated role after assignment.
   */
  associateUserToRole(profile: IProfile): Observable<IProfile> {
    const url = this._pathModuleSrv.assignProfileToRole();
      return this._http.put<IProfile>(url, profile)
      .pipe(
        map((response: IProfile) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'PROFILE_SAVED');
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Update existing profile
   * This corresponds to the backend endpoint:
   * PUT /api/profiles/{profileId}
   *
   * @param profile
   * @returns Observable emitting the updated role after assignment.
   */
  updateProfile(profile: IProfile): Observable<IProfile> {
    const url = this._pathModuleSrv.getIdentityProfileByIdNoApi().replace('{id}', profile.id);

    return this._http.put<IProfile>(url, profile)
      .pipe(
        map((response: IProfile) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'PROFILE_SAVED');
          return response;
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }

  /**
   * Deletes a profile by its ID.
   * @param profileId The profile's unique identifier.
   * @returns Observable that completes when the deletion is successful.
   */
  deleteProfile(profileId: string): Observable<any> {
    const url = this._pathModuleSrv.deleteProfile().replace('{profileId}', profileId);

    return this._http.delete<any>(url)
      .pipe(
        map((response: any) => {
          // view snackbar for success
          this._snackbarSrv.viewNotice('done', 'PROFILE_DELETED');
        }),
        catchError(err => {
          this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
          return throwError(() => err);
        })
      );
  }
}
