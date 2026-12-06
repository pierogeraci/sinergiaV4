import {AfterViewChecked, AfterViewInit, Component, OnDestroy, OnInit, ViewChild} from '@angular/core';
import {MatSort} from '@angular/material/sort';
import {MatDialog} from "@angular/material/dialog";
import {MatTable, MatTableDataSource} from "@angular/material/table";

// service
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaSettingsHttpService} from '../../services/sinergia-settings-http.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';

// models
import {ISubscriptionCollection, ISettingsTag, IComponentConfig} from '../../../../models';

// const
import {TAG_TABLE_CONFIG} from '../../config/config';
import {ZW_DELETE_ICON_ACTION_COL_CONFIG} from '../../../../config/config';
import {ZW_ADD_TAG_DIALOG_CONFIG} from '../../../sinergia-client/config/config';
import {Z_CONFIRM_DIALOG_CONFIG} from '../../../sinergia-common/config/config';

// ext lib
import {cloneDeep} from 'lodash';

// components
import {SinergiaNewTagComponent} from './sinergia-new-tag/sinergia-new-tag.component';
import {SinergiaWidgetConfirmDialogComponent} from '../../../sinergia-common/components/sinergia-confirm-dialog/sinergia-widget-confirm-dialog.component';

@Component({
  selector: 'sinergia-widget-tag-settings',
  templateUrl: './sinergia-widget-tag-settings.component.html',
  styleUrls: ['./sinergia-widget-tag-settings.component.scss']
})
export class SinergiaWidgetTagSettingsComponent implements OnInit, OnDestroy, AfterViewInit, AfterViewChecked {
  @ViewChild(MatSort, {static: true}) tagSortTable: MatSort;
  @ViewChild('tagTable', {static: false}) tagTable: MatTable<any>;

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // list of the asset
  tagList: MatTableDataSource<any[]>;
  // variable for new tag
  InsertTagValue: string;
  // entity name
  entityName: string;
  // Table configuration
  tableConfig: any;
  // filtered value
  filteredValue: string;
  // array of key columns to display
  displayedColumns: string[];
  // array of key columns to filter
  filteredColumns: IComponentConfig[];
  // current language
  language: string;
  // spinner flag
  isLoading: boolean;

  /**
   * Widget setting tags
   * @constructor
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {MatDialog} _matDialog
   * @param {SinergiaSettingsHttpService} _zSettingsHttpSrv
   */
  constructor(private _zStoreSrv: SinergiaStoreService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _matDialog: MatDialog,
              private _zSettingsHttpSrv: SinergiaSettingsHttpService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.tableConfig = [];
    this.filteredValue = '';
    this.entityName = 'tag';
    // set current language
    this.language = this._zLocaleSrv.getCurrentLanguage();

    // init dataSource of the table
    this.tagList = new MatTableDataSource<ISettingsTag[]>();

    this.tableConfig = cloneDeep(TAG_TABLE_CONFIG);

    this.displayedColumns = (Object.values(this.tableConfig) as any).filter(elem => elem.visible === '1')
      .map(elem => elem.name);

    // add column for delete tag
    this.tableConfig.iconAction_delete =  ZW_DELETE_ICON_ACTION_COL_CONFIG ;
    this.displayedColumns.push('iconAction_delete');
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.getTagsAll();
  }

  ngAfterViewInit(): void {
    // init sort of the table
    this.tagList.sort = this.tagSortTable;

    // allows sorting  case-insensitive
    this.tagList.sortingDataAccessor = ((element, sortHeaderId) => this.getPropertyValue(element, sortHeaderId));

    // init filter of the table
    this.tagList.filterPredicate = (row, filteredValue: string): boolean  => {
      return this._zUtilitiesSrv.filterData(filteredValue, row, this.filteredColumns);
    };

  }

  ngAfterViewChecked(): void {
    // render sticky col style
    this.tagTable.updateStickyColumnStyles();
  }

  ngOnDestroy(): void {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Method to apply the sort on the fields of the column passed in input
   * @param {any} element - dataset
   * @param {any} sortHeaderId - campo su cui deve essere effettuata la ricerca
   * @return {string | number}
   */
  getPropertyValue(element: any, sortHeaderId: string): string | number {
    const value = this._zUtilitiesSrv.getObjValue(element[sortHeaderId]);
    return typeof value === 'string' ? value.toLocaleLowerCase() : value.toString();
  }

  /**
   * Apply the filter
   * @param {Event} event
   */
  applyFilter(event: Event): void {
    // get cols to filter
    this.filteredColumns =
      (Object.values(this.tableConfig) as any)
        .filter(elem => elem.visible === '1');
    this.tagList.filter = this.filteredValue.trim().toLowerCase();
  }

  /**
   * Hidden icon for clear input search
   * @return boolean
   */
  doClearIconHidden(): boolean {
    return !this.InsertTagValue || this.InsertTagValue === '';
  }

  /**
   * Clear input search
   */
  doClearInputSearch(): void {
    this.InsertTagValue = '';
  }

  /**
   * Clear filter value of the table
   */
  doClearFilterValue(): void {
    this.filteredValue = '';
    this.applyFilter(null);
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
   * @param value - value of the item to show
   * @return {string | boolean | number}
   */
  doViewAsText(value: any): string | boolean | number {
    return this._zUtilitiesSrv.getObjValue(value);
  }

  /**
   * Remove selected tag
   * @param {any} tag
   */
  doGetTagRemove(tag: any): void {
    this.subscriptionCollection.getTagRemove =
      this._zSettingsHttpSrv.getTagRemove(tag.jcrUUID)
        .subscribe((response) => {
          this.getTagsAll();
        });
  }

  /**
   * Get tags list
   */
  getTagsAll(): void {
    // set condition for view spinner
    this.isLoading = true;
    //   // do rest for results
    this.subscriptionCollection.getTagsAll =
      this._zSettingsHttpSrv.getTagsAll()
        .subscribe((response) => {
          this.tagList.data = response;
          // set condition stop spinner
          this.isLoading = false;
        },
          error => {
            // set condition stop spinner
            this.isLoading = false;
          });
  }

  /**
   * Dialog add new TAG
   */
  newTag(): void {
    const config = ZW_ADD_TAG_DIALOG_CONFIG;
    const addNewTagDialogRef = this._matDialog.open(SinergiaNewTagComponent, config);

    addNewTagDialogRef.afterClosed().subscribe(result => {
      if(!!result) {
        this.getTagsAll();
      }
    });
  }

  /**
   * Dialog delete TAG
   * @param {any} tag
   */
  deleteTag(tag: any): void {
    const config = cloneDeep(Z_CONFIRM_DIALOG_CONFIG);
    config.panelClass = 'sinergia-widget-confirm-tag-dialog__container';
    config.data = {
      title: 'sinergia-settings.tags-settings.delete-tag.title',
      message: {
        it: '<p>Rimuovere il TAG <span class=\"zs-font-weight--600\">{nome-tag}</span> dai <span class=\"zs-font-weight--600\">{numero-item}</span> Item?</p>',
        en: '<p>Delete TAG <span class=\"zs-font-weight--600\">{nome-tag}</span> from <span class=\"zs-font-weight--600\">{numero-item}</span> Items?</p>'
      },
      labelButtonConfim: 'sinergia-settings.tags-settings.delete-tag.confim-delete-single-file.buttonConfim',
      styleButtonConfim: ''
    };

    config.data.message.it = config.data.message.it.replace('{nome-tag}', tag.name);
    config.data.message.en = config.data.message.en.replace('{nome-tag}', tag.name);

    config.data.message.it = config.data.message.it.replace('{numero-item}', tag.itemCount);
    config.data.message.en = config.data.message.en.replace('{numero-item}', tag.itemCount);

    const confirmDialogRef = this._matDialog.open(SinergiaWidgetConfirmDialogComponent, config);
    confirmDialogRef.afterClosed().subscribe(result => {
      if(!!result) {
        this.doGetTagRemove(tag);
      }
    });
  }
}
