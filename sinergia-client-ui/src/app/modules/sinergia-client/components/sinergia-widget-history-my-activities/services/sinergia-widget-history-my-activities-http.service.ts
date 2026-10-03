import {Injectable} from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// ext lib
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// service
import {SinergiaWidgetHistoryMyActivitiesPathService} from './sinergia-widget-history-my-activities-path.service';
import {SinergiaLocaleService} from '../../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../../../sinergia-common/services/sinergia-utilities.service';

// models
import {IEntitysFilters, IResultResponse} from '../../../../../models';

@Injectable()
export class SinergiaWidgetHistoryMyActivitiesHttpService {

  /**
   * Rest services of Widget-History-my-activities
   * @constructor
   * @param {HttpClient} http
   * @param {SinergiaWidgetHistoryMyActivitiesPathService} zwHistoryMyActPathServ
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   */
  constructor(private http: HttpClient,
              private zwHistoryMyActPathServ: SinergiaWidgetHistoryMyActivitiesPathService,
              private zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService) {
  }

  /**
   * Method call WsRest for get History List
   * @param {IEntitysFilters} httpheaderParam
   * @return {Observable<any>} Observable del rest di getHistoriesPaged
   */
  getHistoriesPaged(httpheaderParam: IEntitysFilters): Observable<any> {
    // add params to the header
    let headers = new HttpHeaders();
    for (const [key, value] of Object.entries(httpheaderParam)) {
      if (value == null) {   // also catches undefined (optional IEntitysFilters fields)
        continue;
      }
      headers = headers.append(key, value);
    }

    const url = this.zwHistoryMyActPathServ.getHistoriesPaged();
    return this.http.get<any>(url, {headers})
/*    return this.http.get<any>(url)*/
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }
}
