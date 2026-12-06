import {Component, Inject, OnDestroy, OnInit} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from "@angular/material/dialog";

// services
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaStoreService} from '../../../../../../services/sinergia-store.service';

// models
import {ISubscriptionCollection} from '../../../../../../models';

// const
import {NAME_ENTITY_SINERGIADOC_SYSTEM} from '../../../../config/config';

// ext lib
import {keyBy} from 'lodash';

@Component({
  selector: 'sinergia-item-info-asset',
  templateUrl: './sinergia-item-info-asset.component.html',
  styleUrls: ['./sinergia-item-info-asset.component.scss']
})
export class SinergiaItemInfoAssetComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // Asset configurations
  assetConfig: any;
  // Array field to view
  fields: string[];
  // current language
  language: string;

  /**
   * Sinergia item - dialog info Asset
   *
   * @constructor
   * @param {MatDialogRef} matDialogRef
   * @param data
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaUtilitiesService} zViewSrv
   */
  constructor(private matDialogRef: MatDialogRef<SinergiaItemInfoAssetComponent>,
              @Inject(MAT_DIALOG_DATA) public data: any,
              private zLocaleSrv: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private zViewSrv: SinergiaUtilitiesService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    // set language
    this.language = this.zLocaleSrv.getCurrentLanguage();
    // get config
    this.getConfig();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
  }

  ngOnDestroy(): void {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }

  // Lifecycle hooks - Angular  (fine)

  /**
   * Method for close dialog forgot password
   */
  doCloseDialog(): void {
    this.matDialogRef.close(true);
  }

  /**
   * Method for get config
   */
  getConfig(): void {
    const entityConfig = this._zStoreSrv.getWidgetConfig(NAME_ENTITY_SINERGIADOC_SYSTEM);

    // get form configuration
    const formConfig =
      entityConfig.entityFieldsetList
        .map(elem => {
          const fields = elem.entityFieldsetComponentList.map(field => field.idEntityProperty);
          return  entityConfig.entityComponentList.filter(prop => fields.includes(prop.id)).map(prop => prop.name);
        })[0];

    // get table configuration
    const tableConfig =
      entityConfig.entityComponentList
      .filter(elem => elem.entityComponentTableConfig !== null && elem.entityComponentTableConfig.entityTableColumn === '1')
      .map(prop => prop.name);

    // merge configurations
    this.fields = formConfig.concat(tableConfig.filter(x => formConfig.every(y => y !== x)));

    // get config only for ofiltereder fields
    this.assetConfig =  keyBy(entityConfig.entityComponentList.filter(elem => this.fields.includes(elem.name))
      .map(
        elem => {
          const prop = {
            name: elem.name
          } as any;
          if (elem.type === 'datetime') {
            if (elem.entityComponentWidget && elem.entityComponentWidget.datePattern) {
              prop.datePattern = elem.entityComponentWidget.datePattern;
            }
            else {
              prop.datePatter = null;
            }
          }
          if (elem.entityComponentWidget && elem.entityComponentWidget.type === 'textarea'){
            elem.entityComponentTableConfig.type = elem.entityComponentWidget.type;
          }
          return Object.assign(prop, elem.entityComponentTableConfig);
        }), 'name');
  }

  /**
   * View info in switchDefault case (simple string, string[], and obj with key title)
   * @param {string} name - value of the item to show
   * @param {any} value - value of the item to show
   * @return string | boolean | number
   */
  doViewAsText(name: string, value: any): string | boolean | number {
    if (this.assetConfig[name].componentRelatedName) {
      return this.zViewSrv.getObjValue(value, (this.assetConfig[name].componentRelatedName));
    }
    return this.zViewSrv.getObjValue(value);
  }
}
