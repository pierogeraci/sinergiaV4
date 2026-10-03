import {Component, OnInit, ViewChild} from '@angular/core';
import {MatTable, MatTableDataSource} from '@angular/material/table';
import {Router} from '@angular/router';
import {Sort} from '@angular/material/sort';

// services
import {I18nService} from '../../../shared/services/i18n.service';
import {SecondHeaderService} from '../../../shared/components/widget-second-header/services/second-header.service';
import {WindowsOnResizeService} from '../../../shared/services/windows-on-resize.service';
import {HttpApplicationRoleService} from '../../services/http-application-role.service';

// interfaces
import {ISearchCriteria, SearchSortDirection, TableConfig} from '../../../shared/models/general-interface';
import {IApplicationRole} from '../../models/interfaces';

// settings
import {APPLICATION_ROLE_TABLE_CONFIG} from '../../models/settings';
import cloneDeep from 'lodash/cloneDeep';
import {DEFAULT_FILTER_PAGINATION} from '../../../shared/models/settings';

@Component({
  selector: 'app-widget-application-roles-list',
  standalone: false,
  templateUrl: './widget-application-roles-list.component.html',
  styleUrl: './widget-application-roles-list.component.scss'
})
export class WidgetApplicationRolesListComponent implements OnInit {
  // Material table
  @ViewChild('applicationRoleTable', {static: false}) applicationRoleTable: MatTable<any>;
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
// application role list
  applicationRoleList: MatTableDataSource<any>;
// table config
  tableConfig: TableConfig;
// Hide sidenav
  screenWidth: number;

  /**
   * constructor application roles list
   @param {Router} _router
   @param {I18nService} _I18nSrv
   @param {HttpApplicationRoleService} _applicationRoleSrv
   * @param {SecondHeaderService} _SecondHeaderSrv
   * @param {WindowsOnResizeService} _windowsResizeSrv
   */
  constructor(private _router: Router,
              private _I18nSrv: I18nService,
              private _applicationRoleSrv: HttpApplicationRoleService,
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
    this.filterApplied.sortOrder.fieldName = 'roleName'
    // init dataSource of the table
    this.applicationRoleList = new MatTableDataSource<IApplicationRole>();
    this.applicationRoleList.data = [];

    // table config
    this.tableConfig = APPLICATION_ROLE_TABLE_CONFIG;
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
   * Search paged application role
   */
  searchPaged(): void {
    this.isLoading = true;
    this._applicationRoleSrv.getApplicationRolesList(this.filterApplied)
      .subscribe({
        next: (response: any) => {
          this.totalElem = response.totalElements;
          if (this.filterApplied.pageNumber === 0) {
            this.applicationRoleList.data = response.items;
          } else {
            this.applicationRoleList.data = this.applicationRoleList.data.concat(response);
            // render rows
            this.applicationRoleTable.renderRows();
          }
          this.isLoading = false;
        },
        error: (err) => {
          this.isLoading = false;
        }
      });
  }

  /**
   * New application role
   */
  gotoNewApplicationRole(): void {
    this._router.navigate(['organization-chart/application-role/']);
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
   * @param {IApplicationRole} record
   */
  executeTableAction(column: string, record: IApplicationRole) {
    switch (column) {
      case 'roleName':
        this._router.navigate(['organization-chart/application-role/' + record.id]);
    }
  }

  /**
   * Define sort direction by filterApplied
   * @return 'asc'|'desc'
   */
  defineSortDirection(): 'asc' | 'desc' {
    return this.filterApplied.sortOrder.direction.toString().toLowerCase() as 'asc' | 'desc';
  }

  /**
   * Refresh list
   */
  refreshList() {
    this.filterApplied = cloneDeep(DEFAULT_FILTER_PAGINATION);
    this.filterApplied.sortOrder.fieldName = 'roleName'
    this.filterApplied.pageNumber = 0;

    this.searchPaged();
  }

  /** Apply serach filter by filter component
   * @param $event
   */
  newFilterSearch($event: any[]): void {
    this.filterApplied = cloneDeep(DEFAULT_FILTER_PAGINATION);
    this.filterApplied.sortOrder.fieldName = 'roleName'
    this.filterApplied.pageNumber = 0;
    this.filterApplied.filters = $event;

    this.searchPaged();
  }
}

