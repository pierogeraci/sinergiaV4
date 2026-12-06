import {SinergiaBreadcrumbService} from '../../services/sinergia-breadcrumb.service';
import {Component, ComponentRef, ElementRef, inject, OnDestroy, OnInit, TemplateRef, ViewChild, ViewEncapsulation} from '@angular/core';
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
import {SinergiaItemPreviewComponent} from './components/sinergia-item-preview/sinergia-item-preview.component';
import {SinergiaNotesAttachsComponent} from './components/sinergia-notes-attachs/sinergia-notes-attachs.component';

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
import {IRecordNavigationRow, SinergiaRecordNavigationService} from '../../services/sinergia-record-navigation.service';

// models
import {
  IComponentConfig, IEntityComponent, IEntityComponentCollection, IItem, IItemAction, IItemActions, IItemInfo,
  IMultilingual, IPermissions, ISubscriptionCollection, ITag} from '../../../../models';

// const
import {IMPORTED_ACTIONS_TYPE, IMPORTED_ACTIONS_TYPE_POST_ACTION, IMPORTED_ACTIONS_TYPE_PRE_ACTION, ITEM_HEADER_FIELDS, NAME_ENTITY_SEARCH_RESULT, NAME_PERMISSION_ATTACHMENT_SYSTEM, NAME_PERMISSION_NOTES_SYSTEM, NAME_PERMISSION_TAG_SYSTEM, Z_INFO_WORKFLOW_CHART_DIALOG_CONFIG,
  Z_ITEM_ASSIGN_COLLABORATOR_DIALOG_CONFIG, Z_ITEM_TAGS_DIALOG_CONFIG} from '../../config/config';
import {ERROR_MESSAGE_DISCREPANCY_DATA, FAIL_ERROR_EXECUTE_ACTIONS, FAIL_ERROR_PERMISSION_ITEM} from '../../../sinergia-common/config/config';
import {SinergiaService} from '../../../../services/sinergia.service';
import {IFolderPathNode} from '../../containers/sinergia-folders-page/sinergia-folders.models';
import {FOLDERS_PATH, ITEM_DETAILS, LOOKUP_CREATE_NEW_PATH, Z_BUTTON_BACK_ITEM} from '../../../../config/config';

/** Sezioni (tab) della pagina del record. */
export type RecordSection = 'anteprima' | 'dettaglio' | 'documenti' | 'storia';

/** Permessi indipendenti dal salvataggio del record: restano attivi anche in lettura. */
const RECORD_INDEPENDENT_PERMISSIONS = [NAME_PERMISSION_TAG_SYSTEM, NAME_PERMISSION_NOTES_SYSTEM, NAME_PERMISSION_ATTACHMENT_SYSTEM];
/** Liste di permessi che abilitano una modifica dei dati del record. */
const RECORD_WRITE_PERMISSION_LISTS = ['writable', 'addable', 'removable'];

// ext lib
import {keyBy, cloneDeep, isEqual, omitBy, isNil} from 'lodash';
import {filter} from 'rxjs/operators';
import {noop, Subscription} from 'rxjs';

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

  @ViewChild('resultControls', {static: true}) resultControlsTpl: TemplateRef<unknown>;
  @ViewChild(MatTabGroup) tabGroup: MatTabGroup;
  // select with item actions
  @ViewChild('actionSelect') actionSelect: MatSelect;
  //
  @ViewChild('itemContainer',  { read: ElementRef }) itemContainer: ElementRef;
  /** Anteprima dei documenti: riusata dal tab «Documenti e collegamenti» per aprire e scaricare i file. */
  @ViewChild('previewCmp') previewCmp: SinergiaItemPreviewComponent;
  @ViewChild(SinergiaNotesAttachsComponent) notesAttachsCmp: SinergiaNotesAttachsComponent;
  /** Documenti del record (asset) con nome, descrizione e data. */
  documentAssets: any[] = [];
  /** Note e allegati tecnici del record. */
  notesAttachs: any[] = [];
  /** Attività della storia (consultazioni escluse), dopo la prima apertura del tab. */
  historyCount: number = null;

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // language
  language: string;
  // spinner flag
  isLoading: boolean;
  // global spinner flag
  hideSpinner: boolean;
  /** Errore mantenuto visibile quando il caricamento del record non riesce. */
  itemLoadError: string | null = null;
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

  /** Modalità della pagina: lettura (false) o modifica (true). Locale al componente. */
  editMode = false;
  /** Record per cui è stata decisa la modalità: cambiando record si riparte in lettura. */
  private editModeItemId: string = null;
  /** L'utente può passare in modifica (permessi di scrittura e azione Salva disponibili). */
  canEdit = false;
  /** Sezione (tab) visibile. */
  activeSection: RecordSection = 'dettaglio';
  /** Numero di documenti allegati, per il contatore del tab. */
  documentCount: number = null;
  /** Posizione del record nell'elenco di provenienza. */
  recordNavigation: {label: string; index: number; total: number; previous: IRecordNavigationRow; next: IRecordNavigationRow} = null;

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
              private _zBreadcrumbSrv: SinergiaBreadcrumbService,
              private _zRecordNavigationSrv: SinergiaRecordNavigationService) {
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
    // differito: la barra del percorso appartiene a un componente già verificato in questo ciclo
    Promise.resolve().then(() => this._zBreadcrumbSrv.controls$.next(this.resultControlsTpl));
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
          this.activeSection = this.sectionFromIndex(response);
        });

    // @override
    this._zLookupUtilitySrv.getAdditionalConfig = this._zWEntitySrv.getEntityConfiguration.bind(this._zWEntitySrv);

    this.subscriptionCollection.workflowStateRefresh = workflowStateRefresh(
      () => !this.isLoading && this.item?.id && this.hasWorkflowInstance() ? this.item : null,
      (id, entityName) => this._zItemHttpSrv.getItemDetails(id, entityName),
      () => console.warn('Impossibile aggiornare lo stato workflow; nuovo tentativo automatico.')
    ).subscribe();
  }

  private breadcrumbParentId: string | null = null;
  private breadcrumbFoldersSub: Subscription | undefined;

  ngOnDestroy(): void {
    this.breadcrumbFoldersSub?.unsubscribe();
    this.linkedFoldersSub?.unsubscribe();
    Promise.resolve().then(() => {
      if (this._zBreadcrumbSrv.controls$.value === this.resultControlsTpl) {
        this._zBreadcrumbSrv.controls$.next(null);
      }
    });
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
    this.itemLoadError = null;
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
            this.itemLoadError = this.resolveItemLoadError(err);
          }
        );
  }

  /** Riprova il caricamento del record senza cambiare pagina. */
  retryItemLoad(): void {
    this.getItemDetails();
  }

  /** Estrae un messaggio leggibile anche quando i microservizi annidano il corpo JSON. */
  private resolveItemLoadError(error: any): string {
    const body = error && typeof error === 'object' && 'error' in error ? error.error : error;
    const message = this.findItemLoadErrorMessage(body, 0);
    if (message) {
      return message;
    }

    const status = Number(error?.status);
    if (status > 0) {
      return this.language === 'en'
        ? `The record could not be loaded (HTTP ${status}).`
        : `Impossibile caricare il documento (HTTP ${status}).`;
    }
    return this.language === 'en'
      ? 'The record could not be loaded. Try again or return to the previous page.'
      : 'Impossibile caricare il documento. Riprova oppure torna alla pagina precedente.';
  }

  private findItemLoadErrorMessage(value: any, depth: number): string | null {
    if (depth > 5 || value === null || value === undefined) {
      return null;
    }

    if (typeof value === 'string') {
      const text = value.trim();
      if (!text) {
        return null;
      }
      if (text.startsWith('{') || text.startsWith('[')) {
        try {
          return this.findItemLoadErrorMessage(JSON.parse(text), depth + 1);
        } catch {
          // Se non è JSON, il testo semplice può essere il messaggio restituito dal servizio.
        }
      }
      if (text.includes('\n') && /\bat\s+[\w.$]+\s*\(/.test(text)) {
        return null;
      }
      return text.slice(0, 500);
    }

    if (Array.isArray(value)) {
      for (const entry of value) {
        const message = this.findItemLoadErrorMessage(entry, depth + 1);
        if (message) {
          return message;
        }
      }
      return null;
    }

    if (typeof value !== 'object') {
      return null;
    }

    const languageMessage = value.messageMultilingual?.[this.language]
      || value.messageMultilingual?.it
      || value.messageMultilingual?.en;
    if (languageMessage) {
      return this.findItemLoadErrorMessage(languageMessage, depth + 1);
    }

    for (const key of ['message', 'detail', 'details', 'messages', 'error', 'errors']) {
      const message = this.findItemLoadErrorMessage(value[key], depth + 1);
      if (message) {
        return message;
      }
    }
    return null;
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

  /** Valore del campo scelto come «Apri» dell'entità (colonna di tipo link), se valorizzato. */
  private get openFieldValue(): string {
    const openField = this.item?.config?.entityComponentList
      ?.find(elem => elem?.entityComponentTableConfig?.type === 'link');
    const value = openField ? this.item?.details?.data?.[openField.name] : null;
    if (typeof value === 'string' || typeof value === 'number') {
      return String(value).trim();
    }
    if (value && typeof value === 'object') {
      const text = this._zUtilitiesSrv.getObjValue(value as any);
      return text ? String(text).trim() : '';
    }
    return '';
  }

  /** L'ultima voce del percorso mostra il campo scelto come «Apri». */
  private updateBreadcrumbLabel(): void {
    this._zBreadcrumbSrv.setLeafLabel(this.openFieldValue || null);
    this.updateBreadcrumbFolders();
    this.updateLinkedFolders();
  }

  /** «Presente anche in»: altre cartelle, visibili al profilo, in cui il documento è collegato. */
  linkedFolders: IFolderPathNode[] = [];
  private _sinergiaSrv = inject(SinergiaService);
  private linkedFoldersKey = '';
  private linkedFoldersSub: Subscription | undefined;

  /** Legge le cartelle collegate una volta per documento aperto; in caso di errore la sezione non compare. */
  private updateLinkedFolders(): void {
    const itemId = typeof this.item?.id === 'string' && /^[0-9a-fA-F]{24}$/.test(this.item.id) ? this.item.id : '';
    if (itemId === this.linkedFoldersKey) {
      return;
    }
    this.linkedFoldersKey = itemId;
    this.linkedFoldersSub?.unsubscribe();
    this.linkedFolders = [];
    if (!itemId) {
      return;
    }
    this.linkedFoldersSub = this._zClientHttpSrv.getHierarchyLinkedFolders(itemId).subscribe({
      next: folders => {
        this.linkedFolders = folders;
      },
      error: () => this.linkedFolders = []
    });
  }

  /** Apre la cartella collegata nella pagina Cartelle. */
  openLinkedFolder(folder: IFolderPathNode, event: Event): void {
    event.preventDefault();
    this._zStoreSrv.bufferCurrentState();
    this._zStoreSrv.setCurrentStateProperty('foldersPage', {
      folderId: folder.id,
      entityName: folder.entityName,
      title: folder.title,
      tab: 'documents'
    });
    this._sinergiaSrv.executeNavigate(FOLDERS_PATH);
  }

  trackLinkedFolder(_: number, folder: IFolderPathNode): string {
    return folder.id;
  }

  /** Padre del documento nella gerarchia a cartelle, se collegato. */
  private get hierarchyParentId(): string {
    const details: any = this.item?.details;
    const parent = details?.sinergiaParentId ?? details?.data?.sinergiaParentId;
    return typeof parent === 'string' ? parent : '';
  }

  /** Con un padre il percorso mostra tutte le cartelle fino al documento; se non si legge resta quello di provenienza. */
  private updateBreadcrumbFolders(): void {
    const parentId = this.hierarchyParentId;
    const key = `${parentId}|${this.item?.details?.data?.jcrUUID ?? ''}`;
    if (key === this.breadcrumbParentId) {
      return;
    }
    this.breadcrumbParentId = key;
    this.breadcrumbFoldersSub?.unsubscribe();
    if (!parentId) {
      this._zBreadcrumbSrv.setItemFolderPath(null);
      return;
    }
    this.breadcrumbFoldersSub = this._zClientHttpSrv.getHierarchyBreadcrumb(parentId).subscribe({
      next: path => this._zBreadcrumbSrv.setItemFolderPath(
        Array.isArray(path) && path.length && path[path.length - 1]?.id === parentId ? path : null),
      error: () => this._zBreadcrumbSrv.setItemFolderPath(null)
    });
  }

  processItemConfig(): void {
    this.updateBreadcrumbLabel();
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
        // il controllo può esistere già (cambio fra lettura e modifica): riallineare lo stato
        const control = this.sinergiaForm.get(fieldConfig.name);
        if (!!control && control.disabled !== disabled) {
          disabled ? control.disable({emitEvent: false}) : control.enable({emitEvent: false});
        }
        this.titleFormControl = this.sinergiaForm.controls['title'] as UntypedFormControl;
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

    this.resolveEditMode(itemDtls);

    // In lettura la form riceve permessi senza scrittura; lo store conserva quelli reali,
    // che restano la base del payload delle azioni.
    return this.editMode ? itemDtls : this.toReadOnlyItem(itemDtls);
  }

  // READ / EDIT MODE ////////////////////////////////////////////////////
  /**
   * Decide la modalità all'apertura di un record: i nuovi record sono sempre in modifica,
   * quelli esistenti si aprono in lettura salvo modifiche non salvate (ad esempio al
   * ritorno da una lookup). Ricaricare lo stesso record conserva la modalità corrente.
   * @param {IItem} itemDtls
   */
  private resolveEditMode(itemDtls: IItem): void {
    const itemId = this.item.id === 'create_new' ? 'create_new' : (itemDtls?.data?.jcrUUID || this.item.id);
    const hasPendingChanges = !!this.item.buffer && !this.sameRecordData(itemDtls?.data, this.item.buffer.data);

    if (itemId === 'create_new') {
      this.editMode = true;
    } else if (this.editModeItemId !== itemId) {
      this.editMode = hasPendingChanges;
      this.recordNavigation = this.buildRecordNavigation(itemId);
    } else if (!this.editMode && hasPendingChanges) {
      this.editMode = true;
    }

    if (this.editModeItemId !== itemId) {
      this.editModeItemId = itemId;
      this.documentCount = null;
      this.documentAssets = [];
      this.historyCount = null;
      this.activeSection = !this.editMode && this.hasAssetContent ? 'anteprima' : 'dettaglio';
    }

    // le liste svuotate dalla consultazione (formPermissions) non abilitano la modifica
    this.canEdit = itemId !== 'create_new'
      && !this._zStoreSrv.getItemState('formActions')
      && this.hasRecordWritePermissions(itemDtls?.permissions)
      && !!this.findSaveAction(itemDtls?.actions);
  }

  /**
   * Copia del record con i soli permessi indipendenti dal salvataggio (tag, note, allegati).
   * @param {IItem} itemDtls
   * @return {IItem}
   */
  private toReadOnlyItem(itemDtls: IItem): IItem {
    const readOnly = {...itemDtls, permissions: {...itemDtls.permissions}} as IItem;
    for (const list of RECORD_WRITE_PERMISSION_LISTS) {
      readOnly.permissions[list] = (itemDtls.permissions?.[list] || [])
        .filter(name => RECORD_INDEPENDENT_PERMISSIONS.includes(name));
    }
    return readOnly;
  }

  /**
   * Il record ha almeno un campo o contenuto modificabile tramite il salvataggio.
   * @param {any} permissions
   * @return {boolean}
   */
  private hasRecordWritePermissions(permissions: any): boolean {
    return RECORD_WRITE_PERMISSION_LISTS
      .some(list => (permissions?.[list] || []).some(name => !RECORD_INDEPENDENT_PERMISSIONS.includes(name)));
  }

  /**
   * Prima azione di salvataggio configurata sull'entità.
   * @param {IItemAction[]} actions
   * @return {IItemAction}
   */
  private findSaveAction(actions: IItemAction[]): IItemAction {
    return (actions || []).find(action => action?.system === false && action.actionType === 'Salva'
      && !this.isIndividualActionButtonHidden(action)) || null;
  }

  /** Azione eseguita da «Salva modifiche». */
  get saveAction(): IItemAction {
    return this.findSaveAction(this.itemActions?.generals);
  }

  /** Azioni del menu: tutte tranne il salvataggio, che passa da «Salva modifiche». */
  get menuActions(): IItemAction[] {
    return (this.itemActions?.generals || []).filter(action => action.actionType !== 'Salva');
  }

  /** Prima azione personalizzata, mostrata come pulsante in testata (es. «Protocolla»). */
  get featuredAction(): IItemAction {
    return this.menuActions.find(action => action.actionType === 'Custom' && !this.isIndividualActionButtonHidden(action)) || null;
  }

  /** Azioni personalizzate e di eliminazione nel menu, esclusa quella in evidenza. */
  get otherMenuActions(): IItemAction[] {
    const featured = this.featuredAction;
    return this.menuActions.filter(action => action !== featured);
  }

  /** Azioni di sistema mostrate come pulsanti (il ritorno all'elenco è nella barra di navigazione). */
  get systemActions(): IItemAction[] {
    return (this.itemActions?.individuals || []).filter(action => action.name !== 'back');
  }

  /**
   * L'entità prevede documenti allegati (entità contenute di tipo asset). Una cartella è solo un
   * contenitore: anteprima e documenti non si mostrano, anche se la configurazione ha un asset.
   */
  get hasAssetContent(): boolean {
    if (this.isFolderEntity) {
      return false;
    }
    return (this.item?.config?.entityComponentList || [])
      .some(prop => prop.componentType === 'containedEntity' && prop.type === 'asset');
  }

  /** Il tab «Documenti e collegamenti» ha contenuto. */
  get showDocumentsSection(): boolean {
    if (this.isFolderEntity) {
      return false;
    }
    return this.showDocumentsTab || this.hasAssetContent || !!this.isViewSidenavRelated || this.recordAttachments.length > 0;
  }

  /**
   * Confronto dei dati del record che ignora le chiavi vuote: la form aggiunge ai dati
   * correnti i campi configurati non valorizzati (null o undefined), che non sono modifiche.
   */
  private sameRecordData(first: any, second: any): boolean {
    const normalize = (data: any) => (data && typeof data === 'object') ? omitBy(data, isNil) : data;
    return isEqual(normalize(first), normalize(second));
  }

  /** Collection delle istanze del record (es. 'entryProtocolInstances'). */
  get recordCollectionName(): string {
    const entityJcrName: string = this.item?.details?.data?.entityJcrName || '';
    return entityJcrName.endsWith('Instances') ? entityJcrName : `${entityJcrName}Instances`;
  }

  /** Allegati tecnici del record (le note restano nel pannello laterale). */
  get recordAttachments(): any[] {
    return this.notesAttachs.filter(elem => elem.entityJcrName !== 'sinergiaNote');
  }

  /** Scarica un allegato tecnico dal tab dei documenti. */
  downloadAttachment(attachment: any): void {
    this.notesAttachsCmp?.doDownloadAttach(attachment);
  }

  /** Il record ha modifiche non ancora salvate. */
  hasUnsavedChanges(): boolean {
    return !!this.item?.buffer && (
      !!this.sinergiaForm?.dirty ||
      this.verifyModifyAssetList(this.item.buffer) ||
      !this.sameRecordData(this.item.buffer.data, this._zStoreSrv.getItemStore('current')?.data));
  }

  /** Passa in modifica: la form riceve i permessi reali del record. */
  beginEdit(section: RecordSection = 'dettaglio'): void {
    if (!this.canEdit || this.editMode || !this.item.buffer) {
      return;
    }
    this.editMode = true;
    this.item.details = this.loadItemFromItemState();
    this.processItemConfig();
    this.selectSection(section);
  }

  /** Scarta le modifiche locali e torna in lettura (per un nuovo record torna all'elenco). */
  cancelEdit(): void {
    if (this.item.id === 'create_new') {
      this.executeAction({...Z_BUTTON_BACK_ITEM, name: 'cancel'} as IItemAction);
      return;
    }
    this.executeAction({...Z_BUTTON_BACK_ITEM, name: 'reset'} as IItemAction);
    this.editMode = false;
    this.item.details = this.loadItemFromItemState();
    this.processItemConfig();
  }

  /** Esegue l'azione Salva dell'entità con le regole, le conferme e le validazioni configurate. */
  saveEdit(): void {
    const action = this.saveAction;
    if (!action) {
      return;
    }
    // gli errori di validazione sono evidenziati nella scheda del record
    this.selectSection('dettaglio');
    this.executeAction(action);
  }

  /**
   * Mostra una sezione della pagina. L'indice numerico resta quello storico
   * (0 = Dettaglio, 1 = Documenti se presente, poi Storia) per i componenti che lo usano.
   * @param {RecordSection} section
   */
  selectSection(section: RecordSection): void {
    this.activeSection = section;
    const index = this.indexFromSection(section);
    if (index !== null) {
      this.setActiveTab(index);
      this.activeSection = section;
    } else if (!!this.sinergiaForm && !!this.item.buffer) {
      this.setConsultationItemForm();
    }
  }

  private indexFromSection(section: RecordSection): number {
    switch (section) {
      case 'dettaglio':
        return 0;
      case 'documenti':
        return this.showDocumentsTab ? 1 : null;
      case 'storia':
        return this.showDocumentsTab ? 2 : 1;
      default:
        return null;
    }
  }

  private sectionFromIndex(index: number): RecordSection {
    if (index === 0) {
      return 'dettaglio';
    }
    if (this.showDocumentsTab) {
      return index === 1 ? 'documenti' : 'storia';
    }
    return 'storia';
  }

  /** Contatore del tab «Documenti e collegamenti»: documenti e allegati. */
  get documentTabCount(): number {
    if (this.documentCount === null && this.recordAttachments.length === 0) {
      return null;
    }
    return (this.documentCount || 0) + this.recordAttachments.length;
  }

  /** Aggiorna il contatore dei documenti mostrato sul tab. */
  setDocumentCount(count: number): void {
    this.documentCount = count;
  }

  // RECORD NAVIGATION ////////////////////////////////////////////////////
  /**
   * Posizione del record nell'elenco da cui è stato aperto.
   * @param {string} itemId
   */
  private buildRecordNavigation(itemId: string): any {
    const context = this._zRecordNavigationSrv.getContext();
    const index = (context?.rows || []).findIndex(row => row.id === itemId);
    if (index < 0) {
      return null;
    }
    return {
      label: context.label,
      index: index + 1,
      total: context.rows.length,
      previous: context.rows[index - 1] || null,
      next: context.rows[index + 1] || null
    };
  }

  /**
   * Apre il record precedente o successivo dell'elenco. In modifica bisogna prima
   * salvare o annullare, così nessuna modifica va persa.
   * @param {IRecordNavigationRow} row
   */
  openSiblingRecord(row: IRecordNavigationRow): void {
    if (!row || this.editMode || this.isLoading) {
      return;
    }
    this._zStoreSrv.setItemStore('current', undefined);
    this._zStoreSrv.setItemState('formActions', undefined);
    this._zStoreSrv.setItemState('formPermissions', undefined);
    this._zStoreSrv.setItemState('entityName', row.entityName);
    this._zStoreSrv.setItemState('id', row.id);
  }

  /** Etichetta del ritorno all'elenco in base al percorso di provenienza. */
  get returnLabel(): string {
    const trail = this._zBreadcrumbSrv.trail$.value || [];
    if (trail.some(crumb => crumb.kind === 'results')) {
      return 'Risultati ricerca';
    }
    if (trail.some(crumb => crumb.kind === 'search')) {
      return 'Ricerca';
    }
    return 'Torna all\'elenco';
  }

  /** Torna all'elenco di provenienza. */
  goBack(): void {
    this.executeAction(Z_BUTTON_BACK_ITEM as IItemAction);
  }

  /** Copia negli appunti il collegamento diretto al record. */
  copyRecordLink(): void {
    const data = this.item?.details?.data;
    if (!data?.jcrUUID || !data?.entityJcrName) {
      return;
    }
    const base = document.baseURI.endsWith('/') ? document.baseURI : document.baseURI + '/';
    const link = `${base}${ITEM_DETAILS}/${data.entityJcrName}/${data.jcrUUID}`;
    const done = () => this._zUtilitiesSrv.viewSnackBar('done', {it: 'Collegamento copiato', en: 'Link copied'});
    const fallback = () => {
      const input = document.createElement('textarea');
      input.value = link;
      input.style.position = 'fixed';
      input.style.opacity = '0';
      document.body.appendChild(input);
      input.select();
      const copied = document.execCommand('copy');
      input.remove();
      copied ? done() : this._zUtilitiesSrv.viewSnackBar('info', {it: `Collegamento: ${link}`, en: `Link: ${link}`});
    };
    if (navigator.clipboard?.writeText) {
      navigator.clipboard.writeText(link).then(done, fallback);
    } else {
      fallback();
    }
  }

  /** Data dell'ultima modifica, se restituita dal servizio. */
  get lastModified(): string {
    const details: any = this.item?.details;
    const value = details?.modificationDate || details?.data?.modificationDate || details?.creationDate || details?.data?.creationDate;
    if (!value || isNaN(Date.parse(value))) {
      return '';
    }
    const date = new Date(value);
    return `${date.toLocaleDateString('it-IT')} ${date.toLocaleTimeString('it-IT', {hour: '2-digit', minute: '2-digit'})}`;
  }

  /** Titolo mostrato in lettura. */
  get recordTitle(): string {
    const openValue = this.openFieldValue;
    if (openValue) {
      return openValue;
    }
    const title = this.titleFormControl?.value;
    if (typeof title === 'string' && title.trim()) {
      return title;
    }
    // titolo calcolato dal server (campo radice della risposta), poi l'etichetta dell'entità
    const serverTitle = (this.item?.details as any)?.title || (this.item?.buffer as any)?.title;
    return (typeof serverTitle === 'string' && serverTitle.trim() && serverTitle !== 'null')
      ? serverTitle : (this.item?.config?.labelMultilingual?.[this.language] || '');
  }
  // READ / EDIT MODE - end //////////////////////////////////////////////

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

            // dopo un salvataggio riuscito la pagina torna in lettura
            const leaveEditMode = this.editMode && action.actionType === 'Salva';
            if (leaveEditMode) {
              this.editMode = false;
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
            } else if (leaveEditMode && !!this._zStoreSrv.getItemStore('current')) {
              // con codice importato il record non viene ricaricato: si applica solo la modalità lettura
              this.item.details = this.toReadOnlyItem(this._zStoreSrv.getItemStore('current'));
              this.processItemConfig();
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
    this.item.details = this.editMode ? itemCurrent : this.toReadOnlyItem(itemCurrent);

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
    const config: any = {
      ...Z_INFO_WORKFLOW_CHART_DIALOG_CONFIG,
      backdropClass: 'eu-dialog-backdrop',
      panelClass: ['sinergia-widget-workflow-chart__container', 'eu-dialog-panel'],
      width: '860px',
      maxWidth: 'calc(100vw - 32px)',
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
              this.sameRecordData(this.item.buffer.data, this.item.details.data):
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
      !this.sameRecordData(this.item.buffer.data, this.item.details?.data) ||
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
   * Identificativo persistito dell'istanza documento; vuoto finché non è stato salvato.
   */
  get instanceCode(): string {
    if (this.item?.id === 'create_new') {
      return '';
    }
    const code = this.item?.details?.data?.jcrUUID;
    return typeof code === 'string' ? code.trim() : '';
  }

  /**
   * Return item assignee
   * @return {string}
   */
  getAssignee(): string {
    if (!this.item.details) {
      return '';
    }
    const legacy = this.item.details.data?.workflow
      ? this._zFormValidationSrv.getFieldValue(this.item.details.data.workflow, 'assignee') as string
      : '';
    // L'engine espone chi ha in carico l'attività corrente (actualOwner risolto in nome).
    return legacy || this.item.details.data?.workflowAssignee || '';
  }

  /**
   * Return item potential owners
   * @return {string}
   */
  getOtherAssignee(): string {
    if (!this.item.details) {
      return '';
    }
    const legacy = this.item.details.data?.workflow
      ? this._zFormValidationSrv.getFieldValue(this.item.details.data.workflow, 'potentialOwners') as string
      : '';
    // Profili/ruoli che possono prendere in carico il nodo corrente (ACE della policy).
    return legacy || this.item.details.data?.workflowPotentialOwners || '';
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
    const config: any = cloneDeep(Z_ITEM_ASSIGN_COLLABORATOR_DIALOG_CONFIG);
    config.backdropClass = 'eu-dialog-backdrop';
    config.panelClass = ['sinergia-widget-item-assign-collaborator__container', 'eu-dialog-panel'];
    config.width = '640px';
    config.maxWidth = 'calc(100vw - 32px)';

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
          this._zAssignHttpSrv.getCollaborators(this.item.details.data.jcrUUID, this.recordCollectionName)
            .subscribe(response => {
              const lenght = (response || []).length;
              // set item in store original
              this.item.buffer.data.hasCollaborator = lenght === 0 ? '0' : '1';
              this._zStoreSrv.setItemStore('original', this.item.buffer);
              // set item in store current
              this.item.details.data.hasCollaborator = lenght === 0 ? '0' : '1';
              this._zStoreSrv.setItemStore('current', this.item.details);
            }, () => noop());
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
    // dialog centrato con sfondo, come gli altri dialoghi della pagina del record
    delete config.position;
    config.backdropClass = 'eu-dialog-backdrop';
    config.panelClass = ['sinergia-widget-item-tag__container', 'eu-dialog-panel'] as any;
    (config as any).width = '440px';
    (config as any).maxWidth = 'calc(100vw - 32px)';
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
            !this.sameRecordData(this.item.buffer.data, this.item.details.data) ||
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
