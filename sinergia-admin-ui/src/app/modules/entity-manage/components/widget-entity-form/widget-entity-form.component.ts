import {Component, OnDestroy, OnInit} from '@angular/core';
import {AbstractControl, FormBuilder, FormGroup, ValidationErrors, Validators} from '@angular/forms';
import {MatDialog} from '@angular/material/dialog';
import {ActivatedRoute, Router} from '@angular/router';

// component
import {WidgetIconInfoComponent} from './components/widget-icon-info/widget-icon-info.component';
import {entityBaseId, inheritanceConflictMessage} from '../../models/entity-base-selection';
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';

// settings
import {DRAFT_ENTITY_STATUS, PUBLISH_ENTITY_STATUS, ZW_INFO_ICON_DIALOG_CONFIG} from '../../models/settings';
import {Z_CONFIRM_DIALOG_CONFIG} from '../../../shared/models/settings';

// ext libs
// services
import {HttpEntityService} from '../../services/http-entity.service';
import {EntityOpenPropertyService} from '../../services/entity-open-property.service';
import {I18nService} from '../../../shared/services/i18n.service';
import {SecondHeaderService} from '../../../shared/components/widget-second-header/services/second-header.service';
import {ManageEntityMenuService} from '../../services/manage-entity-menu.service';
import {HttpRuleService} from '../../../client/services/http-rule.service';
import {MatSelectChange} from '@angular/material/select'; // todo rimuovere da qui
import {EMPTY, expand, Subscription, switchMap, timer} from 'rxjs';

// interfaces
import {IEntity, IEntitySyncStatus, IProperty} from '../../models/interfaces';
import {
  isValidFoldersColumnConfig,
  normalizeFoldersColumnConfig,
  serializeFoldersColumnConfig
} from '../../models/entity-folders-column-config';
import {IRule} from '../../../client/models/interface';
import {CdkDragDrop} from '@angular/cdk/drag-drop';
import {
  applyTableColumnOrder,
  ITableOrderColumn,
  moveTableColumn,
  naturalTableOrderColumns,
  serializeTableColumnOrder
} from '../../models/entity-table-column-order';

// settings
import {CREATION_RULE, TITLE_RULE, VALIDATION_RULE} from '../../../client/models/settings';

/** Formato del nome tecnico dell'entità, identico a quello verificato dal server. */
const ENTITY_NAME_PATTERN = /^[A-Za-z][A-Za-z0-9_]*$/;

@Component({
  selector: 'app-widget-entity-form',
  standalone: false,
  templateUrl: './widget-entity-form.component.html',
  styleUrls: ['./widget-entity-form.component.scss']
})
export class WidgetEntityFormComponent implements OnInit, OnDestroy {
  // Entity's FormGroup
  entityForm: FormGroup;
  // check if is loading
  isLoading: boolean;
  // current language
  language: string;
  // id entity
  idEntity: string;
  // entity Obj
  entityObj: IEntity;
  entitySyncStatus: IEntitySyncStatus | null = null;
  private syncStatusSubscription?: Subscription;

  editorOptions = {
    theme: 'vs-light',
    language: 'javascript',
    automaticLayout: true,
    readOnly: false
  };
  // entity list for weakreference
  allEntities: IEntity[];
  // Rule list
  ruleList: any;
  // const
  validationRule = VALIDATION_RULE;
  titleRule = TITLE_RULE;
  creationRule = CREATION_RULE;
  draftDeliveryStatus = DRAFT_ENTITY_STATUS
  publishDeliveryStatus = PUBLISH_ENTITY_STATUS

  // Ordine delle colonne nelle liste del Client: nomi nell'ordine corrente del riquadro.
  private columnOrderNames: string[] = [];
  // true solo dopo un'azione dell'utente: altrimenti il salvataggio conserva l'ordine persistito.
  columnOrderChanged = false;
  // Colonne riordinabili nell'ordine corrente (audit comprese anche se il flag è spento).
  orderColumns: ITableOrderColumn[] = [];
  // Colonne mostrate nel riquadro (senza audit se il flag è spento).
  visibleOrderColumns: ITableOrderColumn[] = [];
  private naturalOrderColumns: ITableOrderColumn[] = [];
  private formChangesSubscription?: Subscription;

  /**
   * Constructor Entity form
   * @param {FormBuilder} _fb
   * @param _router
   * @param _route
   * @param {MatDialog} _matDialog
   * @param _I18nSrv
   * @param _httpEntitySrv
   * @param _SecondHeaderSrv
   * @param {ManageEntityMenuService} _manageEntityMenuSrv
   * @param {HttpRuleService} _httpRuleSrv
   */
  constructor(private _fb: FormBuilder,
              private _router: Router,
              private _route: ActivatedRoute,
              private _matDialog: MatDialog,
              private _I18nSrv: I18nService,
              private _httpEntitySrv: HttpEntityService,
              private _SecondHeaderSrv: SecondHeaderService,
              private _manageEntityMenuSrv: ManageEntityMenuService,
              private _httpRuleSrv: HttpRuleService) {

    // init var
    this.isLoading = false;
    this.idEntity = '';
    this.entityObj = undefined;
    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();
    this.allEntities = [];
    this.ruleList = {};
    // get all rule
    this.getRule();
  }

  /** Campi di primo livello che possono essere scelti come collegamento Apri. */
  get openEligibleProperties(): IProperty[] {
    const properties: IProperty[] = this.entityForm?.get('properties')?.value ?? [];
    return properties.filter(p => !p.structuredId && EntityOpenPropertyService.isEligible(p));
  }

  /** Entità esistente, modificabile e con campi utilizzabili: la scelta Apri è richiesta. */
  get openChoiceRequired(): boolean {
    return !!this.idEntity && !this.entityObj?.systemEntity && this.openEligibleProperties.length > 0;
  }

  /** Richiesta ma assente o non più valida (campo eliminato o non più utilizzabile). */
  get openChoiceMissing(): boolean {
    if (!this.openChoiceRequired) return false;
    const chosen = this.entityForm.get('openPropertyName').value;
    return !chosen || !this.openEligibleProperties.some(p => p.propertyName === chosen);
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.entityForm = this._fb.group({
      entityName: ['', [Validators.required, this.entityNameValidator]],
      custom: [true],
      parentId: [null],
      parentDisplayName: [''],
      workflowDefault: [''],
      labelSingleIT: ['', [Validators.required]],
      labelSingleEN: ['', [Validators.required]],
      labelMultiIT: ['', [Validators.required]],
      labelMultiEN: ['', [Validators.required]],
      icon: [null],
      color: [null],
      searchable: [false],
      validationRuleId: [null],
      securityRuleId: [null],
      titleRuleId: [null],
      templateHtml: [{value: null, disabled: true}],
      jsScript: [''],
      defaultWorkflowId: [''],
      defaultLayoutId: [''],
      openPropertyName: [''],
      properties: [null],
      structuredProperties: [null],
      contents: [null],
      permissions: [null],
      actions: [null],
      tasks: [null],
      policies: [null],
      workflows: [null],
      layouts: [null],
      jobs: [null],
      deliveryStatus: [this.draftDeliveryStatus],
      sinergiaDoc: [false],
      sinergiaEntity:[true],
      systemEntity: [false],
      sinergiaNote:[false],
      sinergiaAttachment: [false],
      sinergiaTag: [false],
      sinergiaFolder: [false],
      // Default attivo: una nuova entità nasce raggiungibile dal Client, come prima
      // dell'introduzione del flag. Va spento solo per le entità usate come contenuto.
      showInClientCatalog: [true],
      showAuditColumns: [false],
      foldersColumnConfig: this._fb.group({
        visible: [false],
        hidden: [true]
      }, {
        validators: (control: AbstractControl) =>
          isValidFoldersColumnConfig(control.value) ? null : {invalidFoldersColumnConfig: true}
      }),
      creatable: [false]
    });

    // L'elenco del riordino dipende dai campi, dal campo per Apri e dal flag audit.
    this.formChangesSubscription = this.entityForm.valueChanges
      .subscribe(() => this.refreshOrderColumns());

    this._route.paramMap.subscribe(params => {
      this.idEntity = params.get('id');

      // get all entities
      this.getAllEntities();

      if (this.idEntity) {
        this.initEntity();
      }
    });
  }

  ngOnDestroy(): void {
    this.syncStatusSubscription?.unsubscribe();
    this.formChangesSubscription?.unsubscribe();
  }
  // Lifecycle hooks - Angular  (end)

  /** Etichetta del campo per Apri, sempre prima colonna. */
  get openColumnLabel(): string | null {
    const name = this.entityForm?.get('openPropertyName')?.value;
    if (!name) return null;
    const property = (this.entityForm.get('properties')?.value as IProperty[] ?? [])
      .find(p => !p.structuredId && p.propertyName === name);
    return this.columnLabel(property ?? {labelIT: name, labelEN: name} as any) || name;
  }

  get foldersColumnShown(): boolean {
    return this.entityForm?.get('foldersColumnConfig')?.value?.visible === true;
  }

  /** Posizione mostrata della prima colonna riordinabile (dopo Apri ed eventualmente Cartelle). */
  get firstOrderPosition(): number {
    return (this.openColumnLabel ? 1 : 0) + (this.foldersColumnShown ? 1 : 0) + 1;
  }

  /** L'ordine corrente differisce da quello naturale: il ripristino ha effetto. */
  get columnOrderCustomized(): boolean {
    return this.orderColumns.some((c, i) => this.naturalOrderColumns[i]?.name !== c.name);
  }

  get columnOrderDisabled(): boolean {
    return !!this.entityObj?.systemEntity || this.isLoading;
  }

  columnLabel(column: {labelIT?: string, labelEN?: string, name?: string}): string {
    return (this.language === 'en' ? column.labelEN : column.labelIT) || column.labelIT || column.name || '';
  }

  dropOrderColumn(event: CdkDragDrop<ITableOrderColumn[]>): void {
    this.moveOrderColumn(event.previousIndex, event.currentIndex);
  }

  moveOrderColumn(from: number, to: number): void {
    if (this.columnOrderDisabled) return;
    const next = moveTableColumn(this.orderColumns, this.visibleOrderColumns, from, to);
    if (next === this.orderColumns) return;
    this.columnOrderNames = next.map(c => c.name);
    this.columnOrderChanged = true;
    this.refreshOrderColumns();
  }

  /** Alt + freccia su/giù sposta la colonna con la tastiera. */
  onOrderColumnKeydown(event: KeyboardEvent, index: number): void {
    if (!event.altKey || (event.key !== 'ArrowUp' && event.key !== 'ArrowDown')) return;
    event.preventDefault();
    const target = index + (event.key === 'ArrowUp' ? -1 : 1);
    this.moveOrderColumn(index, target);
    const rows = (event.target as HTMLElement)?.parentElement?.children;
    setTimeout(() => (rows?.[target] as HTMLElement | undefined)?.focus());
  }

  resetColumnOrder(): void {
    if (this.columnOrderDisabled) return;
    this.columnOrderNames = [];
    this.columnOrderChanged = true;
    this.refreshOrderColumns();
  }

  private refreshOrderColumns(): void {
    const properties = this.entityForm?.get('properties')?.value as IProperty[] | null;
    const openName = this.entityForm?.get('openPropertyName')?.value || null;
    this.naturalOrderColumns = naturalTableOrderColumns(properties, openName);
    this.orderColumns = applyTableColumnOrder(this.naturalOrderColumns, this.columnOrderNames);
    const showAudit = this.entityForm?.get('showAuditColumns')?.value === true;
    this.visibleOrderColumns = this.orderColumns.filter(c => showAudit || !c.audit);
  }

  /**
   * Init entity
   */
  initEntity(): void {
    this.isLoading = true;
    this.entitySyncStatus = null;
    this._httpEntitySrv.getEntity(this.idEntity)
      .subscribe({
        next: (response: IEntity) => {
          this.entityObj = response;
          this.setFormField();
          this.watchEntitySyncStatus(response.id ?? this.idEntity);
          this.isLoading = false;
        },
        error: (error: any) => {
          this.isLoading = false;
          this._router.navigate(['entity-manage/entities']);
          // visualizzazione errore gestito nel service
        }
      });
  }

  /**
   * Open info dialog
   * @param event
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
   * Delete entity
   */
  deleteEntity(): void {
    // no delete system entity
    if(this.entityObj?.systemEntity) return;

    const config = {...Z_CONFIRM_DIALOG_CONFIG, data: {...Z_CONFIRM_DIALOG_CONFIG.data,
      message: 'dialog.confirm-dialog.delete-entity-message'}};
    const deleteActionDialog = this._matDialog.open(WidgetConfirmDialogComponent, config);
    deleteActionDialog.afterClosed()
      .subscribe((response: boolean) => {
        if (!response) return;
        this.isLoading = true;
        // se l'entità ha istanze serve una seconda conferma per la cancellazione a cascata
        this._httpEntitySrv.countEntityInstances(this.idEntity)
          .subscribe({
            next: (count: number) => {
              if (!count) {
                this.executeDeleteEntity(false);
                return;
              }
              this.isLoading = false;
              const cascadeConfig = {...Z_CONFIRM_DIALOG_CONFIG, data: {...Z_CONFIRM_DIALOG_CONFIG.data,
                message: 'dialog.confirm-dialog.delete-entity-instances-message',
                messageParams: {count}}};
              this._matDialog.open(WidgetConfirmDialogComponent, cascadeConfig).afterClosed()
                .subscribe((cascade: boolean) => {
                  if (cascade) {
                    this.isLoading = true;
                    this.executeDeleteEntity(true);
                  }
                });
            },
            error: () => {
              this.isLoading = false;
            }
          });
      });
  }

  /**
   * Execute the delete call and leave the page on success
   * @param {boolean} deleteInstances delete also the instances of the entity
   */
  private executeDeleteEntity(deleteInstances: boolean): void {
    this._httpEntitySrv.deleteEntity(this.idEntity, deleteInstances)
      .subscribe({
        next: () => {
          this.refreshEntityMenu();
          this.isLoading = false;
          this._router.navigate(['entity-manage/entities']);
        },
        error: () => {
          this.isLoading = false;
          // visualizzazione errore gestita nel service
        }
      });
  }

  /**
   * Save Entity
   */
  saveEntity(): void {
    this.saveErrorMessage = null;
    // no delete system entity
    if(this.entityObj?.systemEntity) return;
    if (this.entityForm.invalid || this.openChoiceMissing) {
      this.entityForm.markAllAsTouched();
      return;
    }

    const foldersColumnConfig = this.entityForm.get('foldersColumnConfig').value;

    const entityObj: IEntity = {
      custom: true,
      entityName: this.entityForm.get('entityName').value,
      parentId: this.selectedParentId,
      parentDisplayName: this.selectedParentId
        ? (this.entityForm.get('parentId').value)?.entityName ?? this.entityObj?.parentDisplayName
        : null,
      labelSingleIT: this.entityForm.get('labelSingleIT').value,
      labelSingleEN: this.entityForm.get('labelSingleEN').value,
      labelMultiIT: this.entityForm.get('labelMultiIT').value,
      labelMultiEN: this.entityForm.get('labelMultiEN').value,
      icon: this.entityForm.get('icon').value,
      color: this.entityForm.get('color').value,
      searchable: this.entityForm.get('searchable').value,
      validationRuleId: this.entityForm.get('validationRuleId').value,
      securityRuleId: this.entityForm.get('securityRuleId').value,
      titleRuleId: this.entityForm.get('titleRuleId').value,
      jsScript: this.entityForm.get('jsScript').value,
      defaultWorkflowId: this.entityForm.get('defaultWorkflowId').value,
      defaultLayoutId: this.entityForm.get('defaultLayoutId').value,
      // Preserva la scelta anche prima dell'introduzione del selettore dedicato.
      // Se l'entità ha campi utilizzabili la scelta è obbligatoria e viene dalla form;
      // altrimenti si preserva il valore persistito.
      openPropertyName: this.entityForm.get('openPropertyName').value || (this.entityObj?.openPropertyName ?? null),
      // null = nessuna modifica (il server conserva l'ordine), [] = ordine naturale.
      tableColumnOrder: serializeTableColumnOrder(this.orderColumns, this.naturalOrderColumns, this.columnOrderChanged),
      templateHtml: this.entityForm.get('templateHtml').value,
      properties: this.entityForm.get('properties').value,
      structuredProperties: this.entityForm.get('structuredProperties').value,
      contents: this.entityForm.get('contents').value,
      permissions: this.entityForm.get('permissions').value,
      actions: this.entityForm.get('actions').value,
      tasks: this.entityForm.get('tasks').value,
      policies: this.entityForm.get('policies').value,
      workflows: this.entityForm.get('workflows').value,
      layouts: this.entityForm.get('layouts').value,
      jobs: this.entityForm.get('jobs').value,
      deliveryStatus: this.entityForm.get('deliveryStatus').value,
      systemEntity: this.entityForm.get('systemEntity').value,
      sinergiaDoc: this.entityForm.get('sinergiaDoc').value,
      sinergiaEntity: this.entityForm.get("sinergiaEntity").value,
      sinergiaNote: this.entityForm.get("sinergiaNote").value,
      sinergiaAttachment: this.entityForm.get("sinergiaAttachment").value,
      sinergiaTag: this.entityForm.get("sinergiaTag").value,
      sinergiaFolder: this.entityForm.get('sinergiaFolder').value === true,
      showInClientCatalog: this.entityForm.get('showInClientCatalog').value === true,
      showAuditColumns: this.entityForm.get('showAuditColumns').value === true,
      foldersColumnConfig: serializeFoldersColumnConfig(foldersColumnConfig),
      creatable: this.entityForm.get('creatable').value === true
    }

    if (this.idEntity) {
      this.isLoading = true;
      entityObj.id = this.idEntity;
      this._httpEntitySrv.saveChangesEntity(this.idEntity, entityObj)
        .subscribe({
          next: (response: IEntity) => {
            this.refreshEntityMenu();
            this.isLoading = false;
            if(response.deliveryStatus === DRAFT_ENTITY_STATUS) {
              this.initEntity();
            } else {
              this._router.navigate(['entity-manage/entity/' + response.id]);
            }
          },
          error: (error: any) => {
            this.isLoading = false;
            this.saveErrorMessage = inheritanceConflictMessage(error);
            // visualizzazione errore gestito nel service
          }
        });
    } else {
      // force deliveryStatus to 0 at Post entity
      entityObj.deliveryStatus = this.draftDeliveryStatus;

      this._httpEntitySrv.saveNewEntity(entityObj)
        .subscribe({
          next: (response: IEntity) => {
            this.refreshEntityMenu();
            this.isLoading = false;
            this._router.navigate(['entity-manage/entity/' + response.id]);
          },
          error: (error: any) => {
            this.isLoading = false;
            // visualizzazione errore gestito nel service
          }
        });
    }
  }

  /**
   * Compare for entity selection
   * @param {IEntity} record
   * @param {string} parentId
   * @returns boolean
   */
  compareEntities = (record: IEntity, parent: string | IEntity): boolean => {
    return record?.id === (typeof parent === 'string' ? parent : parent?.id);
  }

  get selectedParentId(): string | null {
    return entityBaseId(this.entityForm.get('parentId').value);
  }

  saveErrorMessage: string | null = null;

  get hasBaseChanged(): boolean {
    return !!this.idEntity && this.selectedParentId !== (this.entityObj?.parentId ?? null);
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
   * Il nome tecnico diventa il nome della collection MongoDB: solo lettere, cifre e underscore,
   * iniziando con una lettera. Stessa regola del server, che resta l'autorità. Un nome legacy non
   * conforme resta accettato finché non viene modificato.
   */
  private entityNameValidator = (control: AbstractControl): ValidationErrors | null => {
    const value = control.value;
    if (value === null || value === undefined || value === '') {
      return null; // gestito da Validators.required
    }
    if (this.entityObj?.entityName != null && value === this.entityObj.entityName) {
      return null;
    }
    return ENTITY_NAME_PATTERN.test(value) ? null : {entityNameFormat: true};
  };

  /**
   * Impedisce la digitazione di spazi nel nome tecnico (l'incolla resta segnalato dal validatore).
   */
  preventEntityNameSpace(event: Event): void {
    event.preventDefault();
  }

  /**
   * Set form field
   * @private
   */
  private setFormField(): void {
    this.entityForm.get('entityName').setValue(this.entityObj.entityName);
    this.entityForm.get('parentId').setValue(this.entityObj.parentId);
    this.entityForm.get('labelSingleIT').setValue(this.entityObj.labelSingleIT);
    this.entityForm.get('labelSingleEN').setValue(this.entityObj.labelSingleEN);
    this.entityForm.get('labelMultiIT').setValue(this.entityObj.labelMultiIT);
    this.entityForm.get('labelMultiEN').setValue(this.entityObj.labelMultiEN);
    this.entityForm.get('icon').setValue(this.entityObj.icon);
    this.entityForm.get('color').setValue(this.entityObj.color);
    this.entityForm.get('searchable').setValue(this.entityObj.searchable);
    this.entityForm.get('validationRuleId').setValue(this.entityObj.validationRuleId);
    this.entityForm.get('securityRuleId').setValue(this.entityObj.securityRuleId);
    this.entityForm.get('titleRuleId').setValue(this.entityObj.titleRuleId);
    this.entityForm.get('templateHtml').setValue(this.entityObj.templateHtml);
    this.entityForm.get('jsScript').setValue(this.entityObj.jsScript);
    this.entityForm.get('defaultWorkflowId').setValue(this.entityObj.defaultWorkflowId);
    this.entityForm.get('defaultLayoutId').setValue(this.entityObj.defaultLayoutId ?? '');
    this.entityForm.get('openPropertyName').setValue(this.entityObj.openPropertyName ?? '');
    this.entityForm.get('properties').setValue(this.entityObj.properties);
    this.entityForm.get('structuredProperties').setValue(this.entityObj.structuredProperties);
    this.entityForm.get('contents').setValue(this.entityObj.contents);
    this.entityForm.get('permissions').setValue(this.entityObj.permissions);
    this.entityForm.get('actions').setValue(this.entityObj.actions);
    this.entityForm.get('tasks').setValue(this.entityObj.tasks);
    this.entityForm.get('policies').setValue(this.entityObj.policies);
    this.entityForm.get('workflows').setValue(this.entityObj.workflows);
    this.entityForm.get('layouts').setValue(this.entityObj.layouts);
    this.entityForm.get('jobs').setValue(this.entityObj.jobs);
    this.entityForm.get('deliveryStatus').setValue(this.entityObj.deliveryStatus);
    this.entityForm.get('sinergiaDoc').setValue(this.entityObj.sinergiaDoc);
    this.entityForm.get('sinergiaNote').setValue(this.entityObj.sinergiaNote === true);
    this.entityForm.get('sinergiaAttachment').setValue(this.entityObj.sinergiaAttachment === true);
    this.entityForm.get('sinergiaTag').setValue(this.entityObj.sinergiaTag === true);
    this.entityForm.get('sinergiaFolder').setValue(this.entityObj.sinergiaFolder === true);
    // Entità salvate prima del flag non hanno il campo: assente significa visibile.
    this.entityForm.get('showInClientCatalog').setValue(this.entityObj.showInClientCatalog !== false);
    this.entityForm.get('showAuditColumns').setValue(this.entityObj.showAuditColumns === true);
    this.entityForm.get('foldersColumnConfig').setValue(
      normalizeFoldersColumnConfig(this.entityObj.foldersColumnConfig)
    );
    this.entityForm.get('systemEntity').setValue(this.entityObj.systemEntity);
    this.entityForm.get('creatable').setValue(this.entityObj.creatable === true);
    this.columnOrderNames = [...(this.entityObj.tableColumnOrder ?? [])];
    this.columnOrderChanged = false;
    this.refreshOrderColumns();

    // disabled form if systemEntity
    if (this.entityObj.systemEntity) {
      Object.keys(this.entityForm.controls).forEach(key => {
        this.entityForm.get(key)?.disable();
      });
      this.editorOptions = {
        ...this.editorOptions,
        readOnly: true
      };
    } else {
      this.entityForm.enable();
      this.entityForm.get('templateHtml')?.disable();

      this.editorOptions = {
        ...this.editorOptions,
        readOnly: false
      };
    }
  }

  /**
   * Get all entities
   * @private
   */
  private getAllEntities(): void {
    if (!this.idEntity) {
      this._httpEntitySrv.getAllEntities([PUBLISH_ENTITY_STATUS])
        .subscribe({
          next: (response: IEntity[]) => {
            this.allEntities = response;
          },
          error(error: any) {
            // visualizzazione errore gestito nel service
          }
        });
    } else {
      this._httpEntitySrv.getAllEntityExcludingId(this.idEntity, [PUBLISH_ENTITY_STATUS])
        .subscribe({
          next: (response: IEntity[]) => {
            this.isLoading = false;
            this.allEntities = response;
          },
          error: (error: any) => {
            this.isLoading = false;
            // visualizzazione errore gestito nel service
          }
        });
    }
  }

  /**
   * Get rule
   * @private
   */
  private getRule(): void {
    for (let type of [this.validationRule, this.titleRule, this.creationRule]) {
      this._httpRuleSrv.getAllRule(type)
        .subscribe({
          next: (response: IRule[]) => {
            this.ruleList[type] = response;
          },
          error :(error: any) => {
            // visualizzazione errore gestito nel service
          }
        });
    }
  }

  /**
   * Publish entity
   */
  publishEntity(): void {
    this.isLoading = true;
    this._httpEntitySrv.publishEntity(this.idEntity, this.publishDeliveryStatus)
      .subscribe({
        next: (response: any) => {
          this.refreshEntityMenu();
          this.initEntity();
        },
        error: (error: any) => {
          this.isLoading = false;
          // visualizzazione errore gestito nel service
        }
      });
  }

  retryEntitySync(): void {
    if (!this.idEntity || this.entitySyncStatus?.status !== 'ERROR') {
      return;
    }
    this._httpEntitySrv.retryEntitySync(this.idEntity)
      .subscribe({
        next: status => {
          this.entitySyncStatus = status;
          this.refreshEntityMenu();
          this.watchEntitySyncStatus(this.idEntity);
        },
        error: () => {
          // L'errore è già mostrato dal servizio HTTP.
        }
      });
  }

  private watchEntitySyncStatus(entityId: string): void {
    if (!entityId) {
      return;
    }
    this.syncStatusSubscription?.unsubscribe();
    this.syncStatusSubscription = this._httpEntitySrv.getEntitySyncStatus(entityId)
      .pipe(
        expand(status => status.status === 'PENDING'
          ? timer(1000).pipe(switchMap(() => this._httpEntitySrv.getEntitySyncStatus(entityId)))
          : EMPTY)
      )
      .subscribe({
        next: status => {
          if (this.idEntity === entityId) {
            const wasPending = this.entitySyncStatus?.status === 'PENDING';
            this.entitySyncStatus = status;
            if (wasPending && status.status !== 'PENDING') {
              this.refreshEntityMenu();
            }
          }
        },
        error: () => {
          if (this.idEntity === entityId) {
            this.entitySyncStatus = {status: 'UNKNOWN'};
          }
        }
      });
  }

  /**
   * Selected parent entity event
   * @param $event
   */
  onChangeEntityParent($event: MatSelectChange<any>): void {
    const selectedEntity = $event.value;
    this.entityForm.get('sinergiaDoc').setValue(!!selectedEntity ? selectedEntity.sinergiaDoc : false);
  }
}
