import {Component, Input, OnChanges, OnInit, SimpleChanges, ViewChild} from '@angular/core';
import {MatSort} from '@angular/material/sort';
import {MatDialog} from '@angular/material/dialog';
import {MatTableDataSource} from '@angular/material/table';

// Base Field Component
import {SinergiaBaseFieldComponent} from '../sinergia-base-field/sinergia-base-field.component';

// Components
import {SinergiaStructureFormComponent} from './components/sinergia-structure-form/sinergia-structure-form.component';

// services
import {SinergiaUtilitiesService} from '../../../../services/sinergia-utilities.service';
import {SinergiaFormValidationService} from '../../../../services/sinergia-form-validation.service';
import {SinergiaFormCollectionService} from '../../../../services/sinergia-form-collection.service';

// models
import {IDataForm, IEntityComponent, IExpanderRowStructured, IStructureElement, StructureElement} from '../../../../../../models';
import {ZW_COMMON_ACTIONS_ICON_BUTTON_COL_CONFIG} from '../../config/config';

// est lib
import {keyBy, cloneDeep, isEqual} from 'lodash';
import {animate, state, style, transition, trigger} from '@angular/animations';

/** NOTA: La form della Structure non gestisce (per adesso) lookup, asset, structure */
@Component({
  selector: 'sinergia-structure',
  templateUrl: './sinergia-structure.component.html',
  styleUrls: ['./sinergia-structure.component.scss'],
  animations: [
    trigger('detailExpand', [
      state('collapsed', style({height: '0px', minHeight: '0'})),
      state('expanded', style({height: '*'})),
      transition('expanded <=> collapsed', animate('225ms cubic-bezier(0.4, 0.0, 0.2, 1)')),
    ])
  ]
})
export class SinergiaStructureComponent extends SinergiaBaseFieldComponent implements OnChanges, OnInit {
  // information of the info: entityJcrName & jcrUUID
  @Input() data: IDataForm;

  @ViewChild(MatSort, {static: true}) sortTable: MatSort;

  // structure info: data, config & other
  structure: IStructureElement;

  // expanderRowStructured
  expandedElement: IExpanderRowStructured;

  /**
   * @constructor
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {MatDialog} _matDialog
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaFormCollectionService} _zFormCollectionSrv
   */
  constructor(private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _matDialog: MatDialog,
              private _zFormValidationSrv: SinergiaFormValidationService,
              private _zFormCollectionSrv: SinergiaFormCollectionService) {
    super();

    // process structured config for form & table
    this.structure = new StructureElement();
    this.structure.source = new MatTableDataSource<any>();

    // initialize for all structure field expanded row of table
    this.expandedElement = {} as IExpanderRowStructured;
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void { }

  ngOnChanges(changes: SimpleChanges) {
    if (!!changes?.config?.currentValue) {
      if (!isEqual(changes.config.previousValue, changes.config.currentValue)) {
          this.processConfig();
      }
    }

    if (!!changes?.formCtl?.currentValue) {
      if (!isEqual(changes.formCtl.previousValue, changes.formCtl.currentValue)) {
        this.structure.source.data = this.formCtl.value;
      }
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Process config
   */
  processConfig(): void {
    // table config
    this.structure.tableConfig =
      keyBy(
        (this.config.entityComponentRelated as IEntityComponent[])
          .filter(elem => elem.permissions?.visible && elem.entityComponentTableConfig !== null)
          .map( elem => {
            const prop = {
              name: elem.name
            } as any;

            if (elem.idComponentRelated && !isNaN(elem.idComponentRelated)) {
              prop.componentRelatedName = (elem.entityComponentRelated as IEntityComponent).name;
            }

            prop.type = elem?.entityComponentWidget?.type === 'textarea' ? elem.entityComponentWidget.type : elem.type;
            prop.datePattern = elem.entityComponentWidget && elem.entityComponentWidget.datePattern ? elem.entityComponentWidget.datePattern : null;
            prop.style = 'sinergia-col-md';
            return Object.assign(elem.entityComponentTableConfig, prop);
          }), 'name');

    // set displayed collumns
    this.structure.displayedColumns =
      (this.config.entityComponentRelated as IEntityComponent[])
        .filter(relprop => relprop.permissions?.visible)
        .map(relprop => relprop.name);

    this.structure.formConfig =
      (this.config.entityComponentRelated as IEntityComponent[])
        .filter(relprop => !!relprop.entityComponentFormConfig && relprop.permissions.visible);


    // check if need column actions: 'add'
    if (this.config.permissions.writable) {
      const actionconfig = cloneDeep(ZW_COMMON_ACTIONS_ICON_BUTTON_COL_CONFIG);
      // @ts-ignore
      actionconfig.key = 'modify';
      // @ts-ignore
      actionconfig.icon = 'create';
      // @ts-ignore
      actionconfig.type = 'actionIcon';
      // @ts-ignore
      this.structure.tableConfig.modify = actionconfig;
      // @ts-ignore
      this.structure.displayedColumns.push('modify');
    }

    // check if need column actions: 'del'
    if (this.config.permissions.removable) {
      const actionconfig = cloneDeep(ZW_COMMON_ACTIONS_ICON_BUTTON_COL_CONFIG);
      // @ts-ignore
      actionconfig.key = 'remove';
      // @ts-ignore
      actionconfig.icon = 'delete';
      // @ts-ignore
      actionconfig.type = 'actionIcon';
      // @ts-ignore
      this.structure.tableConfig.remove = actionconfig;
      // @ts-ignore
      this.structure.displayedColumns.push('remove');
    }

    // init sort of the table
    this.structure.source.sort = this.sortTable;
    // allows sorting  case-insensitive
    this.structure.source.sortingDataAccessor = ((element, sortHeaderId) => this.getPropertyValue(element, sortHeaderId));
  }

  /**
   * Method to apply the sort on the fields of the column passed in input
   * @param {any} element - dataset
   * @param {any} sortHeaderId - campo su cui deve essere effettuata la ricerca
   * @return {string}
   */
  getPropertyValue(element: any, sortHeaderId: string): string | number {
    const value = this._zFormValidationSrv.getFieldValue(element[sortHeaderId]);
    return typeof value === 'string' ? value.toLocaleLowerCase() : value.toString();
  }

  /**
   * Open dialog for new structured properties
   */
  addStructureData(): void {
    const structureFormRef = this._matDialog.open(SinergiaStructureFormComponent, {
      data: {
        title: this.config.labelMultilingual[this.language],
        properties: keyBy(this.structure.formConfig, 'name'),
        data: null,
        parentField: this.config.name,
        itemJCRUUID: this.data.itemJCRUUID,
        entityJcrName: this.data.entityJcrName
      }
    });

    // add new str data to list
    structureFormRef.afterClosed()
      .subscribe(newStrElem => {
        // this.recordsStructuredErrorList = [];
        if (newStrElem) {
          for (const elem of this.structure.source.data) {
            if (isEqual(elem, newStrElem)) {
              return;
            }
          }

          // set value for boolean
          let booleanFields = [];
          booleanFields =  this.structure.formConfig
              .filter(elem => elem.type === 'boolean');

          if (!!booleanFields && booleanFields.length !== 0) {
            this._zFormValidationSrv.transformBooleanString(booleanFields, newStrElem, false);
          }

          // se non ci sono uguali aggiungo
          this.structure.source.data = this.structure.source.data.concat(newStrElem);
          // store data in the FormControlName
          this.formCtl.setValue(this.structure.source.data);
          this.formCtl.markAsDirty();

          // set itemDetailsForm as dirty
          // this.sinergiaForm.markAsDirty(); // TODO provare effettuare set markAsDirty on formCtl
        }
      });
  }

  /**
   * Mark view side record's error status
   * @param {any} strProp
   * @return boolean
   */
  isStructureRecordValid(strProp: any): boolean {
    const key = 'item_' + (!!this.data.itemJCRUUID ? this.data.itemJCRUUID : this.data.entityJcrName ) + '_' + this.config.name;
    const errorsList = this._zFormCollectionSrv.getStructureErrorList(key);
    if (!!errorsList) {
      // control on new record
      for (const record of errorsList) {
        if (isEqual(strProp, record)) {
          return false;
        }
      }
    }
    return true;
  }

  /**
   * Engine-native rows need not have a legacy JCR identifier.
   */
  hideActionIcon(name: string, strProp: any): boolean {
    return false;
  }

  /**
   * Execute icon action in the structured table
   * @param {string} actionType - type of the action
   * @param {any} item
   */
  executeAction(actionType: string, item: any): void {
    switch (actionType) {
      case 'remove':
        for (const [index, elem] of this.structure.source.data.entries()) {
          if (isEqual(item, elem)) {
            // delete record from the list
            const tmplist = this.structure.source.data;
            tmplist.splice(index, 1);
            this.structure.source.data = tmplist;
            // update form field value
            this.formCtl.setValue(this.structure.source.data);
            // set formCtl as dirty
            this.formCtl.markAsDirty();
          }
        }
        break;
      case 'modify':
        const strPropFormRef = this._matDialog.open(SinergiaStructureFormComponent, {
          data: {
            title: this.config.labelMultilingual[this.language],
            properties: keyBy(this.structure.formConfig, 'name'),
            parentField: this.config.name,
            itemJCRUUID: this.data.itemJCRUUID,
            entityJcrName: this.data.entityJcrName,
            data: item,
          }
        });

        // add new str data to list
        strPropFormRef.afterClosed()
          .subscribe(modifiedItem => {
            if (modifiedItem) {
              // get field with type 'boolean'
              const booleanFields =
                this.structure.formConfig
                  .filter(element => element.type === 'boolean');

              if (!!booleanFields && booleanFields.length !== 0) {
                this._zFormValidationSrv.transformBooleanString(booleanFields, modifiedItem, false);
              }

              // replace modified elem
              for (const [index, elem] of this.structure.source.data.entries()) {

                if (elem === item || (item.structuredJcrUUID &&
                    item.structuredJcrUUID === elem.structuredJcrUUID)) {
                  this.structure.source.data.splice(index, 1, {...item, ...modifiedItem});
                  // trigger detect change
                  this.structure.source.data = this.structure.source.data.concat();
                  this.formCtl.setValue(this.structure.source.data);
                  this.formCtl.markAsDirty();
                  break;
                }
              }
            }
          });
        break;
    }
  }

  /**
   * View info in switchDefault case (simple string, string[], and obj with key title)
   * @param value - value of the item to show
   * @returns {string | number} value to view
   */
  viewAsText(value: any): string | number {
    return this._zFormValidationSrv.getFieldValue(value) as string | number;
  }

  /**
   * Expand structured table field
   * @param {any} strProp
   * @param {string} col
   * @returns {boolean}
   */
  expandTableField(strProp: any, col: string): void {
    if (this.expandedElement.col === col &&  this.expandedElement.record[col] === strProp[col]) {
      this.expandedElement = {} as IExpanderRowStructured;
    }
    else {
      this.expandedElement.col = col;
      this.expandedElement.record = strProp;
    }
  }
}
