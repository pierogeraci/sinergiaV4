import {Component, Inject, OnDestroy, OnInit, ViewEncapsulation} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';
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

  // configurazione da entities per recuperare dalla property 'profileToShare' il filters passato da be
  const entityConfigTmp = this._zStoreSrv.getEntityConfig(this.data.item.data.entityJcrName);

  const filtersProfileToShare = entityConfigTmp.entityComponentList
    .filter(elem => elem.name === 'profileToShare')
    .map(elem => elem.filters)[0];
          propertiesConfig.collaborator_profileToShare.filters = filtersProfileToShare;

  // Check if it is allowed to assign with 'modify'
  const actionTypeSave = this.data.item.actions.filter(elem => elem.actionType === 'save');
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

    ['collaborator_profileToShare', 'permission']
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

    // for now it has no validator except required
    // this._zFormValidationSrv.checkFormValidity(this.sinergiaForm, fields);

    if (this.sinergiaForm.valid) {
      const headerParameters = {
        itemJCRUUID: this.data.dataForField.itemJCRUUID,
        notify: !!this.sinergiaForm.get('notify').value,
        permission: this.sinergiaForm.get('permission').value,
        text: !!this.sinergiaForm.get('text').value ? this.sinergiaForm.get('text').value : '',
        profileJcrUUIDList: ''
      };
      // @ts-ignore
      headerParameters.notify = headerParameters.notify.toString();

      const collaboratorValue = this.sinergiaForm.get('collaborator_profileToShare').value;

      for (const selected of collaboratorValue) {
        headerParameters.profileJcrUUIDList = headerParameters.profileJcrUUIDList + selected.jcrUUID + ',';
      }
      headerParameters.profileJcrUUIDList = headerParameters.profileJcrUUIDList.slice(0, -1);
      this.subscriptionCollection.addNewCollaborator =
         this._zAssignHttpSrv.addNewCollaborator(headerParameters)
           .pipe(
             finalize(() => {
               this.resetForm();
               this.getCollaboratorsList();
             })
           )
           .subscribe(response => { });
    }
  }

  /**
   * call wsRest for collaborators list
   */
  getCollaboratorsList(): void {
    this.subscriptionCollection.getCollaboratorsList =
      this._zAssignHttpSrv.getCollaborators(this.data.dataForField.itemJCRUUID)
        .subscribe(response => {
          // reset button delete
          this.cancelButtonCollaborator = [];
          this.collaboratorsList = response;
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
      this._zAssignHttpSrv.removeCollaborators(this.data.dataForField.itemJCRUUID, structuredJcrUUID)
        .subscribe(response => {
          this.getCollaboratorsList();
        });
  }

  /**
   * reset form
   */
  resetForm(): void {
    this.sinergiaForm.reset();
  }
}
