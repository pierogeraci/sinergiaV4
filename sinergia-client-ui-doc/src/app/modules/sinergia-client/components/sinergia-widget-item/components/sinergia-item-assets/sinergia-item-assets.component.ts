import {
  AfterViewChecked,
  AfterViewInit,
  Component,
  ElementRef,
  EventEmitter,
  Input,
  OnChanges,
  OnDestroy,
  OnInit,
  Output,
  SimpleChanges,
  ViewChild
} from '@angular/core';
import {MatSort} from '@angular/material/sort';
import {Router} from '@angular/router';
import {MatDialog} from "@angular/material/dialog";
import {MatTable, MatTableDataSource} from "@angular/material/table";

// services
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaAssetHttpService} from '../../../../../sinergia-common/components/sinergia-asset/services/sinergia-asset-http.service';
import {SinergiaUtilitiesService} from '../../../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaStoreService} from '../../../../../../services/sinergia-store.service';
import {SinergiaService} from '../../../../../../services/sinergia.service';

// ext lib
import {cloneDeep, isEqual, keyBy} from 'lodash';
import {filter} from 'rxjs/operators';

// models
import {
  IAsset,
  IComponentConfig,
  IEntityComponent, IEntityData,
  IItem,
  IItemsPermissions,
  IMultilingual,
  ISubscriptionCollection,
  PropertySelectionModel
} from '../../../../../../models';

// const
import {INFO_MESSAGE_VERSION_COLUMN, Z_CONFIRM_DIALOG_CONFIG} from '../../../../../sinergia-common/config/config';
import {
  ERROR_MESSAGE_DELETE_MULTI_ASSET_NO_PERMISSION,
  WARNING_MESSAGE_DELETE_MULTI_ASSET,
  Z_INFO_ASSET_DIALOG_CONFIG,
  ZW_ENTITY_COMMON_ACTIONS_COL_CONFIG,
  ZW_WIDGET_ENTITY_NAME_COL_CONFIG
} from '../../../../config/config';
import {
  ASSET_PREVIEW_PATH,
  MAJOR,
  MINOR,
  ZW_ACTION_ASSET_COL_CONFIG,
  ZW_CHECKIN_ASSET_COL_CONFIG,
  ZW_DELETE_ICON_ACTION_COL_CONFIG,
  ZW_DOWNLOAD_ICON_ACTION_COL_CONFIG,
  ZW_PREVIEW_ICON_ACTION_COL_CONFIG,
  ZW_UPDATE_ICON_ACTION_COL_CONFIG
} from '../../../../../../config/config';

// components
import {SinergiaWidgetConfirmDialogComponent} from '../../../../../sinergia-common/components/sinergia-confirm-dialog/sinergia-widget-confirm-dialog.component';
import {SinergiaItemInfoAssetComponent} from '../sinergia-item-info-asset/sinergia-item-info-asset.component';

@Component({
  selector: 'sinergia-item-assets',
  templateUrl: './sinergia-item-assets.component.html',
  styleUrls: ['./sinergia-item-assets.component.scss']
})
export class SinergiaItemAssetsComponent implements OnInit, OnDestroy, AfterViewInit, AfterViewChecked, OnChanges {
  // Material table
  @ViewChild(MatSort, {static: true}) assetSortTable: MatSort;
  @ViewChild('assetTable', {static: false}) assetTable: MatTable<any>;
  @ViewChild('anchorElement', {static: false}) anchor: ElementRef;
  @ViewChild('fileInputMajor', {static: false}) fileInputMajor: ElementRef;
  @ViewChild('fileInputMinor', {static: false}) fileInputMinor: ElementRef;

  @Input() item: IItem;
  @Input() selectedAssetTab: boolean;

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // list of the asset
  assetList: MatTableDataSource<any>;
  // Asset configurations
  entityConfig: IEntityData;
  // Table configuration
  tableConfig: any;
  // Form configuration
  // formConfig: any;
  // current language
  language: string;
  // all selections are grouped in here
  selectionGroup: any;
  // filtered value
  filteredValue: string;
  // array of key columns to display
  displayedColumns: string[];
  // cols to filter
  filteredColumns: IComponentConfig[];
  // spinner flag
  isLoading: boolean;
  // disabled multiple actions
  disableMultipleAction = true;
  // permissions on assets addable, visible, removable
  permissions: IItemsPermissions;
  // variabile for condition only view action
  consultation: boolean;
  /** Emesso quando cambia il documento principale (id del nuovo principale). */
  @Output() principalChange = new EventEmitter<string>();
  // files to upload
  files: any;
  // info message box info
  infoMessage: IMultilingual;
  //
  minor = MINOR;
  major = MAJOR;

  /**
   * Item assets
   * @constructor
   * @param {Router} router
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {MatDialog} matDialog
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaService} _sinergiaSrv
   * @param {SinergiaAssetHttpService} _zAssetHttpSrv
   */
  constructor(private router: Router,
              private zLocaleSrv: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private matDialog: MatDialog,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _sinergiaSrv: SinergiaService,
              private _zAssetHttpSrv: SinergiaAssetHttpService) {

    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.tableConfig = [];
    this.selectionGroup = {};
    this.filteredValue = '';
    // default permissions on assets
    this.permissions = {} as IItemsPermissions;
    // init dataSource of the table
    this.assetList = new MatTableDataSource<IAsset>();
    this.infoMessage = INFO_MESSAGE_VERSION_COLUMN;

    // set current language
    this.language = this.zLocaleSrv.getCurrentLanguage();

  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.subscriptionCollection.getItemId =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'itemState', 'id'])
        .pipe(
          filter(value => value !== null && !!this.selectedAssetTab)
        )
        .subscribe( (response: any) => {
          // get asset all
          this.getAssetsAll();
        });

    // subscription to receive filter applied from others component
    this.subscriptionCollection.getFilters =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'assetState', 'consultation'])
        .pipe(filter(value => value !== null))
        .subscribe( (response: any) => {
          this.consultation = response;
        });
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (!!this.item) {

      if (changes.selectedAssetTab !== undefined) {
        if (!isEqual(changes.selectedAssetTab.previousValue, changes.selectedAssetTab.currentValue)) {
          if (this.selectedAssetTab) {
            // verify if item is modified

            // get asset all
            this.getAssetsAll();
          }
        }
      }
    }
  }

  ngAfterViewChecked(): void {
    // Guard: assetTable may be undefined when displayedColumns is still empty
    // (i.e. before the first successful getAssetsAll → setConfigurationTable cycle).
    // Without this guard, MatTable.updateStickyColumnStyles() would throw a TypeError
    // that aborts Angular's change-detection and prevents the table from ever rendering.
    if (this.assetTable) {
      this.assetTable.updateStickyColumnStyles();
    }
  }

  ngOnDestroy(): void {
    // does .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }

  ngAfterViewInit(): void {
    // init sort of the table
    this.assetList.sort = this.assetSortTable;

    // allows sorting  case-insensitive
    this.assetList.sortingDataAccessor = ((element, sortHeaderId) => this.getPropertyValue(element, sortHeaderId));

    // init filter of the table
    this.assetList.filterPredicate = (row, filteredValue: string): boolean => {
      return this._zUtilitiesSrv.filterData(filteredValue, row, this.filteredColumns);
    };
  }

  // Lifecycle hooks - Angular  (fine)

  // /**
  //  * Method for open info asset dialog
  //  */
  getAssetsAll(): void {

    // set condition star view spinner
    this.isLoading = true;

    this.consultation = this._zStoreSrv.getAssetsState('consultation');

    if (!!this.selectionGroup.multipleSelection) {
      this.selectionGroup.multipleSelection.selection.clear();
    }
    this.assetList.data = [];

    // do rest for results
    this.subscriptionCollection.getAssetAll =
      this._zAssetHttpSrv.getAssetAll(this.item.data.jcrUUID, this.item.data.entityJcrName)
        .subscribe((response: any) => {
          // set condition stop view spinner
          this.isLoading = false;
          this.assetList.data = response.assetList;
          for (let entityAsset of Object.keys(response.permissions)) {
            this.permissions[entityAsset] = {
              addable: this.item.permissions.addable.includes(entityAsset) && response.permissions[entityAsset].addable.includes(entityAsset) ? [entityAsset] : [],
              removable: this.item.permissions.removable.includes(entityAsset) && response.permissions[entityAsset].removable.includes(entityAsset) ? [entityAsset] : [],
              visible: this.item.permissions.visible.includes(entityAsset) && response.permissions[entityAsset].visible.includes(entityAsset) ? [entityAsset] : [],
              writable: this.item.permissions.writable.includes(entityAsset) && response.permissions[entityAsset].writable.includes(entityAsset) ? [entityAsset] : [],
            };
          }


          this.resolveAssetEntityConfig(response);
          this.setConfigurationTable();
          // this.assetTable.renderRows();
        }, (err) => {
          this.isLoading = false;
        });
  }

  /**
   * Resolve the configuration of the entity that represents the assets in the
   * current item. Asset definitions are contained entities (for example
   * `documentoAsset`), not the `sinergiaDoc` flag on the parent Documento entity.
   */
  private resolveAssetEntityConfig(response?: any): void {
    const entityNames: string[] = [];

    const addEntityName = (name: string): void => {
      if (!!name && !entityNames.includes(name)) {
        entityNames.push(name);
      }
    };

    // The response normally identifies the entity on each asset.
    for (const asset of (response?.assetList || this.assetList.data || [])) {
      addEntityName(asset?.entityJcrName);
    }

    // Permissions are keyed by asset entity and are available even for an
    // empty list after a previous upload/delete operation.
    for (const entityName of Object.keys(response?.permissions || {})) {
      addEntityName(entityName);
    }

    // The parent configuration is the reliable source for an asset that was
    // just created and therefore has not yet appeared in the endpoint result.
    const parentEntityName = this.item?.data?.entityJcrName;
    const parentConfig = this._zStoreSrv.getEntityConfig(parentEntityName)
      || this._zStoreSrv.getWidgetConfig(parentEntityName);
    for (const property of (parentConfig?.entityComponentList || [])) {
      if (property.componentType === 'containedEntity' && property.type === 'asset') {
        addEntityName(property.name);
      }
    }

    this.entityConfig = undefined;
    for (const entityName of entityNames) {
      const config = this._zStoreSrv.getEntityConfig(entityName)
        || this._zStoreSrv.getWidgetConfig(entityName);
      if (!!config) {
        this.entityConfig = config;
        return;
      }
    }
  }

  /**
   * Method to apply the sort on the fields of the column passed in input
   * @param {any} element - dataset
   * @param {any} sortHeaderId - campo su cui deve essere effettuata la ricerca
   * @return {string}
   */
  getPropertyValue(element: any, sortHeaderId: string): string | number {
    let name = null;
    if (this.tableConfig[sortHeaderId].componentRelatedName) {
      name = this.tableConfig[sortHeaderId].componentRelatedName;
    }
    const value = this._zUtilitiesSrv.getObjValue(element.data[sortHeaderId], name);
    return typeof value === 'string' ? value.toLocaleLowerCase() : value.toString();
  }

  /**
   * Apply the filter
   */
  applyFilter(): void {
    // get cols to filter
    this.filteredColumns =
      (Object.values(this.tableConfig) as any)
        .filter(elem => elem.visible === '1');

    this.assetList.filter = this.filteredValue.trim().toLowerCase();
  }

  /**
   * Metodo che verifica se selection specifica ha almeno un elemento selezionato
   * @param {string} name
   */
  doVerifySelectionHasValue(name: string): boolean {
    if (!!this.selectionGroup[name]) {
      return this.selectionGroup[name].selection.hasValue() && !this.doIsAllSelected(name);
    }
    return false;
  }

  /**
   * Whether the number of selected elements matches the total number of rows.
   * @param {string} name
   * @return boolean
   */
  doIsAllSelected(name: string): boolean {
    if (!this.selectionGroup[name]) {
      return false;
    }
    return this.assetList.data.length !== 0 && this.assetList.data.length === this.selectionGroup[name].selection.selected.length;
  }

  /**
   * Selects all rows (by specific key), if they are not all selected; otherwise clear selection on specific col
   * @param {string} name
   */
  doColMasterToggle(name: string): void {
    this.doIsAllSelected(name) ?
      this.selectionGroup[name].selection.clear() : this.assetList.data.map(row => this.selectionGroup[name].selection.select(row));
  }

  /**
   * Verify if row is selected
   * @param {string} name
   * @param {any} asset
   * @return boolean
   */
  doIsRowSelected(name: string, asset: any): boolean {
    if (!!this.selectionGroup[name]) {
      return this.selectionGroup[name].selection.isSelected(asset);
    }
    return false;
  }

  /**
   * Toggles a value between selected and deselected for row
   * @param {string} key
   * @param {any} row
   */
  doTogglesCheck(key: string, row?: any): void {
    if (!this.selectionGroup[key]) {
      return;
    }
    // toggle row
    if (row) {
      this.selectionGroup[key].selection.toggle(row);
    }
  }

  /**
   * Clear filter value of the table
   */
  doClearFilterValue(): void {
    this.filteredValue = '';
    this.applyFilter();
  }

  /**
   * Hidden icon for clear input filter value
   * @return boolean
   */
  doClearFilterIconHidden(): boolean {
    return !this.filteredValue;
  }

  /**
   * View info in switchDefault case (simple string, string[], and obj with key title)
   * @param {string} name - value of the item to show
   * @param {any} value - value of the item to show
   * @return {string | boolean | number}
   */
  doViewAsText(name: string, value: any): string | boolean | number {
    if (this.tableConfig[name].componentRelatedName) {
      return this._zUtilitiesSrv.getObjValue(value, (this.tableConfig[name].componentRelatedName));
    }
    return this._zUtilitiesSrv.getObjValue(value);
  }

  /**
   * Method that changes the style disabled of the header icons
   * @return string
   */
  doDisableIcon(): string {
    if (!this.selectionGroup.multipleSelection) {
      this.disableMultipleAction = true;
      return 'sinergia-custom__icon--disabled';
    }
    this.disableMultipleAction = !(!!this.selectionGroup.multipleSelection.selection._selected && this.selectionGroup.multipleSelection.selection._selected.length > 1);
    return !!this.selectionGroup.multipleSelection.selection._selected && this.selectionGroup.multipleSelection.selection._selected.length > 1 ? '' : 'sinergia-custom__icon--disabled';
  }

  /**
   * Method for execute actions on assets
   * @param {string} col
   */
  doExecuteActionsMultipleAssets(col: string): void {
    if (this.selectionGroup['multipleSelection'].selection.hasValue()) {
      switch (col) {
        case ZW_DELETE_ICON_ACTION_COL_CONFIG.name:
          this.removeMultipleFile();
          break;
        case ZW_DOWNLOAD_ICON_ACTION_COL_CONFIG.name:
          this.downloadMultipleFile();
          break;
      }
    }
  }

  /**
   *   Method that execute single icon action
   *   @param {any} name
   *   @param {any} asset
   */
  doExecuteAction(name: any, asset: IAsset): void {
    switch (name) {
      case ZW_DELETE_ICON_ACTION_COL_CONFIG.name:
        this.removeSingleFile(asset);
        break;
      case ZW_DOWNLOAD_ICON_ACTION_COL_CONFIG.name:
        this.downloadSingleFile(asset);
        break;
      case ZW_PREVIEW_ICON_ACTION_COL_CONFIG.name:
        this.viewAssetPreview(asset.entityJcrName, asset);
        break;
    }
  }

  /**
   * Method that removes single file selected
   * @param {any} asset
   */
  removeSingleFile(asset: any): void {
    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data = {
      title: 'sinergia-item-assets.confim-delete-single-file.title',
      message: 'sinergia-item-assets.confim-delete-single-file.message',
      labelButtonConfim: 'sinergia-item-assets.confim-delete-single-file.buttonConfim',
      styleButtonConfim: ''
    };
    const confirmDialogRef = this.matDialog.open(SinergiaWidgetConfirmDialogComponent, config);

    confirmDialogRef.afterClosed()
      .subscribe(result => {
        if (!!result) {
          this.subscriptionCollection.getRemoveAssets =
            this._zAssetHttpSrv.getRemoveAssets(asset, this.item.data.jcrUUID, (this.item?.data?.entityJcrName || '') + 'Instances')
              .subscribe((response: any) => {
                // set condition for view spinner
                this.isLoading = true;
                // reset itemState
                this._zStoreSrv.resetItemStore();
                this._zStoreSrv.setItemState('entityName', this.item.data.entityJcrName);
                this._zStoreSrv.setItemState('id', this.item.data.jcrUUID);
              });
          }
      });
  }

  /**
   *   Method that removes multiple files selected
   */
  removeMultipleFile(): void {
    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data = {
      title: 'sinergia-item-assets.confim-delete-multiple-files.title',
      message: 'sinergia-item-assets.confim-delete-multiple-files.message',
      labelButtonConfim: 'sinergia-item-assets.confim-delete-single-file.buttonConfim',
      styleButtonConfim: ''
    };
    const confirmDialogRef = this.matDialog.open(SinergiaWidgetConfirmDialogComponent, config);

    confirmDialogRef.afterClosed().subscribe(result => {
      if (!!result) {

        let warningAssets = false;
        // list asset JcrUUID da eliminare in base ai permessi
        let assetJcrUUIDList = '';
        for (const asset of this.selectionGroup.multipleSelection.selection.selected) {
          if (this.verifyPrermissionAction(asset.entityJcrName, 'removable') &&
            (!asset.owner  || !!asset.owner?.myProfile)) {
            assetJcrUUIDList = assetJcrUUIDList + asset.jcrUUID + ',';
          }
          else { // almeno un file non può essere rimosso
            warningAssets = true;
          }
        }

        if (!!warningAssets && !!assetJcrUUIDList) { // se almeno un file non può essere rimosso visualizzare snackbar di esito
            this._zUtilitiesSrv.viewSnackBar('warning', WARNING_MESSAGE_DELETE_MULTI_ASSET);
        }
        assetJcrUUIDList = assetJcrUUIDList.slice(0, -1);
        if (!!assetJcrUUIDList) {
          this.subscriptionCollection.getRemoveAssetsMulti =
            this._zAssetHttpSrv.getRemoveAssetsMulti(assetJcrUUIDList, this.item.data.jcrUUID, (this.item?.data?.entityJcrName || '') + 'Instances')
              .subscribe((response: any) => {
                // set condition for view spinner
                this.isLoading = true;

                // reset itemState
                this._zStoreSrv.resetItemStore();
                this._zStoreSrv.setItemState('entityName', this.item.data.entityJcrName);
                this._zStoreSrv.setItemState('id', this.item.data.jcrUUID);
              });
        } else {
          this._zUtilitiesSrv.viewSnackBar('error', ERROR_MESSAGE_DELETE_MULTI_ASSET_NO_PERMISSION);
        }
      }
    });
  }

  /**
   * Method that download selected file
   * @param {IAsset} asset
   */
  downloadSingleFile(asset: IAsset): void {
    this._zAssetHttpSrv.getDownloadAssets(asset.jcrUUID).subscribe(
      data => {
        const blob = new Blob([data], {type: 'application/octet-stream'});
        this.anchor.nativeElement.href = window.URL.createObjectURL(blob);
        this.anchor.nativeElement.target = '_blank';
        this.anchor.nativeElement.download = asset.resources.originalFilename;
        this.anchor.nativeElement.click();
      },
      err => {
        console.error('Error loading file', err);
        if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
          this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
        }
      });
  }

  /**
   * Method that download selected files
   */
  downloadMultipleFile(): void {
    this.subscriptionCollection.getDownloadAssetsMulti =
      this._zAssetHttpSrv.getDownloadAssetsMulti(this.selectionGroup.multipleSelection)
        .subscribe(
          data => {
            const blob = new Blob([data], {
              type: 'application/zip'
            });
            const url = window.URL.createObjectURL(blob);
            window.open(url);
          },
          err => {
            console.error('Error loading file', err);
            if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
              this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
            }
          });
  }

  /**
   * Go to preview asset
   * @param {string} type - entity type
   * @param {any} asset - data
   */
  viewAssetPreview(type: string, asset: any): void {
    // set permission
    asset.permissions = {};
    for (const [key, value] of Object.entries(this.item.permissions)) {
      asset.permissions[key] = value
        .filter(elem => elem === asset.entityJcrName);

      asset.permissions[key] =
        asset.permissions[key]
          .filter(elem => elem === asset.entityJcrName).length > 0;
    }

    const assetState = {
      idAsset: asset.jcrUUID,
      collectionName: this.getItemCollectionName(),
      permissions: asset.permissions,
      consultation: !!this._zStoreSrv.getAssetsState('consultation') || !!asset.owner,
      assetChanged: false
    };

    this._zStoreSrv.bufferCurrentState();

    // set in the store id asset selected
    this._zStoreSrv.setCurrentStateProperty('assetState', assetState);
    // navigate to asset preview path; pass jcrUUID as :id and collectionName as query param
    // so the URL is bookmarkable and shareable
    this._sinergiaSrv.executeNavigateToPreview(ASSET_PREVIEW_PATH, asset.jcrUUID, { collectionName: assetState.collectionName });
  }

  /**
   * Update version
   * @param {IAsset} asset
   * @param {MouseEvent} event
   * @param {string} type
   */
  doUpdateVersion(asset: IAsset, event: any, type: string): void {
    this.files = event[0];
    // set condition for view spinner
    this.isLoading = true;

    this._zAssetHttpSrv.getUpdateVersionAsset(this.files, asset.jcrUUID, type, (this.item?.data?.entityJcrName || '') + 'Instances')
      .subscribe(response => {
        this.files = null;
        this.fileInputMajor.nativeElement.value = null;
        this.fileInputMinor.nativeElement.value = null;
        // reset itemState
        this._zStoreSrv.resetItemStore();
        this._zStoreSrv.setItemState('entityName', this.item.data.entityJcrName);
        this._zStoreSrv.setItemState('id', this.item.data.jcrUUID);

          // view snackbar success
        if (!!response.messageMultilingual) {
          this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
        }
      },
        error => {
          // set condition for stop spinner
          this.isLoading = false;
        });
  }

  /**
   * Method for open info asset dialog
   * @param {any} asset
   */
  openInfoAsset(asset: any): void {
    const config = Z_INFO_ASSET_DIALOG_CONFIG;
    config.data = asset;
    const InfoAssetDialogRef = this.matDialog.open(SinergiaItemInfoAssetComponent, config);
  }

  /**
   * Method for set configuration.
   *
   * Works in two modes:
   * 1. Full mode (entityConfig available): data columns from the sinergiaDoc entity definition are added
   *    together with the type label and action columns.
   * 2. Fallback mode (entityConfig null): only the type-label column and the action columns are
   *    added. This guarantees that assets are always visible even when the sinergiaDoc widget/entity
   *    config has not been loaded into the store yet (setWidgetConfig is currently never called
   *    from the application code; getEntityConfig is tried as a secondary fallback in the
   *    constructor but may also be absent for the 'sinergiaDoc' system entity).
   */
  setConfigurationTable(): void {
    // Re-check at call time because the contained asset configuration is
    // loaded asynchronously while the parent item is being opened.
    this.resolveAssetEntityConfig();

    if (this.entityConfig) {
      // ── Full mode: build data columns from the entity component list ──────────
      this.tableConfig =
        keyBy(this.entityConfig.entityComponentList
          .filter(elem => elem.entityComponentTableConfig !== null && elem.entityComponentTableConfig.entityTableColumn === '1')
          .map(
            elem => {
              const prop = {
                name: elem.name
              } as any;
              // NOTA !!! Responsabilità di Alexandr
              // Per le property visualizzate nella tabella veranno considerate '.type' di 'entityComponentTableConfig',
              // e non di 'entityComponentWidget', perche ultimi esprimono il tipo elemento html, non come visualizzare il dato nella tabella.
              // Nella gestione del Form il type di  'entityComponentWidget' prevarrà su 'entityComponentFormConfig',
              // perche contiene ulteriori informazioni per form, necessarie , e che non sono presenti nel 'entityComponentFormConfig'.
              // Tutto questo casino, dovuto a 4 property 'entityComponent……', che gentilmente ci ritorna il BE tanto additato (WR)

              // NOTA!!!
              // esclusione: solo per il type date verra consultato 'entityComponentWidget' per prendere la property 'datePattern'
              if (elem.type === 'datetime') {
                if (elem.entityComponentWidget && elem.entityComponentWidget.datePattern) {
                  prop.datePattern = elem.entityComponentWidget.datePattern;
                } else {
                  prop.datePatter = null;
                }
              }

              // control if elem has related elem
              if (elem.idComponentRelated && !isNaN(elem.idComponentRelated)) {
                prop.componentRelatedName = elem.name;
                // get config of related property name
                prop.name = (elem.entityComponentRelated as IEntityComponent).name;
              }

              return Object.assign(prop, elem.entityComponentTableConfig);
            }), 'name');

      this.displayedColumns =
        (Object.values(this.tableConfig) as any)
          .filter(elem => elem.visible === '1')
          .map(elem => elem.name);

      // check common actions column
      if (this.entityConfig.showColumnMultipleSelection === '1') {
        // upgrade table config (add check col for common actions)
        this.tableConfig.multipleSelection = ZW_ENTITY_COMMON_ACTIONS_COL_CONFIG;
        this.displayedColumns.unshift('multipleSelection'); // commonAction
      }
    } else {
      // ── Fallback mode: no data columns, just the minimum needed to show assets ─
      this.tableConfig = {};
      this.displayedColumns = [];
    }

    // Always add the entity-type / label column (independent of entityConfig)
    this.tableConfig.entityLabelMultilingual = cloneDeep(ZW_WIDGET_ENTITY_NAME_COL_CONFIG);
    this.tableConfig.entityLabelMultilingual.labelMultilingual = {it: 'Tipologia', en: 'Type'};
    this.displayedColumns.unshift('entityLabelMultilingual');

    // Set checkbox selections (may be empty in fallback mode)
    (Object.values(this.tableConfig) as any)
      // @ts-ignore
      .filter(elem => elem.type === 'checkbox')
      .map(elem => {
        this.selectionGroup[elem.name] = new PropertySelectionModel(null, true);
      });

    // Always add action columns for an existing item (independent of entityConfig)
    if (!!this.item?.data?.jcrUUID) {
      // update version col config
      this.tableConfig.sinergiaAssetVersion = cloneDeep(ZW_UPDATE_ICON_ACTION_COL_CONFIG);
      this.displayedColumns.push(ZW_UPDATE_ICON_ACTION_COL_CONFIG.name);

      // check-in col config
      this.tableConfig.check_in = cloneDeep(ZW_CHECKIN_ASSET_COL_CONFIG);
      this.displayedColumns.push(ZW_CHECKIN_ASSET_COL_CONFIG.name);

      // actions col config
      this.tableConfig.multiple_icon_actions = cloneDeep(ZW_ACTION_ASSET_COL_CONFIG);
      this.displayedColumns.push(ZW_ACTION_ASSET_COL_CONFIG.name);
    }
  }

  /**
   * Method for hiden icon action
   * @param {IAsset} asset
   * @param {string} name - icon action
   * @return booelan
   */
  doDisabledIconAction(asset: IAsset, name: string): boolean {
    switch (name) {
      case ZW_UPDATE_ICON_ACTION_COL_CONFIG.name:
        return !(!this.consultation && (!asset.owner || !!asset?.owner?.myProfile) && this.verifyPrermissionAction(asset.entityJcrName, 'writable'));
      case ZW_PREVIEW_ICON_ACTION_COL_CONFIG.name:
        return !this.verifyPrermissionAction(asset.entityJcrName, 'visible');
      case ZW_DOWNLOAD_ICON_ACTION_COL_CONFIG.name:
        return !this.verifyPrermissionAction(asset.entityJcrName, 'visible');
      case ZW_DELETE_ICON_ACTION_COL_CONFIG.name:
        return !(!this.consultation && !!this.verifyPrermissionAction(asset.entityJcrName, 'removable'));
      default:
        return false;
    }
  }

  /**
   * Mongo collection of the item that owns the assets.
   * Assets are embedded in the item document, so every asset-level call
   * (versions, preview, lock/unlock) is resolved against this collection.
   * @return {string} collection name of the parent item
   */
  getItemCollectionName(): string {
    return (this.item?.data?.entityJcrName || '') + 'Instances';
  }

  /**
   * True when the parent item context (id + entity name) is available.
   * Lock/unlock target the parent item document, so without it the request
   * would be sent with an empty id or the bare 'Instances' collection and fail server side.
   * @return {boolean} whether the parent item context can be used
   */
  hasItemContext(): boolean {
    return !!this.item?.data?.jcrUUID && !!this.item?.data?.entityJcrName;
  }

  /**
   * Verify permission for action
   * @param {string} entityJcrName
   * @param {string} permission
   * @return booelan
   */
  verifyPrermissionAction(entityJcrName: string, permission: string): boolean {
    const permissionForEntityAsset = this.permissions[entityJcrName];
    return !!permissionForEntityAsset[permission].includes(entityJcrName);
  }

  /**
   * Method for lock document
   * @param asset
   */
  getLockAsset(asset: IAsset): void {
    // no parent item context: nothing to lock, avoid an invalid request
    if (!this.hasItemContext()) {
      this.isLoading = false;
      return;
    }

    this._zAssetHttpSrv.getAssetLock(this.item.data.jcrUUID, this.getItemCollectionName())
      .subscribe(response => {
          if (response?.data !== true) {
            this.isLoading = false;
            this._zUtilitiesSrv.viewSnackBar('error', {
              it: 'Il blocco dell’asset non è stato applicato',
              en: 'The asset lock was not applied'
            });
            return;
          }

          // view snackbar success
          if (!!response.messageMultilingual) {
            this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
          }
          this.getAssetsAll();
        },
        error => {
          // set condition for stop spinner
          this.isLoading = false;
        });
  }

  /** Rende principale il documento scelto: il server lo porta in testa all'elenco dei documenti del record. */
  setPrincipal(asset: IAsset): void {
    if (!this.hasItemContext()) {
      return;
    }
    this.isLoading = true;
    this._zAssetHttpSrv.setAssetPrincipal(this.item.data.jcrUUID, asset.jcrUUID, this.getItemCollectionName())
      .subscribe(() => {
          this._zUtilitiesSrv.viewSnackBar('done', {it: 'Documento principale aggiornato', en: 'Main document updated'});
          this.getAssetsAll();
          this.principalChange.emit(asset.jcrUUID);
        },
        error => {
          this.isLoading = false;
          this._zUtilitiesSrv.viewSnackBar('error', {
            it: 'Impossibile impostare il documento principale',
            en: 'Unable to set the main document'
          });
        });
  }

  /**
   *
   * @param {IAsset} asset
   */
  getAssetUnlock(asset: IAsset): void {
    // no parent item context: nothing to unlock, avoid an invalid request
    if (!this.hasItemContext()) {
      this.isLoading = false;
      return;
    }

    this._zAssetHttpSrv.getAssetUnlock(this.item.data.jcrUUID, this.getItemCollectionName())
      .subscribe(response => {
          if (response?.data !== true) {
            this.isLoading = false;
            this._zUtilitiesSrv.viewSnackBar('error', {
              it: 'Lo sblocco dell’asset non è stato applicato',
              en: 'The asset unlock was not applied'
            });
            return;
          }

          this.getAssetsAll();
          // view snackbar success
          if (!!response.messageMultilingual) {
            this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
          }
        },
        error => {
          // set condition for stop spinner
          this.isLoading = false;
        });
  }
}
