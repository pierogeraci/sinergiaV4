import {Component, Inject, OnInit} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

// models
import {ISubscriptionCollection} from '../../../../../../models';

// services
import {ZoonWidgetItemHttpService} from '../../services/zoon-widget-item-http.service';
import {ZoonLocaleService} from '../../../../../../services/zoon-locale.service';

// const
import {FAIL_ERROR_UNAUTHORIZED_GET_ITEM} from '../../../../../zoon-common/config/config';

@Component({
  selector: 'zoon-item-workflow-chart',
  templateUrl: './zoon-item-workflow-chart.component.html',
  styleUrls: ['./zoon-item-workflow-chart.component.scss']
})
export class ZoonItemWorkflowChartComponent implements OnInit {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // spinner flag
  isLoading: boolean;
  // current language
  language: string;
  // url img workflow
  urlWorkflow: string;
  // error message
  errorMessage: string;

  /**
   * Zoon item - dialog status chart
   * @param {MatDialogRef} matDialogRef
   * @param data
   * @param {ZoonWidgetItemHttpService} zwItemHttpSrv
   * @param {ZoonLocaleService} zLocaleSrv
   * @constructor
   */
  constructor(private matDialogRef: MatDialogRef<ZoonItemWorkflowChartComponent>,
              @Inject(MAT_DIALOG_DATA) public data: any,
              private zwItemHttpSrv: ZoonWidgetItemHttpService,
              private zLocaleSrv: ZoonLocaleService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.urlWorkflow = '';
    this.errorMessage = '';

    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();
    // get workflow chart
    this.getWorkflowChart();
  }

  ngOnInit(): void {
  }

  /**
   * Method for close dialog forgot password
   */
  doCloseDialog(): void {
    this.matDialogRef.close(true);
  }

  /**
   * Get Workflow chart
   */
  private getWorkflowChart(): void {
    // set condition for view spinner
    this.isLoading = true;
    //   // do rest for results
    this.subscriptionCollection.getItemWorkflow =
      this.zwItemHttpSrv.getItemWorkflow(this.data)
        .subscribe((response: string) => {

          if (!!response) {
            this.urlWorkflow = 'data:image/gif;base64,' + response;
          }
          else {
            this.errorMessage = FAIL_ERROR_UNAUTHORIZED_GET_ITEM[this.language];
          }
          // set condition stop view spinner
          this.isLoading = false;
        }, (err) => {
          // set condition stop view spinner
          this.isLoading = false;
          this.errorMessage = err.error.messageMultilingual[this.language];
        });
  }
}
