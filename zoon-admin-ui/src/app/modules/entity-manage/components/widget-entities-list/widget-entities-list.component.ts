import {Component, OnInit, ViewChild} from '@angular/core';
import {MatTable, MatTableDataSource} from '@angular/material/table';
import {Router} from '@angular/router';
import {Sort} from '@angular/material/sort';

// settings
import {DEFAULT_FILTER_PAGINATION} from '../../../shared/models/settings';
import {ENTITY_TABLE_CONFIG, SECOND_LINE_HEADER_ENTITIES} from '../../models/settings';

// interfaces
import {ISearchCriteria, SearchSortDirection, TableConfig} from '../../../shared/models/general-interface';
import {IEntity} from '../../models/interfaces';

// services
import {HttpEntityService} from '../../services/http-entity.service';
import {SecondHeaderService} from '../../../shared/components/widget-second-header/services/second-header.service';
import {WindowsOnResizeService} from '../../../shared/services/windows-on-resize.service';

// est libs
import cloneDeep from 'lodash/cloneDeep';

@Component({
  selector: 'app-widget-entities-list',
  templateUrl: './widget-entities-list.component.html',
  standalone: false,
  styleUrls: ['./widget-entities-list.component.scss']
})
export class WidgetEntitiesListComponent implements OnInit {
  // Material table
  @ViewChild('entityTable', {static: false}) userTable: MatTable<any>;
  // Table data source for entities
  entityList: MatTableDataSource<IEntity[]>;
  // Columns to be displayed in the table
  displayedColumns: string[] = [];
  // Table column configuration including label, type, and sorting
  tableConfig: TableConfig;
  // Applied filters and sorting state
  filterApplied: ISearchCriteria;
  // total elem
  totalElem: number;
  // filter field value
  filterField: any[];
  // Loading spinner indicator
  isLoading: boolean = false;
  // Current screen width (used to control sidenav mode)
  screenWidth: number = window.innerWidth;

  /**
   * constructor entity list
   * @param {Router} _router
   * @param {HttpEntityService} _entitySrv
   * @param {SecondHeaderService} _SecondHeaderSrv
   * @param {WindowsOnResizeService} _windowsResizeSrv
   */
  constructor(private _router: Router,
              private _entitySrv: HttpEntityService,
              private _SecondHeaderSrv: SecondHeaderService,
              private _windowsResizeSrv: WindowsOnResizeService) {
    // init var
    this.isLoading = false;
    // set display second line header
    // this._SecondHeaderSrv.setDisplaySecondLineHeader$(SECOND_LINE_HEADER_ENTITIES);
    // init default param pagination
    this.filterApplied = cloneDeep(DEFAULT_FILTER_PAGINATION);
    this.filterApplied.sortOrder.fieldName = 'entityName'
    // init dataSource of the table
    this.entityList = new MatTableDataSource<any>();
    this.entityList.data = [];

    this.tableConfig = ENTITY_TABLE_CONFIG;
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
    this._entitySrv.getEntitiesList(this.filterApplied)
      .subscribe({
        next: (response: any) => {
          this.totalElem = response.totalElements;
          if(this.filterApplied.pageNumber === 0) {
            this.entityList.data = response.items;
          } else {
            this.entityList.data = this.entityList.data.concat(response.items);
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
  goToNewEntity(): void {
    this._router.navigate(['/entity-manage/entity']);
  }

  /**
   * Sort
   * @param $event
   */
  sortList($event: Sort) {
    this.filterApplied = cloneDeep(DEFAULT_FILTER_PAGINATION);
    this.filterApplied.sortOrder.fieldName = $event.active;
    this.filterApplied.sortOrder.direction = $event.direction.toUpperCase() as SearchSortDirection;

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
   * @param {IUser} record
   */
  executeTableAction(column: string, record: IEntity) {
    switch (column) {
      case 'entityName':
        this._router.navigate(['entity-manage/entity/' + record.id]);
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
    this.filterApplied.sortOrder.fieldName = 'entityName'
    this.filterApplied.pageNumber = 0;

    this.searchPaged();
  }

  /** Apply serach filter by filter component
   * @param $event
   */
  newFilterSearch($event: any[]): void {
    this.filterApplied = cloneDeep(DEFAULT_FILTER_PAGINATION);
    this.filterApplied.sortOrder.fieldName = 'entityName'
    this.filterApplied.pageNumber = 0;
    this.filterApplied.filters = $event;

    this.searchPaged();
  }
}
