import {ChangeDetectorRef, Component, OnDestroy, OnInit} from '@angular/core';
import {FormArray, FormBuilder, FormControl, FormGroup, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';
import {Subscription, switchMap, tap} from 'rxjs';
import {EntityOpenPropertyService} from '../../services/entity-open-property.service';

// services
import {I18nService} from '../../../shared/services/i18n.service';
import {HttpPropertyService} from '../../services/http-property.service';
import {HttpEntityService} from '../../services/http-entity.service';
import {HttpRuleService} from '../../../client/services/http-rule.service';
import {ManageEntityMenuService} from '../../services/manage-entity-menu.service';

// interfaces
import {IEntity, IProperty, IPropertyFormConfig, PROPERTY_OPTION, PropertyConfigMap} from '../../models/interfaces';
import {IRule} from '../../../client/models/interface';

// components
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';

// settings
import {VALUES_RULE} from '../../../client/models/settings';
import {PUBLISH_ENTITY_STATUS, SYSTEM_SIMPLE_PROPERTY} from '../../models/settings';
import {Z_CONFIRM_DIALOG_CONFIG} from '../../../shared/models/settings';

@Component({
  selector: 'app-widget-property-form',
  standalone: false,
  templateUrl: './widget-property-form.component.html',
  styleUrl: './widget-property-form.component.scss'
})
export class WidgetPropertyFormComponent implements OnInit, OnDestroy {
  protected readonly Object = Object;
  // Property's FormGroup
  propertyForm!: FormGroup;
  // check if is loading
  isLoading: boolean;
  // current language
  language: string;
  // id property
  idProperty: string;
  // idEntity
  idEntity: string;
  // id structured property (parent)
  structuredId: string;
  // user Obj
  propertyObj: IProperty;
  // property form config
  config: PropertyConfigMap;
  // flg simple property
  isSimpleProperty: boolean;
  // filtered config by type
  filteredTypeConfig: IPropertyFormConfig;
  // property option onst
  propertyOption = PROPERTY_OPTION;
  // flg for systemEntity
  systemEntityFlg: boolean;
  openChoiceLoading = false;
  openChoiceLoadError = false;
  openChoiceSaveError = false;
  private openChoiceEntity: IEntity | null = null;
  private openChoiceOriginalName?: string;
  private openChoiceSub?: Subscription;
  private openChoiceFormSub?: Subscription;
  private openChoiceSaveSub?: Subscription;

  get canUseAsOpenLink(): boolean {
    return !this.systemEntityFlg && !this.openChoiceEntity?.systemEntity
      && !this.structuredId && !!this.openChoiceEntity
      && EntityOpenPropertyService.isEligible({
        ...this.propertyForm.getRawValue(),
        structuredId: this.structuredId,
        systemProperty: this.propertyObj?.systemProperty
      });
  }

  /** L'entità non ha ancora un campo Apri e questa proprietà potrebbe esserlo. */
  get openChoiceToConfigure(): boolean {
    return !!this.openChoiceEntity && !this.openChoiceEntity.openPropertyName && this.canUseAsOpenLink;
  }

  get canSaveProperty(): boolean {
    return !!this.propertyForm?.valid && !this.isLoading && !this.openChoiceLoading
      && !this.openChoiceLoadError
      && (!this.propertyForm.get('openLink').value || this.canUseAsOpenLink);
  }

  get openChoiceReplacementLabel(): string {
    const name = this.openChoiceEntity?.openPropertyName;
    if (!name || name === this.propertyObj?.propertyName) return '';
    const property = this.openChoiceEntity?.properties?.find(p => p.propertyName === name);
    return (this.language === 'en' ? property?.labelEN : property?.labelIT) || name;
  }

  // editor config
  editorOptions = {
    language: 'javascript',
    automaticLayout: true,
    readOnly: false
  };

  // entities list excluding current entityId for field weakreference
  allEntityForWeakreference: IEntity[];
  // Rule list
  ruleList: IRule[];
  valuesRule = VALUES_RULE;
  // value changes type subscription
  private typeChangeSub!: Subscription;
  // value changes option subscription
  private optionChangeSub!: Subscription;
  // value changes route subscription
  private routeSub !: Subscription;

  /**
   * Constructor Property Form
   * @param {Router} _router
   * @param {ActivatedRoute} _route
   * @param {FormBuilder} _fb
   * @param {I18nService} _I18nSrv
   * @param {HttpPropertyService} _httpPropertySrv
   * @param {HttpEntityService} _httpEntitySrv
   * @param {HttpRuleService} _httpRuleSrv
   * @param {ManageEntityMenuService} _manageEntityMenuSrv
   * @param {MatDialog} _matDialog
   */
  constructor(private _router: Router,
              private _route: ActivatedRoute,
              private _fb: FormBuilder,
              private _I18nSrv: I18nService,
              private _httpPropertySrv: HttpPropertyService,
              private _httpEntitySrv: HttpEntityService,
              private _httpRuleSrv: HttpRuleService,
              private _manageEntityMenuSrv: ManageEntityMenuService,
               private _matDialog: MatDialog,
               private _openPropertySrv: EntityOpenPropertyService,
               private changeDetector: ChangeDetectorRef) {

    this.isSimpleProperty = false;
    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();
    this.idProperty = '';
    this.idEntity = '';
    this.structuredId = '';
    this.config = {};
    this.filteredTypeConfig = undefined;
    this.allEntityForWeakreference = [];
    this.ruleList = [];
    this.systemEntityFlg = false;

    // get all rule
    this.getRule();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.propertyForm = this._fb.group({
      propertyName: new FormControl('', [Validators.required]),
      structuredId: [{value: '', disabled: true}],
      structuredValue: [{value: '', disabled: true}],
      labelIT: ['', [Validators.required]],
      labelEN: ['', [Validators.required]],
      placeholderIT: [''],
      placeholderEN: [''],
      type: ['', [Validators.required]], // select
      widget: ['', [Validators.required]], // select
      datePattern: [''],
      multipleLookup: [false],
      createAction: [false],
      multiple: [false],
      filters: [''],
      option: [this.propertyOption.NONE, [Validators.required]],//  radio valori disponibili da
      stringValue: [''], // valori disponibili da stringa
      ruleValueId: [''], // valori disponibili da regola
      ruleValueDisplayName: [''], // valori disponibili da regola
      validator: [''],
      listener: [''], // code
      searchable: [true, [Validators.required]],
      sortable: [true, [Validators.required]],
      tableColumn: [false],
      openLink: [{value: false, disabled: true}],
      lookupTableColumn: [false],
      entityReferenceList: this._fb.array([])
    });

    this.openChoiceFormSub = this.propertyForm.valueChanges.subscribe(() => this.updateOpenChoiceAvailability());
    this.routeSub = this._route.paramMap.subscribe(params => {

      // unsubscribe
      if (!!this.typeChangeSub) this.typeChangeSub.unsubscribe();
      if (!!this.optionChangeSub) this.optionChangeSub.unsubscribe();

      // set systemEntity flag
      this.systemEntityFlg = this._router.url.includes(SYSTEM_SIMPLE_PROPERTY);

      this.idProperty = params.get('id');
      this.idEntity = params.get('entityId');

      this.structuredId = params.get('structuredId');
      this.propertyObj = undefined;
      this.openChoiceOriginalName = undefined;
      this.openChoiceSaveError = false;
      this.openChoiceEntity = null;
      this.propertyForm.get('openLink').reset(false, {emitEvent: false});
      this.loadOpenChoice();

      // get config
      this.getConfiguration();
      // get all entities excluding entityId
      this.allEntityExcludingId();

      if (this.idProperty) {
        this.isLoading = true;
        this._httpPropertySrv.getProperty(this.idEntity, this.idProperty)
          .subscribe({
            next: (response: IProperty) => {
              this.propertyObj = response;

              // this.structuredId = this.propertyObj.structuredId;
              // if (!!this.structuredId) {
              //   this._httpPropertySrv.getStructuredProperty(this.idEntity, this.structuredId)
              //     .subscribe({
              //       next: (response: IStructuredProperty) => {
              //         this.propertyObj['structuredValue'] = response.name + ' ' + this.language === DEFAULT_LANGUAGE ? response.labelIT : response.labelEN;
              //         this.setFormField();
              //
              //         // set config based type
              //         this.filteredTypeConfig = this.config[this.propertyForm.get('type').value];
              //         this.createSubscriptionValueChanges();
              //         this.isLoading = false;
              //       },
              //       error: (error: any) => {
              //         this.isLoading = false;
              //       }
              //     });
              // } else {
                this.setFormField();
                this.initializeOpenChoice();

                // set config based type
                this.filteredTypeConfig = this.config[this.propertyForm.get('type').value];
                this.createSubscriptionValueChanges();
                this.isLoading = false;
             // }

            },
            error: (error: any) => {
              this.isLoading = false;
              this._router.navigate(['entity-manage/entities']);
              // visualizzazione errore gestito nel service
            }
          });
      } else {
        this.createSubscriptionValueChanges();
      }
    });
  }

  ngOnDestroy() {
    this.typeChangeSub?.unsubscribe();
    this.optionChangeSub?.unsubscribe();
    this.routeSub?.unsubscribe();
    this.openChoiceSub?.unsubscribe();
    this.openChoiceFormSub?.unsubscribe();
    this.openChoiceSaveSub?.unsubscribe();
  }

  loadOpenChoice(): void {
    this.openChoiceSub?.unsubscribe();
    this.openChoiceLoadError = false;
    this.openChoiceLoading = false;
    if (this.structuredId || this.systemEntityFlg || !this.idEntity) {
      this.updateOpenChoiceAvailability();
      return;
    }
    this.openChoiceLoading = true;
    this.updateOpenChoiceAvailability();
    this.openChoiceSub = this._httpEntitySrv.getEntity(this.idEntity).subscribe({
      next: entity => {
        this.openChoiceEntity = entity;
        this.openChoiceLoading = false;
        this.initializeOpenChoice();
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.openChoiceLoading = false;
        this.openChoiceLoadError = true;
        this.updateOpenChoiceAvailability();
        this.changeDetector.markForCheck();
      }
    });
  }

  private initializeOpenChoice(): void {
    if (!this.openChoiceEntity || (this.idProperty && !this.propertyObj)) return;
    this.openChoiceOriginalName = this.propertyObj?.propertyName;
    this.propertyForm.get('openLink').setValue(
      !!this.propertyObj?.propertyName &&
      this.openChoiceEntity.openPropertyName === this.propertyObj.propertyName,
      {emitEvent: false}
    );
    this.updateOpenChoiceAvailability();
  }

  private updateOpenChoiceAvailability(): void {
    const control = this.propertyForm?.get('openLink');
    if (!control) return;
    // Una scelta divenuta non idonea resta deselezionabile, ma blocca il save.
    const enabled = !this.openChoiceLoading && !this.openChoiceLoadError
      && !this.systemEntityFlg && !this.structuredId
      && (this.canUseAsOpenLink || control.value);
    if (enabled && control.disabled) control.enable({emitEvent: false});
    if (!enabled && control.enabled) control.disable({emitEvent: false});
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Set form field
   * @private
   */
  private setFormField(): void {
    this.propertyForm.get('propertyName').setValue(this.propertyObj.propertyName);
    this.propertyForm.get('structuredId').setValue(this.propertyObj.structuredId);
    this.propertyForm.get('structuredValue').setValue(this.propertyObj['structuredValue']);
    this.propertyForm.get('labelIT').setValue(this.propertyObj.labelIT);
    this.propertyForm.get('labelEN').setValue(this.propertyObj.labelEN);
    this.propertyForm.get('placeholderIT').setValue(this.propertyObj.placeholderIT);
    this.propertyForm.get('placeholderEN').setValue(this.propertyObj.placeholderEN);
    this.propertyForm.get('type').setValue(this.propertyObj.type);
    this.propertyForm.get('widget').setValue(this.propertyObj.widget);
    this.propertyForm.get('datePattern').setValue(this.propertyObj.datePattern);
    this.propertyForm.get('multipleLookup').setValue(this.propertyObj.multipleLookup);
    this.propertyForm.get('createAction').setValue(this.propertyObj.createAction);
    this.propertyForm.get('multiple').setValue(this.propertyObj.multiple);
    this.propertyForm.get('filters').setValue(this.propertyObj.filters);
    this.propertyForm.get('option').setValue(this.propertyObj.option);
    this.propertyForm.get('stringValue').setValue(this.propertyObj.stringValue);
    this.propertyForm.get('ruleValueId').setValue(this.propertyObj.ruleValueId);
    this.propertyForm.get('ruleValueDisplayName').setValue(this.propertyObj.ruleValueDisplayName);
    this.propertyForm.get('validator').setValue(this.propertyObj.validator);
    this.propertyForm.get('listener').setValue(this.propertyObj.listener);
    this.propertyForm.get('searchable').setValue(this.propertyObj.searchable);
    this.propertyForm.get('sortable').setValue(this.propertyObj.sortable);
    this.propertyForm.get('tableColumn').setValue(this.propertyObj.tableColumn);
    this.propertyForm.get('lookupTableColumn').setValue(this.propertyObj.lookupTableColumn);

    // set il FormArray entityReferenceList
    const arr = this.entityReferenceList;
    arr.clear();

    if (this.propertyObj.entityReferenceList && this.propertyObj.entityReferenceList.length) {
      this.propertyObj.entityReferenceList.forEach(ref => {
        arr.push(this._fb.group({
          entityReferencedId: [{id: ref.id, name: ref.name}, Validators.required],
          includeDiscendant: [ref.includeDiscendant ?? false]
        }));
      });
    }

    // disabled form if systemEntity
    if (this.systemEntityFlg) {
      Object.keys(this.propertyForm.controls).forEach(key => {
        this.propertyForm.get(key)?.disable();
      });
      this.editorOptions = {
        ...this.editorOptions,
        readOnly: true
      };
    } else {
      this.propertyForm.enabled;
      this.editorOptions = {
        ...this.editorOptions,
        readOnly: false
      };
    }
  }

  /**
   * Get property configuration
   * @private
   */
  private getConfiguration() {
    this.isLoading = true;
    this._httpPropertySrv.getPropertyConfig()
      .subscribe({
        next: (response: IPropertyFormConfig[]) => {

          response.forEach(cfg => {
            // Se esiste patterndate, trasformalo in array di { key, value }
            if (cfg.patterndate) {
              cfg.patterndate = Object.entries(cfg.patterndate).map(([key, value]) => ({
                key,
                value
              }));
            }

            this.config[cfg.type] = cfg;
          });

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
   * Delete a property.
   * - Calls the standard delete service if `structuredId` is not set.
   * - Calls the structured delete service if `structuredId` exists.
   */
  deleteProperty(): void {
    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data.message = 'dialog.confirm-dialog.delete-property-message';

    // Open confirmation dialog
    const deleteActionDialog = this._matDialog.open(WidgetConfirmDialogComponent, config);

    deleteActionDialog.afterClosed().subscribe((confirmed: boolean) => {
      if (!confirmed) return;

      this.isLoading = true;

      // Determine which delete service to call
      const delete$ = !this.structuredId
        ? this._httpPropertySrv.deleteProperty(this.idEntity, this.idProperty) // SIMPLE PROPERTY
        : this._httpPropertySrv.deleteSubProperty(this.idEntity, this.structuredId, this.idProperty); // STRUCTURED PROPERTY

      delete$.subscribe({
        next: (response: any) => {
          this.refreshEntityMenu();
          this.isLoading = false;
          this._router.navigate(['entity-manage/entities']);
        },
        error: (error: any) => {
          this.isLoading = false;
          // error handling is already managed in service
        }
      });
    });
  }

  /**
   * Save property either as simple or structured.
   * - If `structuredId` is not set, call standard save service (`saveChangesProperty` / `saveNewProperty`).
   * - If `structuredId` exists, call the structured save service.
   */
  saveProperty(): void {
    if (!this.canSaveProperty) return;
    const selectedForOpen = !!this.propertyForm.get('openLink').value;
    const originalName = this.openChoiceOriginalName ?? this.propertyObj?.propertyName;
    this.openChoiceSaveError = false;
    const propertyObj: IProperty = {
      id: this.propertyObj?.id || null,
      propertyName: this.propertyForm.get('propertyName').value,
      structuredId: this.structuredId || null,
      labelIT: this.propertyForm.get('labelIT').value,
      labelEN: this.propertyForm.get('labelEN').value,
      placeholderIT: this.propertyForm.get('placeholderIT').value,
      placeholderEN: this.propertyForm.get('placeholderEN').value,
      type: this.propertyForm.get('type').value,
      widget: this.propertyForm.get('widget').value,
      datePattern: this.propertyForm.get('datePattern').value,
      multipleLookup: this.propertyForm.get('multipleLookup').value,
      createAction: this.propertyForm.get('createAction').value,
      multiple: this.propertyForm.get('multiple').value,
      filters: this.propertyForm.get('filters').value,
      option: this.propertyForm.get('option').value,
      stringValue: this.propertyForm.get('stringValue').value,
      ruleValueId: this.propertyForm.get('ruleValueId').value,
      listener: this.propertyForm.get('listener').value,
      searchable: this.propertyForm.get('searchable').value,
      sortable: this.propertyForm.get('sortable').value,
      tableColumn: this.propertyForm.get('tableColumn').value,
      lookupTableColumn: this.propertyForm.get('lookupTableColumn').value,
      validator: this.propertyForm.get('validator').value,
      entityReferenceList: this.propertyForm.get('entityReferenceList').value.map(elem => {
        const entity = elem.entityReferencedId;
        return {
          id: entity.id,
          name: entity.entityName,
          includeDiscendant: elem.includeDiscendant
        };
      })
    }
    this.isLoading = true;

    // Determine which service to call based on structuredId
    if (!this.structuredId) {
      // SIMPLE PROPERTY
      const saveFor = (entityId: string, propertyId: string | null) => propertyId
        ? this._httpPropertySrv.saveChangesProperty(entityId, propertyId, {...propertyObj, id: propertyId})
        : this._httpPropertySrv.saveNewProperty(entityId, propertyObj);
      // Deselezione del campo Apri: va salvata prima della proprietà, perché il server
      // rifiuta di rendere inidoneo un campo ancora scelto per Apri.
      const clearFirst = !selectedForOpen && !!this.idProperty && !!originalName
        && !this.systemEntityFlg && !this.openChoiceEntity?.systemEntity
        && this.openChoiceEntity?.openPropertyName === originalName;
      const save$ = clearFirst
        ? this._openPropertySrv.clearBeforePropertySave(this.idEntity, originalName).pipe(
          tap(ids => {
            this.idEntity = ids.entityId;
            this.idProperty = ids.propertyId;
            this.openChoiceEntity = {...this.openChoiceEntity, id: ids.entityId, openPropertyName: null};
          }),
          switchMap(ids => saveFor(ids.entityId, ids.propertyId)))
        : saveFor(this.idEntity, this.idProperty);

      save$.subscribe({
        next: (response: IProperty) => {
          // Se il secondo salvataggio fallisce, un retry aggiorna la proprietà
          // appena creata invece di crearne una copia.
          this.propertyObj = response;
          this.idProperty = response.id;
          this.idEntity = response.entityId;
          if (this.systemEntityFlg || response.systemProperty || this.openChoiceEntity?.systemEntity) {
            this.completeSimplePropertySave(response);
            return;
          }
          this.openChoiceSaveSub = this._openPropertySrv.saveSelection(response, originalName, selectedForOpen)
            .subscribe({
              next: current => this.completeSimplePropertySave(current),
              error: () => {
                this.openChoiceSaveError = true;
                this.isLoading = false;
                this.refreshEntityMenu();
                this.changeDetector.markForCheck();
              }
            });
        },
        error: (error: any) => {
          this.isLoading = false;
          if (clearFirst) this.refreshEntityMenu();
          this.changeDetector.markForCheck();
          // error handling is already managed in service
        }
      });

    } else {
      // STRUCTURED PROPERTY
      const saveStructured$ = this.idProperty
        ? this._httpPropertySrv.saveChangesSubProperty(this.idEntity, this.structuredId, propertyObj)
        : this._httpPropertySrv.saveNewSubProperty(this.idEntity, this.structuredId, propertyObj);

      saveStructured$.subscribe({
        next: (response: IProperty) => {
          this.refreshEntityMenu();
          this.isLoading = false;

          // Navigate after save
          this._router.navigate([
            'entity-manage',
            response.entityId,
            response.structuredId,
            'simple-property',
            response.id
          ]);
        },
        error: (error: any) => {
          this.isLoading = false;
          // error handling is already managed in service
        }
      });
    }
  }

  private completeSimplePropertySave(property: IProperty): void {
    this.propertyObj = property;
    this.idProperty = property.id;
    this.idEntity = property.entityId;
    this.propertyForm.markAsPristine();
    this.refreshEntityMenu();
    this.isLoading = false;
    this.loadOpenChoice();
    this._router.navigate(['entity-manage', property.entityId, 'simple-property', property.id]);
    this.changeDetector.markForCheck();
  }

  /**
   * Get all entities excluding entityId for field weakreference
   * @private
   */
  private allEntityExcludingId() {
    if (!this.idEntity) return;
    this._httpEntitySrv.getAllEntityExcludingId(this.idEntity, [PUBLISH_ENTITY_STATUS])
      .subscribe({
        next: (response: IEntity[]) => {
          this.isLoading = false;
          this.allEntityForWeakreference = response;
        },
        error: (error: any) => {
          this.isLoading = false;
          // visualizzazione errore gestito nel service
        }
      });
  }

  /**
   * Compare for entity selection
   * @param {IEntity} recordDataSet
   * @param {any} recordForm
   */
  compareEntities = (recordDataSet: IEntity, recordForm: any): boolean => {
    return recordDataSet.id === recordForm.id;
  }

  /**
   * Get rule
   * @private
   */
  private getRule() {
    this._httpRuleSrv.getAllRule(this.valuesRule)
      .subscribe({
        next: (response: IRule[]) => {
          this.ruleList = response;
        },
        error(error: any) {
          // visualizzazione errore gestito nel service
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

  /**
   * Create subscription for vlue changes form
   * @private
   */
  private createSubscriptionValueChanges(): void {
    // Subscription Value Changes Type
    this.typeChangeSub = this.propertyForm.get('type')?.valueChanges.subscribe((selectedType: string) => {

      this.filteredTypeConfig = this.config[this.propertyForm.get('type').value];

      this.propertyForm.get('option').reset(this.propertyOption.NONE);

      // set validators
      // placeholder validator
      if (this.filteredTypeConfig.placeholder) {
        this.propertyForm.get('placeholderIT')?.setValidators(Validators.required);
        this.propertyForm.get('placeholderEN')?.setValidators(Validators.required);
      } else {
        this.propertyForm.get('placeholderIT')?.clearValidators();
        this.propertyForm.get('placeholderEN')?.clearValidators();
      }

      // pattern data validator
      if (!!this.filteredTypeConfig.patterndate && this.filteredTypeConfig.patterndate.length > 0) {
        this.propertyForm.get('datePattern')?.setValidators(Validators.required);
      } else {
        this.propertyForm.get('datePattern')?.clearValidators();
      }

      // Entity Reference validator
      if (!this.filteredTypeConfig.entityType) {
        this.clearEntityReferenceList();
      }

      this.propertyForm.updateValueAndValidity();
    });

    // Subscription Value Changes Option
    this.optionChangeSub = this.propertyForm.get('option')?.valueChanges.subscribe((selectedType: string) => {

      this.propertyForm.get('widget').reset();
      this.propertyForm.get('stringValue').reset();
      this.propertyForm.get('ruleValueId').reset();
      this.propertyForm.get('stringValue')?.clearValidators();
      this.propertyForm.get('ruleValueId')?.clearValidators();
      this.propertyForm.get('stringValue')?.updateValueAndValidity({onlySelf: true});
      this.propertyForm.get('ruleValueId')?.updateValueAndValidity({onlySelf: true});

      // set validators
      if (selectedType === this.propertyOption.STRING) {
        this.propertyForm.get('stringValue')?.setValidators(Validators.required);
        this.propertyForm.get('stringValue')?.updateValueAndValidity({onlySelf: true});
      } else if (selectedType === this.propertyOption.RULE) {
        this.propertyForm.get('ruleValueId')?.setValidators(Validators.required);
        this.propertyForm.get('ruleValueId')?.updateValueAndValidity({onlySelf: true});
      }
      this.propertyForm.updateValueAndValidity();
    });
  }

  /**
   * Get reference type
   */
  get entityReferenceList(): FormArray {
    return this.propertyForm.get('entityReferenceList') as FormArray;
  }

  /**
   * Create reference block
   * @private
   */
  private createReferenceTypeGroup(): FormGroup {
    return this._fb.group({
      entityReferencedId: [null, Validators.required],
      includeDiscendant: [false]
    });
  }

  /**
   * Add reference type
   */
  addReferenceType(): void {
    this.entityReferenceList.push(this.createReferenceTypeGroup());
  }

  /**
   * Remove reference type
   */
  removeReferenceType(index: number): void {
    this.entityReferenceList.removeAt(index);
  }

  /**
   * clear validators for reference list formArray
   * @private
   */
  private clearEntityReferenceList(): void {
    const arr = this.entityReferenceList;

    while (arr.length > 0) {
      arr.removeAt(0);
    }

    arr.clearValidators();
    arr.updateValueAndValidity();
  }
}
