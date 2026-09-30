import { Injectable } from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';

// ext lib
import {Observable, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';

// services
import {ZoonWidgetTodoListPathService} from './zoon-widget-todo-list-path.service';

@Injectable()
export class ZoonWidgetTodoListHttpService {

  /**
   *  Rest services of Widget-To-do-List
   * @constructor
   * @param {HttpClient} http
   * @param {ZoonWidgetTodoListPathService} zwTodoListPathSrv
   */
  constructor(private http: HttpClient,
              private zwTodoListPathSrv: ZoonWidgetTodoListPathService) { }

  /**
   * Metodo che effettua la chiamata rest per leggere item require my action aggregati per entità
   * @return {Observable<any>} Observable del rest di getEntityTodoList
   */
  getEntityTodoList(): Observable<any> {
    const url = this.zwTodoListPathSrv.getItemsReqMyAction();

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
