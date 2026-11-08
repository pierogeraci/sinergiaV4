import {Component, Inject, OnChanges, OnDestroy, OnInit, SimpleChanges} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialog, MatDialogRef} from '@angular/material/dialog';

// models
import {IPermissions, IResultResponse, ISubscriptionCollection, ITag} from '../../../../../../models';

// service
import {SinergiaUtilitiesService} from '../../../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaWidgetItemHttpService} from '../../services/sinergia-widget-item-http.service';
import {SinergiaTagsListsManageService} from './services/sinergia-tags-lists-manage.service';

// ext lib
import {finalize} from 'rxjs/operators';
import {of} from "rxjs";
import {isEqual} from "lodash";

@Component({
  selector: 'sinergia-item-tag',
  templateUrl: './sinergia-item-tag.component.html',
  styleUrls: ['./sinergia-item-tag.component.scss']
})
export class SinergiaItemTagComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // variable for input search
  searchedValue: string;
  // list of all tags
  tagList: ITag[];
  // list of item tags
  itemTagsList: ITag[];
  // spinner flag
  isLoading: boolean;
  // boolean is checkbox list checked
  hasListModified: boolean;
  // checked tag
  tagListChecked: any;
  // id (jcrUUID) of the item the tags belong to
  itemId: string;
  // collection name of the item's entity (required by the server to create/associate tags)
  collectionName: string;
  // effective 'tag' permissions resolved by the engine for the current user
  canAddTag: boolean;
  canRemoveTag: boolean;


    /**
 * Sinergia widget item - dialog Tags
 *
 * @constructor
 * @param {matDialogRef} matDialogRef
 * @param data
 * @param {SinergiaUtilitiesService} zViewSrv
 * @param {SinergiaWidgetItemHttpService} zwItemHttpSrv
 * @param {SinergiaTagsListsManageService} zTagsListManageSrv
 * @param {MatDialog} _matDialog
 */
  constructor(private matDialogRef: MatDialogRef<SinergiaItemTagComponent>,
              @Inject(MAT_DIALOG_DATA) public data: string | { itemId: string, collectionName?: string, permissions?: IPermissions },
              private zViewSrv: SinergiaUtilitiesService,
              private zwItemHttpSrv: SinergiaWidgetItemHttpService,
              private zTagsListManageSrv: SinergiaTagsListsManageService,
              private _matDialog: MatDialog) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.searchedValue = '' ;
    this.tagList = [];
    this.tagListChecked = 0;

    // The dialog used to receive only the item id. It now also receives the effective
    // 'tag' permissions so that add and remove can be gated independently; the plain
    // string form is still accepted and grants nothing until permissions are provided.
    // collectionName is required by the server to create/associate a tag on the item.
    if (typeof this.data === 'string') {
      this.itemId = this.data;
      this.collectionName = undefined;
      this.canAddTag = false;
      this.canRemoveTag = false;
    } else {
      this.itemId = this.data?.itemId;
      this.collectionName = this.data?.collectionName;
      this.canAddTag = !!this.data?.permissions?.addable;
      this.canRemoveTag = !!this.data?.permissions?.removable;
    }

      // set condition for view spinner
    this.isLoading = true;
    // get tag list for user and for item
    this.getTagsAll();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.hasListModified = false;
  }

  ngOnDestroy(): void {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Insert tag
   */
  insertTag(): void {
    // Creating a tag is an add operation: refuse it without the 'tag' addable permission.
    if (!this.canAddTag) return;
    if (!!this.searchedValue) {
      // set condition for view spinner
      this.isLoading = true;
      this.subscriptionCollection.getNewItemsTags =
        this.zwItemHttpSrv.getNewItemsTags(this.searchedValue, this.itemId, this.collectionName)
          .subscribe((response: IResultResponse) => {
            this.zTagsListManageSrv.setItemTagsList();
            this.searchedValue = '';
            this.getTagsAll();
          }, err => {
            // set condition for stop spinner
            this.isLoading = false;
          });
    }
    // this.hasListModified = true;
  }

  /**
   * Clear new input search
   */
  clearNewInputSearch(): void {
    this.searchedValue ? this.searchedValue = '' :  this._matDialog.closeAll();
  }

  /**
   * Get tagList
   * @return ITag[]
   */
  getTagList(): ITag[] {
    return !!this.tagList && this.tagList.filter(elem => !!elem && elem.name.includes(this.searchedValue));
  }

  /**
   * Get all tags list
   */
  getTagsAll(): void {
    //   // do rest for results
    this.subscriptionCollection.getTagsAll =
      this.zwItemHttpSrv.getTagsAll()
        .subscribe((response: ITag[]) => {
          this.tagList = response;
            // set property checked
          this.tagList = response
            .map(elem => {
                elem['checked'] = false;
                return elem;
            });
          this.getItemAllTags();
          },
          error => {
            // set condition stop spinner
            this.isLoading = false;
          });
  }

  /**
   * Get all tags list
   */
  getItemAllTags(): void {
    //   // do rest for results
    this.subscriptionCollection.getItemAllTags =
      this.zwItemHttpSrv.getItemAllTags(this.itemId)
        .pipe(
          finalize(()=> {
            // set condition stop spinner
            this.isLoading = false;
          })
        )
        .subscribe((response: ITag[]) => {
          this.itemTagsList = response;
          // set property checked
          const keys = this.itemTagsList.map(elem => elem.name);
          this.tagList.filter(elem => keys.includes(elem.name)).map(elem => elem['checked'] = true);
          // get length of checked tag list
          this.tagListChecked = this.tagList.filter(tag => tag.checked);
        });
  }

  /**
   * Method for associate item tag
   * @param {ITag} tag
   */
  associateItemTag(tag: ITag): void {
    if (!this.canAddTag) return;
    // set condition for view spinner
    this.isLoading = true;
    this.subscriptionCollection.getAssociateItemTag =
      this.zwItemHttpSrv.getAssociateItemTag(tag, this.itemId, this.collectionName)
        .subscribe((response: any) => {
          this.zTagsListManageSrv.setItemTagsList();
          this.getTagsAll();
        }, error => {
          // set condition stop spinner
          this.isLoading = false;
        });
  }

  /**
   * Method for remove association item tag
   * @param {ITag} tag
   */
  removeItemTag(tag: ITag): void {
    if (!this.canRemoveTag) return;
    // set condition for view spinner
    this.isLoading = true;

    this.subscriptionCollection.deleteItemTag =
      this.zwItemHttpSrv.deleteItemTag(tag, this.itemId)
        .subscribe((response: IResultResponse) => {
          this.zTagsListManageSrv.setItemTagsList();
          this.getTagsAll();
        }, error => {
          // set condition stop spinner
          this.isLoading = false;
        });
  }

  /**
   * Add tag from list.
   *
   * Only operates on tags whose state has actually changed with respect to the
   * currently associated list (itemTagsList):
   *  - associate only tags that are now checked AND were NOT already associated
   *  - remove only tags that are now unchecked AND WERE already associated
   *
   * This prevents silent data loss when the API call fails mid-way: re-associating
   * tags that are already present or removing ones that are not there would leave the
   * item in an inconsistent state.
   */
  addTagToList(): void {
    const alreadyAssociatedNames = new Set((this.itemTagsList || []).map(t => t.name));

    this.tagList.forEach(el => {
      const isAlreadyAssociated = alreadyAssociatedNames.has(el.name);
      if (el.checked && !isAlreadyAssociated) {
        this.associateItemTag(el);
      } else if (!el.checked && isAlreadyAssociated) {
        this.removeItemTag(el);
      }
    });
    this.hasListModified = false;
  }

  /**
   * Define if the checkbox of a tag can be toggled by the current user:
   * checking an unassociated tag is an add, unchecking an associated one is a remove.
   * @param {ITag} tag
   */
  canToggleTag(tag: ITag): boolean {
    return tag.checked ? this.canRemoveTag : this.canAddTag;
  }

  /**
   * Define if show add new tag
   */
  tagListLoop(): boolean {
    return this.tagList.filter(el => el.name === this.searchedValue).length === 0;
  }

  /**
   * Define enable/disable add tag button
   */
  enableAddTagButton(): boolean {
    return isEqual(this.getTagList().filter(tag => tag.checked), this.tagListChecked);
  }
}
