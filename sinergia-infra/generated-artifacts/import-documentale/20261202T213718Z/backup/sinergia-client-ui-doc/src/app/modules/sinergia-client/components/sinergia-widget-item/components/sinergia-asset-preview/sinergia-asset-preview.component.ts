import {Component, ElementRef, OnDestroy, OnInit, ViewChild} from '@angular/core';
import {Location} from '@angular/common';
import {ActivatedRoute} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';
import {DomSanitizer, SafeResourceUrl} from '@angular/platform-browser';
import {HttpResponse} from '@angular/common/http';

// models
import {IAssetState, IItemAssetVesions, ISubscriptionCollection} from '../../../../../../models';

// services
import {SinergiaUtilitiesService} from '../../../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaClientManageViewHeaderService} from '../../../../services';
import {SinergiaStoreService} from '../../../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaAssetHttpService} from '../../../../../sinergia-common/components/sinergia-asset/services/sinergia-asset-http.service';

// const
import {Z_RESTORE_ASSET_DIALOG_CONFIG, ZW_PREVIEW_ASSET_DELETE_ACTION_CONFIG, ZW_PREVIEW_ASSET_DOWNLOAD_ACTION_CONFIG, ZW_PREVIEW_ASSET_RESTORE_ACTION_CONFIG
} from '../../../../../../config/config';
import {FAIL_ERROR_UNAUTHORIZED_GET_ITEM, Z_CONFIRM_DIALOG_CONFIG} from '../../../../../sinergia-common/config/config';

// ext lib
import {filter} from 'rxjs/operators';

// components
import {SinergiaWidgetConfirmDialogComponent} from '../../../../../sinergia-common/components/sinergia-confirm-dialog/sinergia-widget-confirm-dialog.component';
import {SinergiaRestoreVersionDialogComponent} from './components/sinergia-restore-version-dialog/sinergia-restore-version-dialog.component';

@Component({
  selector: 'sinergia-asset-preview',
  templateUrl: './sinergia-asset-preview.component.html',
  styleUrls: ['./sinergia-asset-preview.component.scss']
})
export class SinergiaAssetPreviewComponent implements OnInit, OnDestroy {
  @ViewChild('anchorElement', {static: false}) anchor: ElementRef;
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // versions list
  assetVersions: IItemAssetVesions[];
  // thumbnail (fallback) to show for version
  img: string;
  // kind of viewer to render for the selected version
  previewKind: 'image' | 'pdf' | 'thumbnail' | 'none';
  // object URL of the original image content
  imageSrc: string;
  // sanitized object URL of the original PDF content
  pdfSrc: SafeResourceUrl | null;
  // object URL used by the fallback download link when the PDF viewer is unavailable
  pdfDownloadSrc: string | null;
  // object URL currently allocated for the preview (to be revoked)
  private objectUrl: string | null;
  // progressive id used to discard responses of superseded versions
  private previewRequestId: number;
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
   * @param {SinergiaUtilitiesService} zViewSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaClientManageViewHeaderService} zViewHeaderSvr
   * @param {MatDialog} matDialog
   * @param {Location} location
   * @param {SinergiaAssetHttpService} _zAssetHttpSrv
   */
  constructor(private zViewSrv: SinergiaUtilitiesService,
              private zViewHeaderSvr: SinergiaClientManageViewHeaderService,
              private _zStoreSrv: SinergiaStoreService,
              private zLocaleSrv: SinergiaLocaleService,
              private matDialog: MatDialog,
              private location: Location,
              private _zAssetHttpSrv: SinergiaAssetHttpService,
              private _sanitizer: DomSanitizer,
              private _route: ActivatedRoute) {

    // init var
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.assetConfig = {} as IAssetState;
    this.img = '';
    this.previewKind = 'none';
    this.imageSrc = '';
    this.pdfSrc = null;
    this.pdfDownloadSrc = null;
    this.objectUrl = null;
    this.previewRequestId = 0;
    this.errorMessage = '';
    this.selected = {} as IItemAssetVesions;

    // set language
    this.language = this.zLocaleSrv.getCurrentLanguage();

  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // Defer header hide to avoid NG0100 (changing parent binding mid-CD cycle)
    setTimeout(() => this.zViewHeaderSvr.setViewHeaderApp(false), 0);

    // subscription for asset state (in-app navigation: store populated before route change)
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

    // Fallback per navigazione diretta (bookmark / link condiviso):
    // se dopo un macrotask lo store è ancora vuoto, recupera idAsset e collectionName dalla URL.
    // La store subscription sopra si è già eseguita in modo sincrono se lo store aveva dati:
    // in quel caso this.assetConfig.idAsset è già valorizzato e il fallback non fa nulla.
    setTimeout(() => {
      if (this.assetConfig?.idAsset) {
        return; // store già valorizzato dalla navigazione in-app
      }
      const snapshot = this._route.snapshot;
      const idAsset = snapshot.paramMap.get('id');
      const collectionName = snapshot.queryParamMap.get('collectionName') ?? '';
      if (!idAsset) {
        return; // URL non contiene :id, niente da fare
      }
      this.assetConfig = {
        idAsset,
        collectionName,
        // Permessi di default: il backend applica la propria autorizzazione
        permissions: {visible: true},
        consultation: false,
        assetChanged: false,
      } as IAssetState;
      this.consultation = false;
      this.isLoading = true;
      this.getAllVersion();
    }, 0);
  }

  ngOnDestroy(): void {
    // set configuration for view header app
    this.zViewHeaderSvr.setViewHeaderApp(true);

    // release the temporary browser resource allocated for the preview
    this.releaseObjectUrl();

    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key]?.unsubscribe();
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
   * Change version selected: reset the current preview, show the thumbnail as
   * immediate feedback and then load the original content of the version.
   * @param {IItemAssetVesions} version
   */
  doChangeVersion(version: IItemAssetVesions): void {
    // any in-flight request refers to the previous version: discard its response
    this.previewRequestId++;
    this.subscriptionCollection.getPreviewAssetFile?.unsubscribe();
    this.releaseObjectUrl();

    this.img = '';
    this.imageSrc = '';
    this.pdfSrc = null;
    this.pdfDownloadSrc = null;
    this.previewKind = 'none';
    this.errorMessage = '';

    if (!version) {
      return;
    }
    this.selected = version;

    if (!!version.preview) {
      // Il backend genera sempre thumbnail JPEG (PDFBox + Thumbnailator → jpg).
      // Rilevare il formato dal prefisso Base64 per essere robusti a eventuali future
      // variazioni (es. PNG per certi tipi immagine).
      const mimeType = this.detectPreviewMimeType(version.preview);
      this.img = `data:${mimeType};base64,` + version.preview;
      this.previewKind = 'thumbnail';
    }

    this.loadOriginalContent(version);
  }

  /**
   * Load the original content of the selected version and choose the viewer
   * according to the MIME type returned by the backend.
   * @param {IItemAssetVesions} version
   */
  private loadOriginalContent(version: IItemAssetVesions): void {
    // the original content is served through the same path used by the download:
    // without the visibility permission we can only rely on the thumbnail
    if (!this.assetConfig?.permissions?.visible) {
      this.applyFallbackPreview();
      return;
    }

    const requestId = this.previewRequestId;

    this.subscriptionCollection.getPreviewAssetFile =
      this._zAssetHttpSrv.getPreviewAssetFile(this.assetConfig.idAsset, version.version)
        .subscribe((response: HttpResponse<Blob>) => {
            // a different version has been selected in the meantime
            if (requestId !== this.previewRequestId) {
              return;
            }
            this.applyOriginalContent(response);
          },
          () => {
            if (requestId !== this.previewRequestId) {
              return;
            }
            // the original file is not retrievable: keep the thumbnail, if any
            this.applyFallbackPreview();
          });
  }

  /**
   * Render the original content when the format is supported by the browser.
   * @param {HttpResponse<Blob>} response
   */
  private applyOriginalContent(response: HttpResponse<Blob>): void {
    const body = response?.body;
    const contentType = (response?.headers?.get('content-type') || '').split(';')[0].trim().toLowerCase();

    if (!body || !body.size) {
      this.applyFallbackPreview();
      return;
    }

    if (contentType.startsWith('image/')) {
      this.objectUrl = window.URL.createObjectURL(body);
      this.imageSrc = this.objectUrl;
      this.previewKind = 'image';
      this.errorMessage = '';
      return;
    }

    if (contentType === 'application/pdf') {
      this.objectUrl = window.URL.createObjectURL(body);
      this.pdfDownloadSrc = this.objectUrl;
      this.pdfSrc = this._sanitizer.bypassSecurityTrustResourceUrl(this.objectUrl);
      this.previewKind = 'pdf';
      this.errorMessage = '';
      return;
    }

    // format not viewable in the browser (download stays available)
    this.applyFallbackPreview();
  }

  /**
   * Fall back to the thumbnail, or show the unsupported format message.
   */
  private applyFallbackPreview(): void {
    this.releaseObjectUrl();
    this.imageSrc = '';
    this.pdfSrc = null;

    if (!!this.img) {
      this.previewKind = 'thumbnail';
      this.errorMessage = '';
      return;
    }

    this.previewKind = 'none';
    this.errorMessage = FAIL_ERROR_UNAUTHORIZED_GET_ITEM[this.language];
  }

  /**
   * Release the object URL allocated for the current preview.
   */
  private releaseObjectUrl(): void {
    if (!!this.objectUrl) {
      window.URL.revokeObjectURL(this.objectUrl);
      this.objectUrl = null;
    }
    this.pdfDownloadSrc = null;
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
      title: 'sinergia-item-assets-preview.confim-delete-single-file.title',
      message: 'sinergia-item-assets-preview.confim-delete-single-file.message',
      labelButtonConfim: 'sinergia-item-assets-preview.confim-delete-single-file.buttonConfim',
      styleButtonConfim: ''
    };
    const confirmDialogRef = this.matDialog.open(SinergiaWidgetConfirmDialogComponent, config);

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
    const confirmDialogRef = this.matDialog.open(SinergiaRestoreVersionDialogComponent, config);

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
