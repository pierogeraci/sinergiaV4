import {Component, OnInit} from '@angular/core';
import {FormBuilder, FormGroup, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {firstValueFrom} from 'rxjs';
import {MatDialog} from '@angular/material/dialog';

// services
import {SecondHeaderService} from '../../../shared/components/widget-second-header/services/second-header.service';
import {I18nService} from '../../../shared/services/i18n.service';
import {HttpGroupService} from '../../services/http-group.service';
import {ManageOrganizationChartMenuService} from '../../services/manage-organization-chart-menu.service';

// settings
import {Z_CONFIRM_DIALOG_CONFIG} from '../../../shared/models/settings';

// components
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';

// interfaces
import {IGroup, OrganizationChartMenuEvent} from '../../models/interfaces';

@Component({
  selector: 'app-widget-group-form',
  standalone: false,
  templateUrl: './widget-group-form.component.html',
  styleUrls: ['./widget-group-form.component.scss']
})
export class WidgetGroupFormComponent implements OnInit {

  // Group's FormGroup
  groupForm!: FormGroup;
  // check if is loading
  isLoading: boolean;
  // current language
  language: string;
  // id group
  idGroup: string;
  // ibj group
  groupObj: IGroup;
  allGroups: IGroup[];

  /**
   * constructor Group form
   * @param {Router} _router
   * @param {FormBuilder} _fb
   * @param {ActivatedRoute} _route
   * @param {I18nService} _I18nSrv
   * @param {SecondHeaderService} _SecondHeaderSrv
   * @param {MatDialog }_matDialog
   * @param {HttpGroupService} _groupSrv
   * @param {ManageOrganizationChartMenuService} _manageOrganizationChartMenuSrv
   */
  constructor(
    private _router: Router,
    private _fb: FormBuilder,
    private _route: ActivatedRoute,
    private _I18nSrv: I18nService,
    private _SecondHeaderSrv: SecondHeaderService,
    private _matDialog: MatDialog,
    private _groupSrv: HttpGroupService,
    private _manageOrganizationChartMenuSrv : ManageOrganizationChartMenuService
  ) {
    // init var
    this.isLoading = false;
    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();
    this.idGroup = '';
    this.allGroups =  [];

    // set display second line header
    //this._SecondHeaderSrv.setDisplaySecondLineHeader$(SECOND_LINE_HEADER_ORGANIZATION_MANAGEMENT);
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // build form
    this.groupForm = this._fb.group({
      name: ['', [Validators.required]],
      label: ['', [Validators.required]],
      enabled: [true],
      searchable: [true],
      containerGroup: [null],
      childrenGroups: [[]],
      childrenRoles: [[]],
      parentId: [null]
    });

    this._route.paramMap.subscribe(async params => {
      this.idGroup = params.get('id') || '';
      this.isLoading = true;

      await this.getAllGroupsExcludingById();

      if (this.idGroup) {
        this.groupForm.reset();
        this._groupSrv.getGroup(this.idGroup).subscribe({
          next: (group: IGroup) => {
            this.groupObj = group;
            this.setFormValues(group);
            this.isLoading = false;
          },
          error: () => {
            this.isLoading = false;
          }
        });
      } else {
        this.isLoading = false;
      }
    });
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Set form field
   * @param {IGroup} group
   * @private
   */
  private setFormValues(group: IGroup): void {
    this.groupForm.patchValue({
      name: group.name || '',
      label: group.label || '',
      enabled: group.enabled || false,
      searchable: group.searchable || false,
      parentId: group.parentId || null,
      containerGroup: group.containerGroup || null,
      childrenGroups: group.childrenGroups || null,
      childrenRoles: group.childrenRoles || null,
    });
  }

  /**
   * Save Group
   */
  saveGroup(): void {
    const groupData: IGroup = this.groupForm.getRawValue();
    groupData.id = this.idGroup || null;

    this.isLoading = true;
    if (this.idGroup) {
      this._groupSrv.updateGroup(this.idGroup, groupData).subscribe({
        next: (res: IGroup) => {
          this.groupObj = res;
          this.setFormValues(res);
          this.refreshOrganizationChartMenu();
          this.isLoading = false;
          this._router.navigate(['organization-chart/group', res.id]);
        },
        error: (err) => {
          this.isLoading = false;
          // visualizzazione errore gestito nel service
        }
      });
    } else {
      this._groupSrv.createGroup(groupData).subscribe({
        next: (res: IGroup) => {
          this.refreshOrganizationChartMenu();
          this.isLoading = false;
          this._router.navigate(['organization-chart/group', res.id]);
        },
        error: (err) => {
          this.isLoading = false;
          // visualizzazione errore gestito nel service
        }
      });
    }
  }

  /**
   * Delete group
   */
  deleteGroup(): void {
    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data.message = 'dialog.confirm-dialog.delete-group-message'
    const deleteActionDialog = this._matDialog.open(WidgetConfirmDialogComponent, Z_CONFIRM_DIALOG_CONFIG);
    deleteActionDialog.afterClosed()
      .subscribe((response: boolean) => {
        if (response) {
          this.isLoading = true;
          this._groupSrv.deleteGroup(this.idGroup)
            .subscribe({
              next: (response: any) => {
                this.refreshOrganizationChartMenu();
                this.isLoading = false;
                this._router.navigate(['organization-chart/home']);
              },
              error:(error: any) => {
                this.isLoading = false;
                // visualizzazione errore gestito nel service
              }
            });
        }
      });
  }

  /**
   * get all group excluding by id (parent)
   * @private
   */
  private async getAllGroupsExcludingById(): Promise<void> {
    this.isLoading = true;
    try {
      const groups = await firstValueFrom(this._groupSrv.geAllGroupsExcludeId(this.idGroup));
      this.allGroups = groups;
    } catch (error) {
      // errore già gestito nel service, puoi loggare o ignorare
    } finally {
      this.isLoading = false;
    }
  }

  /**
   * Compare for group selection
   * @param {string} recordId
   * @param {string} parentId
   */
  compareGroups = (recordId: string, parentId: string): boolean => {
    return recordId === parentId;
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
