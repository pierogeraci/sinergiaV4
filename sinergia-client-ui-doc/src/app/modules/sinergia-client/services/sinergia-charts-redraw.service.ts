import {Injectable} from '@angular/core';

// services
import {SinergiaWindowOnresizeService} from '../../sinergia-common/services/sinergia-window-onresize.service';

@Injectable()
export class SinergiaChartsRedrawService {
  // charts
  charts: any[];

  /**
   *
   * @constructor
   * @param {SinergiaWindowOnresizeService} _zWindowOnResizeSrv
   */
  constructor(private _zWindowOnResizeSrv: SinergiaWindowOnresizeService) {
    this.charts = [];

    this._zWindowOnResizeSrv.getWindowOnResize$()
      .subscribe(responce => {
        for (let redraw of this.charts) {
              redraw();
            }
      });
  }

  /**
   *
   * @param chart
   */
  subscribe(chart: any): void {
    this.charts.push(chart);
  }

  /**
   *
   */
  // TODO: Virginia - effettui subscribe ma non unsubscribe !!!
  // unsubscribe(rdrw: any): void {
  //   for (let [index, redraw] of this.charts.entries()) {
  //     if (redraw === rdrw) {
  //       this.charts.splice(index, 1);
  //     }
  //   }
  // }
}
