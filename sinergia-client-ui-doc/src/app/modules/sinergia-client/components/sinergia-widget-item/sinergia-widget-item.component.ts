import {SinergiaBreadcrumbService} from '../../services/sinergia-breadcrumb.service';
import {Component, ComponentRef, ElementRef, OnDestroy, OnInit, ViewChild, ViewEncapsulation} from '@angular/core';
import {UntypedFormControl, UntypedFormGroup} from '@angular/forms';
import {Location} from '@angular/common';
import {animate, state, style, transition, trigger} from '@angular/animations';
import {MatTabGroup} from '@angular/material/tabs';
import {MatSelect, MatSelectChange} from '@angular/material/select';
import {MatDialog} from '@angular/material/dialog';

// component
import {SinergiaItemTagComponent} from './components/sinergia-item-tag/sinergia-item-tag.component';
import {SinergiaItemWorkflowChartComponent} from './components/sinergia-item-workflow-chart/sinergia-item-workflow-chart.component';
import {SinergiaWidgetAssignCollaboratorComponent} from './components/sinergia-widget-assign-collaborator/sinergia-widget-assign-collaborator.component';

// services
import {SinergiaWidgetItemHttpService} from './services/sinergia-widget-item-http.service';
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaCommonHttpService} from '../../../sinergia-common/services/sinergia-common-http.service';
import {SinergiaTagsListsManageService} from './components/sinergia-item-tag/services/sinergia-tags-lists-manage.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaClientHttpService, SinergiaClientManageViewHeaderService, SinergiaClientService} from '../../services';
import {SinergiaAssignHttpService} from './components/sinergia-widget-assign-collaborator/services/sinergia-assign-http.service';
import {SinergiaSdkService} from '../../../sinergia-common/services/sinergia-sdk.service';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';
import {WidgetItemService} from './services/widget-item.service';
import {workflowStateRefresh} from './services/workflow-state-refresh';
import {SinergiaFormValidationService} from '../../../sinergia-common/services/sinergia-form-validation.service';
import {SinergiaFormCollectionService} from '../../../sinergia-common/services/sinergia-form-collection.service';
import {SinergiaWindowOnresizeService} from '../../../sinergia-common/services/sinergia-window-onresize.service';
import {SinergiaLookupUtilityService} from '../../../sinergia-common/components/sinergia-form-wrappers/components/sinergia-lookup/services/sinergia-lookup-utility.service';
import {SinergiaWidgetEntityService} from '../sinergia-widget-entity/services/sinergia-widget-entity.service';

// models
import {
  IComponentConfig, IEntityComponent, IEntityComponentCollection, IItem, IItemAction, IItemActions, IItemInfo,
  IMultilingual, IPermissions, ISubscriptionCollection, ITag} from '../../../../models';

// const
import {IMPORTED_ACTIONS_TYPE, IMPORTED_ACTIONS_TYPE_POST_ACTION, IMPORTED_ACTIONS_TYPE_PRE_ACTION, ITEM_HEADER_FIELDS, NAME_ENTITY_SEARCH_RESULT, NAME_PERMISSION_TAG_SYSTEM, Z_INFO_WORKFLOW_CHART_DIALOG_CONFIG,
  Z_ITEM_ASSIGN_COLLABORATOR_DIALOG_CONFIG, Z_ITEM_TAGS_DIALOG_CONFIG} from '../../config/config';
import {ERROR_MESSAGE_DISCREPANCY_DATA, FAIL_ERROR_EXECUTE_ACTIONS, FAIL_ERROR_PERMISSION_ITEM} from '../../../sinergia-common/config/config';
import {LOOKUP_CREATE_NEW_PATH, Z_BUTTON_BACK_ITEM} from '../../../../config/config';

// ext lib
import {keyBy, cloneDeep, isEqual} from 'lodash';
import {filter} from 'rxjs/operators';
import {noop} from 'rxjs';

@Component({
  selector: 'sinergia-widget-item',
  templateUrl: './sinergia-widget-item.component.html',
  styleUrls: ['./sinergia-widget-item.component.scss'],
  animations: [
    // Animation for button rotation
    trigger('rotatedState', [
      state('default', style({ transform: 'rotate(0)' })),
      state('rotated', style({ transform: 'rotate(-180deg)' })),
      transition('rotated => default', animate('400ms ease-out')),
      transition('default => rotated', animate('400ms ease-in'))
    ])
  ],
  encapsulation: ViewEncapsulation.None  // Disabilita l'incapsulamento
})
export class SinergiaWidgetItemComponent implements OnInit, OnDestroy {

  // Button to open multi tag accordion
  state: string = 'default';
  rotate() {
    this.state = (this.state === 'default' ? 'rotated' : 'default');
  }

  @ViewChild(MatTabGroup) tabGroup: MatTabGroup;
  // select with item actions
  @ViewChild('actionSelect') actionSelect: MatSelect;
  //
  @ViewChild('itemContainer',  { read: ElementRef }) itemContainer: ElementRef;

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // language
  language: string;
  // spinner flag
  isLoading: boolean;
  // global spinner flag
  hideSpinner: boolean;
  // seleted tab
  selectedTab: number;
  showDocumentsTab = false;

  // item header form
  sinergiaForm: UntypedFormGroup;
  titleFormControl: UntypedFormControl;
  // fields config
  itemHeaderFormFieldsConfig: IEntityComponent[];
  // fields references
  itemHeaderFormFieldsCmptRef: ComponentRef<any>[];
  // form fields
  itemHeaderFields: string[];

  // ITEM
  // collection of the info for the item (config & data)
  item: IItemInfo;
  // item's actions
  itemActions: IItemActions;
  // form - item header properties config
  itemHeaderPropConfig: IEntityComponentCollection;

  // mange view sidenav related
  isViewSidenavRelated: boolean;

  // permission on structuredNotes addable, visible, removable
  permissionTags: IPermissions;

  // imported code
  importedCode: any; // imported code ->  nameAction/nameProperty -> code type -> function
                                          // acSave / title       -> postAction/preAction -> ...
  // var for importedCode to check execute action from entityTable
  executeFromItem = true;

  // Hide sidenav
  screenWidth: number;
  itemSync: any;

  // Accordion TAG
  accordionTag: boolean;
  tagList: ITag[];

  /**
   * Widget items - view details of the item: details, assets, history
   * @constructor
   * @param {Location} _location
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {MatDialog} _matDialog
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaClientHttpService} _zClientHttpSrv
   * @param {SinergiaWidgetItemHttpService} _zItemHttpSrv
   * @param {SinergiaCommonHttpService} _zCommonHttpSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaTagsListsManageService} _zTagsListManageSrv
   * @param {SinergiaClientManageViewHeaderService} _zViewHeaderSvr
   * @param {SinergiaAssignHttpService} _zAssignHttpSrv
   * @param {SinergiaSdkService} _zSdkSrv
   * @param {SinergiaClientService} _zClientSrv
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner
   * @param {WidgetItemService} _zItemSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaFormCollectionService} _zFormCollectionSrv
   * @param {SinergiaWindowOnresizeService} _zWindowOnResizeSrv
   * @param {SinergiaLookupUtilityService} _zLookupUtilitySrv
   * @param {SinergiaWidgetEntityService} _zWEntitySrv
   */
  constructor(private _location: Location,
              private _zStoreSrv: SinergiaStoreService,
              private _matDialog: MatDialog,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zClientHttpSrv: SinergiaClientHttpService,
              private _zItemHttpSrv: SinergiaWidgetItemHttpService,
              private _zCommonHttpSrv: SinergiaCommonHttpService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zTagsListManageSrv: SinergiaTagsListsManageService,
              private _zViewHeaderSvr: SinergiaClientManageViewHeaderService,
              private _zAssignHttpSrv: SinergiaAssignHttpService,
              private _zSdkSrv: SinergiaSdkService, // utilizzato a livello di pre/post execution action
              private _zClientSrv: SinergiaClientService,
              private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService,
              private _zItemSrv: WidgetItemService,
              private _zFormValidationSrv: SinergiaFormValidationService,
              private _zFormCollectionSrv: SinergiaFormCollectionService,
              private _zWindowOnResizeSrv: SinergiaWindowOnresizeService,
              private _zLookupUtilitySrv: SinergiaLookupUtilityService,
              private _zWEntitySrv: SinergiaWidgetEntityService,
              private _zBreadcrumbSrv: SinergiaBreadcrumbService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    // get current language
    this.language = this._zLocaleSrv.getCurrentLanguage();
    this.selectedTab = 0;
    this.isLoading = false;
    this.hideSpinner = true;

    // init header form
    this.itemHeaderFields = [];
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup();
    this.accordionTag = false;

    // item
    this.item = {
      id: undefined,          // item id
      config: undefined,      // entity config
      buffer: undefined,      // original item data
      details: undefined,     // current item data
      tags: undefined,        // item tags
      entityName: undefined   // item entity name
    };
    this.itemHeaderPropConfig = {} as IEntityComponentCollection; // Header form properties config
    this.itemActions = {} as IItemActions;

    // init component references
    this.itemHeaderFormFieldsCmptRef = [];

    // manage view of sidenav related items
    this.isViewSidenavRelated = false;

    // init imported code
    this.importedCode = {};

    // hide sidenav in mobile
    this.screenWidth = window.innerWidth;
    this.subscriptionCollection.windowOnResize =
      this._zWindowOnResizeSrv.getWindowOnResize$()
        .subscribe(responce => {
          // set screenWidth on screen size change
          this.screenWidth = window.innerWidth;
        });

    // get tag list for user and for item
    this.getTagsAll();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.subscriptionCollection.fullPageSpinner =
      this._zCheckViewSpinner.getViewSpinnerFullPage$()
        .subscribe(responce => {
          this.hideSpinner = !responce;
        });

    // set condition for view spinner
    this.isLoading = true;

    // subscription to receive idItem
    this.subscriptionCollection.getItemId =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'itemState', 'id'])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (response: string) => {

          // TODO replace with Promice
          this.itemSync = {
            item: false,
            config: false
          };

          // get entity name
          this.item.entityName = this._zStoreSrv.getItemState('entityName') as string;

          // check if origin & current are undefined, if undefined continue
          let itemState = this._zStoreSrv.getItemState('itemStore');

          // current viene modificato al qualsiasi modifica dell'item (permissions compresi). Original modifico solo permissions & actions, non data.
          if (!!itemState?.current || !!itemState?.original) {
            this.item.id = response;
            // Reload both the item response and the entity configuration. The store can
            // contain an older snapshot of permissions/configuration after an entity update.
            // loadItemFromItemState() still restores unsaved data for the same jcrUUID.
            this.getItemConfig();
            return;
          }

          // response 'create_new' -> questo caso si verifica quando mi trovo in creazione di item referenced
          // al primo accesso itemId sempre = undefined
          // dopo esecuzione dell'azione viene settato itemId -> la response risulterà sempre !== 'create_new'
          if (!!this.item.id && response === 'create_new') {
            return;
          }

          if (response === 'create_new_sdk') {
            response = 'create_new';
          }

          this.item.id = response;
          this.getItemConfig();
        });

    // sottoscrizione per aggiornamento lista tag associati all'Item
    this.subscriptionCollection.getItemAllTags =
      this._zTagsListManageSrv.getItemTagsList$()
        .subscribe(tag => {
          this.getItemAllTags();
        });

    // subscription form getSelectedTab
    this.subscriptionCollection.getSelectedTab =
      this._zItemSrv.getselectedTab$()
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (response: number) => {
          this.selectedTab = response;
        });

    // @override
    this._zLookupUtilitySrv.getAdditionalConfig = this._zWEntitySrv.getEntityConfiguration.bind(this._zWEntitySrv);

    this.subscriptionCollection.workflowStateRefresh = workflowStateRefresh(
      () => !this.isLoading && this.item?.id && this.hasWorkflowInstance() ? this.item : null,
      (id, entityName) => this._zItemHttpSrv.getItemDetails(id, entityName),
      () => console.warn('Impossibile aggiornare lo stato workflow; nuovo tentativo automatico.')
    ).subscribe();
  }

  ngOnDestroy(): void {
    // salvare nello store lo stato di consultation delle form
    if (!!this.sinergiaForm && !!this.item?.buffer) {
      this.setConsultationItemForm();
    }

    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Synchronize Processing
   */
  synchronizeProcessing(): void {
    if (!!this.itemSync.item && this.itemSync.config) {
      if (this.item.id === 'create_new') {
        // get jcrUUID of item from which I come, if exist
        const jcrUUIDOrigin = this._zStoreSrv.getItemStateParentItem('jcrUUIDOrigin');
        // get textOrigin of item from which I come, if exist
        const textOrigin = this._zStoreSrv.getItemStateParentItem('textOrigin');
        // get sinergiaParentId of the hierarchy folder this item is being created into, if exist
        const sinergiaParentId = this._zStoreSrv.getItemStateParentItem('sinergiaParentId');

        // this answer gives us permissions and item new actions, data has property with values null
        this._zItemHttpSrv.getNewItemPropertiesConfig(this.item.entityName, this.item.config.containerJcrUUID, {jcrUUIDOrigin, textOrigin, sinergiaParentId})
          .subscribe((item: IItem) => {
              // set item buffer
              this.item.buffer = item;
              // load item data from itemState
              this.item.details = this.loadItemFromItemState();

              this.processItemConfig();
            },
            error => {
              this.isLoading = false;
            });
      }
      else {
        // Controllo inserito dallo sviluppo per la navigazione da post-execution dell'imported code JS
        // gestione dell'errore nell'invio di dati non corretti da parte del Delivery
        // se entityName passato come parametro di navigazione (servizio executeNavigation del sdkService)
        // non corrisponde all'entityName dell'item
        if(this.itemSync.item.data.entityJcrName !== this.item.entityName) {
          this._zUtilitiesSrv.viewSnackBar('info', ERROR_MESSAGE_DISCREPANCY_DATA);
        }

        // get item config
        const entityName = this.itemSync.item.data.entityJcrName;
        this.item.config = this._zStoreSrv.getEntityConfig(entityName);
        if (!this.item.config) {
          this.item.config = this._zStoreSrv.getWidgetConfig(entityName);
        }

        // set value boolean
        const booleanFields =
          this.item.config.entityComponentList
              .filter(elem => elem.type === 'boolean' && this.itemSync.item.permissions.visible.includes(elem.name));

        // adapt data to form
        this._zFormValidationSrv.adaptDataToForm(this.item.config.entityComponentList, this.itemSync.item.data);

        // set value for autocomplete fields not related
        const autocompleteFields =
          this.item.config.entityComponentList
            .filter(elem => elem?.entityComponentWidget?.type === 'autocomplete' &&
              this.itemSync.item.permissions.visible.includes(elem.name));

        // transformare campi'autocomplete' da key in {key,value}
        // se tipi complessi (weakreference) key = {jcruuid, repr...} => value = key.repr
        // se tipi semplici (stringhe, numeri) key = valore => value = {it: key, en: key}
        for (const field of autocompleteFields) {
          if (field.multeplicity === 1) {
            if (!field.entityComponentRelated) { // se non è related (structured)
              if (!!this.itemSync.item.data[field.name] && !(Array.isArray(this.itemSync.item.data[field.name]) && this.itemSync.item.data[field.name].length === 0)) {
                if (typeof this.itemSync.item.data[field.name] === 'object') {

                  if (Array.isArray(this.itemSync.item.data[field.name])) {
                    let adaptValue = [];
                    for (let elem of this.itemSync.item.data[field.name]) {
                      if (typeof elem === 'object') {

                        // se già correttamente valorizzato (cu: se recupero il current da store)
                        if(!!elem.key && !!elem.value) {
                          adaptValue.push(elem);
                          continue;
                        }

                        elem = {
                          key: elem,
                          value: elem.repr
                        };
                      } else {
                        elem = {
                          key: elem,
                          value: {it: elem, en: elem}
                        };
                      }
                      adaptValue.push(elem);
                    }

                    this.itemSync.item.data[field.name] = adaptValue;
                  }
                  else {
                    this.itemSync.item.data[field.name] = {
                      key: this.itemSync.item.data[field.name],
                      value: this.itemSync.item.data[field.name].repr
                    };
                  }

                }
                else {
                  this.itemSync.item.data[field.name] = {
                    key: this.itemSync.item.data[field.name],
                    value: {it: this.itemSync.item.data[field.name], en: this.itemSync.item.data[field.name]}
                  };

                }
              }
            }
            else { // se è related
              // @ts-ignore
              const recordsParentField = this.itemSync.item.data[field.entityComponentRelated.name];
              for (const record of recordsParentField) {
                if (!!record[field.name]) {
                  record[field.name] = {
                    key: record[field.name],
                    value: record[field.name]?.repr
                  };
                }
              }
            }
          } else {
            if (this.itemSync.item.data[field.name]?.length !== 0) {
              let modifyValue = [];
              if (!field.entityComponentRelated) { // se non è related (structured)
                for (let elem of this.itemSync.item.data[field.name]) {
                  if (typeof elem === 'object') {

                    // se già correttamente valorizzato (cu: se recupero il current da store)
                    if(!!elem.key && !!elem.value) {
                      modifyValue.push(elem);
                      continue;
                    }

                    elem = {
                      key: elem,
                      value: elem.repr
                    };
                  } else {
                    elem = {
                      key: elem,
                      value: {it: elem, en: elem}
                    };
                  }
                  modifyValue.push(elem);
                }
                this.itemSync.item.data[field.name] = modifyValue;
              }
              else { // se è related
                // @ts-ignore
                const recordsParentField = this.itemSync.item.data[field.entityComponentRelated.name];
                for (let record of recordsParentField) {
                  for (let value of record[field.name]) {
                    if (typeof value === 'object') {

                      // se già correttamente valorizzato (cu: se recupero il current da store)
                      if(!!value.key && !!value.value) {
                        modifyValue.push(value);
                        continue;
                      }

                      value = {
                        key: value,
                        value: value.repr
                      };
                    } else {
                      value = {
                        key: value,
                        value: {it: value, en: value}
                      };
                    }
                    modifyValue.push(value);
                  }
                  record[field.name] = modifyValue;
                  modifyValue = [];
                }
              }
            }
          }
        }

        // set item buffer
        this.item.buffer = cloneDeep(this.itemSync.item);
        // load item data from itemState
        this.item.details = this.loadItemFromItemState();

        // process the configuration, permissions may vary from state to state
        this.processItemConfig();

        // get Item All Tags
        if (!!this.permissionTags.visible && !!this.item.details.data.jcrUUID) {
          // get all tags for item
          this.getItemAllTags();
        }
      }

      // set condition stop view spinner
      this.isLoading = false;
    }
  }

  /**
   * Get item tags
   */
  getItemAllTags(): void {
    // do rest for results
    this.subscriptionCollection.getItemAllTags =
      this._zItemHttpSrv.getItemAllTags(this.item.id)
        .subscribe((response: ITag[]) => {
          this.item.tags = response;
        });
  }

  // ITEM CONFIG PROCESSING //////////////////////////////////////////////
  /**
   * Process item config
   */
  async getItemConfig(): Promise<void> {
    const wasDocumentsTabVisible = this.showDocumentsTab;
    this.showDocumentsTab = false;
    // case of the create new
    if (this.item.id === 'create_new') {

      // set opened sidenav for related close
      this.isViewSidenavRelated = false;

      this.itemSync.item = true;
      this.synchronizeProcessing();
    } else {
      // get item
      this.getItemDetails();
    }

    // default permission
    this.permissionTags = {
      addable: false,
      removable: false,
      visible: false,
      writable: false
    };

    /* CONFIG */

    // Always refresh the entity configuration before rendering a persisted item.
    // The initial client configuration is cached for the session and can otherwise
    // omit fields or flags added after an item was created.
    this.item.config = this._zStoreSrv.getEntityConfig(this.item.entityName);
    await this.refreshCurrentEntityConfig();
    this.item.config = this._zStoreSrv.getEntityConfig(this.item.entityName);

    if (!this.item.config) {
      await this.getMissingEntities([this.item.entityName]);
    }

    // entityName referenced
    let missingEntities = [];
    // configurations of the embedded assets: they are loaded apart because a failure
    // must not prevent the item from being opened
    const missingAssetEntities = [];
    for (let property of this.item.config.entityComponentList) {
      let entities = [];
      if (!!property.entityComponentWidget?.type
            && ['lookupSingle', 'lookupMultiple'].includes(property.entityComponentWidget.type)
            && !!property.entityComponentFormConfig?.additionalData
            && !property.additionalFieldsConfig?.hiddenCreateAction) {

        // Always reload the referenced entities too: the cached session configuration
        // can carry labels and flags changed in Admin after it was loaded.
        entities = property.entityComponentFormConfig.additionalData.split(',');
        missingEntities
          .push(
            ...entities
              .filter(entity => !!entity && !missingEntities.includes(entity))
          );
      }

      // Embedded assets are contained entities: their own configuration drives the
      // upload panel on the form and is not part of the widgets configuration.
      if (property.componentType === 'containedEntity'
            && property.type === 'asset'
            && !missingAssetEntities.includes(property.name)
            && !this._zStoreSrv.getEntityConfig(property.name)
            && !this._zStoreSrv.getWidgetConfig(property.name)) {
        missingAssetEntities.push(property.name);
      }
    }

    if (!this.item.config) {
      missingEntities.push(this.item.entityName);
    }

    if (missingEntities.length > 0) {
      // get missing entity
      await this.getMissingEntities(missingEntities);
    }

    if (missingAssetEntities.length > 0) {
      await this.getMissingAssetEntities(missingAssetEntities);
    }

    const hasDocuments = this.item.config?.hasEmbeddedSinergiaDocContent === true;
    this.showDocumentsTab = hasDocuments;
    // The selected tab is stored as a numeric index. When the middle tab appears
    // or disappears, an old index would select another tab (or no tab at all).
    if ((wasDocumentsTabVisible !== hasDocuments && this.selectedTab > 0)
          || (!hasDocuments && this.selectedTab > 1)) {
      this.selectedTab = 0;
      this._zItemSrv.setselectedTab$(0);
    }

    this.itemSync.config = true;
    // add entity on tab as external
    this.addEntityOnTab();
    this.synchronizeProcessing();
  }

  /**
   * Add entity on tab
   */
  addEntityOnTab(): void {
    // Folder children may be absent from the initial app catalog. Their entity
    // configuration has already been loaded before this method is called.
    const initEntity = this._zStoreSrv.getClientInitConfig('entities')
      ?.find(elem => elem.key === this.item.entityName);
    const entityConfig = this.item.config;

    // check if the entity is 'temporary' and must be added on tab
    this._zClientSrv.addExternalEntity({
        key: this.item.entityName,
        labelMultilingual: initEntity?.labelMultilingual ?? entityConfig.labelMultilingual,
        type: initEntity?.type ?? 'entity',
        sinergiaFolder: initEntity?.sinergiaFolder ?? entityConfig.sinergiaFolder
      }
    );
  }

  /**
   * Get item Details
   */
  getItemDetails(): void {
    // set condition for view spinner
    this.isLoading = true;
    const currentState = this._zStoreSrv.getClientState('current');

    // do rest for results
    this.subscriptionCollection.getItemDetails =
      this._zItemHttpSrv.getItemDetails(this.item.id, this.item.entityName)
        .subscribe((response: IItem) => {
            this.itemSync.item = response;
            this.synchronizeProcessing();
          },
          (err) => {
            // set condition stop view spinner
            this.isLoading = false;

            // se activePath === 'lookup-create-new' riabilito la visualizzazione della header
            if (currentState?.activePath === LOOKUP_CREATE_NEW_PATH) {
              this._zViewHeaderSvr.setViewHeaderApp(true);
            }
            this._location.back();
          }
        );
  }

  /**
   * Process/get item configuration for item header (form & actions)
   */
  /**
   * True when the item's entity is marked as a navigable container (folder) in Admin UI.
   * Purely declarative for now: it only drives the visual distinction in the header,
   * no runtime relation/navigation between items is implemented yet.
   * Always compared with === true: legacy/mock entity configs may not carry the field at all.
   */
  get isFolderEntity(): boolean {
    return this.item?.config?.sinergiaFolder === true;
  }

  processItemConfig(): void {
    // set  item header fields
    this.itemHeaderFields = ITEM_HEADER_FIELDS;

    // get config of item header form property
    this.itemHeaderFormFieldsConfig =
      this.item.config.entityComponentList
        .filter(elem => this.item.details.permissions.visible.includes(elem.name) && this.itemHeaderFields.includes(elem.name))
        .map(elem => {
          elem.permissions = this._zFormValidationSrv.setPropertyPermissions(elem.name, this.item.details.permissions);
          return elem;
        });

    // init form
    if (this.itemHeaderFormFieldsConfig.length !== 0) {
      /** add controll and set disables for fieldList*/
      for (const fieldConfig of this.itemHeaderFormFieldsConfig) {
        let disabled =
          fieldConfig.multeplicity > 1 ? !fieldConfig.permissions.addable : !fieldConfig.permissions.writable;

        // add form-control-name to the form
        this._zUtilitiesSrv.addFormControl(this.sinergiaForm, fieldConfig.name, disabled);
        this.titleFormControl = this.sinergiaForm.controls['title'] as UntypedFormControl;
        if (fieldConfig.name === 'title' && !!this.titleFormControl) {
          // il percorso (breadcrumb) mostra il titolo dell'istanza aperta
          this._zBreadcrumbSrv.setLeafLabel(this.titleFormControl.value);
          this.subscriptionCollection.breadcrumbTitle?.unsubscribe();
          this.subscriptionCollection.breadcrumbTitle =
            this.titleFormControl.valueChanges.subscribe(value => this._zBreadcrumbSrv.setLeafLabel(value));
        }
      }
    }

    for (const field of this.itemHeaderFormFieldsConfig) {
      if (!field.entityComponentFormConfig || !field.entityComponentFormConfig.labelMultilingual) {
        field.entityComponentFormConfig = {} as IComponentConfig;
        field.entityComponentFormConfig.labelMultilingual =  field.labelMultilingual;
        field.entityComponentFormConfig.placeholderMultilingual = field.labelMultilingual;
      }
    }

    // update itemHeaderFields list (if some field isn't visible)
    const tmpihpcNames = this.itemHeaderFormFieldsConfig.map(elem => elem.name);
    this.itemHeaderFields = this.itemHeaderFields.filter(elem => tmpihpcNames.includes(elem));

    // set values of the header form
    for (const field of this.itemHeaderFields) {
      this.sinergiaForm.get(field).setValue(this.item.details.data[field]);
    }

    this.itemHeaderPropConfig = keyBy(this.itemHeaderFormFieldsConfig, 'name');

    // actions
    this.itemActions.individuals =
      this.item.details.actions
        .filter(elem => elem.system);

    this.itemActions.generals =
      this.item.details.actions
        .filter(elem => !elem.system);

    this.itemActions.individuals.splice(0, 0, Z_BUTTON_BACK_ITEM);

    // set permission on Tags
    this.permissionTags = this._zFormValidationSrv.setPropertyPermissions(NAME_PERMISSION_TAG_SYSTEM, this.item.details.permissions);

    // set importedCode for item Action
    this.setImportedCodeAction();
  }
  // ITEM CONFIG PROCESSING - end ////////////////////////////////////////

  /**
   * Restore Item data form store
   * @return {IItem} item data from ItemState
   */
  loadItemFromItemState(): IItem {
    // set item in store original
    this._zStoreSrv.setItemStore('original', this.item.buffer);
    const itemState = this._zStoreSrv.getItemStore('current');
    const itemDtls = cloneDeep(this.item.buffer);

    // get permissionsForm from the store
    const permissions = this._zStoreSrv.getItemState('formPermissions');
    if (permissions !== undefined) {
      for (const permission of Object.keys(permissions)) {
        if (!permissions[permission]) {
          itemDtls.permissions[permission] = [];
        }
      }
    }

    // get actionsForm from the store
    const actions = this._zStoreSrv.getItemState('formActions');
    if (actions !== undefined) {
      itemDtls.actions = actions;
    }

    if (!!itemState) {
      if (itemDtls.data.jcrUUID === itemState.data.jcrUUID) {
        itemDtls.data = itemState.data;
      } else {
        this._zStoreSrv.setItemStore('current', undefined);
      }
    }

    // get list delle lookup modificate da getBufferItemReferencedInfo(getBufferItemInfo) e add in itemDtls
    this.getLookupValueBuffer(itemDtls);
    this._zStoreSrv.setItemStore('current', itemDtls);

    return itemDtls;
  }

  /**
   * Restore lookup value from BufferItemInfo and push into itemDtls
   * @param {IItem} itemDtls
   */
  getLookupValueBuffer(itemDtls: IItem): void {
    // get writable lookup fields
    const lookupFieldsWritable =
      this.item.config.entityComponentList
        .filter(elem =>
          elem.entityComponentWidget?.type.includes('lookup') &&
          !!elem.entityComponentFormConfig &&
          itemDtls.permissions.writable.includes(elem.name));

    let bufferDataLookup = {};
    for (const field of lookupFieldsWritable) {
      // entityName lookup
      let entityNameLookup = field.name + '_' + this.item.buffer.data.entityJcrName;

      // get record selected in advanced list lookup for nomeProperty_entityNameEntity
      let dataTmp = this._zStoreSrv.getBufferItemReferencedInfo(entityNameLookup);

      if (!dataTmp) {
        // entityName lookup from advanced serch lookup nomeProperty_searchResult for multi entities
        entityNameLookup = field.name + '_' + NAME_ENTITY_SEARCH_RESULT;
        dataTmp = this._zStoreSrv.getBufferItemReferencedInfo(entityNameLookup);
      }

      if (!!dataTmp) {
        // set buffer data lookup selected in advanced view list
        bufferDataLookup = {[field.name]: dataTmp};

        // multeplicity === 1 -> overwrite the value
        if (field.multeplicity === 1) {
          if (['lookupSingle', 'lookupMultiple'].includes(field.entityComponentWidget.type)) {
            itemDtls.data[field.name] = bufferDataLookup[field.name];
          }
          else if (['lookupSingleCopy'].includes(field.entityComponentWidget.type)) {
            itemDtls.data[field.name] = [{
              repr: bufferDataLookup[field.name].repr[this.language],
              isNew: true
            }];
          }
          else if (['lookupMultipleCopy'].includes(field.entityComponentWidget.type)) {

            const lookupMultipleCopy =
              this.item.config.entityComponentList
                .filter(prop =>
                  prop.componentType === 'property' &&
                  prop.idComponentRelated === field.id
                );

            // costruisco nuovo oggetto mappato con key => entityFormConfig.additionalData se esiste
            const value = {} as any;
            for (const formField of lookupMultipleCopy) {
              if (!!formField.entityComponentFormConfig?.additionalData) {
                if (typeof bufferDataLookup[field.name][formField.entityComponentFormConfig.additionalData] === 'object' &&
                  !!bufferDataLookup[field.name][formField.entityComponentFormConfig.additionalData].repr) {
                  value[formField.name] = bufferDataLookup[field.name][formField.entityComponentFormConfig.additionalData].repr[this.language];
                }
                else {
                  value[formField.name] = bufferDataLookup[field.name][formField.entityComponentFormConfig.additionalData];
                }
              }
            }

            itemDtls.data[field.name] = [];
            // mark elem 'isNew'
            value.isNew = true;
            // set value into item property
            itemDtls.data[field.name] = itemDtls.data[field.name].concat(value);
          }
        }
        else {
          // multeplicity > 1 -> verify is elements is already contained into itemDtls
          for (const selected of bufferDataLookup[field.name]) {

            if (['lookupSingle', 'lookupMultiple'].includes(field.entityComponentWidget.type)) {
              if (itemDtls.data[field.name].length === 0) {
                itemDtls.data[field.name].push(selected);
              } else {
                this.verifyNoDuplicatesLookupValue(selected, itemDtls.data[field.name], 'reference');
              }
            } else if (['lookupSingleCopy'].includes(field.entityComponentWidget.type)) {

              const tmpData = [];
              // map dell'item con object {repr, isNew}
              for (const value of itemDtls.data[field.name]) {
                if (typeof value === 'string') {
                  tmpData.push({
                    repr: value,
                    isNew: false
                  });
                }
                else {
                  tmpData.push(value);
                }
              }
              // check for duplicates
              this.verifyNoDuplicatesLookupValue(selected, tmpData, 'singleCopy');

              itemDtls.data[field.name] = tmpData;
            }
            else if (['lookupMultipleCopy'].includes(field.entityComponentWidget.type)) {
              const lookupMultipleCopy =
                this.item.config.entityComponentList
                  .filter(prop =>
                    prop.componentType === 'property' &&
                    prop.idComponentRelated === field.id
                  );
              // costruisco nuovo oggetto mappato con key => entityFormConfig.additionalData se esiste
              const valueToCompare = {} as any;
              for (const formField of lookupMultipleCopy) {
                if (!!formField.entityComponentFormConfig?.additionalData) {
                  if (!!selected[formField.entityComponentFormConfig.additionalData] &&
                    typeof selected[formField.entityComponentFormConfig.additionalData] === 'object' &&
                    !!selected[formField.entityComponentFormConfig.additionalData].repr) {
                    valueToCompare[formField.name] = selected[formField.entityComponentFormConfig.additionalData].repr[this.language];
                  }
                  else {
                    valueToCompare[formField.name] = selected[formField.entityComponentFormConfig.additionalData];
                  }
                }
              }

              // check for duplicates
              const list = cloneDeep(itemDtls.data[field.name]);
              let alreadyExists = false;
              // delete structuredJcrUUID and isNew for comparison
              for (const element of list) {
                if (!!element.structuredJcrUUID) {
                  delete element.structuredJcrUUID;
                }
                if (!!element.isNew) {
                  delete element.isNew;
                }
                if (isEqual(element, valueToCompare)) {
                  alreadyExists = true;
                  break;
                }
              }
              // add elem to the list
              if (!alreadyExists) {
                // mark elem 'isNew'
                valueToCompare.isNew = true;
                itemDtls.data[field.name].push(valueToCompare);
              }
            }
          }
        }
      }
    }
  }

  /**
   * Verify No Duplicates Lookup Value
   * @param {any} elemToCompare - value to insert
   * @param {any} list - list of already selected for lookup
   * @param {string} typeVerify - reference compare jcrUUID, singleCopy compare repr
   */
  verifyNoDuplicatesLookupValue(elemToCompare: any, list: any, typeVerify: string): void {

    // check element already present in the list
    for (const dataElem of list) {
      // elemento gia presente nella lista
      if (typeVerify === 'reference' && isEqual(dataElem.jcrUUID, elemToCompare.jcrUUID)) {
        return;
      }
      else if (typeVerify === 'singleCopy' && isEqual(dataElem.repr, elemToCompare.repr[this.language])){
        return;
      }
    }
    // add elem to the list
      // typeVerify === 'reference' all object
      // typeVerify === 'singleCopy' object type {repr,isNew}
    list.push(
      typeVerify === 'reference' ?
        elemToCompare :
        {
          repr: elemToCompare.repr[this.language],
          isNew: true
        }
    );
  }

    // ITEM ACTIONS ////////////////////////////////////////////////////////
  /**
   * Execute specific Action
   * @param {MatSelectChange | IItemAction} event
   */
  async executeAction(event: MatSelectChange | IItemAction = null): Promise<void> {
    let action: IItemAction;
    if (event instanceof MatSelectChange) {
      action = event.value;
    }
    else {
      action = event;
    }

    if (!action) {
      return;
    }

    // check if action is sinergia-client's
    if (action.system === undefined) {
      switch (action.name) {
        case 'back':
        case 'cancel':
          // set configuration for view header app
          this._zViewHeaderSvr.setViewHeaderApp(true);
          this._location.back();
          break;
        case 'reset':
          this.item.details = cloneDeep(this.item.buffer);
          // set item state undefined
          this._zStoreSrv.setItemStore('current', undefined);

          for (const field of this.itemHeaderFields) {
            this.sinergiaForm.get(field).setValue(this.item.details.data[field]);
          }

          this._zFormValidationSrv.setFormAsPristine(this.sinergiaForm);

          // set consultation to false
          this._zStoreSrv.setAssetsState('consultation',  false);

          // reset selected action
          if (!!this.actionSelect) {
            this.actionSelect.writeValue(undefined);
          }
          break;
      }
      return;
    }

    /** guard: item details may not yet be loaded (async) */
    if (!this.item.details?.data) {
      this.isLoading = false;
      return;
    }

    /** check validation */
    const key = 'item_' + (this.item.details.data.jcrUUID || this.item.details.data.entityJcrName || '');
    const properties = this._zFormCollectionSrv.getConfig(key);

    this._zFormValidationSrv.setFormAsValid(this.sinergiaForm);

    // check required
    let outcome = this._zFormValidationSrv.checkReqFormFieldValidity(this.sinergiaForm, properties, action.required);
    if (!outcome.result) {
      if (!!outcome.description.message) {
        this._zUtilitiesSrv.viewSnackBar('info', outcome.description.message);
      }

      // manage structure error list
      if (!!outcome.description.structureErrorList) {
        for (let prop of Object.keys(outcome.description.structureErrorList)) {
          if (outcome.description.structureErrorList[prop].length > 0) {
            this._zFormCollectionSrv.setStructureErrorList(key + '_' + prop, outcome.description.structureErrorList[prop]);
          }
        }
      }
    }

    // check validators
    this._zFormValidationSrv.checkFormValidity(this.sinergiaForm, properties);

    /** if forms aren't valid: stop */
    if (!(this.sinergiaForm.valid || (!this.sinergiaForm.valid && !this.sinergiaForm.invalid))) {
      // reset selected action
      if (!!this.actionSelect) {
        this.actionSelect.writeValue(undefined);
      }
      const errorMessage = cloneDeep(FAIL_ERROR_EXECUTE_ACTIONS);
      errorMessage.it = errorMessage.it.replace('{action}', action.labelMultilingual['it']);
      errorMessage.en = errorMessage.en.replace('{action}', action.labelMultilingual['en']);
      this._zUtilitiesSrv.viewSnackBar('error', errorMessage);
      return;
    }

    /**
     * Richiesta di conferma configurata sull'azione in Admin UI ("Messaggio di conferma").
     * Viene chiesta prima del preAction: se l'utente rinuncia non ha senso eseguire
     * alcuna preparazione.
     */
    if (!!action.confirmationMessage && action.confirmationMessage.trim() !== '') {
      let confermato = false;
      try {
        confermato = await this._zSdkSrv.openConfirmDialog(
          'sinergia-client.widget-item.title-confirm',
          action.confirmationMessage as any,
          'zs-bg-red'
        );
      } catch (error) {
        // Se la conferma non può essere mostrata l'azione non parte: su un'operazione
        // potenzialmente distruttiva è preferibile bloccare piuttosto che procedere
        // senza il consenso dell'utente.
        confermato = false;
      }

      if (!confermato) {
        // reset selected action
        if (!!this.actionSelect) {
          this.actionSelect.writeValue(undefined);
        }
        return;
      }
    }

    /** preExecution action */
    if (!!this.importedCode[action.name]) {
      if (typeof this.importedCode[action.name].preAction === 'function') {
        try {
          const preActionOutcome = await this.executeImportedCode(this.importedCode[action.name].preAction);
          // Un preAction che restituisce esattamente false annulla l'azione: è così che una
          // richiesta di conferma (openConfirmDialog) può fermare un'operazione distruttiva
          // prima che parta la chiamata al backend. Solo il valore false blocca, così i
          // preAction esistenti - che non restituiscono nulla o restituiscono dati - non cambiano
          // comportamento.
          if (preActionOutcome === false) {
            // reset selected action
            if (!!this.actionSelect) {
              this.actionSelect.writeValue(undefined);
            }
            return;
          }
        } catch (error) {
          noop();
        }
      }
    }

    // set condition for view spinner
    // Impostato dopo il preAction: se questo apre un dialog di conferma, lo spinner non deve
    // restare acceso dietro la finestra mentre l'utente decide.
    this.isLoading = true;

    /** Biuld payload for execute action */
    let itemPayload: any;
    const headerPayload = {} as any;

    try {
      // Do not partly normalize the editable item if preparation fails.
      itemPayload = cloneDeep(this._zStoreSrv.getItemStore('current'));
      if (!itemPayload?.data) {
        throw new Error('I dati da salvare non sono disponibili.');
      }
      this._zFormValidationSrv.processPayloadData(properties, itemPayload.data);

      // add containerJcrUUID
      headerPayload.containerJcrUUID = this.item.config.containerJcrUUID;
      headerPayload.actionName = action.name;
    } catch (error) {
      this.isLoading = false;
      this.actionSelect?.writeValue(undefined);
      this._zUtilitiesSrv.viewSnackBar('error', {
        it: `Impossibile preparare il salvataggio. ${error instanceof Error ? error.message : ''}`,
        en: 'Unable to prepare the item for saving. Check the field values and try again.'
      });
      return;
    }

    await this._zItemHttpSrv.getItemsAction(headerPayload, itemPayload)
      .toPromise()
      .then(async (response: any) => {
          // reset selected action
          if (!!this.actionSelect) {
            this.actionSelect.writeValue(undefined);
          }
          this._zFormValidationSrv.setFormAsPristine(this.sinergiaForm);

          if (!response.deleted) {
            if (this.item.id === 'create_new') {
              this.item.id = response.jcrUUID;
            }

            // Post execution action
            if (!!this.importedCode[action.name]) {
              if (typeof this.importedCode[action.name].postAction === 'function') {
                await this.executeImportedCode(this.importedCode[action.name].postAction, [response]);
              }
            }

            const currentState = this._zStoreSrv.getClientState('current');

            // se activePath === 'lookup-create-new' salvo l'item nel buffer e torno indietro nell'item
            // navigate to path from the state store
            if (currentState?.activePath?.includes(LOOKUP_CREATE_NEW_PATH)) {
              this.addNewItemLookup(response);
              return;
            }

            // nel caso in cui ci sia codice js importato non viene aggiornato id del item nello store => non viene eseguito il processo dei refresh dei dati del item
            // di conseguenza non vengono effettuate le unsubscribe legato a sinergiaForm
            // come richiesto da P.Geraci riunione del 23/04/2021
            // TODO: da inserire un servizio nell'SDK che permetta di effettuare refresh dati dell'item (tramite set dell'id item
            if (!action.preAction && !action.postAction) {

              // unsubscribe del valueChanges di sinergiaForm
              const itemFormSubKey = 'item_' + (this.item.details?.data?.jcrUUID ?? this.item.details?.data?.entityJcrName ?? '');
              this._zItemSrv.unsubscribeItemForm(itemFormSubKey);

              // set consultation default
              this._zStoreSrv.setAssetsState('consultation', false);

              // set item entityName
              this._zStoreSrv.setItemState('entityName', this.item.config.name);

              // reset dati dell'item in itemSync veranno poi rivalorizzati in getItemDetails
              this.itemSync.item = false;
              // refresh data
              // reset itemState
              this._zStoreSrv.resetItemStore();
              this._zStoreSrv.setItemState('id', this.item.id); // scatena il subscribe del id item -> scatena getItemDetails dal BE
            }
          } else {
            // Importante!!! nel caso in cui ci sia un'azione deleted e ci sia del js importato in postAction, la navigazione deve essere gestita nell'imported code,
            // tramite l'apposito servizio nel sdkService (executeNavigation)
            // Post execution action
            if (!!this.importedCode[action.name]?.postAction) {
              if (typeof this.importedCode[action.name].postAction === 'function') {
                try {
                  await this.executeImportedCode(this.importedCode[action.name].postAction, [response]);
                } catch (error) {
                  noop();
                }
              }
            } else {
              // go to previous page
              this._location.back();
            }
          }

          // set condition stop spinner
          this.isLoading = false;

          return Promise.resolve();
        })
      .catch(error => {
          // set condition stop spinner
          this.isLoading = false;
          // reset selected action
          if (!!this.actionSelect) {
            this.actionSelect.writeValue(undefined);
          }
          this.reloadItemAfterActionFailure();
      });
  }

  /**
   * An action request can fail after the server has committed it (for example, if its
   * response was lost). Discard the submitted form snapshot and reload authoritative
   * item details, including current permissions and available actions.
   */
  private reloadItemAfterActionFailure(): void {
    if (!this.item?.id || this.item.id === 'create_new') {
      return;
    }

    const itemFormSubKey = 'item_' +
      (this.item.details?.data?.jcrUUID ?? this.item.details?.data?.entityJcrName ?? '');
    this._zItemSrv.unsubscribeItemForm(itemFormSubKey);
    this._zStoreSrv.setAssetsState('consultation', false);
    this._zStoreSrv.setItemState('entityName', this.item.config.name);
    this.itemSync.item = false;
    this._zStoreSrv.resetItemStore();
    this._zStoreSrv.setItemState('id', this.item.id);
  }

  // ITEM ACTIONS ////////////////////////////////////////////////////////
  /**
   * Remove/Add item  from favorite list
   */
  setFavorite(): void {
    if (this.item.id !== 'create_new') {
      const entityJcrName = this.item.details.data.entityJcrName;
      const collectionName = entityJcrName.endsWith('Instances') ? entityJcrName : `${entityJcrName}Instances`;
      if (this.item.details.data.favorite === '0') {
        this.subscriptionCollection.setFavorite =
          this._zCommonHttpSrv.postAddFavorites(this.item.details.data.jcrUUID, collectionName)
            .subscribe(response => {
              this.changeFavorite('1');
            });
      } else {
        this.subscriptionCollection.setFavorite =
          this._zCommonHttpSrv.deleteRemoveFavorites(this.item.details.data.jcrUUID, collectionName)
            .subscribe(response => {
              this.changeFavorite('0');
            });
      }
    }
  }

  /**
   * Change favorite value of the original and current itemsState
   * @param {string} favorite
   */
  changeFavorite(favorite: string): void {
    const itemCurrent = this._zStoreSrv.getItemStore('current');
    itemCurrent.data.favorite = favorite;
    this._zStoreSrv.setItemStore('current', itemCurrent);
    this.item.details = itemCurrent;

    const itemOriginal = this._zStoreSrv.getItemStore('original');
    itemOriginal.data.favorite = favorite;
    this._zStoreSrv.setItemStore('original', itemOriginal);
    this.item.buffer = itemOriginal;
  }

  /**
   * Eliminates the association of a Tag with the Identified Item
   * @param {ITag} tag
   */
  removeItemTag(tag: ITag): void {
    this.subscriptionCollection.deleteItemTag =
      this._zItemHttpSrv.deleteItemTag(tag, this.item.details.data.jcrUUID)
        .subscribe(
          (response: any) => {
            this.getItemAllTags();
          },
          (err: any) => {
            // l'errore è già mostrato come snackbar dal service; non propagare
            console.error('removeItemTag error:', err);
          }
        );
  }

  /**
   * Show chart of workflow state
   */
  showWorkflowChart(): void {
    const entityName = this.item.details.data.entityJcrName;
    const config = {
      ...Z_INFO_WORKFLOW_CHART_DIALOG_CONFIG,
      data: {
        itemId: this.item.details.data.jcrUUID,
        collectionName: entityName.endsWith('Instances') ? entityName : `${entityName}Instances`
      }
    };
    const StatusChartDialogRef = this._matDialog.open(SinergiaItemWorkflowChartComponent, config);
  }
  // ITEM ACTIONS - end //////////////////////////////////////////////////

  // VIEW INFO & VERIFICATION METHOD ////////////////////////////////////////////////////
  /**
   * Method that check if item is favorite (for view)
   * @retunr boolean
   */
  isItemFavorite(): boolean {
    if (!this.item.details) {
      return false;
    }
    return this.item.details.data.favorite === '1';
  }

  /**
   * Set button disable for individual action
   * @param {IItemAction} action
   * @return boolean
   */
  isIdividualActionButtonDisabled(action: IItemAction): boolean {
    // imported condition for disable
    if (!!this.importedCode && !!this.importedCode[action.name]) {
      if (typeof this.importedCode[action.name].disabledIf === 'function') {
        try {
          const condition = this.importedCode[action.name].disabledIf();
          if (condition) {
            return true;
          }
        } catch (error) {
          noop();
        }
      }
    }

    switch (action.name) {
      case 'reset':
        return !!this.sinergiaForm &&
          !!this.item.buffer ?
              !this.sinergiaForm.dirty &&
              !this.verifyModifyAssetList(this.item.buffer) &&
              isEqual(this.item.buffer.data, this.item.details.data):
              true;
      default:
        return false;
    }
  }

  /**
   * Disabled action assign collaborator
   * @return {boolean}
   */
  disabledAssignCollaboratorButton(): boolean {
    return !!this.sinergiaForm &&
    !!this.item.buffer ?
      this.verifyModifyAssetList(this.item.buffer) ||
      !isEqual(this.item.buffer.data, this.item.details?.data) ||
      !this.item?.details?.data?.jcrUUID ||
      this.item.details?.data?.isCollaborator === '1' :
      true;
  }

  /**
   * Set button hidden for individual action
   * @param {IItemAction} action
   * @return boolean
   */
  isIndividualActionButtonHidden(action: IItemAction): boolean {
    // imported condition for disable
    if (!!this.importedCode[action.name]) {
      if (typeof this.importedCode[action.name].hiddenIf === 'function') {
        try {
          const condition = this.importedCode[action.name].hiddenIf();
          if (condition) {
            return true;
          }
        } catch (error) {
          noop();
        }
      }
    }

    switch (action.name) {
      case 'reset':
        return this.item.details.actions.length === 0;
      case 'cancel':
        if (this.item.id === 'create_new') {
          return false;
        }
        break;
    }

    return false;
  }

  /**
   * Method that check if item is new (for view)
   * @retunr number - tab index
   */
  getHeaderStateTabIndex(): number {
    if (!this.item.details) {
      return -1;
    }
    return this.item.id === 'create_new' ? -1 : 0;
  }

  /**
   * Return item assignee
   * @return {string}
   */
  getAssignee(): string {
    if (!this.item.details) {
      return '';
    }
    return this._zFormValidationSrv.getFieldValue(this.item.details.data.workflow, 'assignee') as string;
  }

  /**
   * Return item potential owners
   * @return {string}
   */
  getOtherAssignee(): string {
    if (!this.item.details) {
      return '';
    }
    return this._zFormValidationSrv.getFieldValue(this.item.details.data.workflow, 'potentialOwners') as string;
  }

  /**
   * Return item potential owners
   * @return {string}
   */
  getWorkflowState(): string {
    if (!this.item.details) {
      return '';
    }
    const workflow = this.item.details.data?.workflow;
    const state = workflow
      ? this._zFormValidationSrv.getFieldValue(workflow, 'state')
      : '';
    if (state !== null && state !== undefined && String(state).trim() !== '') {
      return String(state);
    }

    // Compatibility fallback for responses that expose the computed state at the DTO root.
    const label = this.item.details.workflowStateMultilingualLabel;
    if (label) {
      const value = this._zFormValidationSrv.getFieldValue(label);
      if (value !== null && value !== undefined && String(value).trim() !== '') {
        return String(value);
      }
    }
    return '';
  }

  /** The end-card status is authoritative even when the final node has a display label. */
  isWorkflowCompleted(): boolean {
    const status = this.item?.details?.data?.workflow?.[0]?.status;
    return typeof status === 'string' && status.toLowerCase() === 'completed';
  }

  /** The item may exist without ever having started its configured default workflow. */
  hasWorkflowInstance(): boolean {
    const rawId = this.item?.details?.workflowInstanceId
      ?? this.item?.details?.data?.workflow?.[0]?.instanceId;
    if (rawId === null || rawId === undefined || rawId === '') {
      return false;
    }
    const instanceId = Number(rawId);
    return Number.isFinite(instanceId) && instanceId > 0;
  }

  /**
   * Method for open forgot password dialog
   */
  assignCollaborator(): void {
    const config = Z_ITEM_ASSIGN_COLLABORATOR_DIALOG_CONFIG;

    config.data = {
      item: this.item.details,
      dataForField: {
        itemJCRUUID: this.item.details.data.jcrUUID,
        entityJcrName: this.item.details.data.entityJcrName,
        containerJcrUUID: this.item.details.data.containerJcrUUID
      }
    };

    const assignCollaboratorDialogRef = this._matDialog.open(SinergiaWidgetAssignCollaboratorComponent, config);
    assignCollaboratorDialogRef.afterClosed()
      .subscribe(responce => {
        this.subscriptionCollection.getCollaboratorsList =
          this._zAssignHttpSrv.getCollaborators(this.item.details.data.jcrUUID)
            .subscribe(response => {
              const lenght = response.length;
              // set item in store original
              this.item.buffer.data.hasCollaborator = lenght === 0 ? '0' : '1';
              this._zStoreSrv.setItemStore('original', this.item.buffer);
              // set item in store current
              this.item.details.data.hasCollaborator = lenght === 0 ? '0' : '1';
              this._zStoreSrv.setItemStore('current', this.item.details);
            });
    });
  }

  /**
   * Method for open forgot password dialog
   */
  viewTags(): void {
    const config = cloneDeep(Z_ITEM_TAGS_DIALOG_CONFIG);
    // Il dialog riceve anche i permessi effettivi del tag ('tag' in item.permissions):
    // senza di essi potrebbe rimuovere associazioni a un utente che ha il solo permesso
    // di aggiunta (e viceversa).
    // Il server risolve l'item sulla collection delle istanze (es. 'DocumentoInstances'),
    // non sul nome dell'entità: stessa derivazione usata da setFavorite().
    const entityJcrName = this.item.details.data.entityJcrName;
    config.data = {
      itemId: this.item.details.data.jcrUUID,
      collectionName: !entityJcrName
        ? undefined
        : (entityJcrName.endsWith('Instances') ? entityJcrName : `${entityJcrName}Instances`),
      permissions: {
        addable: !!this.permissionTags?.addable,
        removable: !!this.permissionTags?.removable
      }
    };
    //get coordinates of header
    let datas = this.itemContainer.nativeElement.getBoundingClientRect();

    //use coordinates of header to put tag dialog at right side of window
    config.position.top = datas.top + "px";
    config.position.left = datas.right - 280 + "px";
    const tagsDialogRef = this._matDialog.open(SinergiaItemTagComponent, config);
  }

  /**
   * Set active tab
   * @param {any} event
   */
  setActiveTab(event: any): void {
    this._zItemSrv.setselectedTab$(event);

    // salvare nello store lo stato di consultation delle form
    if (!!this.sinergiaForm && !!this.item.buffer) {
      this.setConsultationItemForm();
    }
  }

  /**
   * verify State Form and save in the store
   */
  setConsultationItemForm(): void {
    // get value of consultation eventually set to preview asset button (for verify owner)
    const oldConsultation =  this._zStoreSrv.getAssetsState('consultation');

    // set consultation
    this._zStoreSrv.setAssetsState(
      'consultation',
      this.sinergiaForm.dirty ||
            this.verifyModifyAssetList(this.item.buffer)||
            !isEqual(this.item.buffer.data, this.item.details.data) ||
            !!oldConsultation
    );
  }

  /**
   * Enable original permission and actions by button
   */
  enableOriginalPermissions(): void {
    this.setActiveTab(0);

    this._zStoreSrv.setItemState('formActions', undefined);
    this._zStoreSrv.setItemState('formPermissions', undefined);
    this.item.buffer = cloneDeep(this.itemSync.item); // clone deep
    // load item data from itemState
    this.item.details = this.loadItemFromItemState();

    // set importedCode for item Action
    this.setImportedCodeAction();

    this.itemActions.individuals = this.item.details.actions.filter(elem => elem.system);
    this.itemActions.individuals.splice(0, 0, Z_BUTTON_BACK_ITEM);
    this.itemActions.generals = this.item.details.actions.filter(elem => !elem.system);
  }

  /**
   * Check only read mode
   * @return {boolean}
   */
  isVerifyModifyMode(): boolean {
    return !!this._zStoreSrv.getItemState('formActions') &&
      !!this.itemSync.item.actions;
  }
  // VIEW INFO & VERIFICATION METHOD - end ///////////////////////////////

  // RELATED - start /////////////////////////////////////////////////////
  /**
   * Verify exist related
   */
  existRelated(event: any): void {
    this.isViewSidenavRelated = event;
  }
  // RELATED - end ///////////////////////////////////////////////////////

  /**
   * Add new item lookup into BufferItemReferencedInfo
   * @param response
   * @private
   */
  addNewItemLookup(response: any): void {
    // se repsonse.item è null: azione eseguita correttamente ma non si hanno i permessi per visualizzare (e quindi aggiungere nell'item di partenza) l'item n appena creato
    if (!!response.item) {
      // mark item as new insert
      this.item.details.data = response.item.data;
      this.item.details.data['isNew'] = true;

      const parentState = this._zStoreSrv.getItemState('parentItem'); // prendere dati da 'parentItem'
      // get entityName for lookup
      const entityNameLookup = parentState.property + '_' + parentState.entityName;

      if (parentState.multeplicity > 1) {
        this._zStoreSrv.setBufferItemReferencedInfo(entityNameLookup, [this.item.details.data]); // nomeprop_nameEntityPadre
      }
      else {
        this._zStoreSrv.setBufferItemReferencedInfo(entityNameLookup, this.item.details.data); // this.config.name(documento)_entityName
      }
    }
    else {
      // view error snackbar
      this._zUtilitiesSrv.viewSnackBar('error', FAIL_ERROR_PERMISSION_ITEM);
    }


    // unsubscribe getItemId
    if (!!this.subscriptionCollection.getItemId) {
      this.subscriptionCollection.getItemId.unsubscribe();
    }
    // set configuration for view header app
    this._zViewHeaderSvr.setViewHeaderApp(true);
    // go to item details
    this._location.back();
  }

  /**
   * Get placeholder for header fields
   * @return IMultilingual
   */
  getPlaceholderHeader(): string {
    if (!!this.itemHeaderFormFieldsConfig && !!this.itemHeaderFormFieldsConfig[0]?.labelMultilingual[this.language]) {
      return this.itemHeaderFormFieldsConfig[0]?.labelMultilingual[this.language];
    }
    return '';
  }

  /**
   * Checks if the field is valid
   * @param {string} field
   * @return boolean
   */
  isValid(field: string): boolean {
    if (!!this.sinergiaForm?.get(field)) {
      return this.sinergiaForm.get(field).valid || !this.sinergiaForm.get(field).invalid; // || serve per inglobare il caso per disabled: valid = false && invalid = false
    }
    return true; // no error
  }

  /**
   * Get all tags list
   */
  getTagsAll(): void {
    // do rest for results
    this.subscriptionCollection.getTagsAll =
      this._zItemHttpSrv.getTagsAll()
        .subscribe((response: ITag[]) => {
            this.tagList = response;
            // set property checked
            this.tagList = response
              .map(elem => {
                elem['checked'] = false;
                return elem;
              });
            this.getItemAllTags();
          },
          error => {
            // set condition stop spinner
            this.isLoading = false;
          });
  }

  /**
   * Check if the assets have been modified
   * @param {IItem} itemBuffer
   * @return boolean
   */
  verifyModifyAssetList(itemBuffer: IItem): boolean {
    if (!itemBuffer.data.sinergiaFileAsset || !this.item?.details?.data?.sinergiaFileAsset) {
      return false;
    }

    for (const[key, value] of Object.entries(itemBuffer.data.sinergiaFileAsset)) {
      if (!this.item?.details?.data.sinergiaFileAsset[key] || !(isEqual(value.assetList, this.item?.details?.data.sinergiaFileAsset[key].assetList))) {
        return true;
      }
    }
    return false;
  }

  /**
   * Get missing entities coinbfig
   * @param {string} missingEntities
   */
  async getMissingEntities(missingEntities: string[]): Promise<any> {
    return await this._zClientHttpSrv.getEntities(missingEntities.join(','))
      .toPromise()
      .then((configs) => {
            for (const config of configs) {
              config.entityComponentList
                .filter(elem => !!elem.entityComponentFormConfig && (elem.type === 'long' || elem.type === 'double'))
                .map(elem => !!elem.entityComponentFormConfig.validator ?
                  elem.entityComponentFormConfig.validator = elem.entityComponentFormConfig.validator + ',number' :
                  elem.entityComponentFormConfig.validator = 'number'
                );

              if (this.item.entityName === config.name) {
                this.item.config = config;
              }

              // add config to store
              this._zStoreSrv.setEntityConfig(config.name, config);
            }
      })
      .catch(err => this._location.back());
  }

  /**
   * Get the configurations of the embedded asset entities of the item.
   * A failure here only leaves the asset panel unavailable: the item must remain
   * accessible, so the error is not propagated.
   * @param {string[]} assetEntities
   */
  private async getMissingAssetEntities(assetEntities: string[]): Promise<void> {
    try {
      const configs = await this._zClientHttpSrv.getEntities(assetEntities.join(',')).toPromise();
      for (const config of configs) {
        this._zStoreSrv.setEntityConfig(config.name, config);
      }
    } catch (error) {
      // the form drops the asset panel when its configuration is missing: keep the item
      // usable, but leave a technical trace so a backend/authorization failure is not
      // mistaken for an item without assets
      console.warn('Unable to load the configuration of the asset entities', assetEntities, error);
    }
  }

  /**
   * Refresh the configuration of the entity being opened without interrupting an
   * already usable item when the refresh request itself fails.
   */
  private async refreshCurrentEntityConfig(): Promise<void> {
    try {
      const configs = await this._zClientHttpSrv.getEntities(this.item.entityName).toPromise();
      for (const config of configs) {
        config.entityComponentList
          .filter(elem => !!elem.entityComponentFormConfig && (elem.type === 'long' || elem.type === 'double'))
          .map(elem => !!elem.entityComponentFormConfig.validator ?
            elem.entityComponentFormConfig.validator = elem.entityComponentFormConfig.validator + ',number' :
            elem.entityComponentFormConfig.validator = 'number'
          );
        this._zStoreSrv.setEntityConfig(config.name, config);
      }
    } catch (error) {
      // Retain the cached configuration: item details can still be consulted.
    }
  }

  /**
   * Chiede all'utente la conferma configurata sull'azione in Admin UI
   * (campo "Messaggio di conferma"). Se il campo è vuoto l'azione procede senza chiedere nulla.
   *
   * @param {IItemAction} action azione che si sta per eseguire
   * @return {Promise<boolean>} true se l'azione può proseguire
   */
  private async confirmActionIfRequired(action: IItemAction): Promise<boolean> {
    if (!action || !action.confirmationMessage || action.confirmationMessage.trim() === '') {
      return true;
    }

    try {
      // Testo già pronto: passato per lingua così il dialogo non lo scambia per
      // una chiave di traduzione.
      const messaggio: IMultilingual = {it: action.confirmationMessage, en: action.confirmationMessage};

      return await this._zSdkSrv.openConfirmDialog(
        'sinergia-client.widget-item.title-confirm',
        messaggio,
        'zs-bg-red'
      );
    } catch (error) {
      // Se la conferma non può essere mostrata l'azione non parte: su un'operazione
      // potenzialmente distruttiva è preferibile bloccare piuttosto che procedere
      // senza il consenso dell'utente.
      return false;
    }
  }

  /**
   * Execute imported code
   * @param action
   * @param params
   */
  async executeImportedCode(action, params = null): Promise<any> {
    try {
      if (!!params) {
        return await action(params);
      } else {
        return await action();
      }
    } catch (error) {
      noop();
    }
  }

  /**
   * Set importedCode for item actions
   * @private
   */
  private setImportedCodeAction(): void {
    // clear imported code object
    this.importedCode = {};
    // proces imported code
    for (const action of this.item.details.actions) {
      for (const actionType of IMPORTED_ACTIONS_TYPE) {
        if (!!action[actionType]) {
          if (!this.importedCode[action.name]) {
            this.importedCode[action.name] = {};
          }

          if ([IMPORTED_ACTIONS_TYPE_PRE_ACTION, IMPORTED_ACTIONS_TYPE_POST_ACTION].includes(actionType)) {
            let AsyncFunction = Object.getPrototypeOf(async function () {
            }).constructor;
            this.importedCode[action.name][actionType] = new AsyncFunction('args', action[actionType]).bind(this);
          } else {
            this.importedCode[action.name][actionType] = new Function('args', action[actionType]).bind(this);
          }
        }
      }
    }
  }
}
