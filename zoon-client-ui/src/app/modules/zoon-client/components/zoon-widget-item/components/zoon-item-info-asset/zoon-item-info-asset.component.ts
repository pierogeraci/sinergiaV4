import {Component, Inject, OnDestroy, OnInit} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from "@angular/material/dialog";

// services
import {ZoonLocaleService} from '../../../../../../services/zoon-locale.service';
import {ZoonUtilitiesService} from '../../../../../zoon-common/services/zoon-utilities.service';
import {ZoonStoreService} from '../../../../../../services/zoon-store.service';

// models
import {ISubscriptionCollection} from '../../../../../../models';

// const
import {NAME_ENTITY_ZOONDOC_SYSTEM} from '../../../../config/config';

// ext lib
import {keyBy} from 'lodash';

@Component({
  selector: 'zoon-item-info-asset',
  templateUrl: './zoon-item-info-asset.component.html',
  styleUrls: ['./zoon-item-info-asset.component.scss']
})
export class ZoonItemInfoAssetComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // Asset configurations
  assetConfig: any;
  // Array field to view
  fields: string[];
  // current language
  language: string;

  /**
   * Zoon item - dialog info Asset
   *
   * @constructor
   * @param {MatDialogRef} matDialogRef
   * @param data
   * @param {ZoonLocaleService} zLocaleSrv
   * @param {ZoonStoreService} _zStoreSrv
   * @param {ZoonUtilitiesService} zViewSrv
   */
  constructor(private matDialogRef: MatDialogRef<ZoonItemInfoAssetComponent>,
              @Inject(MAT_DIALOG_DATA) public data: any,
              private zLocaleSrv: ZoonLocaleService,
              private _zStoreSrv: ZoonStoreService,
              private zViewSrv: ZoonUtilitiesService) {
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
    const entityConfig = this._zStoreSrv.getWidgetConfig(NAME_ENTITY_ZOONDOC_SYSTEM);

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
