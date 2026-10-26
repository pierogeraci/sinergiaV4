// Angular core
import {Component, OnDestroy, OnInit} from '@angular/core';
import {FormBuilder, FormControl, FormGroup, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';

// Services
import {HttpRuleService} from '../../../client/services/http-rule.service';
import {HttpActionService} from '../../services/http-action-service';
import {ManageEntityMenuService} from '../../services/manage-entity-menu.service';
import {HttpEntityService} from '../../services/http-entity.service';

// Models
import {IRule} from '../../../client/models/interface';
import {IAction, IComponents} from '../../models/interfaces';
import {ISubscriptionCollection} from '../../../shared/models/general-interface';

// settings
import {ACTION_RULE} from '../../../client/models/settings';
import {ENTITY_LIST_PATH, ENTITY_MANAGE, Z_CONFIRM_DIALOG_CONFIG} from '../../../shared/models/settings';
import {ACTION_CUSTOM, ACTION_DELETE, ACTION_SAVE, SYSTEM_ACTION, ZW_INFO_ICON_DIALOG_CONFIG} from '../../models/settings';

// Components
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';
import {WidgetIconInfoComponent} from '../widget-entity-form/components/widget-icon-info/widget-icon-info.component';

@Component({
  selector: 'app-widget-actions-form',
  standalone: false,
  templateUrl: './widget-actions-form.component.html',
  styleUrl: './widget-actions-form.component.scss'
})
export class WidgetActionsFormComponent implements OnInit, OnDestroy {
  // Reactive form instance
  actionForm!: FormGroup;
  // Flag to control loading state
  isLoading = false;
  // Rule list
  ruleList: IRule[];
  actionRule = ACTION_RULE;
  //Entity id father
  entityId: string;
  //Action id
  idAction: string;
  // action object from wsrest
  actionObj: IAction;
  // flg for systemEntity
  systemEntityFlg: boolean;

  //action type const
  actionSave = ACTION_SAVE;
  actionDelete = ACTION_DELETE;
  actionCustom = ACTION_CUSTOM;

  // Configuration options for the Monaco code editor
  editorOptions = {
    language: 'javascript',
    automaticLayout: true,
    readOnly: false
  };

  // components fields
  autocompleteControl = new FormControl('');
  // List of available components to associate with the action
  allComponents: IComponents[];
  filteredComponents: IComponents[];

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  /**
   * Constructor initializes services and loads rule list immediately.
   * @param fb FormBuilder service for reactive form creation
   * @param route ActivatedRoute to access route parameters
   * @param _httpRuleSrv Service to retrieve business rules
   * @param _httpActionSrv Service to manage action CRUD operations
   * @param _httpEntitySrv Service to manage entity operations
   * @param _router Angular Router for navigation
   * @param _matDialog Angular Material Dialog for modal dialogs
   * @param _manageEntityMenuSrv
   */
  constructor(private fb: FormBuilder,
              private route: ActivatedRoute,
              private _httpRuleSrv: HttpRuleService,
              private _httpActionSrv: HttpActionService,
              private _httpEntitySrv: HttpEntityService,
              private _router: Router,
              private _matDialog: MatDialog,
              private _manageEntityMenuSrv: ManageEntityMenuService
  ) {
    // init var
    this.isLoading = false;
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.ruleList = [];
    this.allComponents = [];
    this.filteredComponents = [];
    this.idAction = '';
    this.entityId = '';
    this.actionObj = {} as IAction;
    this.systemEntityFlg = false;

    // get all rule
    this.getRule();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.actionForm = this.fb.group({
      name: ['', Validators.required],
      labelIT: ['', Validators.required],
      labelEN: ['', Validators.required],
      ruleId: [''],
      components: [[]],
      preExecutionScript: [''],
      postExecutionScript: [''],
      hidingCondition: [''],
      disabledCondition: [''],
      confirmationMessage: [''],
      workflowOutcome: [''],
      cssClass: [''],
      type: ['', Validators.required],
      icon: [''],
      iconColor: [''],
      entityId: ['']
    });

    // When the action type changes, make ruleId required only for custom actions
    this.subscriptionCollection.typeValueChanges =
      this.actionForm.get('type')!.valueChanges.subscribe(type => {
        this.updateRuleIdValidator(type);
      });

    // Listen for route changes to refresh form data when parameters change (edit vs create)
    this.route.paramMap.subscribe(params => {

      // set systemEntity flag
      this.systemEntityFlg = this._router.url.includes(SYSTEM_ACTION);

        // Get entityId and action id from URL
      this.entityId = params.get('entityId');
      this.idAction = params.get('id');
      // get all component
      this.getComponents();
      if (this.idAction) {
        // If an action ID exists, load its data from backend and populate the form
        this.getActionById();
      } else {
        this.actionForm.reset();
        this.actionForm.patchValue({
          entityId: this.entityId
        });
      }
    });

    this.subscriptionCollection.autocompleteValueChanges =
      this.autocompleteControl.valueChanges.subscribe(value => {
        this.filterAutocomplete(value);
      });
  }

  ngOnDestroy() {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Handles form submission for creating or updating an action.
   * After save, navigates to the correct URL and forces a full page reload
   * to avoid issues caused by Angular route reuse and backend entity versioning.
   */
  saveAction(): void {
    if (this.actionForm.valid) {
      const formValue = this.actionForm.value;
      formValue.type = (formValue.type || '');
      const id = this.idAction;
      const entityIdToSend = this.entityId;

      this.isLoading = true;

      const request$ = id
        ? this._httpActionSrv.updateAction(entityIdToSend!, {...formValue, id})
        : this._httpActionSrv.createAction(entityIdToSend!, formValue);

      request$.subscribe({
        next: (responseAction) => {
          this.isLoading = false;

          this.entityId = responseAction.entityId;
          const newActionId = responseAction.id;
          this.refreshEntityMenu();
          this._router.navigate([
            ENTITY_MANAGE + `/${this.entityId}/action/${newActionId}`
          ]);
        },
        error: (error) => {
          this.isLoading = false;
        }
      });
    }
  }

  /**
   * Deletes the current action after confirmation.
   * Uses Angular Material dialog for confirmation.
   */
  deleteAction(): void {
    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data.message = 'dialog.confirm-dialog.delete-action-message';

    const deleteActionDialog = this._matDialog.open(WidgetConfirmDialogComponent, config);

    deleteActionDialog.afterClosed()
      .subscribe((response: boolean) => {
        if (response) {
          if (this.entityId && this.idAction) {
            this.isLoading = true;
            this._httpActionSrv.deleteAction(this.entityId, this.idAction).subscribe({
              next: () => {
                this.refreshEntityMenu();
                this._router.navigate([
                  ENTITY_MANAGE + '/' + ENTITY_LIST_PATH
                ]);
                this.isLoading = false;
              },
              error: (error) => {
                this.isLoading = false;
              }
            });
          }
        }
      });
  }

  /**
   * Opens an informational tooltip using a modal dialog.
   * Used to explain UI elements to the user.
   */
  openInfoIcon(event: MouseEvent): void {
    event.stopPropagation();
    event.preventDefault();
    const config = ZW_INFO_ICON_DIALOG_CONFIG;
    config.position = {
      top: event.clientY + 'px',
      left: event.clientX + 'px',
    }
    const IconInfo = this._matDialog.open(WidgetIconInfoComponent, ZW_INFO_ICON_DIALOG_CONFIG);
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
   * Updates the ruleId validator based on the selected action type.
   * The rule is only mandatory for custom actions: they have no built-in behaviour, so without
   * a rule they would do nothing at runtime. Save and Delete run their built-in behaviour when
   * no rule is selected, and the selected rule instead of it when one is.
   * @param type the currently selected action type string
   */
  private updateRuleIdValidator(type: string): void {
    const ruleIdControl = this.actionForm.get('ruleId');
    if (!ruleIdControl) return;
    if (type === this.actionCustom) {
      ruleIdControl.setValidators([Validators.required]);
    } else {
      ruleIdControl.clearValidators();
    }
    ruleIdControl.updateValueAndValidity();
  }

  /**
   * Loads an existing action entity from backend and populates the form.
   * Uses the entityId and id captured from the route parameters.
   */
  private getActionById(): void {
    // Check if action ID exists
    if (this.idAction) {
      this.isLoading = true;

      this._httpActionSrv.getActionById(this.entityId, this.idAction).subscribe({
        next: (actionData: IAction) => {
          // Update local entityId with real one returned from backend
          this.entityId = actionData.entityId;
          this.actionObj = actionData

          // Populate form fields with fetched data
          this.actionForm.patchValue({
            name: this.actionObj.name || '',
            labelIT: this.actionObj.labelIT || '',
            labelEN: this.actionObj.labelEN || '',
            ruleId: this.actionObj.ruleId || '',
            components: this.actionObj.components || [],
            preExecutionScript: this.actionObj.preExecutionScript || '',
            postExecutionScript: this.actionObj.postExecutionScript || '',
            hidingCondition: this.actionObj.hidingCondition || '',
            disabledCondition: this.actionObj.disabledCondition || '',
            confirmationMessage: this.actionObj.confirmationMessage || '',
            workflowOutcome: this.actionObj.workflowOutcome || '',
            cssClass: this.actionObj.cssClass || '',
            type: this.actionObj.type || '',
            icon: this.actionObj.icon || '',
            iconColor: this.actionObj.iconColor || '',
            entityId: this.entityId  // Set entityId as returned by backend
          });

          // Re-apply the ruleId validator based on the loaded type
          // (valueChanges does not fire for patchValue, so we call it explicitly)
          this.updateRuleIdValidator(this.actionObj.type || '');

          // disabled form if systemEntity
          if (this.systemEntityFlg) {
            this.autocompleteControl.disable();
            Object.keys(this.actionForm.controls).forEach(key => {
              this.actionForm.get(key)?.disable();
            });
            this.editorOptions = {
              ...this.editorOptions,
              readOnly: true
            };
          } else {
            this.actionForm.enabled;
            this.autocompleteControl.enabled;
            this.editorOptions = {
              ...this.editorOptions,
              readOnly: false
            };
          }

          this.filterAutocomplete('');

          this.isLoading = false;
        },
        error: (error) => {
          this.isLoading = false;
        }
      });
    }
  }

  /**
   * Loads available rules from backend to populate rule selection dropdown.
   */
  private getRule(): void {
    this._httpRuleSrv.getAllRule(this.actionRule)
      .subscribe({
        next: (response: IRule[]) => {
          this.ruleList = response;
        },
        error: (error: any) => {
          // visualizzazione errore gestito nel service
        }
      });
  }

  /**
   * Loads available components from backend to populate components selection dropdown.
   */
  private getComponents(): void {
    this.isLoading = true;
    this._httpEntitySrv.getAllComponents(this.entityId)
      .subscribe({
        next: (response: IComponents[]) => {
          this.allComponents = response;
          this.filteredComponents = [...this.allComponents];

          this.filterAutocomplete(this.autocompleteControl.value);
          this.isLoading = false;
        },
        error: (error: any) => {
          this.isLoading = false;
          // visualizzazione errore gestito nel service
        }
      });
  }

  /**
   * Select new component
   * @param {IComponents} selectedItem
   */
  onSelect(selectedItem: IComponents): void {
    const selected = this.selectedComponents;

    if (!selected.some(item => item.id === selectedItem.id)) {
      this.actionForm.get('components')?.setValue([...selected, selectedItem]);
      this.autocompleteControl.setValue('');
      this.filterAutocomplete('');
    }
  }

  /**
   * get selected components
   * @returns {IComponents[]}
   */
  get selectedComponents(): IComponents[] {
    return this.actionForm.get('components')?.value || [];
  }

  /**
   * search to components list
   * @param {string} search
   */
  filterAutocomplete(search: string): void {
    const query = typeof search === 'string' ? (search).toLowerCase() : '';
    const selectedIds = this.selectedComponents.map(item => item.id);

    this.filteredComponents = this.allComponents.filter(item =>
        !selectedIds.includes(item.id) && (
          item.name?.toLowerCase().includes(query) ||
          (item.subName?.toLowerCase().includes(query) ?? false) // todo gestire piu lingue
        )
    );
  }

  /**
   * Remove component to list
   * @param {IComponents} itemToRemove
   */
  removeSelected(itemToRemove: IComponents): void {
    if(!!this.systemEntityFlg) return;
    const updated = this.selectedComponents.filter(item => item.id !== itemToRemove.id);
    this.actionForm.get('components')?.setValue(updated);
    this.filterAutocomplete(this.autocompleteControl.value);
  }
}
