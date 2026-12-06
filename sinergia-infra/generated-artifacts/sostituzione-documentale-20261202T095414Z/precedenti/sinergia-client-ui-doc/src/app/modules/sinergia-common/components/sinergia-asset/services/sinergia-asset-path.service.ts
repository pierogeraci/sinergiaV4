import {Injectable} from '@angular/core';

// models
import * as CONFIG from '../../../../../config/config';

// services
import {SinergiaService} from '../../../../../services/sinergia.service';

@Injectable()
export class SinergiaAssetPathService {

  uploadItemAssetPath = '/clients/users/profiles/items/assets/upload';
  updateVersionPath = '/clients/users/profiles/items/assets/update/version';
  itemFilePath = '/clients/users/profiles/items/files/download';
  itemFilePreviewPath = '/clients/users/profiles/items/files/preview';
  lockAssetPath = '/clients/users/profiles/items/assets/lock';
  principalAssetPath = '/clients/users/profiles/items/assets/principal';
  unlockAssetPath = '/clients/users/profiles/items/assets/unlock';
  itemAssetsAllPath = '/clients/users/profiles/items/assets/all';
  itemAssetsPath = '/clients/users/profiles/items/assets';
  itemAssetsMultiPath = '/clients/users/profiles/items/assets/multi';
  itemFileMultiPath = '/clients/users/profiles/items/files/download/multi';
  itemAssetVersionsRemovePath = '/clients/users/profiles/items/assets/version';
  itemAssetRestoreVersionPath = '/clients/users/profiles/items/assets/restore/version';
  itemAssetVersionsPath = '/clients/users/profiles/items/versions';

  private _ITEM_ASSET_ALL = (CONFIG.MOCK.itemAsset ? CONFIG.SINERGIA_MOCK_PATH :
    this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemAssetsAllPath + (CONFIG.MOCK.itemAsset ? '.json' : '/');
  private _UPLOAD_ITEM_ASSET = (CONFIG.MOCK.uploadItemAsset ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.uploadItemAssetPath + (CONFIG.MOCK.uploadItemAsset ? '.json' : '/');
  private _UPDATE_VERSION_ASSET = (CONFIG.MOCK.uploadItemAsset ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.updateVersionPath + (CONFIG.MOCK.uploadItemAsset ? '.json' : '/');
  private _ITEM_FILE = (CONFIG.MOCK.itemAsset ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemFilePath + (CONFIG.MOCK.itemAsset ? '.json' : '/');
  private _ITEM_FILE_PREVIEW = (CONFIG.MOCK.itemAsset ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemFilePreviewPath + (CONFIG.MOCK.itemAsset ? '.json' : '/');
  private _PRINCIPAL_ASSET = this._sinergiaSvr.getBuildCongif().sinergiaBasePath + this.principalAssetPath + '/';
  private _LOCK_ASSET = (CONFIG.MOCK.itemAsset ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.lockAssetPath + (CONFIG.MOCK.itemAsset ? '.json' : '/');
  private _UNLOCK_ASSET = (CONFIG.MOCK.itemAsset ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.unlockAssetPath + (CONFIG.MOCK.itemAsset ? '.json' : '/');
  private _ITEM_ASSET = (CONFIG.MOCK.itemAsset ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemAssetsPath + (CONFIG.MOCK.itemAsset ? '.json' : '/');
  private _ITEM_ASSET_MULTI = (CONFIG.MOCK.itemAsset ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemAssetsMultiPath + (CONFIG.MOCK.itemAsset ? '.json' : '/');
  private _ITEM_FILE_MULTI = (CONFIG.MOCK.itemAsset ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemFileMultiPath + (CONFIG.MOCK.itemAsset ? '.json' : '/');
  private _ITEM_ASSET_VERSIONS_REMOVE = (CONFIG.MOCK.itemAssetVersions ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemAssetVersionsRemovePath + (CONFIG.MOCK.itemAssetVersions ? '.json' : '/');
  private _ITEM_ASSET_RESTORE_VERSION = (CONFIG.MOCK.itemAssetVersions ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemAssetRestoreVersionPath + (CONFIG.MOCK.itemAssetVersions ? '.json' : '/');
  private _ITEM_ASSET_VERSIONS = (CONFIG.MOCK.itemAssetVersions ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemAssetVersionsPath + (CONFIG.MOCK.itemAssetVersions ? '.json' : '/');

  /**
   * @constructor
   * @param {sinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * Provide path to upload asset
   * @return {string} return path
   */
  getUploadItemAsset(): string {
    return this._UPLOAD_ITEM_ASSET;
  }

  /**
   * Provide path to update version asset
   * @return {string} return path
   */
  getUpdateVersionAsset(): string {
    return this._UPDATE_VERSION_ASSET;
  }

  /**
   * Provide path to execute action on asset
   * @return {string} return path
   */
  getDownloadAssets(): string {
    return this._ITEM_FILE;
  }

  /**
   * Provide path to retrieve the original asset content for the inline preview
   * @return {string} return path
   */
  getPreviewAsset(): string {
    return this._ITEM_FILE_PREVIEW;
  }

  /** Path del servizio che imposta il documento principale */
  getAssetPrincipal(): string {
    return this._PRINCIPAL_ASSET;
  }

  /**
   * Provide path to lock asset
   * @return {string} return path
   */
  getAssetLock(): string {
    return this._LOCK_ASSET;
  }

  /**
   * Provide path to unlock asset
   * @return {string} return path
   */
  getAssetUnlock(): string {
    return this._UNLOCK_ASSET;
  }

  /**
   * Provide path to assets
   * @return {string} return path
   */
  getAssetAll(): string {
    return this._ITEM_ASSET_ALL;
  }

  /**
   * Provide path to execute action on asset
   * @return {string} return path
   */
  getAssets(): string {
    return this._ITEM_ASSET;
  }

  /**
   * Provide path to execute actions on multi assets
   * @return {string} return path
   */
  getAssetsMulti(): string {
    return this._ITEM_ASSET_MULTI;
  }

  /**
   * Provide path to execute actions on multi assets
   * @return {string} return path
   */
  getFileMulti(): string {
    return this._ITEM_FILE_MULTI;
  }

  /**
   * Provide path to versions asset
   * @return {string} return path
   */
  getItemAssetVersionsRemove(): string {
    return this._ITEM_ASSET_VERSIONS_REMOVE;
  }

  /**
   * Provide path to versions asset
   * @return {string} return path
   */
  getRestoreVersion(): string {
    return this._ITEM_ASSET_RESTORE_VERSION;
  }

  /**
   * Provide path to versions asset
   * @return {string} return path
   */
  getItemAssetVersions(): string {
    return this._ITEM_ASSET_VERSIONS;
  }
}
