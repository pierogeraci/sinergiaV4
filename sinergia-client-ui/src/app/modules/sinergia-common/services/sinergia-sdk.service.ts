import {Injectable, NgZone} from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';
import {UntypedFormGroup} from '@angular/forms';
import {Location} from '@angular/common';
import {MatDialog} from '@angular/material/dialog';

// ext lib
import {Observable, of, throwError} from 'rxjs';
import {catchError, map, filter, tap} from 'rxjs/operators';
import * as _moment from 'moment';
import * as _lodash from 'lodash';
import {cloneDeep} from 'lodash';

// models
import {IEntityComponentCollection, IMultilingual, IResultResponse, RestTypes, SnackbarNoticeTypes} from '../../../models';

// services
import {SinergiaUtilitiesService} from './sinergia-utilities.service';
import {SinergiaStoreService} from '../../../services/sinergia-store.service';
import {SinergiaService} from '../../../services/sinergia.service';
import {SinergiaClientHttpService} from '../../sinergia-client/services';
import {SinergiaCommonPathService} from './sinergia-common-path.service';
import {SinergiaLocaleService} from '../../../services/sinergia-locale.service';

// const
import {HOME_PATH, ITEM_PATH} from '../../../config/config';
import {ERROR_MESSAGE_NOT_PERMISSION_FOR_NEW_ITEM, ERROR_MESSAGE_PARAMETER_IMPORTED_CODE, Z_CONFIRM_DIALOG_CONFIG, ZW_INFO_DIALOG_CONFIG} from '../config/config';

// components
import {SinergiaWidgetConfirmDialogComponent} from "../components/sinergia-confirm-dialog/sinergia-widget-confirm-dialog.component";
import {SinergiaWidgetInfoDialogComponent} from "../components/sinergia-widget-info-dialog/sinergia-widget-info-dialog.component";
import {SinergiaWidgetUploadDialogComponent} from "../components/sinergia-widget-upload-dialog/sinergia-widget-upload-dialog.component";

@Injectable()
export class SinergiaSdkService {
  _of: any;
  _filter: any;
  _tap: any;

  // base path
  basePath: string;
  // manage moment
  moment: any;
  // for use lybrary lodash
  lodash: any;
  // imported filters from js for the lookup
  importedAdditionalFilters: any;

  // campi della form su cui deve essere applicato UTC - default per tutti i progetti 'creationDate', 'lastModified'
  private _fieldsUseUtc = ['creationDate', 'lastModified'];

  /**
   * @constructor
   * @param {HttpClient} _http
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaService} _sinergiaSvr
   * @param {SinergiaClientHttpService} _zClientHttpSrv
   * @param {SinergiaCommonPathService} _zCommonPathSrv
   * @param {Location} _location
   * @param {MatDialog} _matDialog
   */
  constructor(private _http: HttpClient,
              private _zStoreSrv: SinergiaStoreService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _sinergiaSvr: SinergiaService,
              private _zClientHttpSrv: SinergiaClientHttpService,
              private _zCommonPathSrv: SinergiaCommonPathService,
              private _location: Location,
              private _ngZone: NgZone,
              private _matDialog: MatDialog) {
    this._of = of;
    this._filter = filter;
    this._tap = tap;

    this.basePath = this._sinergiaSvr.getBuildCongif().sinergiaBasePath;
    this.moment = _moment;
    this.lodash = _lodash;
    // init imported filter for lookup
    this.importedAdditionalFilters = {};
  }

  // Manage Form ////////////////////////////////
  /**
   * Set Form Property Value
   * @param {FormGroup} form
   * @param {string} property
   * @param {any} value
   */
  setFormPropertyValue(form: UntypedFormGroup, property: string, value: any): void {
    if (!!form && !!property) {
      const fcn = form.get(property);
      if (!!fcn) {
        fcn.setValue(value);
      }
    }
  }

  /**
   * Set Form Property Value
   * @param {FormGroup} form
   * @param {string} property
   */
  getFormPropertyValue(form: UntypedFormGroup, property: string): any {
    if (!!form && !!property) {
      const fcn = form.get(property);
      if (!!fcn) {
        return fcn.value;
      } else {
        return null;
      }
    }
  }

  /**
   * Set Form Property Disable
   * @param {FormGroup} form
   * @param {string} property
   * @param {IEntityComponentCollection} config - field settings
   * @param {boolean} value - true disable the form property
   */
  setFormPropertyDisable(form: UntypedFormGroup, property: string, config: IEntityComponentCollection, value: boolean): void {
    if (!!form && !!property) {
      // get current item
      const item = this._zStoreSrv.getItemStore('current');

      if (!!value) {
        const propertyInd = item.permissions.writable.indexOf(property);
        if (propertyInd > -1) {
          item.permissions.writable.splice(propertyInd, 1);

          if (['textbox', 'textarea', 'checkbox', 'switch', 'combobox'].includes(config[property].entityComponentWidget.type)) {
            form.get(property).disable();
          }
        }
      }
      else {
        const original = this._zStoreSrv.getItemStore('original');
        const propertyInd = original.permissions.writable.indexOf(property);

        item.permissions.writable.splice(propertyInd, 0, property);

        if (['textbox', 'textarea', 'checkbox', 'switch', 'combobox'].includes(config[property].entityComponentWidget.type)) {
          form.get(property).enable();
        }
      }

      this._zStoreSrv.setItemStore('current', item);

      config[property].permissions.writable = !value;
    }
  }

  /**
   * Get property suggested list
   * @param {string} property
   * @param {any[]} forms
   */
  getPropertySuggestedList(property: string, forms: any[]): void {
    if (!!forms) {
      let properties = property.split(',').map(elem => elem.trim());
      for (const form of forms) {
        let suggestedListsProps = Object.keys(form.collections.suggestedLists);
        let propToLoad = properties.filter(elem => suggestedListsProps.includes(elem));
        if (propToLoad.length > 0) {
          form.getSuggestedPropertyList(propToLoad.join(','), false);
        }
      }
    }
  }

  /**
   * Set sugested list value of sinergia-form cmt
   * @param {string} property
   * @param {any[]} list
   * @param {any[]} forms
   */
  setSuggestedListValue(property: string, list: any[], forms: any[]): void {
    if (!!forms) {
      for (const form of forms) {
        if (!!form.collections.suggestedLists[property]) {
          form.collections.suggestedLists[property] = list;
          break;
        }
      }
    }
  }

  /**
   * Get sugested list value of sinergia-form cmt
   * @param {string} property
   * @param {any[]} forms
   */
  getSuggestedListValue(property: string, forms: any[]): any {
    if (!!forms) {
      for (const form of forms) {
        if (!!form.collections.suggestedLists[property]) {
          return cloneDeep(form.collections.suggestedLists[property]);
        }
      }
    }
  }

  /**
   * Set Form Control Disabled: use for fcn of _autocomplete
   * @param {FormGroup} form
   * @param {string} property
   */
  disabledFormControl(form: UntypedFormGroup, property: string): void {
    if (!!form.get(property)) {
      form.get(property).disable();
    }
  }

  /**
   * Set Form Control Enable: use for fcn of _autocomplete
   * @param {FormGroup} form
   * @param {string} property
   */
  enableFormControl(form: UntypedFormGroup, property: string): void {
    form.get(property).enable();
  }

  /**
   * Set Form Property Visible
   * @param {string} property
   * @param {boolean} value
   * @param {Function} processItemData
   * @example this._zSdkSrv.setFormPropertyVisible('name', true, this.processItemData.bind(this));
   */
  setFormPropertyVisible(property: string, value: boolean, processItemData: Function): void {
    if (!!property) {
      // get current item
      const item = this._zStoreSrv.getItemStore('current');

      if (!!value) {
        const propertyInd = item.permissions.visible.indexOf(property);
        if (propertyInd > -1) {
          item.permissions.visible.splice(propertyInd, 1);
        }
      }
      else {
        const propertyInd = item.permissions.visible.indexOf(property);
        if (propertyInd === -1) {
          item.permissions.visible.push(property);
        }
      }
      processItemData(item.permissions);
      this._zStoreSrv.setItemStore('current', item);
    }
  }

  /**
   * Set permissions on preLoad
   */
  setPermissionsOnPreLoad(): void {
    // settare i permessi sia in current che in original
  }

  /**
   * Set FieldSetList (accordion) expanded or collapsed, default expanded
   * @param {fieldset} any
   * @param {boolean} cond true: expanded, false: collapse
   */
  setFieldsetExpanded(fieldset: any, cond: boolean): void {
    fieldset.expanded = cond;
  }
  // Manage Form - end //////////////////////////

  // Manage Store Data //////////////////////////
  /**
   * Get profile data
   */
  getUser(): void {
    return this._zStoreSrv.getAuth('user');
  }
  // Manage Store Data - end ////////////////////

  // View Message ///////////////////////////////
  /**
   * View message on snackbar
   */
  viewSnackBarMessage(type: SnackbarNoticeTypes, messageMultilingual: IMultilingual): void {
    this._zUtilitiesSrv.viewSnackBar(type, messageMultilingual);
  }
  // View Message - end /////////////////////////

  // REST ///////////////////////////////////////
  /**
   * Execute rest
   * @param {RestTypes} type - type of the http services
   * @param {string} path - service path
   * @param {any} headers - headers parameters
   * @param {any} body - body parameters
   * @returns {Observable<any>}
   */
  executeRest(type: RestTypes, path: string, headers: any[] = null, body: any = null): Observable<any> {
    if (!type || !path) {
      return null;
    }

    // processing of the header parameters
    let httpHeaders = new HttpHeaders();
    if (headers !== null ) {
      for (const [key, value] of Object.entries(headers)) {
        if (typeof value === 'string') {
          httpHeaders = httpHeaders.append(key, value);
        } else {
          httpHeaders = httpHeaders.append(value.key, value.value.toString());
        }
      }
    }

    switch (type) {
      case 'get':
        return this._http.get<any>(path, {headers: httpHeaders})
          .pipe(
            map((response: any) => {
              return response.data;
            }),
            catchError(err => {
              return throwError(err.error);
            })
          );
      case 'post':
        return this._http.post<any>(path, body, {headers: httpHeaders})
          .pipe(
            map((response: any) => {
              return response.data;
            }),
            catchError(err => {
              return throwError(err.error);
            })
          );
      case 'put':
        return this._http.put<any>(path, body, {headers: httpHeaders})
          .pipe(
            map((response: any) => {
              return response.data;
            }),
            catchError(err => {
              return throwError(err.error);
            })
          );
      case 'delete':
        return this._http.delete<any>(path, {headers: httpHeaders})
          .pipe(
            map((response: any) => {
              return response.data;
            }),
            catchError(err => {
              return throwError(err.error);
            })
          );
    }
  }

  /**
   * Call wsRest for send table configuration
   * @param {any} payload
   * @returns {Observable<any>} Observable del rest di executionRule
   */
  executionRule(payload: any): Observable<any> {
    // get path
    const url = this._zCommonPathSrv.getExecutionRule();
    return this._http.post<any>(url, payload)
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }
  // REST - end /////////////////////////////////

  /**
   * Verify value is Moment
   * @param {any} date
   * @return {boolean}
   */
  verifyIsMoment(date: any): boolean {
    return !!_moment.isMoment(date);
  }

  /**
   * Exacute navigate from pre-post action (form intem & execute single action in entity table)
   * @param {any} data
   */
  executeNavigation(data: any): void {

    let path = '';
    switch (data.type) {
      case 'item':
        // Da passare il seguente oggetto tramite JS
        //    data = {
        //      type: 'item',
        //      entityName: 'nome-entity'
        //      idItem: 'idItem'
        //    }

        // check for errors in the object passed by the imported JS function
        if(!data?.idItem || !data?.entityName) {
          this.viewSnackBarMessage('error', ERROR_MESSAGE_PARAMETER_IMPORTED_CODE);
          return;
        }

        // set property for item navigation
        path = this._setItemNavigation(data);
        this._sinergiaSvr.executeNavigate(path);
        break;
      case 'new-item':
        // Da passare il seguente oggetto tramite JS
        //    data = {
        //      type: 'new_item',
        //      entityName: 'nome-entity'
        //    }

        // check for errors in the object passed by the imported JS function
        if(!data?.entityName) {
          this.viewSnackBarMessage('error', ERROR_MESSAGE_PARAMETER_IMPORTED_CODE);
          return;
        }

        // check if can create new item of entityName
        let entityConfig = this._zStoreSrv.getEntityConfig(data.entityName);
        if (!!entityConfig) {
          if(entityConfig.creatable === '1') {

            data.idItem = 'create_new_sdk';
            // set property for item navigation
            path = this._setItemNavigation(data);
            this._sinergiaSvr.executeNavigate(path);
          } else {
            this.viewSnackBarMessage('error', ERROR_MESSAGE_NOT_PERMISSION_FOR_NEW_ITEM);
            return;
          }
        } else {
          this._zClientHttpSrv.getEntities(data.entityName)
            .subscribe((missingEntities: any) => {
              // add validator 'number' for type field long and double
              for (const entity of missingEntities) {
                entity.entityComponentList
                  .filter(elem => !!elem.entityComponentFormConfig && (elem.type === 'long' || elem.type === 'double'))
                  .map(elem => !!elem.entityComponentFormConfig.validator ?
                    elem.entityComponentFormConfig.validator = elem.entityComponentFormConfig.validator + ',number' :
                    elem.entityComponentFormConfig.validator = 'number'
                  );
                entityConfig = entity;
                // @ts-ignore
                this._zStoreSrv.setEntityConfig(this.entityName, entity);
              }

              if(entityConfig.creatable === '1') {

                data.idItem = 'create_new_sdk';
                // set property for item navigation
                path = this._setItemNavigation(data);
                this._sinergiaSvr.executeNavigate(path);
              } else {
                this.viewSnackBarMessage('error', ERROR_MESSAGE_NOT_PERMISSION_FOR_NEW_ITEM);
                return;
              }
            },
              error => {
              return;
              });

        }
        break;
      case 'previous_page':
      // Da passare il seguente oggetto tramite JS
      //    data = {
      //      type: 'previous_page',
      //    }
        this._location.back();
        break;
      case 'workplace':
        // Da passare il seguente oggetto tramite JS
        //    data = {
        //      type: 'workplace',
        //    }
        // goto sinergia-client home
        this._sinergiaSvr.executeNavigate(HOME_PATH);
        break;
      case 'external':
        // Da passare il seguente oggetto tramite JS
        //    data = {
        //      type: 'external',
        //      url: url
        //    }

        // check for errors in the object passed by the imported JS function
        if(!data?.url) {
          this.viewSnackBarMessage('error', ERROR_MESSAGE_PARAMETER_IMPORTED_CODE);
          return;
        }

        window.open(data.url, "_blank");
        break;

      default:
        this.viewSnackBarMessage('error', ERROR_MESSAGE_PARAMETER_IMPORTED_CODE);
    }
  }

  /**
   * private method for navigate to Item
   * @param data
   * @private
   * @return {string} - path
   */
  private _setItemNavigation(data: any): string {

    // buffer current state
    this._zStoreSrv.bufferCurrentState();
    // set entityName in store
    this._zStoreSrv.setItemState('entityName', data.entityName);

    // set idItem in store for new item
    this._zStoreSrv.setItemState('id', data.idItem);

    // set path
    return ITEM_PATH;
  }

  /**
   * Set imported additional filter for lookup/autocomplete field
   * @param {string} property
   * @param {any[]} filter
   */
  setAdditionalFieldFilter(property: string, filter: any[]): void {
    this.importedAdditionalFilters[property] = filter;
  }

  /**
   * Get imported additional filter for lookup/autocomplete field
   * @param {string} property
   * @return {any[]}
   */
  getAdditionalFieldFilter(property: string): any[] {
    return this.importedAdditionalFilters[property];
  }

  /**
   * Open confirm dialog (async)
   * @param {string | IMultilingual} title
   * @param {IMultilingual} message
   * @param {string} styleButtonConfim - default = 'zs-bg-darkblue'
   * @return Promise<boolean>
   *
   * esempio chiamata
   * this._zSdkSrv.openConfirmDialog(
      'sinergia-client.widget-item.title-confirm',
      {'it': 'Si prega di confermare l\'eliminazione',	'en': 'Please confirm deletion'},
      'zs-bg-darkblue'
   ).then(result => {console.log( result);});
   **/
  async openConfirmDialog(title: string | IMultilingual, message: string | IMultilingual, styleButtonConfim = 'zs-bg-darkblue'): Promise<boolean> {
    const config = Z_CONFIRM_DIALOG_CONFIG;

    config.data = {
      title,
      message,
      labelButtonConfim: null,
      styleButtonConfim
    };

    // Il dialogo va aperto dentro la zona Angular. Se la chiamata arriva da un
    // contesto esterno (per esempio codice dell'azione eseguito dinamicamente),
    // la finestra viene creata ma il suo contenuto non viene mai aggiornato:
    // testi e pulsanti resterebbero vuoti.
    const confirmDialogRef = this._ngZone.run(() => this._matDialog.open(SinergiaWidgetConfirmDialogComponent, config));
    return await confirmDialogRef.afterClosed()
      .toPromise()
      .then(result => {
        if (!!result) {
          return Promise.resolve(true);
        } else {
          return Promise.resolve(false);
        }
      });
  }

/**
 * Open Info dialog (async)
 * @param {string | IMultilingual} title
 * @param {IMultilingual} message
 * @param {string} styleButtonConfim - default = 'zs-bg-darkblue'
 * @return Promise<boolean>
 *
 * esempio chiamata
 * this._zSdkSrv.openInfoDialog(
 'sinergia-client.widget-item.title-confirm',
 {'it': 'Si prega di confermare l\'eliminazione',	'en': 'Please confirm deletion'},
 'zs-bg-darkblue'
 ).then(result => {console.log( result);});
 **/
  async openInfoDialog(title: string | IMultilingual, message: IMultilingual, styleButtonConfim = 'zs-bg-darkblue'): Promise<boolean> {
    const config = ZW_INFO_DIALOG_CONFIG;

    config.data = {
      title,
      message,
      labelButtonConfim: null,
      styleButtonConfim
    };

    const infoDialogRef = this._matDialog.open(SinergiaWidgetInfoDialogComponent, config);
    return await infoDialogRef.afterClosed()
      .toPromise()
      .then(result => {
        return true;
      });
  }

  /**
   * Open Upload file dialog (async)
   * @param {string | IMultilingual} title
   * @param {IMultilingual} message
   * @param {string | IMultilingual} labelButtonConfim
   * @param {string} styleButtonConfim - default = 'zs-bg-darkblue'
   * @return Promise<any>
   *
   * esempio chiamata
   * this._zSdkSrv.openUploadDialog(
   {it: '', en: '' } | 'sinergia-client.widget-item.title-confirm',
   {'it': 'Si prega di confermare l\'eliminazione',	'en': 'Please confirm deletion'},
   {it: '', en: '' } | 'sinergia-client.widget-item.confirm',
   'zs-bg-darkblue'
   ).then(result => {console.log( result);});
   **/
  async openUploadDialog(title: string | IMultilingual, message: IMultilingual | null, labelButtonConfim: string | IMultilingual, styleButtonConfim = 'zs-bg-darkblue'): Promise<any> {
    const config = ZW_INFO_DIALOG_CONFIG;

    config.data = {
      title,
      message,
      labelButtonConfim,
      styleButtonConfim
    };

    const uploadDialog = this._matDialog.open(SinergiaWidgetUploadDialogComponent, config);
    return await uploadDialog.afterClosed()
      .toPromise()
      .then(result => {
        // se inserito file e premuto button conferma result sarà di tipo file, altrimenti sarà null
        return Promise.resolve(result);
      });
  }

  /**
   * Il campo è iserito tra quelli su cui deve essere applicato UTC
   * @param fields
   */
  addFieldsUseUtc(fields: string[]): void {
    this._fieldsUseUtc.push(...fields);
  }

  /**
   * Verifica se il campo è iserito tra quelli su cui deve essere applicato UTC
   * @param field
   * @return boolean - true: applicare UTC al campo della form
   */
  checkFieldsUseUtc(field: string): boolean {
    return this._fieldsUseUtc.includes(field);
  }

}
