import {Component, ElementRef, OnDestroy, OnInit, ViewChild, ViewEncapsulation} from '@angular/core';
import {Router} from '@angular/router';

// services
import {SinergiaChartsRedrawService, SinergiaClientService} from '../../services/';
import {SinergiaWidgetTodoListHttpService} from './services/sinergia-widget-todo-list-http.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';
import {SinergiaCommonService} from '../../../sinergia-common/services/sinergia-common.service';
import {SinergiaService} from '../../../../services/sinergia.service';

// const
import {TODO_CHART_OPTIONS} from '../../config/config';
import {DEFAULT_ENTITYS_FILTERS} from '../../../../config/config';

// models
import {
  IChartRecord,
  IEntity,
  IEntityData,
  IEntitysFilters,
  ISubscriptionCollection
} from '../../../../models';

// ext lib
import {cloneDeep} from 'lodash';
import {filter} from 'rxjs/operators';
import {timer} from 'rxjs';
declare var google: any;

@Component({
  selector: 'sinergia-widget-todo-list',
  templateUrl: './sinergia-widget-todo-list.component.html',
  styleUrls: ['./sinergia-widget-todo-list.component.scss'],
  encapsulation: ViewEncapsulation.None  // Disabilita l'incapsulamento
})
export class SinergiaWidgetTodoListComponent implements OnInit, OnDestroy {
  // child variable
  @ViewChild('barChart', {static: false}) barChart: ElementRef;

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // loadedFlag: boolean
  loadedFlag: boolean;
  // dotoList
  todoList: IChartRecord[];
  // variable that manages the display of the graph
  hideChart: boolean;
  // variable to assign the color of the corresponding entity to the graph
  colorSeries: any;
  // Total of items found
  totalItems: number;

  // current language
  language: string;

  // charts data
  chartData: any;
  data: any;
  options: any;
  chart: any;
  redraw: any;

  entityName: string;
  config: IEntityData;

  // spinner flag
  isLoading: boolean;
  // global spinner flag
  hideSpinner: boolean;

  entities: IEntity[];
  // filter for chart
  filter: string;
  // true when the last chart request failed: distinguishes "no items" from "load failed"
  loadError: boolean;

  /**
   * Widget To-do List
   * @constructor
   * @param {Router} router
   * @param {SinergiaLocaleService} zLocaleSrv - Servizio di Locale di sinergia
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaChartsRedrawService} chartsRedrawService
   * @param {SinergiaWidgetTodoListHttpService} zwTodoListHttpServ
   * @param {SinergiaClientService} zClientSrv
   * @param {SinergiaCommonService} _zCommonSrv
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner
   * @param {SinergiaService} _sinergiaSrv
   */
  constructor(private router: Router,
              private zLocaleSrv: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private chartsRedrawService: SinergiaChartsRedrawService,
              private zwTodoListHttpServ: SinergiaWidgetTodoListHttpService,
              private zClientSrv: SinergiaClientService,
              private _zCommonSrv: SinergiaCommonService,
              private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService,
              private _sinergiaSrv: SinergiaService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.totalItems = 0;
    this.entityName = 'myToDoList';
    // set current language
    this.language = this.zLocaleSrv.getCurrentLanguage();
    this.loadedFlag = false;

    this.isLoading = false;
    this.hideSpinner = true;
    this.loadError = false;
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.subscriptionCollection.refreshTodoList =
      timer(15000, 15000)
        .subscribe(() => {
          if (!this.isLoading && Array.isArray(this.entities) && this.entities.length > 0) {
            this.loadChart();
          }
        });

    this.subscriptionCollection.getWidgetsConfig =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'widgets', this.entityName])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe((response: IEntityData) => {
          this.config = response;
        });

    this.subscriptionCollection.getEntitiesConfig =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'initConfig', 'entities'])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (response: IEntity[]) => {
            this.entities = response;
            this.loadChart();
          });

    this.subscriptionCollection.getEntitysState =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'entitysState'])
        .pipe(
          filter(response => !!response && !!this.loadedFlag)
        )
        .subscribe( (response: IEntitysFilters) => {
            this.loadChart();
          });

    this.subscriptionCollection.fullPageSpinner =
      this._zCheckViewSpinner.getViewSpinnerFullPage$()
        .subscribe(responce => {
          this.hideSpinner = !responce;
        });
  }

  ngOnDestroy(): void {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Get chart data
   */
  loadChart(): void {
    this.chartData = [['ENTITA'], ['']];
    this.todoList = [];
    this.colorSeries = {};
    this.hideChart = false;
    this.loadError = false;

    this.filter = this.entities.map(elem => elem.key).toString();

    // set condition for view spinner
    this.isLoading = true;
    google.charts.load('current', {packages: ['corechart']});

    this.zwTodoListHttpServ.getEntityTodoList()
      .subscribe(
        (response: IChartRecord[]) => {
          this.totalItems = 0;
          // set condition for stop spinner
          this.isLoading = false;

          this.todoList =
            response
              .map( (elem, index) => {
                this.totalItems = this.totalItems + elem.value;
                // @ts-ignore
                elem.path = this._zCommonSrv.generateEntitysPath(elem.entityJcrName);

                this.chartData[0].push(elem.entityLabelMultilingual[this.language]);
                this.chartData[1].push(elem.value);
                this.colorSeries[index] = {color:  elem.color};
                return elem;
              });

          if (this.todoList.length !== 0) {
            google.charts.setOnLoadCallback(this.drawChart);
          } else {
            this.hideChart = true;
          }
        },
        (err) => {
          // request failed: show the error message, not the "no items" one
          this.loadError = true;
          this.hideChart = true;
          this.totalItems = 0;
          // set condition for stop spinner
          this.isLoading = false;
        },
        () => {
          this.loadedFlag = true;
        });
  }

  /**
   *  Method for draw chart
   */
  drawChart = () => {

    this.data = google.visualization.arrayToDataTable(this.chartData);

    this.options = TODO_CHART_OPTIONS;
    this.options.series = this.colorSeries;
    this.chart = new google.visualization.BarChart(this.barChart.nativeElement);

    const selectHandler = () => {
      const selectedItem = this.chart.getSelection()[0];
      if (selectedItem) {
        const filtersParameters = cloneDeep(DEFAULT_ENTITYS_FILTERS);

        filtersParameters.search = this.todoList[selectedItem.column - 1].filters;

        const selectedEntityName = this.todoList[selectedItem.column - 1].entityJcrName;

         // set entity name
        this._zStoreSrv.setCurrentStateProperty('entityName', selectedEntityName);
         // set filter in store
        this._zStoreSrv.setEntitysState(this.todoList[selectedItem.column - 1].entityJcrName, filtersParameters);

        this.zClientSrv.addExternalEntity({
          key: selectedEntityName,
          labelMultilingual: this.entities.filter(elem => elem.key === selectedEntityName).map(entity => entity.labelMultilingual)[0],
          type: this.entities.filter(elem => elem.key === selectedEntityName).map(entity => entity.type)[0]
        });

        // navigate to entity
        this._sinergiaSrv.executeNavigate(this.todoList[selectedItem.column - 1].path);

      }
    };
    google.visualization.events.addListener(this.chart, 'select', selectHandler);

    this.chart.draw(this.data, this.options);

    this.redraw = () => {
      this.chart.draw(this.data, this.options);
    };

    this.chartsRedrawService.subscribe(this.redraw);
  }
}
