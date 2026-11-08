import { Injectable } from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {SinergiaService} from '../../../../../services/sinergia.service';

@Injectable()
export class SinergiaWidgetItemPathService {

  itemFilePath = '/clients/users/profiles/items/files/download';
  itemDetailsPath = '/clients/users/profiles/items';
  itemTagsAllPath = '/clients/users/profiles/items/tags/all';
  itemTagsPath = '/clients/users/profiles/items/tags';
  itemHistoryPath = '/clients/users/profiles/items/histories';
  itemActionsPath = '/clients/users/profiles/items/actions';
  itemWorkflowPath = '/clients/users/profiles/items/workflow';
  tagsAllPath = '/clients/users/profiles/tags/all';
  newItemPropConfig = '/clients/users/profiles/items/{entityType}/new';
  itemsNotesAttachsPath = '/clients/users/profiles/items/notesAttachs/all';
  itemsAttachsPath = '/clients/users/profiles/items/attachs';
  itemNotesPath = '/clients/users/profiles/items/notes';
  itemFilesAttachPath = '/clients/users/profiles/items/files/download';
  itemRelatedPath = '/clients/users/profiles/items/relatedItems';

  /**
   * Provides path for the rest services for  SinergiaWidgetItem
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * The paths
   */
  private _ITEM_DETAILS = (CONFIG.MOCK.itemDetails ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemDetailsPath + (CONFIG.MOCK.itemDetails ? '.json' : '/');
  private _ITEM_ALL_TAGS = (CONFIG.MOCK.itemTags ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemTagsAllPath + (CONFIG.MOCK.itemDetails ? '.json' : '/');
  private _ITEM_TAGS = (CONFIG.MOCK.itemTags ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemTagsPath + (CONFIG.MOCK.itemDetails ? '.json' : '/');
  private _ITEM_HISTORY = (CONFIG.MOCK.itemHistory ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemHistoryPath + (CONFIG.MOCK.itemHistory ? '.json' : '/');
  private _ITEM_ACTIONS = (CONFIG.MOCK.itemAction ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemActionsPath + (CONFIG.MOCK.itemAction ? '.json' : '/');
  private _ITEM_WORKFLOW = (CONFIG.MOCK.workflow ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemWorkflowPath + (CONFIG.MOCK.workflow ? '.json' : '/');
  private _TAGS_ALL = (CONFIG.MOCK.tag ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.tagsAllPath + (CONFIG.MOCK.tag ? '.json' : '/');
  private _NEW_ITEM_PROP_CONFIG = (CONFIG.MOCK.newItemPropConfig ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.newItemPropConfig + (CONFIG.MOCK.newItemPropConfig ? '.json' : '/');
  private _ITEMS_NOTES_ATTACHS = (CONFIG.MOCK.itemNotes ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemsNotesAttachsPath + (CONFIG.MOCK.itemNotes ? '.json' : '/');
  private _ITEMS_ATTACHS = (CONFIG.MOCK.itemsAttachs ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemsAttachsPath + (CONFIG.MOCK.itemsAttachs ? '.json' : '/');
  private _ITEMS_NOTES = (CONFIG.MOCK.itemsAttachs ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemNotesPath + (CONFIG.MOCK.itemsAttachs ? '.json' : '/');
  private _ITEMS_FILES_ATTACH = (CONFIG.MOCK.itemsAttachs ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemFilesAttachPath + (CONFIG.MOCK.itemsAttachs ? '.json' : '/');
  private _ITEMS_RELATED = (CONFIG.MOCK.itemRelated ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.itemRelatedPath + (CONFIG.MOCK.itemRelated ? '.json' : '/');

  /**
   * Provide path to item details
   * @return {string} return path
   */
  getItemDetails(): string {
    return this._ITEM_DETAILS;
  }

  /**
   * Provide path to item tags
   * @return {string} return path
   */
  getItemAllTags(): string {
    return this._ITEM_ALL_TAGS;
  }

  /**
   * Provide path to item tags
   * @return {string} return path
   */
  getItemTags(): string {
    return this._ITEM_TAGS;
  }

  /**
   * Provide path to item history
   * @return {string} return path
   */
  getItemHistory(): string {
    return this._ITEM_HISTORY;
  }

  /**
   * Provide path to execute action for item
   * @return {string} return path
   */
  getItemsActions(): string {
    return this._ITEM_ACTIONS;
  }

  /**
   * Provide path to action on workflow
   * @return {string} return path
   */
  getItemWorkflow(): string {
    return this._ITEM_WORKFLOW;
  }

  /**
   * Provide path to tags list
   * @return {string} return path
   */
  getTagsAll(): string {
    return this._TAGS_ALL;
  }

  /**
   * Provide path to configuration for new item
   * @return {string} return path
   */
  getNewItemPropertiesConfig(): string {
    return this._NEW_ITEM_PROP_CONFIG;
  }

  /**
   * Provide path to items Attachs
   * @return {string} return path
   */
  getItemsAttachs(): string {
    return this._ITEMS_ATTACHS;
  }

  /**
   * Provide path to items notes
   * @return {string} return path
   */
  getItemNotes(): string {
    return this._ITEMS_NOTES;
  }

  /**
   * Provide path to items note and attach
   * @return {string} return path
   */
  getItemNotesAttachs(): string {
    return this._ITEMS_NOTES_ATTACHS;
  }

  /**
   * Provide path to items files attach
   * @return {string} return path
   */
  getDownloadItemsAttach(): string {
    return this._ITEMS_FILES_ATTACH;
  }

  /**
   * Provide path to items Related
   * @return {string} return path
   */
  getItemRelated(): string {
    return this._ITEMS_RELATED;
  }
}
