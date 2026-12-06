import {Component, ElementRef, OnDestroy, OnInit, ViewChild} from '@angular/core';
import {Router} from '@angular/router';

// services
import {SinergiaChartsRedrawService} from '../../services/';
import {SinergiaWidgetOthersPeopleActivitiesHttpService} from './services/sinergia-widget-others-people-activities-http.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';

// models
import {
  IChartRecord,
  IEntity,
  IEntityData,
  ISubscriptionCollection
} from '../../../../models';

// ext lib
import {filter} from 'rxjs/operators';
declare var google: any;

@Component({
  selector: 'sinergia-widget-others-people-activities',
  templateUrl: './sinergia-widget-others-people-activities.component.html',
  styleUrls: ['./sinergia-widget-others-people-activities.component.scss']
})
export class SinergiaWidgetOthersPeopleActivitiesComponent implements OnInit, OnDestroy {
  // child variable
  @ViewChild('pieChart', {static: false}) pieChart: ElementRef;

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  activities: IChartRecord[];

  // charts data
  chartData: any;
  data: any;
  options: any;
  chart: any;
  redraw: any;

  // variable to assign the color of the corresponding entity to the graph
  slices: any;
  // variable that manages the display of the graph
  hideChart: boolean;
  // current language
  language: string;
  entityName: string;
  config: IEntityData;
  // spinner flag
  isLoading: boolean;
  // global spinner flag
  hideSpinner: boolean;
  // true when the last chart request failed: distinguishes "no items" from "load failed"
  loadError: boolean;

  // entity config
  entities: IEntity[];
  /**
   * Widget Other People activities
   * @constructor
   * @param {Router} router
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaChartsRedrawService} chartsRedrawService
   * @param {SinergiaWidgetOthersPeopleActivitiesHttpService} zwOthPeopleActivitiesHttpSrv
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner
   */
  constructor(private router: Router,
              private zLocaleSrv: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private chartsRedrawService: SinergiaChartsRedrawService,
              private zwOthPeopleActivitiesHttpSrv: SinergiaWidgetOthersPeopleActivitiesHttpService,
              private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService) {

    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.entityName = 'otherActivities';

    this.isLoading = false;
    this.hideSpinner = true;
    this.loadError = false;
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.subscriptionCollection.getwidgetsConfig =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'widgets', this.entityName])
        .pipe(
          filter(value => value !== null),
        )
        .subscribe( (response: IEntityData) => {
          this.config = response;
          // set current language
          this.language = this.zLocaleSrv.getCurrentLanguage();
        });

    this.subscriptionCollection.getConfig =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'initConfig', 'entities'])
        .pipe(
            filter(value => value !== null)
          )
        .subscribe( (response: IEntity[]) => {
          this.entities = response;

          this.chartData = [['ENTITA', 'QTA']];
          this.activities = [];
          this.slices = {};
          this.hideChart = false;

          // load data chart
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
    // set condition for view spinner
    this.isLoading = true;
    this.loadError = false;
    google.charts.load('current', {packages: ['corechart']});

    this.subscriptionCollection.getOtherPeopleActivities =
      this.zwOthPeopleActivitiesHttpSrv.getOtherPeopleActivities()
        .subscribe((response: IChartRecord[]) => {
          this.hideChart = false;
          // set condition for stop spinner
          this.isLoading = false;
          this.language = this.zLocaleSrv.getCurrentLanguage();

          this.activities = response.map(
            (elem, index) => {
              this.chartData.push([elem.entityLabelMultilingual[this.language], elem.value]);
              this.slices[index] = {color:  elem.color};
              return elem;
            });

          if (this.activities.length !== 0) {
            google.charts.setOnLoadCallback(this.drawChart);
          } else {
            this.hideChart = true;
          }
        }, (err) => {
            // request failed: show the error message, not the "no items" one
            this.loadError = true;
            this.hideChart = true;
            // set condition for stop spinner
            this.isLoading = false;
          });
  }

  /**
   * Method for draw chart
   */
  drawChart = () => {
    this.data = google.visualization.arrayToDataTable(this.chartData);
    this.options = {
      title: '',
      theme: 'material',
      legend: {position: 'right', alignment: 'center'},
      backgroundColor: 'transparent',
      slices: this.slices,
      height: '150',
      width: '100%',
      chartArea: {left: 5, top: 7, bottom: 7, width: '100%', height: '100%'}
    };

    this.chart = new google.visualization.PieChart(this.pieChart.nativeElement);

    this.chart.draw(this.data, this.options);

    this.redraw = () => {
      this.chart.draw(this.data, this.options);
    };

    this.chartsRedrawService.subscribe(this.redraw);
  }
}
