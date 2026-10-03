import {Component, OnInit, ViewChild} from '@angular/core';
import {MatTable, MatTableDataSource} from '@angular/material/table';
import {Sort} from '@angular/material/sort';
import {Router} from '@angular/router';

// settings
import {USER_TABLE_CONFIG} from '../../models/settings';
import {DEFAULT_FILTER_PAGINATION} from '../../../shared/models/settings';

// models
import {ISearchCriteria, SearchSortDirection, TableConfig} from '../../../shared/models/general-interface';
import {IUser} from '../../models/interfaces';

// services
import {I18nService} from '../../../shared/services/i18n.service';
import {HttpUserService} from '../../services/http-user.service';
import {SecondHeaderService} from '../../../shared/components/widget-second-header/services/second-header.service';
import {WindowsOnResizeService} from '../../../shared/services/windows-on-resize.service';

// ext libs
import cloneDeep from 'lodash/cloneDeep';

@Component({
  selector: 'app-widget-users-list',
  standalone: false,
  templateUrl: './widget-users-list.component.html',
  styleUrl: './widget-users-list.component.scss'
})
export class WidgetUsersListComponent implements OnInit {
  // Material table
  @ViewChild('userTable', {static: false}) userTable: MatTable<any>;
  // check if is loading
  isLoading: boolean;
  // current language
  language: string;
  // filter applied
  filterApplied: ISearchCriteria;
  // total elem
  totalElem: number;
  // cols to display
  displayedColumns: string[];
  // filter field value
  filterField: any[];
  // user list
  userList: MatTableDataSource<any>;
  // table config
  tableConfig: TableConfig;
  // Hide sidenav
  screenWidth: number;

  /**
   * constructor user list
   @param {Router} _router
   @param {I18nService} _I18nSrv
   @param {HttpUserService} _userSrv
   * @param {SecondHeaderService} _SecondHeaderSrv
   * @param {WindowsOnResizeService} _windowsResizeSrv
   */
  constructor(private _router: Router,
              private _I18nSrv: I18nService,
              private _userSrv: HttpUserService,
              private _SecondHeaderSrv: SecondHeaderService,
              private _windowsResizeSrv: WindowsOnResizeService) {
    // init var
    this.isLoading = false;
    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();
    // set display second line header
    //this._SecondHeaderSrv.setDisplaySecondLineHeader$(SECOND_LINE_HEADER_ORGANIZATION_MANAGEMENT);
    // init default param pagination
    this.filterApplied = cloneDeep(DEFAULT_FILTER_PAGINATION);
    this.filterApplied.sortOrder.fieldName = 'username'
    // init dataSource of the table
    this.userList = new MatTableDataSource<IUser>();
    this.userList.data = [];

    // table config
    this.tableConfig = USER_TABLE_CONFIG;
    this.displayedColumns = Object.keys(this.tableConfig);
    // set config for filter field
    this.filterField = Object.keys(this.tableConfig).map(elem => {
      const tmp = this.tableConfig[elem];
      return { ...tmp, name: elem };
    });

    // hide sidenav in mobile
    this.screenWidth = window.innerWidth;
    // this.subscriptionCollection.windowOnResize =
      this._windowsResizeSrv.getWindowOnResize$()
        .subscribe(response => {
          // set screenWidth on screen size change
          this.screenWidth = window.innerWidth;
        });
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.searchPaged();
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Search paged users
   */
  searchPaged(): void {
    this.isLoading = true;
    this._userSrv.getUsersList(this.filterApplied)
      .subscribe({
        next: (response: any) => {
          this.totalElem = response.totalElements;
          response.items = response.items.map(elem => {
            elem.defaultProfile = elem.defaultProfile?.label;
            return elem;
          });
          if(this.filterApplied.pageNumber === 0) {
            this.userList.data = response.items;
          } else {
            this.userList.data = this.userList.data.concat(response.items);
            // render rows
            this.userTable.renderRows();
          }
          this.isLoading = false;
        },
        error: (err) => {
          this.isLoading = false;
        }
      });
  }

  /**
   * New user
   */
  gotoNewUser(): void {
    this._router.navigate(['organization-chart/user/']);
  }

  /**
   * Sort
   * @param $event
   */
  sortList($event: Sort) {
    // save previos sort direction before clear filters
    const prevDirection = this.filterApplied.sortOrder.direction;
    // restart pagination filters
    this.filterApplied = cloneDeep(DEFAULT_FILTER_PAGINATION);
    this.filterApplied.sortOrder.fieldName = $event.active || 'username';
    let newDirection: SearchSortDirection;
    if (!$event.direction) {
      // third state === ''... switch having in consideration previos sort
      if (prevDirection === SearchSortDirection.asc) {
        newDirection = SearchSortDirection.desc;
      } else {
        newDirection = SearchSortDirection.asc;
      }
    } else {
      newDirection = $event.direction === 'asc' ? SearchSortDirection.asc : SearchSortDirection.desc;
    }
    this.filterApplied.sortOrder.direction = newDirection;
    this.filterApplied.pageNumber = 0;

    this.searchPaged();
  }

  /**
   * Scroll
   * @param $event
   */
  /**
   * Scroll
   * @param $event
   */
  onTableScroll(event: Event): void {
    const tableViewHeight = (event.target as HTMLElement).clientHeight;
    const scrollTop = (event.target as HTMLElement).scrollTop;
    const scrollHeight = (event.target as HTMLElement).scrollHeight;
    // pixels before the end to activate fetch
    const scrollThreshold = 100;

    const isBottomReached = scrollTop + tableViewHeight >= scrollHeight - scrollThreshold;

    if (isBottomReached && !this.isLoading) {
      const nextPage = this.filterApplied.pageNumber + 1;
      const totalPages = Math.ceil(this.totalElem / this.filterApplied.pageSize);

      if (nextPage < totalPages) {
        this.filterApplied.pageNumber = nextPage;
        this.searchPaged(); // fetch next page
      }
    }
  }

  /**
   * Execute table action
   * @param {string} column
   * @param {IUser} record
   */
  executeTableAction(column: string, record: IUser) {
    switch (column) {
      case 'username':
        this._router.navigate(['organization-chart/user/' + record.id]);
    }
  }

  /**
   * Define sort direction by filterApplied
   * @return 'asc'|'desc'
   */
  defineSortDirection(): 'asc'|'desc' {
    return this.filterApplied.sortOrder.direction.toString().toLowerCase() as 'asc'|'desc';
  }

  /**
   * Refresh list
   */
  refreshList() {
    this.filterApplied = cloneDeep(DEFAULT_FILTER_PAGINATION);
    this.filterApplied.sortOrder.fieldName = 'username'
    this.filterApplied.pageNumber = 0;

    this.searchPaged();
  }

  /** Apply serach filter by filter component
   * @param $event
   */
  newFilterSearch($event: any[]): void {
    this.filterApplied = cloneDeep(DEFAULT_FILTER_PAGINATION);
    this.filterApplied.sortOrder.fieldName = 'username'
    this.filterApplied.pageNumber = 0;
    this.filterApplied.filters = $event;

    this.searchPaged();
  }
}
