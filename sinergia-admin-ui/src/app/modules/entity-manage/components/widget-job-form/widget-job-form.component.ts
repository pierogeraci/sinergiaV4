import {Component, OnInit} from '@angular/core';
import {FormBuilder, FormControl, FormGroup, Validators} from '@angular/forms';
import {ActivatedRoute} from '@angular/router';
import {Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';
import {EMPTY, Observable, switchMap, tap} from 'rxjs';

// services
import {JobHttpService} from '../../services/http-job.service';
import {I18nService} from '../../../shared/services/i18n.service';
import {SecondHeaderService} from '../../../shared/components/widget-second-header/services/second-header.service';
import {ManageEntityMenuService} from '../../services/manage-entity-menu.service';
import {HttpEntityService} from '../../services/http-entity.service';

// interface
import {IAction, IEntity, IJob, IPermission} from '../../models/interfaces';

// settings
import {DEFAULT_LANGUAGE, Z_CONFIRM_DIALOG_CONFIG} from '../../../shared/models/settings';
import {SYSTEM_JOB} from '../../models/settings';

// components
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';

@Component({
  selector: 'app-widget-job-form',
  templateUrl: './widget-job-form.component.html',
  standalone: false,
  styleUrls: ['./widget-job-form.component.scss']
})
export class WidgetJobFormComponent implements OnInit {
  // current language
  language: string;
  defaultLanguage = DEFAULT_LANGUAGE;
  jobForm!: FormGroup;
  isLoading: boolean;

  //obj by weRest
  jobObj: IJob;
  // id job
  idJob: string;
  // id entity
  idEntity: string;
  // autocomplete fields
  autocompletePermissions = new FormControl('');
  autocompleteActions = new FormControl('');
  // List of available permissions
  allPermissions: IPermission[];
  filteredPermissions: IPermission[];
  // List of available permissions
  allActions: IAction[];
  filteredActions: IAction[];
  // flg for systemEntity
  systemEntityFlg: boolean;

  /**
   * Constructor job form
   * @param fb
   * @param _jobSrv
   * @param _route
   * @param _router
   * @param _I18nSrv
   * @param _SecondHeaderSrv
   * @param _manageEntityMenuSrv
   * @param _matDialog
   */

  /**
   * Constructor od job form
   * @param fb
   * @param _jobSrv
   * @param _route
   * @param _router
   * @param _I18nSrv
   * @param _httpEntitySrv
   * @param _manageEntityMenuSrv
   * @param _matDialog
   */
  constructor(
    private fb: FormBuilder,
    private _jobSrv: JobHttpService,
    private _route: ActivatedRoute,
    private _router: Router,
    private _I18nSrv: I18nService,
    private _httpEntitySrv: HttpEntityService,
    private _manageEntityMenuSrv: ManageEntityMenuService,
    private _matDialog: MatDialog
  ) {
    // init var
    this.isLoading = false;
    this.idJob = '';
    this.jobObj = undefined;
    this.allPermissions = [];
    this.filteredPermissions = [];
    this.allActions = [];
    this.filteredActions = [];
    this.systemEntityFlg = false;
    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.jobForm = this.fb.group({
      id: [''],
      jobName: ['', Validators.required],
      label: [''],
      actions: [[]],
      permissions: [[]],
    });

    this._route.paramMap
      .pipe(
        switchMap(params => {
          this.idJob = params.get('id');
          this.idEntity = params.get('entityId');

          // set systemEntity flag
          this.systemEntityFlg = this._router.url.includes(SYSTEM_JOB);

          return this.getEntityById();
        }),
        switchMap(() => {
          if (this.idJob) {
            this.isLoading = true;
            return this._jobSrv.getJob(this.idEntity, this.idJob);
          }
          return EMPTY;
        })
      )
      .subscribe({
        next: (response: IJob) => {
          if (response) {
            this.jobObj = response;
            this.setFormField();
          }
          this.isLoading = false;
        },
        error: () => {
          this.isLoading = false;
          this._router.navigate(['entity-manage/entities']);
        }
      })
  }

  // Lifecycle hooks - Angular  (end)

  /**
   * Save Job
   */
  saveJob(): void {
    if (this.jobForm.valid) {
      const jobObj: IJob = {
        id: this.idJob,
        jobName: this.jobForm.get('jobName').value,
        label: this.jobForm.get('label').value,
        permissions: this.jobForm.get('permissions').value,
        actions: this.jobForm.get('actions').value
      };

      this.isLoading = true;
      if (this.idJob) {
        this._jobSrv.updateJob(this.idEntity, this.idJob, jobObj).subscribe({
          next: (response: IJob) => {
            this.refreshEntityMenu();
            this.idEntity = response.entityId;
            this.isLoading = false;
            this._router.navigate(['entity-manage/' + this.idEntity + '/job/' + response.id]);
          },
          error: err => {
            this.isLoading = false;
          }
        });
      } else {
        this._jobSrv.saveNewJob(this.idEntity, jobObj).subscribe({
          next: (response: IJob) => {
            this.refreshEntityMenu();
            this.idEntity = response.entityId;
            this.isLoading = false;
            this._router.navigate(['entity-manage/' + this.idEntity + '/job/' + response.id]);
          },
          error: err => {
            this.isLoading = false;
          }
        });
      }
    } else {
      console.warn('The form was not send');
    }
  }

  /**
   * Delete job
   */
  deleteJob(): void {
    if (!this.idJob) return;

    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data.message = "dialog.confirm-dialog.delete-job-message";
    const deleteActionDialog = this._matDialog.open(WidgetConfirmDialogComponent, Z_CONFIRM_DIALOG_CONFIG);
    deleteActionDialog.afterClosed()
      .subscribe((response: boolean) => {
        if (response) {
          this.isLoading = true;
          this._jobSrv.deleteJob(this.idEntity, this.idJob)
            .subscribe({
              next: (response: any) => {
                this.refreshEntityMenu();
                this.isLoading = false;
                this._router.navigate(['entity-manage/entities']);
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
  private setFormField() {
    this.jobForm.get('jobName').setValue(this.jobObj.jobName);
    this.jobForm.get('label').setValue(this.jobObj.label);
    this.jobForm.get('permissions').setValue(this.jobObj.permissions);
    this.jobForm.get('actions').setValue(this.jobObj.actions);

    // disabled form if systemEntity
    if (this.systemEntityFlg) {
      Object.keys(this.jobForm.controls).forEach(key => {
        this.jobForm.get(key)?.disable();
      });
      this.autocompletePermissions.disable();
      this.autocompleteActions.disable();
    } else {
      this.jobForm.enabled;
      this.autocompletePermissions.enabled;
      this.autocompleteActions.enabled;
    }
  }

  /**
   * Propagate event for refresh menu
   */
  refreshEntityMenu(): void {
    // propagate event for load children property's tree
    const loadChilEntityMenu = {
      action: 'refresh'
    };
    this._manageEntityMenuSrv.setEntityMenu$(loadChilEntityMenu);
  }

  /**
   * get selected elements
   *  @param {string} fcn
   * @returns {IPermission[] | IAction[]}
   */
  getSelectedComponents(fcn: string): any[] {
    return this.jobForm.get(fcn)?.value || [];
  }

  /**
   * Select new component
   * @param {IPermission|IAction} selectedItem
   * @param {string} fcn
   */
  onSelect(selectedItem: IPermission | IAction, fcn: string): void {
    const selected = this.getSelectedComponents(fcn);

    if (!selected.some(item => item.id === selectedItem.id)) {
      this.jobForm.get(fcn)?.setValue([...selected, selectedItem]);
      switch (fcn) {
        case 'permissions':
          this.autocompletePermissions.setValue('');
          break;
        case 'actions':
          this.autocompleteActions.setValue('');
          break;
      }
      this.filterAutocomplete('', fcn);
    }
  }

  /**
   * search to components list
   * @param {string} search
   * @param {string} fcn
   */
  filterAutocomplete(search: string, fcn: string): void {
    const query = typeof search === 'string' ? (search).toLowerCase() : '';
    const selectedIds = this.getSelectedComponents(fcn).map(item => item.id);
    console.log('selected', selectedIds, ' fcn ', fcn)
    switch (fcn) {
      case 'permissions':
        this.filteredPermissions = this.allPermissions.filter(item =>
            !selectedIds.includes(item.id) && (
              item.name?.toLowerCase().includes(query) ||
              (item.label?.toLowerCase().includes(query) ?? false)
            )
        );
        break;

      case 'actions':
        this.filteredActions = this.allActions.filter(item =>
            !selectedIds.includes(item.id) && (
              item.name?.toLowerCase().includes(query) ||
              (this.language === this.defaultLanguage ? item.labelIT?.toLowerCase().includes(query) ?? false : item.labelEN?.toLowerCase().includes(query) ?? false)
            )
        );
        break;
    }
  }

  /**
   * Remove element to list
   * @param {IPermission | IAction} item
   * @param {string} fcn
   */
  removeSelected(item: IPermission | IAction, fcn: string) {
    if(!!this.systemEntityFlg) return;
    const updated = this.getSelectedComponents(fcn).filter(item => item.id !== item.id);
    this.jobForm.get(fcn)?.setValue(updated);

    switch (fcn) {
      case 'permissions':
        this.filterAutocomplete(this.autocompletePermissions.value, fcn);
        break;
      case 'actions':
        this.filterAutocomplete(this.autocompleteActions.value, fcn);
        break;
    }
  }

  /** get entity by id
   * @private
   */
  getEntityById(): Observable<IEntity> {
    return this._httpEntitySrv.getEntity(this.idEntity)
      .pipe(
        tap(entity => {
          this.allActions = entity.actions;
          this.filteredActions = [...this.allActions];
          this.filterAutocomplete(this.autocompleteActions.value, 'actions');
          this.allPermissions = entity.permissions;
          this.filteredPermissions = [...this.allPermissions];
          this.filterAutocomplete(this.autocompletePermissions.value, 'permissions');
        })
      );
  }
}
