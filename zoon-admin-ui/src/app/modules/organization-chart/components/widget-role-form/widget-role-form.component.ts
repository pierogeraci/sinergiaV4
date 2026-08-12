import {Component, OnInit} from '@angular/core';
import {FormBuilder, FormGroup, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {I18nService} from '../../../shared/services/i18n.service';
import {MatDialog} from '@angular/material/dialog';

// Models & Interfaces
import {IApplicationRole, IRole, OrganizationChartMenuEvent} from '../../models/interfaces';
import {Z_CONFIRM_DIALOG_CONFIG} from '../../../shared/models/settings';

// Components
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';

// Services
import {HttpRoleService} from '../../services/http-service-role';
import {HttpGroupService} from '../../services/http-group.service';
import {HttpApplicationRoleService} from '../../services/http-application-role.service';
import {ManageOrganizationChartMenuService} from '../../services/manage-organization-chart-menu.service';

@Component({
  selector: 'app-widget-role-form',
  standalone: false,
  templateUrl: './widget-role-form.component.html',
  styleUrl: './widget-role-form.component.scss'
})
export class WidgetRoleFormComponent implements OnInit {
  roleForm!: FormGroup;
  isLoading = false;
  language: string;
  idRole = '';
  groupId = '';
  applicationRoles: IApplicationRole[] = [];
  roleObj: IRole;

  /**
   * Constructor role form
   * @param _router
   * @param _route
   * @param _fb
   * @param _I18nSrv
   * @param _matDialog
   * @param _roleSrv
   * @param _groupSrv
   * @param _applicationRoleSrv
   * @param _manageOrganizationChartMenuSrv
   */
  constructor(
    private _router: Router,
    private _route: ActivatedRoute,
    private _fb: FormBuilder,
    private _I18nSrv: I18nService,
    private _matDialog: MatDialog,
    private _roleSrv: HttpRoleService,
    private _groupSrv: HttpGroupService,
    private _applicationRoleSrv: HttpApplicationRoleService,
    private _manageOrganizationChartMenuSrv : ManageOrganizationChartMenuService
  ) {
    this.language = this._I18nSrv.getCurrentLanguage();
    this.idRole = '';
    this.roleObj = {} as IRole;
    this.groupId = '';
    this.applicationRoles = [];
    // set display second line header
    //this._SecondHeaderSrv.setDisplaySecondLineHeader$(SECOND_LINE_HEADER_ORGANIZATION_MANAGEMENT);
    //Load application roles for dropdown selection
    this.getAllApplicationRole();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.roleForm = this._fb.group({
      name: ['', [Validators.required]],
      label: ['', [Validators.required]],
      enabled: [true],
      searchable: [true],
      associatedGroupName: [{value: '', disabled: true}, [Validators.required]],
      associatedGroupId: [''],
      applicationRoleKey: ['', [Validators.required]]
    });
// Read query parameters: groupId and id (roleId)
    this._route.paramMap.subscribe(params => {
      this.groupId = params.get('groupId');

      if (this.groupId) {
        this.roleForm.patchValue({associatedGroupId: this.groupId});
        // Automatically set the group name in the form (read-only)
        this._groupSrv.getGroup(this.groupId).subscribe({
          next: group => {
            this.roleForm.patchValue({associatedGroupName: group.label});
          }
        });
      }
      this.idRole = params.get('id');
      if (this.idRole) {
        this.loadRoleById(this.idRole);
      }
    });
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Create or update a role based on the current form state
   */
  saveRole(): void {
    this.isLoading = true;
    if (this.roleForm.invalid) return;
    const formValue = this.roleForm.getRawValue() as IRole;
    formValue.id = this.idRole;
    formValue.associatedGroupId = this.groupId;
    if (this.idRole) {
      this._roleSrv.updateRole(this.groupId, formValue).subscribe({
        next: (response: IRole) => {
          this.refreshOrganizationChartMenu();
          this.isLoading = false;
          this._router.navigate([`/organization-chart/${response.associatedGroupId}/role/${response.id}`]);
        },
        error: () => {
          this.isLoading = false;
        }
      });
    } else {
      this._roleSrv.assignRoleToGroup(this.groupId, formValue).subscribe({
        next: (response: IRole) => {
          this.refreshOrganizationChartMenu();
          this.isLoading = false;
          this._router.navigate([`/organization-chart/${response.associatedGroupId}/role/${response.id}`]);
        },
        error: () => {
          this.isLoading = false;
        }
      });
    }
  }

  /**
   * Delete Role
   */
  deleteRole(): void {
    const config = { ...Z_CONFIRM_DIALOG_CONFIG };
    config.data.message = 'dialog.confirm-dialog.delete-role-message';
    const dialogRef = this._matDialog.open(WidgetConfirmDialogComponent, config);
    dialogRef.afterClosed().subscribe((confirm: boolean) => {
      if (confirm && this.idRole) {
        this.isLoading = true;
        this._roleSrv.deleteRole(this.idRole, this.groupId).subscribe({
          next: () => {
            this.refreshOrganizationChartMenu();
            this.isLoading = false;
            this._router.navigate(['/organization-chart/home']);
          },
          error: () => {
            this.isLoading = false;
          }
        });
      }
    });
  }

  /**
   * Load role details for editing and populate the form
   * @param id - Role ID to load
   */
  private loadRoleById(id: string): void {
    this.isLoading = true;
    this._roleSrv.getRoleById(id).subscribe({
      next: (role: IRole) => {
        this.roleObj = role;
        this.groupId = role.associatedGroupId;
        this.roleForm.patchValue({
          id: role.id,
          name: role.name,
          label: role.label,
          enabled: role.enabled,
          associatedGroupName: role.associatedGroupName,
          searchable: role.searchable,
          associatedGroupId: role.associatedGroupId,
          applicationRoleKey: role.applicationRoleKey
        });
        this.isLoading = false;
      },
      error: () => {
        this.isLoading = false;
      }
    });
  }

  /**
   * get all application role list
   * @private
   */
  private getAllApplicationRole(): void {
    this._applicationRoleSrv.getAllApplicationRole().subscribe({
      next: (roles: IApplicationRole[]) => {
        this.applicationRoles = roles;
      },
      error: () => {
      }
    });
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
