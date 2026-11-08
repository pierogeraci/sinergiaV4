import {Component, ElementRef, Input, OnChanges, SimpleChanges, ViewChild} from '@angular/core';
import {AbstractControl} from '@angular/forms';
import {Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';
import {MatTableDataSource} from '@angular/material/table';

// components
import {SinergiaWidgetConfirmDialogComponent} from '../sinergia-confirm-dialog/sinergia-widget-confirm-dialog.component';

// services
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaUtilitiesService} from '../../services/sinergia-utilities.service';
import {SinergiaAssetHttpService} from './services/sinergia-asset-http.service';
import {SinergiaService} from '../../../../services/sinergia.service';

// models
import {IAsset, IDataForm, IMultilingual, ISubscriptionCollection} from '../../../../models';

// const
import {INFO_MESSAGE_VERSION_COLUMN, Z_CONFIRM_DIALOG_CONFIG} from '../../config/config';
import {
  ASSET_PREVIEW_PATH, MAJOR, MINOR,
  ZW_DELETE_ICON_ACTION_COL_CONFIG,
  ZW_DOWNLOAD_ICON_ACTION_COL_CONFIG,
  ZW_PREVIEW_ICON_ACTION_COL_CONFIG
} from '../../../../config/config';

// ext lib
import {isEqual} from 'lodash';

@Component({
  selector: 'sinergia-asset',
  templateUrl: './sinergia-asset.component.html',
  styleUrls: ['./sinergia-asset.component.scss']
})
export class SinergiaAssetComponent implements OnChanges {
  @Input() formCtrl: AbstractControl;
  @Input() data: IDataForm;
  @Input() settings?: any; // TODO Virgy: creare Interfaccia

  @ViewChild('fileInputMajor', {static: false}) fileInputMajor: ElementRef;
  @ViewChild('fileInputMinor', {static: false}) fileInputMinor: ElementRef;
  @ViewChild('inputVersion', {static: false}) inputVersion: ElementRef;
  @ViewChild('anchorElement', {static: false}) anchor: ElementRef;

  // subscriber collections
  subscriptionCollection: ISubscriptionCollection;
  // current language
  language: string;
  // visible state of the asset by asset permission
  viewAsset: boolean;
  // asset list to view
  assetList: MatTableDataSource<any>;

  // variable for manage spinner in asset
  isLoadingAsset: boolean;

  // flag to check add asset
  addableAsset: boolean;
  // info message box info
  infoMessage: IMultilingual;
  //
  minor = MINOR;
  major = MAJOR;

  /**
   * @constructor
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {Router} _router
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaAssetHttpService} _zAssetHttpSrv
   * @param {MatDialog} _zMatDialog
   * @param {SinergiaService} _sinergiaSrv
   */
  constructor(private _zLocaleSrv: SinergiaLocaleService,
              private _router: Router,
              private _zStoreSrv: SinergiaStoreService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zAssetHttpSrv: SinergiaAssetHttpService,
              private _zMatDialog: MatDialog,
              private _sinergiaSrv: SinergiaService) {

    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.infoMessage = INFO_MESSAGE_VERSION_COLUMN;

    // get used language
    this.language = this._zLocaleSrv.getCurrentLanguage();
    this.viewAsset = false;
    this.assetList = new MatTableDataSource<any>();
    this.isLoadingAsset = false;
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.initAsset();
  }

  /**
   * @param {SimpleChanges} changes
   */
  ngOnChanges(changes: SimpleChanges) {
    if (!!changes?.formCtrl?.currentValue) {
      if (!isEqual(changes.formCtrl.previousValue, changes.formCtrl.currentValue)) {
        this.assetList.data =
          this.formCtrl.value
            .filter(elem => !elem.modifyForServer || (!!elem.modifyForServer && !elem.modifyForServer?.delete));
      }
    }

    if(!!changes?.settings) {
      this.addableAsset =
        (this.settings.formConfig?.multeplicity > 1 &&  this.settings.permissions?.asset?.addable) ||
        (this.settings.formConfig?.multeplicity === 1  &&  this.settings.permissions?.asset?.writable);
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Init asset
   */
  initAsset(): void {
    // don't show fieldsetlist with asset invisible
    if (this.settings.permissions.asset.visible) {
      this.viewAsset = true;
    }
  }

  /**
   * Method invoked by the Asset Document component event when loading the new asset
   * @param {IAsset} event
   */
  updateAssets(event: IAsset): void {
    let list = this.formCtrl.value;
    list.push(event);

    // set assets in sinergiaForm
    this.formCtrl.setValue(list);

    this.assetList.data =
      list
        .filter(elem => !elem.modifyForServer || (!!elem.modifyForServer && !elem.modifyForServer?.delete));
  }

  /**
   * Update version
   * @param {IAsset} asset
   * @param {any} event
   * @param {string} type
   */
  updateVersion(asset: IAsset, event: any , type: string): void {
    let files = event[0];
    if(!!files){
      // set view spinner for asset
      this.isLoadingAsset = true;

      this._zAssetHttpSrv.uploadItemAsset(files)
        .subscribe(response => {
          // add updated asset in assetList of item
          for (const record of this.assetList.data) {
            if (record.jcrUUID === asset.jcrUUID) {
              record.modifyForServer = {};
              record.modifyForServer.upload = response.upload;
              record.modifyForServer.upload.increaseType = type.toLowerCase();
              record.resources = response.resources;

              this.formCtrl.setValue(this.assetList.data);
              break;
            }
          }

          // reset hidden input file
          this.fileInputMajor.nativeElement.value = null;
          this.fileInputMinor.nativeElement.value = null;

          // set stop spinner for asset
          this.isLoadingAsset = false;
        });
    }
  }

  /**
   * Verify disable icon download
   * @param {IAsset} asset
   * @return boolean
   */
  isDisabledDownloadAssetIcon(asset: IAsset): boolean {
    const itemAsset =
      this.assetList.data
        .filter(elem => elem.jcrUUID === asset.jcrUUID)[0];

    return !!itemAsset?.modifyForServer;
  }

  /**
   *   Method that execute single icon action
   *   @param {string} name - property name (table column)
   *   @param {any} asset - data
   */
  executeAssetAction(name: string, asset: any): void {
    switch (name) {
      case ZW_DELETE_ICON_ACTION_COL_CONFIG.name: // delete case
        const config = Z_CONFIRM_DIALOG_CONFIG;
        config.data = {
          title: 'sinergia-item-assets.confim-delete-single-file.title',
          message: 'sinergia-item-assets.confim-delete-single-file.message',
          labelButtonConfim: 'sinergia-item-assets.confim-delete-single-file.buttonConfim',
          styleButtonConfim: ''
        };

        const confirmDialogRef = this._zMatDialog.open(SinergiaWidgetConfirmDialogComponent, config);
        confirmDialogRef.afterClosed()
          .subscribe(result => {
            if (!!result) {
              this.removeSingleFile(this.settings.formConfig.name, asset);
            }
          });
        break;
      case ZW_DOWNLOAD_ICON_ACTION_COL_CONFIG.name: // download case
        this.downloadSingleFile(asset);
        break;
      case ZW_PREVIEW_ICON_ACTION_COL_CONFIG.name: // preview case
        this.viewAssetPreview(this.settings.formConfig.name, asset);
        break;
    }
  }

  /**
   * Remove single file from the list
   * @param {string} type
   * @param {IAsset} asset
   */
  removeSingleFile(type: string, asset: IAsset): void {
    // set for deleting asset in assetList of item
    for (const record of this.assetList.data) {
      if (record.jcrUUID === asset.jcrUUID) {
        record.modifyForServer = {};
        record.modifyForServer.delete = true;
        break;
      }
    }

    this.formCtrl.setValue(this.assetList.data);
  }

  /**
   * Method that download selected file
   * @param {IAsset} asset
   */
  downloadSingleFile(asset: IAsset): void {
    this._zAssetHttpSrv.getDownloadAssets(asset.jcrUUID)
      .subscribe(data => {
          const blob = new Blob([data], {type: 'application/octet-stream'});
          this.anchor.nativeElement.href = window.URL.createObjectURL(blob);
          this.anchor.nativeElement.target = '_blank';
          this.anchor.nativeElement.download = asset.resources.originalFilename;
          this.anchor.nativeElement.click();
        },
        err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
        });
  }

  /**
   * Go to preview asset
   * @param {string} type - entity type
   * @param {IAsset} asset - data
   */
  viewAssetPreview(type: string, asset: IAsset): void {
    // Derive the parent item's collection name from the current item state
    const itemState = this._zStoreSrv.getCurrentStateProperty('itemState') as any;
    const entityJcrName: string = itemState?.itemStore?.current?.data?.entityJcrName || '';
    const collectionName = entityJcrName ? entityJcrName + 'Instances' : '';

    const assetState = {
        idAsset: asset.jcrUUID,
        collectionName,
        permissions: this.settings.permissions.asset,
        consultation: !!this._zStoreSrv.getAssetsState('consultation'),
        assetChanged: false
    };

    // buffer the state
    this._zStoreSrv.bufferCurrentState();

    // set in the store id asset selected
    this._zStoreSrv.setCurrentStateProperty('assetState', assetState);

    // navigate to asset preview path; pass jcrUUID as :id and collectionName as query param
    // so the URL is bookmarkable and shareable
    this._sinergiaSrv.executeNavigateToPreview(ASSET_PREVIEW_PATH, asset.jcrUUID, { collectionName });
  }

  /**
   * View info in switchDefault case for table Asset (simple string, string[], and obj with key title)
   * @param {string} value - value of the asset to show
   * @param {string} column
   * return {string | boolean | number}
   */
  viewAsTextForAsset(value: any, column: string): string | boolean | number {
    if (!!this.settings.tableConfig[column].componentRelatedName) {
      return this._zUtilitiesSrv.getObjValue(value[this.settings.tableConfig[column].componentRelatedName], column);
    }
    return this._zUtilitiesSrv.getObjValue(value[column]);
  }

  /**
   * verify disable icon delete
   * @param {IAsset} asset
   * @return boolean
   */
  isDisabledIconDeleteAsset(asset: IAsset): boolean {
    return (!!asset?.owner && !asset.owner.myProfile) ||
      (!!this.settings.formConfig.itemJCRUUID && !this.settings.permissions.asset.removable);
  }

  /**
   * verify disable icon update
   * @param {IAsset} asset
   * @return boolean
   */
  isDisabledUpdateAsset(asset: IAsset): boolean {
    return !!asset?.owner || (!!this.settings.formConfig.itemJCRUUID && !this.settings.permissions.asset.writable);
  }

  /**
   * Filtered list to view
   */
  filteredList(): any {
    return this.assetList.data.filter(record => !record.modifyForServer?.delete);
  }

  /**
   * Checks if the field is valid
   * @returns {boolean} Returns the result of the field check - is valid?
   */
  isValid(): boolean {
    if (!!this.formCtrl) {
      return this.formCtrl.valid || (!this.formCtrl.valid && !this.formCtrl.invalid);
    }
    return true;
  }

  /**
   * Set new starting version into modify for server property
   * @param {IAsset} asset
   * @param {any} inputVersion
   */
  newStartingVersion(asset: IAsset, inputVersion: any): void {
     const reg = /[0-9]+[.][0-9]+/;

    // set for deleting asset in assetList of item
    for (const record of this.assetList.data) {
      if (record === asset) {
          if(reg.test(String(inputVersion.value))) {
            record.modifyForServer.upload.startingVersion = inputVersion.value;
          } else {
            record.modifyForServer.upload.startingVersion = null;
            inputVersion.value = '';
          }
        break;
      }
    }
   this.formCtrl.setValue(this.assetList.data);
  }
}
