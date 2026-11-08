import {Component, OnInit, ViewChild} from '@angular/core';
import {MatTable, MatTableDataSource} from '@angular/material/table';
import {Sort} from '@angular/material/sort';
import {Router} from '@angular/router';

// models
import {ISearchCriteria, SearchSortDirection, TableConfig} from '../../../shared/models/general-interface';
import {IRule} from '../../models/interface';

// setting
import {DEFAULT_FILTER_PAGINATION} from '../../../shared/models/settings';
import {RULE_TABLE_CONFIG, SECOND_LINE_HEADER_RULES_MANAGEMENT} from '../../models/settings';

// services
import {HttpRuleService} from '../../services/http-rule.service';
import {WindowsOnResizeService} from '../../../shared/services/windows-on-resize.service';

// ext libs
import cloneDeep from 'lodash/cloneDeep';
import {SecondHeaderService} from '../../../shared/components/widget-second-header/services/second-header.service';

@Component({
  selector: 'app-widget-rules-list',
  standalone: false,
  templateUrl: './widget-rules-list.component.html',
  styleUrl: './widget-rules-list.component.scss'
})
export class WidgetRulesComponent implements OnInit {
  /** Reference to the Angular Material table instance */
  @ViewChild('rulesTable', {static: false}) rulesTable?: MatTable<any>;
  // check if is loading
  isLoading: boolean;
  // filter applied
  filterApplied: ISearchCriteria;
  // total elem
  totalElem: number;
  // cols to display
  displayedColumns: string[];
  // rule list
  rulesList: MatTableDataSource<IRule>;
  // filter field value
  filterField: any[];
  screenWidth: number;
  /** Table configuration loaded from centralized settings */
  tableConfig: TableConfig;

  /**
   * Component constructor rules list
   * @param _router Angular Router service for navigation
   * @param _ruleSrv Service responsible for interacting with the rules API
   * @param _SecondHeaderSrv
   * @param _windowsResizeSrv
   */
  constructor(
    private _router: Router,
    private _ruleSrv: HttpRuleService,
    private _SecondHeaderSrv: SecondHeaderService,
    private _windowsResizeSrv: WindowsOnResizeService) {
    // init var
    this.isLoading = false;
    // set display second line header
    //this._SecondHeaderSrv.setDisplaySecondLineHeader$(SECOND_LINE_HEADER_RULES_MANAGEMENT);

    this.filterApplied = cloneDeep(DEFAULT_FILTER_PAGINATION);
    this.filterApplied.sortOrder.fieldName = 'name';

    this.rulesList = new MatTableDataSource<IRule>([]);
    this.rulesList.data = [];

    // table config
    this.tableConfig = RULE_TABLE_CONFIG;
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
   * Fetches rules data based on current search and pagination settings
   */
  searchPaged(): void {
    this.isLoading = true;

    this._ruleSrv.searchRules(this.filterApplied).subscribe({
      next: (response) => {
        this.totalElem = response.totalElements;
        const rules = response.items || [];

        if (this.filterApplied.pageNumber === 0) {
          this.rulesList.data = rules;
        } else {
          this.rulesList.data = this.rulesList.data.concat(rules);

          if (this.rulesTable) {
            this.rulesTable.renderRows();
          }
        }

        this.isLoading = false;
      },
      error: () => {
        this.isLoading = false;
      }
    });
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
   * Handles sorting changes triggered by table headers
   * @param $event Sorting event containing active field and direction
   */
  sortList($event: Sort): void {
    this.filterApplied = cloneDeep(DEFAULT_FILTER_PAGINATION);
    this.filterApplied.sortOrder.fieldName = $event.active;
    this.filterApplied.sortOrder.direction = $event.direction.toUpperCase() as SearchSortDirection;
    this.searchPaged();
  }

  /**
   * Resets filters and reloads the rule list
   */
  refreshList(): void {
    this.filterApplied = cloneDeep(DEFAULT_FILTER_PAGINATION);
    this.filterApplied.sortOrder.fieldName = 'name';
    this.filterApplied.pageNumber = 0;
    this.searchPaged();
  }

  /**
   * Returns the sorting direction in lowercase, required by Angular Material
   */
  defineSortDirection(): 'asc' | 'desc' {
    return this.filterApplied.sortOrder.direction.toLowerCase() as 'asc' | 'desc';
  }

  /**
   * Navigates to the new rule creation page
   */
  gotoNewRule(): void {
    this._router.navigate(['/client/rule']);
  }

  /**
   * Handles click actions on table columns, such as navigating to edit a rule
   * @param column Clicked column name
   * @param record Rule record associated with the clicked cell
   */
  executeTableAction(column: string, record: IRule): void {
    if (column === 'name') {
      this._router.navigate(['/client/rule', record.id]);
    }
  }

  /**
   * Applies a new set of filters and reloads the rule list
   * @param filters List of applied filters
   */
  newFilterSearch(filters: any[]): void {
    this.filterApplied = cloneDeep(DEFAULT_FILTER_PAGINATION);
    this.filterApplied.sortOrder.fieldName = 'name';
    this.filterApplied.pageNumber = 0;
    this.filterApplied.filters = filters;
    this.searchPaged();
  }
}
