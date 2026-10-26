import {Component, Inject, OnDestroy, OnInit} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

// models
import {ISubscriptionCollection} from '../../../../../../models';

// services
import {SinergiaWidgetItemHttpService} from '../../services/sinergia-widget-item-http.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';

// const
import {FAIL_ERROR_UNAUTHORIZED_GET_ITEM} from '../../../../../sinergia-common/config/config';

@Component({
  selector: 'sinergia-item-workflow-chart',
  templateUrl: './sinergia-item-workflow-chart.component.html',
  styleUrls: ['./sinergia-item-workflow-chart.component.scss']
})
export class SinergiaItemWorkflowChartComponent implements OnInit, OnDestroy {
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
   * Sinergia item - dialog status chart
   * @param {MatDialogRef} matDialogRef
   * @param data
   * @param {SinergiaWidgetItemHttpService} zwItemHttpSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @constructor
   */
  constructor(private matDialogRef: MatDialogRef<SinergiaItemWorkflowChartComponent>,
              @Inject(MAT_DIALOG_DATA) public data: {itemId: string; collectionName: string},
              private zwItemHttpSrv: SinergiaWidgetItemHttpService,
              private zLocaleSrv: SinergiaLocaleService) {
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

  ngOnDestroy(): void {
    this.subscriptionCollection.getItemWorkflow?.unsubscribe();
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
      this.zwItemHttpSrv.getItemWorkflow(this.data.itemId, this.data.collectionName)
        .subscribe((response: string) => {

          if (!!response) {
            this.urlWorkflow = this.workflowImageUrl(response);
            if (!this.urlWorkflow) {
              this.errorMessage = FAIL_ERROR_UNAUTHORIZED_GET_ITEM[this.language];
            }
          }
          else {
            this.errorMessage = FAIL_ERROR_UNAUTHORIZED_GET_ITEM[this.language];
          }
          // set condition stop view spinner
          this.isLoading = false;
        }, (err) => {
          // set condition stop view spinner
          this.isLoading = false;
          this.errorMessage = err?.error?.messageMultilingual?.[this.language]
            || 'sinergia-item-workflow-chart.load-error';
        });
  }

  /** KIE restituisce SVG; il trasporto legacy byte[] può aggiungere un secondo base64. */
  private workflowImageUrl(response: string): string {
    let encoded = response.trim();
    for (let depth = 0; depth < 2; depth++) {
      try {
        const decoded = atob(encoded);
        if (/<svg[\s>]/i.test(decoded)) return `data:image/svg+xml;base64,${encoded}`;
        if (decoded.startsWith('\x89PNG')) return `data:image/png;base64,${encoded}`;
        if (decoded.startsWith('GIF8')) return `data:image/gif;base64,${encoded}`;
        encoded = decoded.trim();
      } catch {
        return '';
      }
    }
    return '';
  }
}
