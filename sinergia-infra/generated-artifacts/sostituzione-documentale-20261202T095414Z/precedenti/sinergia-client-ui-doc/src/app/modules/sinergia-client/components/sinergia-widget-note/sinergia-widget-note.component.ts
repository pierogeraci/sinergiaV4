import {Component, OnDestroy, OnInit} from '@angular/core';
import {UntypedFormControl} from '@angular/forms';

// services
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaNoteHttpService} from './services/sinergia-note-http.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaClientService} from '../../services';
import {SinergiaWindowOnresizeService} from '../../../sinergia-common/services/sinergia-window-onresize.service';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';

// models

import {IEntitysFilters, INote, ISubscriptionCollection} from '../../../../models';

// config
import {PAGE_STEP, SCROLL_BUFFER} from '../../../../config/config';
import {GENERAL_ENTITY_FILTER} from '../../config/config';

// ext lib
import {filter} from 'rxjs/operators';
import {cloneDeep} from 'lodash';

@Component({
  selector: 'sinergia-widget-note',
  templateUrl: './sinergia-widget-note.component.html',
  styleUrls: ['./sinergia-widget-note.component.scss']
})
export class SinergiaWidgetNoteComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // entityName
  entityName: string;
  // variable for view sidenav
  opened = true;
  // filtered value
  filteredValue = new UntypedFormControl();
  // Hide sidenav
  screenWidth: number;
  // list of notes
  noteList: INote[];
  // current language
  language: string;
  // selected note
  selectedNotejcrUUID: string;
  // loading state
  isLoading: boolean;
  // global spinner flag
  hideSpinner: boolean;
  // search input filter
  searchField;
  // count of length item list
  countItemList: number;
  // last scroll left for pagination
  lastScrollLeft: number;
  // filters for the paginations
  appliedFilters: IEntitysFilters;
  // variable to determine whether to display the first note of the list in the editor (init true)
  selectFirstNote: boolean;

  // var for view delete config button
  confirmDeleteButton: boolean;

  /**
   * constructor
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaNoteHttpService} _zNoteHttp
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaClientService} _zClientSrv
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner
   * @param {SinergiaWindowOnresizeService} _zWindowOnResizeSrv
   */
  constructor(private _zStoreSrv: SinergiaStoreService,
              private _zNoteHttp: SinergiaNoteHttpService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zClientSrv: SinergiaClientService,
              private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService,
              private _zWindowOnResizeSrv: SinergiaWindowOnresizeService) {
    // init var
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.noteList = [];
    this.isLoading = false;
    this.hideSpinner = true;
    this.countItemList = null;
    this.selectFirstNote = true;
    this.confirmDeleteButton = false;

    // get current language
    this.language = this._zLocaleSrv.getCurrentLanguage();

    // get entityName by store
    this.entityName = this._zStoreSrv.getCurrentStateProperty('entityName') as string;

    // init for pagination
    this.lastScrollLeft = 0;

    // Non inserito in template
    // hide sidenav in mobile
    this.screenWidth = window.innerWidth;
    this.subscriptionCollection.windowOnResize =
      this._zWindowOnResizeSrv.getWindowOnResize$()
        .subscribe(responce => {
          // set screenWidth on screen size change
          this.screenWidth = window.innerWidth;
        });
  }

  // Lifecycle hooks - Angular  (start)

  ngOnInit(): void {
    this.subscriptionCollection.fullPageSpinner =
      this._zCheckViewSpinner.getViewSpinnerFullPage$()
        .subscribe(responce => {
          this.hideSpinner = !responce;
        });

    // subscription clientState/current/entitysState/entityName
    this.subscriptionCollection.getFilters =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'entitysState', this.entityName])
        .pipe(filter(value => value !== null))
        .subscribe((entitysFilters: IEntitysFilters) => {
          if (!!entitysFilters) {
            this.appliedFilters = cloneDeep(entitysFilters);
            // get note list
            this.getPaged(entitysFilters);
          }
        });
  }

  ngOnDestroy(): void {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }


  /**
   * Show sidenav list
   */
  showSidenawList(): void {
    this.opened = !this.opened;
  }

  /**
   * Get paged list of note
   * @param {IEntitysFilters} entitysFilters
   */
  getPaged(entitysFilters: IEntitysFilters): void {
    // set condition for view spinner
    this.isLoading = true;

    // get general filter if exist
    const general = this._zClientSrv.getGeneralFilteredValue(entitysFilters.search);
    if (!!general) {
      this.searchField = general;
    } else {
      this.searchField = '';
    }

    // get count
    if (this.appliedFilters.searchId === null || this.countItemList === null) {
      // update info with n/...
      this.countItemList = 0;

      this.subscriptionCollection.getSearchCount =
        this._zNoteHttp.getSearchCount(entitysFilters.search)
          .subscribe(result => {
            this.countItemList = result;
          });
    }

    // get list
    this._zNoteHttp.getSearchPaged(entitysFilters)
      .subscribe(response => {
        if (this.appliedFilters.searchId === null) {
          this.noteList = response.items;
        } else {
          this.noteList = this.noteList.concat(response.items);
        }

        // update searchId in the filters
        this.appliedFilters.searchId = response.searchId;

        if (!this.selectFirstNote || this.selectedNotejcrUUID === this.noteList[0]?.jcrUUID) { // does not have to select the 1st note in the list because a note is being created or updated
          // set condition for stop spinner
          this.isLoading = false;
        }
        else if (this.noteList.length !== 0) {// set the 1st note available in the list as selected
          this.selectedNotejcrUUID = this.noteList[0].jcrUUID;
        }
        else if (this.noteList.length === 0) { // only for noteList is empty
          // set condition for stop spinner
          this.isLoading = false;
          this.selectedNotejcrUUID = '';
        }
      });
  }

  /**
   * Method invoked by the list onScroll event. The next page in the list is requested
   * @param {any} event
   */
  onListScroll(event: any): void {
    if (this.lastScrollLeft === event.target.scrollLeft) {
      // if the whole list has been loaded, I will not make the call
      if (this.noteList.length !== 0 && this.countItemList !== null && this.noteList.length < this.countItemList) {

        const tableViewHeight = event.target.offsetHeight; // viewport
        const tableScrollHeight = event.target.scrollHeight; // length of all table
        const scrollLocation = event.target.scrollTop; // how far user scrolled

        const bufferLimit = tableScrollHeight - tableViewHeight - SCROLL_BUFFER;
        if (scrollLocation > bufferLimit && !this.isLoading) {
          this.getPaged(this.appliedFilters);
        }
      }
    }
    else {
      this.lastScrollLeft = event.target.scrollLeft;
    }
  }

  /**
   * Apply the filter
   */
  applyFilter(): void {
    // set value of flagViewNotification true
    this.appliedFilters.search = this._zClientSrv.delGeneralFilteredValue(this.appliedFilters.search) as any;
    const idFilter = this._zClientSrv.generateIdFilter(!!this.appliedFilters.search ? cloneDeep(this.appliedFilters.search) : undefined);

    if (!!this.searchField) {
      const generalEntityFilter = {
        id: idFilter,
        type: GENERAL_ENTITY_FILTER,
        rsqlPF: GENERAL_ENTITY_FILTER,
        rsqlSF: this.searchField.trim(),
        operator: '==',
        labelDataMultilingual:
          {
            it: this.searchField.trim(),
            en: this.searchField.trim()
          }
      };
      if (!!this.appliedFilters.search && this.appliedFilters.search.length !== 0) {
        this.appliedFilters.search = this.appliedFilters.search.concat(['AND', generalEntityFilter]);
      } else {
        this.appliedFilters.search.push(generalEntityFilter);
      }
    }

    this.appliedFilters.searchId = null;
    this.appliedFilters.limit = PAGE_STEP.toString(10);
    // set entity's filters
    this._zStoreSrv.setEntitysState(this.entityName, this.appliedFilters);
  }

  /**
   * clear search field
   */
  clearSearchField(): void {
    this.searchField = '';
    this.applyFilter();
  }

  /**
   * verify hidden clear input icon
   * @return boolean
   */
  hiddenClearInputIcon(): boolean {
    return !!this.searchField;
  }

  /**
   * Selected note form list
   * @param {INote} note
   */
  changeSelectedNote(note: INote): void {
    if (this.selectedNotejcrUUID !== note.jcrUUID) {
      // set condition for view spinner
      this.isLoading = true;
      this.selectedNotejcrUUID = note.jcrUUID;
    }
  }

  /**
   * Set selected note for create new note
   */
  createNewNote(): void {
    this.selectedNotejcrUUID = '';
  }

  /**
   * Event emitted for refresh list
   * @param {boolean} event - true set first as viewed
   */
  updateList(event: boolean): void {
    this.selectFirstNote = event;

    this.appliedFilters.searchId = null;
    this.appliedFilters.limit = PAGE_STEP.toString(10);
    // set entity's filters
    this._zStoreSrv.setEntitysState(this.entityName, this.appliedFilters);
  }

  /**
   * Output event for view or not spinner
   * @param {boolean} event
   */
  eventSpinner(event: boolean): void{
    this.isLoading = !!event;
  }

  /**
   * Delete note
   */
  deleteNota(event: any): void {
    this._zNoteHttp.removeNote(event.note.jcrUUID)
      .subscribe(response => {
          if (!!this.selectedNotejcrUUID && this.selectedNotejcrUUID === event.note.jcrUUID) {
           this.updateList(true);
          }
          else {
            this.updateList(event.selectFirstNote);
          }
        },
        error => { })
  }

  /**
   * Select Compare
   * @param {any} listElem
   * @param {any} selectedElem
   * @return boolean
   */
  selectionListCompare(selectedElem: any, listElem: any): boolean {
    return selectedElem.jcrUUID === listElem.jcrUUID;
  }
}




