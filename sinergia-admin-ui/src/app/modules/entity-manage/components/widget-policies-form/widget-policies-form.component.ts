import {Component, OnDestroy, OnInit} from '@angular/core';
import {FormArray, FormBuilder, FormControl, FormGroup, Validators} from '@angular/forms';
import {MatDialog} from '@angular/material/dialog';
import {ActivatedRoute, Router} from '@angular/router';
import {forkJoin} from 'rxjs';

// services
import {ManageEntityMenuService} from '../../services/manage-entity-menu.service';
import {HttpPolicyService} from '../../services/http-policy.service';
import {HttpEntityService} from '../../services/http-entity.service';
import {I18nService} from '../../../shared/services/i18n.service';

// interfaces
import {IRule} from '../../../client/models/interface';
import {IJob, IPolicy, IReference} from '../../models/interfaces';
import {ISubscriptionCollection} from '../../../shared/models/general-interface';

// settings
import {DEFAULT_LANGUAGE, ENTITY_MANAGE, Z_CONFIRM_DIALOG_CONFIG} from '../../../shared/models/settings';
import {PRINCIPAL_TYPE_CHIUNQUE, SYSTEM_POLICY} from '../../models/settings';

// components
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';

@Component({
  selector: 'app-widget-policy-form',
  templateUrl: './widget-policies-form.component.html',
  standalone: false,
  styleUrls: ['./widget-policies-form.component.scss']
})
export class WidgetPolicyFormComponent implements OnInit, OnDestroy {
  // Form group for the policy form
  policyForm!: FormGroup;
  //obj by weRest
  policyObj: IPolicy;
  // id policy
  idPolicy: string;
  // id entity
  entityId: string;
  // Loading state used to control template rendering
  isLoading = false;
  // flg for systemEntity
  systemEntityFlg: boolean;
  // current language
  language: string;
  // default language
  defaultLanguage = DEFAULT_LANGUAGE;
  // Rule list
  ruleList: IRule[];
  // job list
  jobList: IJob[];
  filteredJobs: IJob[][];
  // reference list
  referenceList: IReference[];
  filteredReferences: IReference[][];
  principalTypeChiunque = PRINCIPAL_TYPE_CHIUNQUE;
  // principal type list
  principalType: string[];
  // source type list
  sourceType: string[];
  // autocomplete fields
  jobAutocompleteControls: FormControl[] = [];
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  /**
   * Constructor Policy Form
   * @param {FormBuilder} _fb
   * @param {ActivatedRoute} _route
   * @param {Router} _router
   * @param {MatDialog} _matDialog
   * @param {ManageEntityMenuService} _manageEntityMenuSrv
   * @param {HttpPolicyService} _httpPolicySrv
   * @param {HttpEntityService} _httpEntitySrv
   * @param {I18nService} _I18nSrv
   */
  constructor(private _fb: FormBuilder,
              private _route: ActivatedRoute,
              private _router: Router,
              private _matDialog: MatDialog,
              private _manageEntityMenuSrv: ManageEntityMenuService,
              private _httpPolicySrv: HttpPolicyService,
              private _httpEntitySrv: HttpEntityService,
              private _I18nSrv: I18nService) {
    // init var
    this.isLoading = false;
    this.idPolicy = '';
    this.entityId = '';
    this.systemEntityFlg = false;
    this.ruleList = [];
    this.jobList = [];
    this.filteredJobs = [];
    this.referenceList = [];
    this.filteredReferences = [];
    this.principalType = [];
    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();
    this.subscriptionCollection = {} as ISubscriptionCollection;

    // get principal type
    this.getPrincipalType();

    // get source type
    this.getSourceType();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.policyForm = this._fb.group({
      name: ['', Validators.required],
      label: [''],
      aces: this._fb.array([])
    });

    this._route.paramMap.subscribe(params => {
      this.entityId = params.get('entityId')!;
      this.idPolicy = params.get('id')!;
      this.systemEntityFlg = this._router.url.includes(SYSTEM_POLICY);

      this.isLoading = true;

      forkJoin({
        entity: this._httpEntitySrv.getEntity(this.entityId)
      }).subscribe({
        next: ({entity}) => {
          this.jobList = entity.jobs.map(elem => {
            elem.entityId = this.entityId;
            return elem;
          });

          if (this.idPolicy) {
            this.getPolicyById();
          } else {
            this.policyForm.reset();
            this.policyForm.patchValue({entity: this.entityId});
          }
          this.isLoading = false;
        },
        error: () => {
          this.isLoading = false;
        }
      });
    });
  }

  ngOnDestroy(): void {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }

  // Lifecycle hooks - Angular  (end)

  /**
   * Get policy by id
   */
  getPolicyById(): void {
    this.isLoading = true;
    this._httpPolicySrv.getPolicyById(this.entityId, this.idPolicy)
      .subscribe({
        next: (response: IPolicy) => {
          this.policyObj = response;
          this.setFormField();
          this.isLoading = false;
        },
        error: (error: any) => {
          this.isLoading = false;
          // visualizzazione errore gestito nel service
        }
      });
  }

  /**
   * Set form field
   * @private
   */
  private setFormField(): void {
    this.policyForm.get('name').setValue(this.policyObj.name);
    this.policyForm.get('label').setValue(this.policyObj.label);

    // set il FormArray entityReferenceList
    const arr = this.entityAceList;
    arr.clear();

    if (this.policyObj.aces && this.policyObj.aces.length) {
      this.policyObj.aces.forEach((ref, index) => {
        const aceGroup = this.createAceGroup(index);
        aceGroup.get('id').setValue(ref.id);
        aceGroup.get('principalType').setValue(ref.principalType);
        aceGroup.get('principalSourceType').setValue(ref.principalSourceType);
        aceGroup.get('jobs').setValue(ref.jobs);

        // disable the group if systemEntityFlg is true
        if (this.systemEntityFlg) {
          aceGroup.disable();
        }
        arr.push(aceGroup);
        this.filteredJobs[index] = [...this.jobList];
        const ctrl = new FormControl('');
        this.jobAutocompleteControls[index] = ctrl;
        ctrl.valueChanges.subscribe(value => {
          this.filterJobs(value ?? '', index);
        });
        this.filterJobs('', index);
        this._httpPolicySrv
          .getReferencesBySourceType(this.entityId, ref.principalType, ref.principalSourceType)
          .subscribe({
            next: (refs: IReference[]) => {
              this.filteredReferences[index] = [...refs];
              this.referenceList = refs;

              // cerca il reference corrispondente all’id già salvato
              const found = refs.find(r => r.id === ref.principalValueId);
              if (found) {
                aceGroup.get('principalValueId')?.setValue(found);
              }
            },
            error: () => {
              this.filteredReferences[index] = [];
            }
          });
      });
    }

    // disabled form if systemEntity
    if (this.systemEntityFlg) {
      Object.keys(this.policyForm.controls).forEach(key => {
        this.policyForm.get(key)?.disable();
      });
    } else {
      this.policyForm.enabled;
      // disabled field content
      this.policyForm.get('name')?.disable();
    }
  }

  /**
   * Save policy
   */
  savePolicy(): void {
    if (this.systemEntityFlg || this.policyForm.invalid) return;
    const policyObj: IPolicy = {
      id: this.idPolicy,
      entityId: this.entityId,
      name: this.policyForm.get('name').value,
      label: this.policyForm.get('label').value,
      aces: this.entityAceList.value.map(elem => {
        elem.principalValueName = elem.principalValueId.name;
        elem.principalValueId = elem.principalValueId.id;
        return elem
      })
    }

    this.isLoading = true;
    const request$ = this.idPolicy
      ? this._httpPolicySrv.updatePolicy(this.entityId!, policyObj)
      : this._httpPolicySrv.saveNewPolicy(this.entityId!, policyObj);

    request$.subscribe({
      next: (response: IPolicy) => {
        this.isLoading = false;

        this.entityId = response.entityId;
        this.idPolicy = response.id;
        this.refreshEntityMenu();
        this._router.navigate([
          ENTITY_MANAGE + `/${this.entityId}/policy/${this.idPolicy}`
        ]);
      },
      error: (error) => {
        this.isLoading = false;
      }
    });
  }

  /**
   * Delete policy
   */
  deletePolicy(): void {
    if (!this.idPolicy || !!this.systemEntityFlg) return;

    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data.message = "dialog.confirm-dialog.delete-policy-message";
    const deleteActionDialog = this._matDialog.open(WidgetConfirmDialogComponent, Z_CONFIRM_DIALOG_CONFIG);
    deleteActionDialog.afterClosed()
      .subscribe((response: boolean) => {
        if (response) {
          this.isLoading = true;
          this._httpPolicySrv.deletePolicy(this.entityId, this.idPolicy)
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
   * Propagate event for refresh menu
   */
  refreshEntityMenu(): void {
    // propagate event for load children property's tree
    const loadChilEntityMenu = {
      action: 'refresh'
    };
    this._manageEntityMenuSrv.setEntityMenu$(loadChilEntityMenu);
  }

  /** ACE MANAGE **/

  /**
   * Get ACE list
   */
  get entityAceList(): FormArray {
    return this.policyForm.get('aces') as FormArray;
  }

  /**
   * Add a new ACE to the list
   */
  addAce(): void {
    if (this.systemEntityFlg) return;
    const index = this.entityAceList.length;
    const aceGroup = this.createAceGroup(index);
    this.entityAceList.push(aceGroup);

    // inizializzo filtro jobs per questo ACE
    this.filteredJobs[index] = [...this.jobList];

    // creo control per autocomplete jobs
    const ctrl = new FormControl('');
    this.jobAutocompleteControls[index] = ctrl;

    ctrl.valueChanges.subscribe(value => {
      this.filterJobs(value, index);
    });
  }

  /**
   * Create reference block
   * @param {number} index - ACE index
   * @returns FormGroup
   * @private
   */
  private createAceGroup(index: number): FormGroup {
    const group = this._fb.group({
      id: [null],
      principalType: ['', Validators.required],
      principalSourceType: [null],
      principalValueId: [''],
      principalValueName: [''],
      jobs: [[]]
    });

    // init array filteredReferences per indice ACE
    this.filteredReferences[index] = [...this.referenceList];

    if (!!this.subscriptionCollection.principalTypeChanges) this.subscriptionCollection.principalTypeChanges.unsubscribe();
    // subscribe principalType
    this.subscriptionCollection.principalTypeChanges =
      group.get('principalType')?.valueChanges.subscribe(principalType => {
        const aceGroup = group;

        // reset field principalSourceType & principalValueId & principalValueName
        aceGroup.get('principalSourceType')?.reset(null);
        aceGroup.get('principalValueId')?.reset('');
        aceGroup.get('principalValueName')?.reset('');

        if (!!principalType && principalType === this.principalTypeChiunque) {
          // reset validator field principalSourceType & principalValueId
          aceGroup.get('principalSourceType')?.clearValidators();
          aceGroup.get('principalValueId')?.clearValidators();

          this.getReferencesForAce(group,index);
        } else {
          // set validator field principalSourceType & principalValueId
          aceGroup.get('principalSourceType')?.setValidators(Validators.required);
          aceGroup.get('principalValueId')?.setValidators(Validators.required);

          this.filteredReferences[index] = [];
        }
        this.policyForm.updateValueAndValidity();
      });

    if (!!this.subscriptionCollection.principalSourceTypeChange) this.subscriptionCollection.principalSourceTypeChange.unsubscribe();
    // subscribe principalSourceType
    this.subscriptionCollection.principalSourceTypeChange =
      group.get('principalSourceType')?.valueChanges.subscribe(sourceType => {
        if (sourceType) {
          // reset field principalValueId & principalValueName
          const aceGroup = group;
          aceGroup.get('principalValueId')?.reset('');
          aceGroup.get('principalValueName')?.reset('');
          this.getReferencesForAce(group,index);
        } else {
          this.filteredReferences[index] = [];
        }
      });
    return group;
  }

  /**
   * Retrieve references for an ACE
   * @param {FormGroup} group
   * @param {number} index
   */
  private getReferencesForAce(group: FormGroup, index: number): void {
    this.isLoading = true;

    const aceGroup = group;
    const principalType = aceGroup.get('principalType')?.value || '';
    const sourceType = aceGroup.get('principalSourceType')?.value || null;

    this._httpPolicySrv.getReferencesBySourceType(this.entityId, principalType, sourceType).subscribe({
      next: (refs: IReference[]) => {
        // inizializzo lista filtrata con refs (non referenceList globale)
        this.filteredReferences[index] = [...refs];
        this.referenceList = refs; // salvo per i filtri successivi
        this.isLoading = false;
      },
      error: () => {
        this.filteredReferences[index] = [];
        this.isLoading = false;
      }
    });
  }

  /**
   * Remove ACE at given index
   * @params {number} index
   */
  removeAce(index: number): void {
    if (this.systemEntityFlg) return;

    this.entityAceList.removeAt(index);
    this.filteredJobs.splice(index, 1);
    this.jobAutocompleteControls.splice(index, 1);
  }

  /**
   * Filter references by search input
   * @param {Event} event
   * @param {number} index
   */
  filterReferences(event: Event, index: number): void {
    const value = (event.target as HTMLInputElement).value?.toLowerCase() ?? '';

    if (!value) {
      // reset lista filtrata al completo
      this.filteredReferences[index] = [...this.referenceList];
      return;
    }

    const filterValue = value.toLowerCase();
    this.filteredReferences[index] = this.referenceList.filter(ref => {
      const name = ref.name?.toLowerCase() ?? '';
      const labelIt = ref.labelIT?.toLowerCase() ?? '';
      const labelEn = ref.labelEN?.toLowerCase() ?? '';

      if (this.language === this.defaultLanguage) {
        return name.includes(filterValue) || labelIt.includes(filterValue);
      } else {
        return name.includes(filterValue) || labelEn.includes(filterValue);
      }
    });
  }

  /**
   * Display reference label in autocomplete input
   * @param {IReference} ref
   * @returns {string}
   */
  displayReference(ref: IReference): string {
    if (!ref) return '';
    return ref.name + ' ' + (this.language === this.defaultLanguage ? ref.labelIT || '' : ref.labelEN || '');
  }

  /**
   * Retrieve principal types
   */
  getPrincipalType(): void {
    this.isLoading = true;
    this._httpPolicySrv.getPrincipalType()
      .subscribe({
        next: (response: string[]) => {
          this.principalType = response;
          this.isLoading = false;
        },
        error: (error: any) => {
          this.isLoading = false;
        }
      });
  }

  /**
   * Retrieve principal types
   */
  getSourceType(): void {
    this.isLoading = true;
    this._httpPolicySrv.getSourceType()
      .subscribe({
        next: (response: string[]) => {
          this.sourceType = response;
          this.isLoading = false;
        },
        error: (error: any) => {
          this.isLoading = false;
        }
      });
  }

  /**
   * Reset reference filter for given ACE
   * @param {number} index
   */
  resetFilter(index: number): void {
    this.filteredReferences[index] = [...this.referenceList];
  }

  /** JOBS MANAGE **/
  /**
   * Add selected job to an ACE
   * @param {IJob} job
   * @param {number} index - ACE index
   */
  onSelectJob(job: IJob, index: number): void {
    const aceGroup = this.entityAceList.at(index) as FormGroup;
    const selectedJobs: IJob[] = aceGroup.get('jobs')?.value || [];

    // Evita duplicati
    if (!selectedJobs.some(j => j.id === job.id)) {
      aceGroup.get('jobs')?.setValue([...selectedJobs, job]);
    }

    // Reset autocomplete
    this.jobAutocompleteControls[index].setValue('');
    this.filterJobs('', index);
  }

  /**
   * Remove a job from selected ACE jobs
   * @param {IJob} job
   * @param {number} index - ACE index
   */
  removeSelectedJob(job: IJob, index: number): void {
    const aceGroup = this.entityAceList.at(index) as FormGroup;
    const selectedJobs: IJob[] = aceGroup.get('jobs')?.value || [];

    // update jobs array
    aceGroup.get('jobs')?.setValue(selectedJobs.filter(j => j.id !== job.id));

    // refresh filtered jobs so the removed one becomes selectable again
    this.filterJobs(this.jobAutocompleteControls[index].value || '', index);
  }

  /**
   * Filter jobs for autocomplete by query
   * @param {string} query
   * @param {number} index - ACE index
   */
  filterJobs(query: string, index: number): void {
    const q = (query || '').toLowerCase();
    const aceGroup = this.entityAceList.at(index) as FormGroup;
    const selectedIds = (aceGroup.get('jobs')?.value || []).map((j: IJob) => j.id);

    this.filteredJobs[index] = this.jobList.filter(
      job => !selectedIds.includes(job.id) && job.jobName.toLowerCase().includes(q)
    );
  }
}
