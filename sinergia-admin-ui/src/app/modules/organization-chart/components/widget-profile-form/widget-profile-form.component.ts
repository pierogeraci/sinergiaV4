import {Component, OnInit} from '@angular/core';
import {FormBuilder, FormGroup, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {finalize} from 'rxjs/operators';

// interfaces
import {IProfile, IUser, OrganizationChartMenuEvent} from '../../models/interfaces';

// services
import {HttpUserService} from '../../services/http-user.service';
import {HttpProfileService} from '../../services/http-profile.service';
import {ManageOrganizationChartMenuService} from '../../services/manage-organization-chart-menu.service';

@Component({
  selector: 'app-widget-profile-form',
  standalone: false,
  templateUrl: './widget-profile-form.component.html',
  styleUrl: './widget-profile-form.component.scss'
})
export class WidgetProfileFormComponent implements OnInit {

  // Profile's FormGroup
  profileForm!: FormGroup;
  // check if is loading
  isLoading: boolean;
  // list of all user
  allUsers: IUser[] = [];
  // id role
  roleId: string;
  // id group
  groupId: string;
  // id profle
  profileId: string;
  // profile Obj
  profileObj: IProfile;

  /**
   * Constructor profile form
   * @param fb
   * @param route
   * @param _router
   * @param userService
   * @param profileService
   * @param roleService
   * @param _manageOrganizationChartMenuSrv
   */
  constructor(
    private fb: FormBuilder,
    private route: ActivatedRoute,
    private _router: Router,
    private userService: HttpUserService,
    private profileService: HttpProfileService,
    private _manageOrganizationChartMenuSrv : ManageOrganizationChartMenuService
  ) {
    // init var
    this.isLoading = false;
    this.roleId = '';
    this.profileId = '';
    this.profileObj = {} as IProfile;
    // Load list of users for selection in the form
    this.loadUsers();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // init form
    this.profileForm = this.fb.group({
      name: ['', Validators.required],
      label: ['', Validators.required],
      userId: ['', Validators.required],
      enabled: [true],
      searchable: [true]
    });

    // Extract id from route parameters
    this.route.paramMap.subscribe(params => {
      const role = params.get('roleId');
      if (role) this.roleId = role;
      const groupId = params.get('groupId');
      if (groupId) this.groupId = groupId;
      const profileId = params.get('id');
      if (profileId) this.profileId = profileId;

      if (this.profileId) {
        this.isLoading = true;

        this.profileService.getProfileById(this.profileId)
          .subscribe({
            next: (response: IProfile) => {
              this.profileObj = response;
              this.isLoading = false;

              this.setFormField();
            },
            error: () => {
              this.isLoading = false;
              // visualizzazione errore gestito nel service
            }
          });
      }
    });
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Loads all available users from the server
   * Used to populate the "user" dropdown in the form
   */
  private loadUsers(): void {
    this.userService.getAllUsers().subscribe({
      next: users => (this.allUsers = users),
      error: err => console.error('Error get all users', err)
    });
  }

  /**
   * Handles form submission for creating or updating a profile
   */
  saveProfile(): void {
    if (this.profileForm.invalid) return;

    const profileObj : IProfile = {
      name: this.profileForm.get('name').value,
      userId: this.profileForm.get('userId').value,
      label: this.profileForm.get('label').value,
      searchable: this.profileForm.get('searchable').value,
      enabled: this.profileForm.get('enabled').value,
      roleId:this.roleId,
      id: this.profileId,
    }

    this.isLoading = true;

    if(!!this.profileId) {
      this.profileService.updateProfile(profileObj)
        .pipe(finalize(() => (this.isLoading = false)))
        .subscribe({
          next: (response: IProfile) => {
            this.profileObj = response;

            this.setFormField();
          },
          error: (err) => {
            console.error(err);
          }
        });
      return;
    }

    //Create new profile
    this.profileService.associateUserToRole(profileObj)
      .pipe(finalize(() => (this.isLoading = false)))
      .subscribe({
        next: (response: IProfile) => {
          this._router.navigate(['organization-chart', this.groupId, response.roleId, 'profile', response.id]);
        },
        error: (err) => {
          console.error(err);
        }
      });
  }

  /**
   * Delete Role
   */
  deleteProfile(): void {
    if (!this.profileId) return;

    this.isLoading = true;
    this.profileService.deleteProfile(this.profileId)
      .pipe(finalize(() => (this.isLoading = false)))
      .subscribe({
        next: () => {
          this.refreshOrganizationChartMenu();
          this._router.navigate(['/organization-chart/home']);
        },
        error: (err) => console.error(err)
      });
  }

  /**
   * Track function for *ngFor to optimize rendering of user list
   * @param index Array index
   * @param user  User object
   * @returns Unique user ID
   */
  trackUser(index: number, user: IUser): string {
    return user.id;
  }

  /**
   * Set form field
   * @private
   */
  private setFormField(): void {
    // disabled username field
    this.profileForm.get('name')?.disable();

    this.profileForm.patchValue({
      name: this.profileObj.name || '',
      label: this.profileObj.label || '',
      userId: this.profileObj.userId || '',
      enabled: this.profileObj.enabled,
      searchable: this.profileObj.searchable
    })
  }

  /**
   * Emit subject for refresh menu
   */
  refreshOrganizationChartMenu(): void {
    // propagate event for load children property's tree
    const event: OrganizationChartMenuEvent = { type: 'refresh' };
    this._manageOrganizationChartMenuSrv.setOrganizationChartMenu$(event);
  }
}
