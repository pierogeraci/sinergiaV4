import {Component, ElementRef, OnDestroy, OnInit, ViewChild} from '@angular/core';
import {Location} from '@angular/common';
import {MatDialog} from '@angular/material/dialog';

// models
import {IAssetState, IItemAssetVesions, ISubscriptionCollection} from '../../../../../../models';

// services
import {ZoonUtilitiesService} from '../../../../../zoon-common/services/zoon-utilities.service';
import {ZoonClientManageViewHeaderService} from '../../../../services';
import {ZoonStoreService} from '../../../../../../services/zoon-store.service';
import {ZoonLocaleService} from '../../../../../../services/zoon-locale.service';
import {ZoonAssetHttpService} from '../../../../../zoon-common/components/zoon-asset/services/zoon-asset-http.service';

// const
import {Z_RESTORE_ASSET_DIALOG_CONFIG, ZW_PREVIEW_ASSET_DELETE_ACTION_CONFIG, ZW_PREVIEW_ASSET_DOWNLOAD_ACTION_CONFIG, ZW_PREVIEW_ASSET_RESTORE_ACTION_CONFIG
} from '../../../../../../config/config';
import {FAIL_ERROR_UNAUTHORIZED_GET_ITEM, Z_CONFIRM_DIALOG_CONFIG} from '../../../../../zoon-common/config/config';

// ext lib
import {filter} from 'rxjs/operators';

// components
import {ZoonWidgetConfirmDialogComponent} from '../../../../../zoon-common/components/zoon-confirm-dialog/zoon-widget-confirm-dialog.component';
import {ZoonRestoreVersionDialogComponent} from './components/zoon-restore-version-dialog/zoon-restore-version-dialog.component';

@Component({
  selector: 'zoon-asset-preview',
  templateUrl: './zoon-asset-preview.component.html',
  styleUrls: ['./zoon-asset-preview.component.scss']
})
export class ZoonAssetPreviewComponent implements OnInit, OnDestroy {
  @ViewChild('anchorElement', {static: false}) anchor: ElementRef;
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // versions list
  assetVersions: IItemAssetVesions[];
  // img to show for version
  img: string;
  // config
  assetConfig: IAssetState;
  // selected version
  selected: IItemAssetVesions;
  // error to view
  errorMessage: string;
  // current language
  language: string;
  // variabile for condition only view action
  consultation: boolean;
  // variabile for view spinner
  isLoading: boolean;

  /**
   * Item details
   * @constructor
   * @param {ZoonUtilitiesService} zViewSrv
   * @param {ZoonStoreService} _zStoreSrv
   * @param {ZoonLocaleService} zLocaleSrv
   * @param {ZoonClientManageViewHeaderService} zViewHeaderSvr
   * @param {MatDialog} matDialog
   * @param {Location} location
   * @param {ZoonAssetHttpService} _zAssetHttpSrv
   */
  constructor(private zViewSrv: ZoonUtilitiesService,
              private zViewHeaderSvr: ZoonClientManageViewHeaderService,
              private _zStoreSrv: ZoonStoreService,
              private zLocaleSrv: ZoonLocaleService,
              private matDialog: MatDialog,
              private location: Location,
              private _zAssetHttpSrv: ZoonAssetHttpService) {

    // init var
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.assetConfig = {} as IAssetState;
    this.img = '';
    this.errorMessage = '';
    this.selected = {} as IItemAssetVesions;

    // set language
    this.language = this.zLocaleSrv.getCurrentLanguage();

  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // Defer header hide to avoid NG0100 (changing parent binding mid-CD cycle)
    setTimeout(() => this.zViewHeaderSvr.setViewHeaderApp(false), 0);

    // subscription for asset state
    this.subscriptionCollection.getassetState =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'assetState'])
        .pipe(
          filter(value => value !== null && value?.idAsset)
        )
        .subscribe( (response: IAssetState) => {

          if(response.consultation !== undefined) {
            this.consultation =  response.consultation;
          } else {
            // subscription for asset state/consultation
            this.subscriptionCollection.getassetState =
              this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'assetState', 'consultation'])
                .pipe(
                  filter(value => value !== undefined)
                )
                .subscribe( (consultation: boolean) => {
                  this.consultation =  consultation;
                });
          }

          // set condition for view spinner
          this.isLoading = true;
          this.assetConfig = response;
          // wsrest per preview
          this.getAllVersion();
        });

  }

  ngOnDestroy(): void {
    // set configuration for view header app
    this.zViewHeaderSvr.setViewHeaderApp(true);

    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Get version list
   */
  getAllVersion(): void {
    this.subscriptionCollection.getItemAssetVersions =
      this._zAssetHttpSrv.getItemAssetVersions(this.assetConfig.idAsset, this.assetConfig.collectionName)
        .subscribe((versions: IItemAssetVesions[]) => {
            this.assetVersions = versions;

            // set selected element first element
            this.doChangeVersion(this.assetVersions[0]);

            for (const record of this.assetVersions) {
              record.actions = [];

              // set action
              if (!!this.assetConfig.permissions.visible) {
                record.actions.push(ZW_PREVIEW_ASSET_DOWNLOAD_ACTION_CONFIG);
              }

              if (record.version !== this.selected.version &&
                !!this.assetConfig.permissions.removable &&
                !this.consultation) {
                record.actions.push(ZW_PREVIEW_ASSET_DELETE_ACTION_CONFIG);
              }

              if (record.version !== this.selected.version &&
                !!this.assetConfig.permissions.writable &&
                !this.consultation) {
                record.actions.push(ZW_PREVIEW_ASSET_RESTORE_ACTION_CONFIG);
              }
            }
            // set condition for stop spinner
            this.isLoading = false;
          },
          (err) => {
            // set condition for stop spinner
            this.isLoading = false;
            // err may already be the unwrapped response body (catchError in HTTP service does throwError(err.error))
            const mlingual = err?.error?.messageMultilingual || err?.messageMultilingual;
            this.errorMessage = !!mlingual ? mlingual[this.language] : FAIL_ERROR_UNAUTHORIZED_GET_ITEM[this.language];
          });
  }

  /**
   * View info in switchDefault case (simple string, string[], and obj with key title)
   * @param {string} value - value of the item to show
   * @return {string | boolean | number}
   */
  doViewAsText(value: string): string | boolean | number {
    return this.zViewSrv.getObjValue(value);
  }

  /**
   * Go to previous page
   */
  doPreviousPage(): void {
    this.location.back();
  }

  /**
   * Change version selected
   * @param {IItemAssetVesions} version
   */
  doChangeVersion(version: IItemAssetVesions): void {
    this.img = '';
    this.errorMessage = '';
    if (!!version.preview) {
      // Il backend genera sempre thumbnail JPEG (PDFBox + Thumbnailator → jpg).
      // Rilevare il formato dal prefisso Base64 per essere robusti a eventuali future
      // variazioni (es. PNG per certi tipi immagine).
      const mimeType = this.detectPreviewMimeType(version.preview);
      this.img = `data:${mimeType};base64,` + version.preview;
    }
    else {
      this.errorMessage = FAIL_ERROR_UNAUTHORIZED_GET_ITEM[this.language];
    }
    this.selected = version;
  }

  /**
   * Detect image MIME type from Base64 prefix.
   * Thumbnails generated server-side are always JPEG; this guard
   * handles any future format change without requiring a backend deploy.
   * @param {string} base64
   * @return {string} MIME type string
   */
  private detectPreviewMimeType(base64: string): string {
    if (base64.startsWith('/9j/'))   return 'image/jpeg'; // JPEG (FF D8 FF)
    if (base64.startsWith('iVBOR')) return 'image/png';  // PNG
    if (base64.startsWith('R0lG'))  return 'image/gif';  // GIF
    if (base64.startsWith('Qk'))    return 'image/bmp';  // BMP
    return 'image/jpeg'; // default: thumbnails are always JPEG
  }

  /**
   * Execute action on version
   * @param {IItemAssetVesions} version
   * @param {any} action
   */
  doExecuteAction(version: IItemAssetVesions, action: any): void {
    switch (action.name) {
      case ZW_PREVIEW_ASSET_DELETE_ACTION_CONFIG.name:
        this.removeAssetVersion(version);
        break;

      case ZW_PREVIEW_ASSET_DOWNLOAD_ACTION_CONFIG.name:
        this.downloadSingleFile(version);
        break;
      case ZW_PREVIEW_ASSET_RESTORE_ACTION_CONFIG.name:
        this.restoreVersion(version);
        break;
    }
  }

  /**
   * Remove asset version
   * @param {IItemAssetVesions} selectedVersion
   */
  removeAssetVersion(selectedVersion: IItemAssetVesions): void {
    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data = {
      title: 'zoon-item-assets-preview.confim-delete-single-file.title',
      message: 'zoon-item-assets-preview.confim-delete-single-file.message',
      labelButtonConfim: 'zoon-item-assets-preview.confim-delete-single-file.buttonConfim',
      styleButtonConfim: ''
    };
    const confirmDialogRef = this.matDialog.open(ZoonWidgetConfirmDialogComponent, config);

    confirmDialogRef.afterClosed().subscribe(result => {
      if (!!result) {
        this.subscriptionCollection.getRemoveAssets =
          this._zAssetHttpSrv.getRemoveItemAssetVersions(selectedVersion.version, this.assetConfig.idAsset, this.assetConfig.collectionName)
            .subscribe((response: any) => {
              // set condition for view spinner
              this.isLoading = true;

              // set assetChanged to true
              this._zStoreSrv.setAssetsState('assetChanged',  true);
              // wsrest
              this.getAllVersion();
            });
      }
    });
  }

  /**
   * Method that download selected file
   * @param {IItemAssetVesions} asset
   */
  downloadSingleFile(asset: IItemAssetVesions): void {
    this._zAssetHttpSrv.getDownloadAssets(this.assetConfig.idAsset, asset.version).subscribe(
      data => {
        const blob = new Blob([data], {type: 'application/octet-stream'});
        this.anchor.nativeElement.href = window.URL.createObjectURL(blob);
        this.anchor.nativeElement.target = '_blank';
        this.anchor.nativeElement.download = asset.originalFileName;
        this.anchor.nativeElement.click();
      },
      err => {
        console.error('Error loading file', err);
        if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
          this.zViewSrv.viewSnackBar('error', err.error.messageMultilingual);
        }
      });
  }

  /**
   * Method that restore old version
   * @param {IItemAssetVesions} asset
   */
  restoreVersion(asset: IItemAssetVesions): void {
    const config = Z_RESTORE_ASSET_DIALOG_CONFIG;
    config.data = {
      asset
    };
    const confirmDialogRef = this.matDialog.open(ZoonRestoreVersionDialogComponent, config);

    confirmDialogRef.afterClosed().subscribe(increaseType => {
      if (!!increaseType) {
        this._zAssetHttpSrv.getRestoreVersion(this.assetConfig.idAsset, asset.version, increaseType.toLowerCase(), this.assetConfig.collectionName)
          .subscribe((response: any) => {
            // set condition for view spinner
            this.isLoading = true;

            // set assetChanged to true
            this._zStoreSrv.setAssetsState('assetChanged',  true);
            // wsrest
            this.getAllVersion();
          });
      }
    });
  }
}
