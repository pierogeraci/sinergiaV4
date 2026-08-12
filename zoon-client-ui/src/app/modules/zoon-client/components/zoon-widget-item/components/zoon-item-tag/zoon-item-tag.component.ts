import {Component, Inject, OnChanges, OnDestroy, OnInit, SimpleChanges} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialog, MatDialogRef} from '@angular/material/dialog';

// models
import {IResultResponse, ISubscriptionCollection, ITag} from '../../../../../../models';

// service
import {ZoonUtilitiesService} from '../../../../../zoon-common/services/zoon-utilities.service';
import {ZoonWidgetItemHttpService} from '../../services/zoon-widget-item-http.service';
import {ZoonTagsListsManageService} from './services/zoon-tags-lists-manage.service';

// ext lib
import {finalize} from 'rxjs/operators';
import {of} from "rxjs";
import {isEqual} from "lodash";

@Component({
  selector: 'zoon-item-tag',
  templateUrl: './zoon-item-tag.component.html',
  styleUrls: ['./zoon-item-tag.component.scss']
})
export class ZoonItemTagComponent implements OnInit, OnDestroy {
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


    /**
 * Zoon widget item - dialog Tags
 *
 * @constructor
 * @param {matDialogRef} matDialogRef
 * @param data
 * @param {ZoonUtilitiesService} zViewSrv
 * @param {ZoonWidgetItemHttpService} zwItemHttpSrv
 * @param {ZoonTagsListsManageService} zTagsListManageSrv
 * @param {MatDialog} _matDialog
 */
  constructor(private matDialogRef: MatDialogRef<ZoonItemTagComponent>,
              @Inject(MAT_DIALOG_DATA) public data: string,
              private zViewSrv: ZoonUtilitiesService,
              private zwItemHttpSrv: ZoonWidgetItemHttpService,
              private zTagsListManageSrv: ZoonTagsListsManageService,
              private _matDialog: MatDialog) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.searchedValue = '' ;
    this.tagList = [];
    this.tagListChecked = 0;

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
    if (!!this.searchedValue) {
      // set condition for view spinner
      this.isLoading = true;
      this.subscriptionCollection.getNewItemsTags =
        this.zwItemHttpSrv.getNewItemsTags(this.searchedValue, this.data)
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
      this.zwItemHttpSrv.getItemAllTags(this.data)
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
    // set condition for view spinner
    this.isLoading = true;
    this.subscriptionCollection.getAssociateItemTag =
      this.zwItemHttpSrv.getAssociateItemTag(tag, this.data)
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
    // set condition for view spinner
    this.isLoading = true;

    this.subscriptionCollection.deleteItemTag =
      this.zwItemHttpSrv.deleteItemTag(tag, this.data)
        .subscribe((response: IResultResponse) => {
          this.zTagsListManageSrv.setItemTagsList();
          this.getTagsAll();
        }, error => {
          // set condition stop spinner
          this.isLoading = false;
        });
  }

  /**
   * Add tag from list
   */
  addTagToList(): void {
    this.tagList.forEach(el => {
      if(el.checked) {
        this.associateItemTag(el);
      }else {
        this.removeItemTag(el);
      }
    })
    this.hasListModified = false;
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
