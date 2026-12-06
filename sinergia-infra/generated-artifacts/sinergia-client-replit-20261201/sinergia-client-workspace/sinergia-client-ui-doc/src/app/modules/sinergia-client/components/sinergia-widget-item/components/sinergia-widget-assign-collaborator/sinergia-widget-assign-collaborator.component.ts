import {Component, Inject, OnDestroy, OnInit, ViewEncapsulation} from '@angular/core';
import {UntypedFormControl, UntypedFormGroup, Validators} from '@angular/forms';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

// const
import {ASSIGN_COLLABORATOR_FORM_CONFIG, ZW_ASSIGN_COLLABORATOR_PROFILE_TO_SHARED_COL_CONFIG, ZW_ASSIGN_COLLABORATOR_PROFILE_SOURCE_COL_CONFIG,
  ZW_ASSIGN_COLLABORATOR_PERMISSION_COL_CONFIG, ZW_COMMON_ACTIONS_ICON_BUTTON_COL_CONFIG} from '../../../../config/config';

// models
import {ISubscriptionCollection, ITableConfig} from '../../../../../../models';

// services
import {SinergiaUtilitiesService} from '../../../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaAssignHttpService} from './services/sinergia-assign-http.service';
import {SinergiaStoreService} from '../../../../../../services/sinergia-store.service';
import {SinergiaFormValidationService} from '../../../../../sinergia-common/services/sinergia-form-validation.service';

// ext lib
import {cloneDeep, keyBy} from 'lodash';
import {finalize} from 'rxjs/operators';

@Component({
  selector: 'sinergia-widget-assign-collaborator',
  templateUrl: './sinergia-widget-assign-collaborator.component.html',
  styleUrls: ['./sinergia-widget-assign-collaborator.component.scss'],
  encapsulation: ViewEncapsulation.None  // Disabilita l'incapsulamento
})

export class SinergiaWidgetAssignCollaboratorComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // form
  sinergiaForm: UntypedFormGroup;
  // field form config
  config: any;
  properties: string[];

  displayedColumns: string[];
  tableConfig: ITableConfig;
  // used language
  language: string;
  // collaborators list
  collaboratorsList: any[];
  // view icon or button for remove collaboratore
  cancelButtonCollaborator: any[];
  // l'elenco di chi ha l'accesso non è stato caricato
  loadError = false;
  // profili con cui condividere
  profiles: any[] = [];
  profilesLoading = true;
  profilesError = false;
  profileQuery = '';
  selectedProfileIds: string[] = [];
  // esito dell'ultima condivisione
  shareError = '';
  sharing = false;

  /**
   * Widget Assign collaborators
   * @constructor
   * @param {MatDialogRef} _matDialogRef
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaAssignHttpService} _zAssignHttpSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param data
   */
  constructor(private _matDialogRef: MatDialogRef<SinergiaWidgetAssignCollaboratorComponent>,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zFormValidationSrv: SinergiaFormValidationService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zAssignHttpSrv: SinergiaAssignHttpService,
              private _zStoreSrv: SinergiaStoreService,
              @Inject(MAT_DIALOG_DATA) public data: any) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.displayedColumns =  [];
    this.tableConfig = {};
    this.cancelButtonCollaborator = [];

    // get used language
    this.language = this._zLocaleSrv.getCurrentLanguage();

    // set form config
    this.setFormConfig();
    // set table config
    this.setTableConfig();
    // get collaborator list
    this.getCollaboratorsList();
    // profili condivisibili
    this.loadProfiles();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void { }

  ngOnDestroy(): void {
    this.resetForm();
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /** Collection delle istanze del record, richiesta dal servizio dei collaboratori. */
  get collectionName(): string {
    const entityJcrName: string = this.data?.dataForField?.entityJcrName || this.data?.item?.data?.entityJcrName || '';
    return entityJcrName.endsWith('Instances') ? entityJcrName : `${entityJcrName}Instances`;
  }

  /** Identificativo del collaboratore restituito dal servizio. */
  collaboratorId(record: any): string {
    return record?.structuredJcrUUID || record?.structuredId || record?.id;
  }

  /**
   * Close assign collaborats dialog
   */
  closeDialog(): void {
    this._matDialogRef.close();
  }

  /**
   * Set form config
   */
  setFormConfig(): void {
    // init form
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup();

    // initialize config form fields
  let propertiesConfig = keyBy(ASSIGN_COLLABORATOR_FORM_CONFIG, 'name');

  // I profili si scelgono dall'elenco dedicato (non da una proprietà dell'entità).
  delete propertiesConfig.collaborator_profileToShare;
  this.sinergiaForm.addControl('collaborator_profileToShare', new UntypedFormControl([], Validators.required));

  // Check if it is allowed to assign with 'modify'
  // l'azione di salvataggio ha actionType 'Salva' (valore configurato in Admin)
  const actionTypeSave = (this.data.item.actions || []).filter(elem => ['Salva', 'save'].includes(elem.actionType));
  if (actionTypeSave.length === 0 ) {
    propertiesConfig.permission.additionalFieldsConfig.optionsList
      .filter(elem => elem.key === 'modify')
      .map(elem => {
        elem.disabled = true;
        return elem;
    });
  }

  // set properties config
  this.config =  propertiesConfig;
    // set array of properties
  this.properties = Object.keys(this.config);
  }

  /** Carica i profili con cui è possibile condividere il record. */
  loadProfiles(): void {
    this.profilesLoading = true;
    this.subscriptionCollection.loadProfiles =
      this._zAssignHttpSrv.getShareableProfiles(this.data.dataForField.itemJCRUUID, this.collectionName)
        .pipe(finalize(() => this.profilesLoading = false))
        .subscribe(list => {
          this.profiles = list || [];
          this.profilesError = false;
        }, () => {
          this.profiles = [];
          this.profilesError = true;
        });
  }

  get filteredProfiles(): any[] {
    const q = (this.profileQuery || '').trim().toLowerCase();
    if (!q) {
      return this.profiles;
    }
    return this.profiles.filter(p => [p.label, p.userFullName, p.roleName]
      .some(v => !!v && String(v).toLowerCase().includes(q)));
  }

  isProfileSelected(id: string): boolean {
    return this.selectedProfileIds.includes(id);
  }

  toggleProfile(id: string): void {
    this.selectedProfileIds = this.isProfileSelected(id)
      ? this.selectedProfileIds.filter(x => x !== id)
      : [...this.selectedProfileIds, id];
    const control = this.sinergiaForm.get('collaborator_profileToShare');
    control.setValue(this.selectedProfileIds);
    control.markAsDirty();
    this.sinergiaForm.markAsDirty();
  }

  profileName(id: string): string {
    const found = this.profiles.find(p => p.jcrUUID === id);
    return found ? found.label : id;
  }

  /** Profilo già presente fra chi ha l'accesso: una nuova condivisione ne aggiorna il permesso. */
  isAlreadyShared(id: string): boolean {
    return (this.collaboratorsList || []).some(c => c?.profileToShare?.itemId === id);
  }

  /**
   * Set table config
   */
  setTableConfig(): void {
      // Column profileToShare
      // @ts-ignore
      this.tableConfig.profileToShare = cloneDeep(ZW_ASSIGN_COLLABORATOR_PROFILE_TO_SHARED_COL_CONFIG);
      // @ts-ignore
      this.displayedColumns.push('profileToShare');

      // Column profileToShare
      // @ts-ignore
      this.tableConfig.profileSource = cloneDeep(ZW_ASSIGN_COLLABORATOR_PROFILE_SOURCE_COL_CONFIG);
      // @ts-ignore
      this.displayedColumns.push('profileSource');

      // Column action permission
      // @ts-ignore
      this.tableConfig.permissionMultilingual = cloneDeep(ZW_ASSIGN_COLLABORATOR_PERMISSION_COL_CONFIG);
      // @ts-ignore
      this.displayedColumns.push('permissionMultilingual');

      // Column action remove
      const actionconfig = cloneDeep(ZW_COMMON_ACTIONS_ICON_BUTTON_COL_CONFIG);
      // @ts-ignore
      actionconfig.key = 'remove';
      // @ts-ignore
      actionconfig.icon = 'delete';
      // @ts-ignore
      actionconfig.type = 'actionIcon';
      // @ts-ignore
      this.tableConfig.remove = actionconfig;
      // @ts-ignore
      this.displayedColumns.push('remove');
  }

  /**
   * View info in switchDefault case (simple string, string[], and obj with key title)
   * @param value - value of the item to show
   */
  doViewAsText(value: any): string | boolean | number {
    return this._zFormValidationSrv.getFieldValue(value);
  }

  /**
   * call wsRest for add new collaborator.
   */
  addNewCollaborator(): void {
    const fields = cloneDeep(this.config);

    ['permission']
      .map(elem => {
        if (!!fields[elem]) {
          if (!fields[elem].entityComponentFormConfig.validator) {
            fields[elem].entityComponentFormConfig.validator = 'required';
          }
          else if (!fields[elem].entityComponentFormConfig.validator.includes('required')) {
            fields[elem].entityComponentFormConfig.validator = 'required,' + fields[elem].entityComponentFormConfig.validator;
          }
        }
      });

    this._zFormValidationSrv.checkReqFormFieldValidity(this.sinergiaForm, fields);

    if (this.sinergiaForm.valid && this.selectedProfileIds.length > 0) {
      // header richiesti dal servizio sinergia-client-doc
      const headerParameters = {
        itemId: this.data.dataForField.itemJCRUUID,
        collectionName: this.collectionName,
        notify: (!!this.sinergiaForm.get('notify')?.value).toString(),
        permission: this.sinergiaForm.get('permission').value,
        text: !!this.sinergiaForm.get('text')?.value ? this.sinergiaForm.get('text').value : '',
        profileIdList: this.selectedProfileIds.join(',')
      };
      this.sharing = true;
      this.shareError = '';
      this.subscriptionCollection.addNewCollaborator =
         this._zAssignHttpSrv.addNewCollaborator(headerParameters)
           .pipe(
             finalize(() => {
               this.sharing = false;
               this.getCollaboratorsList();
             })
           )
           .subscribe(() => {
             this.resetForm();
           }, err => {
             this.shareError = this.errorText(err, 'Condivisione non riuscita.');
           });
    }
  }

  private errorText(err: any, fallback: string): string {
    const body = err?.error;
    const msg = body?.messageMultilingual?.[this.language] || body?.message;
    return typeof msg === 'string' && msg.trim() && !msg.trim().startsWith('{') ? msg : fallback;
  }

  /**
   * call wsRest for collaborators list
   */
  getCollaboratorsList(): void {
    this.subscriptionCollection.getCollaboratorsList =
      this._zAssignHttpSrv.getCollaborators(this.data.dataForField.itemJCRUUID, this.collectionName)
        .subscribe(response => {
          // reset button delete
          this.cancelButtonCollaborator = [];
          this.collaboratorsList = response || [];
          this.loadError = false;
        }, () => {
          this.collaboratorsList = [];
          this.loadError = true;
        });
  }

  /**
   * For confirm delete collaborator
   * @param {string} structuredJcrUUID
   */
  confirmRemoveCollaborator(structuredJcrUUID: string): void {
    this.cancelButtonCollaborator[structuredJcrUUID] = true;
  }

  /**
   * For remove collaborator
   * @param {string} structuredJcrUUID
   */
  removeCollaborator(structuredJcrUUID: string): void {
    this.subscriptionCollection.getCollaboratorsList =
      this._zAssignHttpSrv.removeCollaborators(this.data.dataForField.itemJCRUUID, structuredJcrUUID, this.collectionName)
        .subscribe(() => {
          this.getCollaboratorsList();
        }, err => {
          this.shareError = this.errorText(err, 'Rimozione della condivisione non riuscita.');
          this.getCollaboratorsList();
        });
  }

  /**
   * reset form
   */
  resetForm(): void {
    this.sinergiaForm.reset();
    this.selectedProfileIds = [];
    this.profileQuery = '';
    this.sinergiaForm.get('collaborator_profileToShare')?.setValue([]);
  }
}
