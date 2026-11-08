import {Injectable} from '@angular/core';
import {HttpClient} from '@angular/common/http';

// ext lib
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

import {SinergiaWidgetOthersPeopleActivitiesPathService} from './sinergia-widget-others-people-activities-path.service';

@Injectable()
export class SinergiaWidgetOthersPeopleActivitiesHttpService {

  /**
   * Rest services of Other people activities
   * @constructor
   * @param {HttpClient} http
   * @param {SinergiaWidgetOthersPeopleActivitiesPathService} zwOthPeopleActivitiesPathSrv
   */
  constructor(private http: HttpClient,
              private zwOthPeopleActivitiesPathSrv: SinergiaWidgetOthersPeopleActivitiesPathService) { }

  /**
   * Metodo che effettua la chiamata rest per leggere item require my action aggregati per entità
   * @return {Observable<any>} Observable del rest di getOtherPeopleActivities
   */
  getOtherPeopleActivities(): Observable<any> {
    const url = this.zwOthPeopleActivitiesPathSrv.getOtherPeopleActivities();
    return this.http.get<any>(url)
      .pipe(
        map((response: any) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err);
        })
      );
  }
}
