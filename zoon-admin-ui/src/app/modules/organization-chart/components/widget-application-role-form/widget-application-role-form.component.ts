import {ChangeDetectorRef, Component, OnDestroy, OnInit} from '@angular/core';
import {FormBuilder, FormControl, FormGroup, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';

// interfaces
import {IApplicationRole} from '../../models/interfaces';
import {IJob} from "../../../entity-manage/models/interfaces";
import {ISubscriptionCollection} from '../../../shared/models/general-interface';

// services
import {I18nService} from '../../../shared/services/i18n.service';
import {SecondHeaderService} from '../../../shared/components/widget-second-header/services/second-header.service';
import {HttpApplicationRoleService} from '../../services/http-application-role.service';
import {JobHttpService} from '../../../entity-manage/services/http-job.service';

// settings
import {SECOND_LINE_HEADER_ORGANIZATION_MANAGEMENT} from '../../models/settings';
import {Z_CONFIRM_DIALOG_CONFIG} from '../../../shared/models/settings';

// components
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';

@Component({
  selector: 'app-widget-application-role-form',
  standalone: false,
  templateUrl: './widget-application-role-form.component.html',
  styleUrl: './widget-application-role-form.component.scss'
})
export class WidgetApplicationRoleFormComponent implements OnInit, OnDestroy {

  // Application role's FormGroup
  applicationRoleForm!: FormGroup;
  // check if is loading
  isLoading: boolean;
  // current language
  language: string;
  // id role
  idApplicationRole: string;
  // Application role Obj
  applicationRoleObj: IApplicationRole;
  // all applicationRole
  allApplicationRole: IApplicationRole[];

  jobs: IJob[];
  filteredJobs: IJob[]

  autocompleteControl = new FormControl('');
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  /**
   * constructor Application role form
   * @param {Router} _router
   * @param {ActivatedRoute} _route
   * @param {FormBuilder} _fb
   * @param {I18nService} _I18nSrv
   * @param {SecondHeaderService} _SecondHeaderSrv
   * @param {MatDialog} _matDialog
   * @param {HttpApplicationRoleService} _applicationRoleSrv
   * @param {JobHttpService} _jobSrv
   * @param {ChangeDetectorRef} _cd
   */
  constructor(private _router: Router,
              private _route: ActivatedRoute,
              private _fb: FormBuilder,
              private _I18nSrv: I18nService,
              private _SecondHeaderSrv: SecondHeaderService,
              private _matDialog: MatDialog,
              private _applicationRoleSrv: HttpApplicationRoleService,
              private _jobSrv: JobHttpService,
              private _cd: ChangeDetectorRef) {
    // init var
    this.isLoading = false;
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.idApplicationRole = '';
    this.applicationRoleObj = undefined;
    this.allApplicationRole = [];
    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();
    this.jobs = [];
    this.filteredJobs = [];

    // set display second line header
    //this._SecondHeaderSrv.setDisplaySecondLineHeader$(SECOND_LINE_HEADER_ORGANIZATION_MANAGEMENT);

    // get all application role
    this.getAllApplicationRole();

    // get all job
    this.getAllJobs();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.applicationRoleForm = this._fb.group({
      parentId: [''],
      roleName: ['', [Validators.required]],
      description: ['', [Validators.required]],
      sinergiaJobs: [[]],
    });

    this._route.paramMap.subscribe(params => {
      this.idApplicationRole = params.get('id');
      if (this.idApplicationRole) {
        this.isLoading = true;
        this._applicationRoleSrv.getApplicationRole(this.idApplicationRole)
          .subscribe({
            next: (response: IApplicationRole) => {
              this.applicationRoleObj = response;
              this.isLoading = false;

              this.setFormField();
            },
            error: (error: any) => {
              this.isLoading = false;
              this._router.navigate(['organization-chart/application-role-list']);
              // visualizzazione errore gestito nel service
            }
          });
      }
    });

    this.subscriptionCollection.autocompleteValueChanges =
      this.autocompleteControl.valueChanges.subscribe(value => {
        this.filterAutocomplete(value);
      });
  }

  ngOnDestroy() {
    this.subscriptionCollection.autocompleteValueChanges.unsubscribe()
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Delete Application Role
   */
  deleteApplicationRole() {
    if (!this.idApplicationRole) {
      return;
    }
    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data.message = 'dialog.confirm-dialog.delete-application-role-message'
    const deleteActionDialog = this._matDialog.open(WidgetConfirmDialogComponent, Z_CONFIRM_DIALOG_CONFIG);
    deleteActionDialog.afterClosed()
      .subscribe((response: boolean) => {
        if (response) {
          this.isLoading = true;
          this._applicationRoleSrv.deleteApplicationRole(this.idApplicationRole)
            .subscribe({
              next: (response: any) => {
                this.isLoading = false;
                this._router.navigate(['organization-chart/application-role-list']);
              },
              error: (error: any) => {
                this.isLoading = false;
                // visualizzazione errore gestito nel service
              }
            });
        }
      });
  }

  /**
   * Set form field
   * @private
   */
  private setFormField(): void {
    this.applicationRoleForm.get('parentId').setValue(this.applicationRoleObj.parentId);
    this.applicationRoleForm.get('roleName').setValue(this.applicationRoleObj.roleName);
    this.applicationRoleForm.get('description').setValue(this.applicationRoleObj.description);
    this.applicationRoleForm.get('sinergiaJobs').setValue(this.applicationRoleObj.sinergiaJobs);
  }

  /**
   * Save Application role
   */
  saveApplicationRole(): void {
    const applicationRoleObj: IApplicationRole = {
      parentId: (this.applicationRoleForm.get('parentId').value)?.id,
      roleName: this.applicationRoleForm.get('roleName').value,
      description: this.applicationRoleForm.get('description').value,
      sinergiaJobs: this.applicationRoleForm.get('sinergiaJobs').value,
      id: this.idApplicationRole
    }

    this.isLoading = true;
    if (this.idApplicationRole) {
      this._applicationRoleSrv.saveChangesApplicationRole(this.idApplicationRole, applicationRoleObj)
        .subscribe({
          next: (response: any) => {
            this.isLoading = false;
            this._router.navigate(['organization-chart/application-role/' + response.id]);
          },
          error: (error: any) => {
            this.isLoading = false;
            // visualizzazione errore gestito nel service
          }
        });
    } else {
      this._applicationRoleSrv.saveNewapplicationRole(applicationRoleObj)
        .subscribe({
          next: (response: any) => {
            this.isLoading = false;
            this._router.navigate(['organization-chart/application-role/' + response.id]);
          },
          error: (error: any) => {
            this.isLoading = false;
            // visualizzazione errore gestito nel service
          }
        });
    }
  }

  /**
   * Get all applicationRole
   * @private
   */
  private getAllApplicationRole(): void {
    this.isLoading = true;
    this._applicationRoleSrv.getAllApplicationRole()
      .subscribe({
        next: (response: IApplicationRole[]) => {
          this.allApplicationRole = response;
          this.isLoading = false;
        },
        error: (error: any) => {
          this.isLoading = false;
          // visualizzazione errore gestito nel service
        }
      });
  }

  /**
   * Compare for application role selection
   * @param {IEntity} record
   * @param {string} id
   */
  compareApplicationRole = (record: IApplicationRole, id: string): boolean => {
    return record.id === id;
  }

  /**
   * get selected job
   */
  get selectedJobs(): IJob[] {
    return this.applicationRoleForm.get('sinergiaJobs')?.value || [];
  }

  /**
   * Select new job
   * @param {IJob} selectedItem
   */
  onSelect(selectedItem: IJob): void {
    const selected = this.selectedJobs;

    if (!selected.some(item => item.id === selectedItem.id)) {
      this.applicationRoleForm.get('sinergiaJobs')?.setValue([...selected, selectedItem]);
      this.autocompleteControl.setValue('');
      this.filterAutocomplete('');
    }
  }

  /**
   * Remove job to list
   * @param {IJob} itemToRemove
   */
  removeSelected(itemToRemove: IJob): void {
    const updated = this.selectedJobs.filter(item => item.id !== itemToRemove.id);
    this.applicationRoleForm.get('sinergiaJobs')?.setValue(updated);
    this.filterAutocomplete(this.autocompleteControl.value);
  }

  /**
   * search to job list
   * @param {string} search
   */
  filterAutocomplete(search: string): void {
    const query = typeof search === 'string' ? (search).toLowerCase() : '';
    const selectedIds = this.selectedJobs.map(item => item.id);

    this.filteredJobs = this.jobs.filter(item =>
      !selectedIds.includes(item.id) &&
      item.jobName.toLowerCase().includes(query)
    );
  }

  /**
   * Get all Jobs
   */
  private getAllJobs(): void {
    this.isLoading = true;
    this._jobSrv.getAllJobs()
      .subscribe({
        next: (response: IJob[]) => {
          this.jobs = response;
          this.filteredJobs = [...this.jobs];

          this.filterAutocomplete(this.autocompleteControl.value);
          this.isLoading = false;
        },
        error: (error: any) => {
          this.isLoading = false;
          // visualizzazione errore gestito nel service
        }
      });
  }
}
