import {Component, OnDestroy, OnInit} from '@angular/core';
import {FormArray, FormBuilder, FormGroup, Validators} from '@angular/forms';
import {MatDialog} from '@angular/material/dialog';
import {ActivatedRoute, Router} from '@angular/router';

// services
import {HttpWorkflowService} from '../../services/http-workflow.service';
import {ManageEntityMenuService} from '../../services/manage-entity-menu.service';
import {HttpEntityService} from '../../services/http-entity.service';

// interfaces
import {
  IContainerDefinition,
  IDataBinding,
  IProperty,
  IEntity,
  INodeDefinition,
  IPolicy,
  IProcesDefinition,
  IWorkflow,
  IWorkflowRequest
} from '../../models/interfaces';
import {ISubscriptionCollection} from '../../../shared/models/general-interface';

// settings
import {Z_CONFIRM_DIALOG_CONFIG} from '../../../shared/models/settings';
import {SYSTEM_WORKFLOW} from '../../models/settings';
import {HttpRuleService} from '../../../client/services/http-rule.service';
import {IRule} from '../../../client/models/interface';
import {ACTION_RULE} from '../../../client/models/settings';

// components
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';

// ext libs
import {isEmpty, isEqual} from 'lodash';
import {Observable, switchMap, tap} from 'rxjs';

@Component({
  selector: 'app-widget-workflow-form',
  standalone: false,
  templateUrl: './widget-workflow-form.component.html'
})
export class WidgetWorkflowFormComponent implements OnInit, OnDestroy {
  // Workflow's FormGroup
  workflowForm!: FormGroup;
  // check if is loading
  isLoading: boolean;
  // container list
  containers: IContainerDefinition[];
  // processes definition list
  processesDefinition: IProcesDefinition[];
  // image to workflow
  base64?: string;
  // workflow obj
  workflowObj: IWorkflow;
  // id workflow
  idWorkflow: string;
  // id entity
  idEntity: string;
  // flg for systemEntity
  systemEntityFlg: boolean;
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  workflowNodes: INodeDefinition[];
  // policies list
  policiesList: IPolicy[];
  /** Regole assegnabili ai nodi Business rule task (stesso uso delle regole di azione). */
  ruleList: IRule[] = [];
  // proprietà dell'entità collegabili alle variabili di processo
  entityProperties: IProperty[] = [];

  /**
   * constructor workflow form
   * @param fb
   * @param _router
   * @param _route
   * @param _httpWorkflowService
   * @param _httpEntitySrv
   * @param _manageEntityMenuSrv
   * @param _matDialog
   */
  constructor(
    private fb: FormBuilder,
    private _router: Router,
    private _route: ActivatedRoute,
    private _httpWorkflowService: HttpWorkflowService,
    private _httpEntitySrv: HttpEntityService,
    private _manageEntityMenuSrv: ManageEntityMenuService,
    private _matDialog: MatDialog,
    private _httpRuleSrv: HttpRuleService
  ) {
    // init var
    this.isLoading = false;
    this.base64 = '';
    this.idWorkflow = '';
    this.idEntity = '';
    this.workflowObj = {} as IWorkflow
    this.containers = [];
    this.processesDefinition = [];
    this.workflowNodes = [];
    this.policiesList = [];
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.systemEntityFlg = false;

    // load containers
    this.loadContainers();
    this._httpRuleSrv.getAllRule(ACTION_RULE).subscribe({next: rules => this.ruleList = rules});
  }

  /** Il Business rule task è l'unico work item ammesso: il server lo fa eseguire con la regola assegnata. */
  isRuleNode(type: string | null | undefined): boolean {
    return type === 'WorkItemNode' || type === 'RuleSetNode';
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.initForm();

    if (!!this.subscriptionCollection.processValueChanges) this.subscriptionCollection.processValueChanges.unsubscribe()
    this.subscriptionCollection.processValueChanges =
      this.workflowForm.get('process')?.valueChanges.subscribe((def) => {
        if (!isEmpty(def)) {
          this.loadWorkflowDiagram(this.workflowForm.get('container').value, def.jbpmId);
          this.loadWorkflowNodes(this.workflowForm.get('container').value, def.jbpmId);
        }
      });

    if (!!this.subscriptionCollection.containersValueChanges) this.subscriptionCollection.containersValueChanges.unsubscribe()
    this.subscriptionCollection.containersValueChanges =
      this.workflowForm.get('container')?.valueChanges.subscribe((def) => {
        if (!!def) {
          this.onContainerSelected(def)
        }
      });

    this._route.paramMap.pipe(
      switchMap(params => {
        this.idWorkflow = params.get('id');
        this.idEntity = params.get('entityId');

        // set systemEntity flag
        this.systemEntityFlg = this._router.url.includes(SYSTEM_WORKFLOW);
        return this.getEntityById();
      })
    ).subscribe(params => {
      if (this.idWorkflow) {
        this.isLoading = true;

        this._httpWorkflowService.getWorkflow(this.idEntity, this.idWorkflow)
          .subscribe({
            next: (response: IWorkflow) => {
              this.workflowObj = response;
              this.setFormField();
              this.isLoading = false;
            },
            error: () => {
              this.isLoading = false;
              this._router.navigate(['entity-manage/entities']);
              // visualizzazione errore gestito nel service
            }
          });
      }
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
   * Initialize form
   * @private
   */
  private initForm(): void {
    this.workflowForm = this.fb.group({
      name: ['', Validators.required],
      label: ['', Validators.required],
      process: ['', Validators.required],
      container: ['', Validators.required],
      nodes: this.fb.array([]),
      dataBindings: this.fb.array([])
    });
  }

  /**
   * Set form field
   * @private
   */
  private setFormField(): void {
    this.workflowForm.get('name').setValue(this.workflowObj.name);
    this.workflowForm.get('label').setValue(this.workflowObj.label);
    this.workflowForm.get('container').setValue(this.workflowObj.process?.container);
    this.workflowForm.get('process').setValue(this.workflowObj.process);

    this.setFormValueNodes(this.workflowObj.process.nodes);
    this.setFormValueBindings(this.workflowObj.dataBindings);

    // disabled form if systemEntity
    if (this.systemEntityFlg) {
      Object.keys(this.workflowForm.controls).forEach(key => {
        this.workflowForm.get(key)?.disable();
      });
    } else {
      this.workflowForm.enabled;
    }
  }

  /**
   * Fetches all available containers from the backend jbpm.
   */
  private loadContainers(): void {
    this.isLoading = true;
    this._httpWorkflowService.getAllContainers().subscribe({
      next: (data) => {
        this.containers = data;
        this.isLoading = false;
      },
      error: (err) => {
        this.isLoading = false;
      }
    });
  }

  /**
   * Event handler triggered when a container is selected from the dropdown.
   * It fetches the associated process definitions.
   * @param containerId
   */
  onContainerSelected(containerId: string) {
    const payload: IWorkflowRequest = {
      containerId
    }
    this.isLoading = true;
    this._httpWorkflowService.getProcessesByContainerId(payload).subscribe({
      next: (response) => {
        response.map(elem => {
          elem['jbpmId'] = elem.processId;
          elem['id'] = null;
          return elem;
        })
        this.processesDefinition = response;
        this.isLoading = false
      },
      error: (err) => {
        this.isLoading = false;
      }
    });
  }

  /**
   * Retrieves the workflow diagram image (base64) for the selected process jbpm.
   * @param containerId - ID of the container
   * @param processId - ID of the process
   */
  private loadWorkflowDiagram(containerId: string, processId: string): void {
    this.isLoading = true;
    this._httpWorkflowService.getWorkflowDiagramByRequest(containerId, processId).subscribe({
      next: (imageBase64: string) => {
        this.base64 = imageBase64;
        this.isLoading = false;
      },
      error: (err) => {
        this.isLoading = false;
      }
    });
  }

  /**
   * Fetches the workflow nodes for a given container and process ID.
   * Updates both the internal `workflowNodes` list and generates a formatted list
   * of process definitions for UI selection.
   *
   * @param containerId - The ID of the selected container
   * @param processId - The ID of the selected process
   */
  private loadWorkflowNodes(containerId: string, processId: string): void {
    this.isLoading = true;
    this._httpWorkflowService.getWorkflowNodes(containerId, processId).subscribe({
      next: (nodes) => {
        nodes.map(elem => {
          elem['jbpmId'] = elem.nodeId;
          return elem;
        })
        this.workflowNodes = nodes;
        this.isLoading = false;
        const existingNodes = this.workflowObj?.process?.nodes;
        const savedProcess = this.workflowObj?.process;
        if (this.idWorkflow && savedProcess?.container === containerId &&
            savedProcess?.jbpmId === processId && existingNodes && existingNodes.length > 0) {
          this.setFormValueNodes(existingNodes);
        } else {
        // set form values nodes form control
        this.setFormValueNodes(null);
        }
      },
      error: () => {
        this.isLoading = false;
      }
    });
  }

  /**
   * Save workflow
   */
  saveWorkflow(): void {
    if (this.workflowForm.invalid) return;

    const workflowObj = {
      id: this.idWorkflow,
      name: this.workflowForm.get('name').value,
      label: this.workflowForm.get('label').value,
      entityId: this.idEntity,
      process: {
        container: this.workflowForm.get('container').value,
        jbpmId: this.workflowForm.get('process').value.jbpmId,
        id: this.workflowForm.get('process').value?.id,
        nodes: this.workflowForm.get('nodes').value.map((n: any) => ({
          ...n,
          ruleId: n.ruleId || null,
          ruleName: this.ruleList.find(r => r.id === n.ruleId)?.name ?? null
        }))
      },
      dataBindings: this.bindingsArray.getRawValue()
        .filter((b: IDataBinding) => !!b.propertyName || !!b.variableName)
    }

    if (!this.idWorkflow) {
      this._httpWorkflowService.saveNewWorkflow(workflowObj, this.idEntity)
        .subscribe({
          next: (response: IWorkflow) => {
            this.refreshEntityMenu();
            this.isLoading = false;
            this._router.navigate(['entity-manage/' + response.entityId + '/workflow/' + response.id]);
          },
          error: (error: any) => {
            this.isLoading = false;
            // visualizzazione errore gestito nel service
          }
        });
    } else {
      this._httpWorkflowService.updateWorkflow(this.idEntity, workflowObj)
        .subscribe({
          next: (response: any) => {
            // this.workflowObj = response;
            // this.setFormField();
            // this.isLoading = false;

            this.refreshEntityMenu();
            this.isLoading = false;
            this._router.navigate(['entity-manage/' + response.entityId + '/workflow/' + response.id]);
          },
          error: (error: any) => {
            this.isLoading = false;
            // visualizzazione errore gestito nel service
          }
        });
    }
  }

  /**
   * delete workflow by id
   */
  deleteWorkflow(): void {
    if (!this.idWorkflow) {
      return;
    }
    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data.message = 'dialog.confirm-dialog.delete-workflow-message'
    const deleteActionDialog = this._matDialog.open(WidgetConfirmDialogComponent, Z_CONFIRM_DIALOG_CONFIG);
    deleteActionDialog.afterClosed()
      .subscribe((response: boolean) => {
        if (response) {
          this.isLoading = true;
          this._httpWorkflowService.deleteWorkflow(this.idEntity, this.idWorkflow)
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
   * get form control array for nodes
   */
  get nodesArray(): FormArray<any> {
    return this.workflowForm.get('nodes') as FormArray;
  }

  /**
   * Set form value for nodes fields
   * @private
   */
  private setFormValueNodes(nodes: any | null): void {
    // Svuota il FormArray
    this.nodesArray.clear();

    if (!nodes) {
      // Popola il FormArray
      this.workflowNodes.forEach(n => {
        this.nodesArray.push(
          this.fb.group({
            name: [{value: n.name, disabled: this.systemEntityFlg}],
            type: [{value: n.type, disabled: this.systemEntityFlg}],
            jbpmId: [{value: n.nodeId, disabled: this.systemEntityFlg}],
            uniqueId: [{value: n.uniqueId, disabled: this.systemEntityFlg}],
            id: [{value: null, disabled: this.systemEntityFlg}],
            policyId: [{value: '', disabled: this.systemEntityFlg}],
            ruleId: [{value: '', disabled: this.systemEntityFlg}, this.isRuleNode(n.type) ? [Validators.required] : []],
            labelIT: [{value: '', disabled: this.systemEntityFlg}],
            labelEN: [{value: '', disabled: this.systemEntityFlg}],
          })
        );
      });
    } else {
      nodes.forEach(n => {
        const node = this.workflowNodes.find(elem => n.jbpmId === elem.nodeId);
        this.nodesArray.push(
          this.fb.group({
            // KIE definitions arrive asynchronously. Keep persisted associations
            // renderable while loading, and if a saved node has been retired.
            name: [{value: node?.name ?? n.name ?? '', disabled: this.systemEntityFlg}],
            type: [{value: node?.type ?? n.type ?? '', disabled: this.systemEntityFlg}],
            jbpmId: [{value: node?.nodeId ?? n.jbpmId, disabled: this.systemEntityFlg}],
            uniqueId: [{value: node?.uniqueId ?? n.uniqueId, disabled: this.systemEntityFlg}],
            id: [{value: n.id, disabled: this.systemEntityFlg}],
            policyId: [{value: n.policyId, disabled: this.systemEntityFlg}],
            ruleId: [{value: n.ruleId ?? '', disabled: this.systemEntityFlg}, this.isRuleNode(node?.type ?? n.type) ? [Validators.required] : []],
            labelIT: [{value: n.labelIT, disabled: this.systemEntityFlg}],
            labelEN: [{value: n.labelEN, disabled: this.systemEntityFlg}]
          })
        );
      });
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
   * Compare for process selection
   * @param {string} p1
   * @param {string} p2
   * @return boolean
   */
  compareProcess = (p1: any, p2: any): boolean => {
    if (p1 == null || p2 == null) return p1 === p2;
    return isEqual(p1.jbpmId, p2.jbpmId);
  }

  /** FormArray dei legami proprietà ↔ variabile di processo */
  get bindingsArray(): FormArray {
    return this.workflowForm.get('dataBindings') as FormArray;
  }

  private newBindingGroup(binding?: IDataBinding): FormGroup {
    return this.fb.group({
      propertyName: [binding?.propertyName || '', Validators.required],
      variableName: [binding?.variableName || '', [Validators.required, Validators.pattern(/^[A-Za-z][A-Za-z0-9_]*$/)]]
    });
  }

  private setFormValueBindings(bindings?: IDataBinding[]): void {
    this.bindingsArray.clear();
    (bindings || []).forEach(b => this.bindingsArray.push(this.newBindingGroup(b)));
    if (this.systemEntityFlg) {
      this.bindingsArray.disable();
    }
  }

  addBinding(): void {
    this.bindingsArray.push(this.newBindingGroup());
  }

  removeBinding(index: number): void {
    this.bindingsArray.removeAt(index);
  }

  /** get entity by id
   * @private
   */
  getEntityById(): Observable<IEntity> {
    return this._httpEntitySrv.getEntity(this.idEntity)
      .pipe(
        tap((entity: IEntity) => {
          this.policiesList = entity.policies;
          this.entityProperties = entity.properties || [];
        })
      );
  }
}
