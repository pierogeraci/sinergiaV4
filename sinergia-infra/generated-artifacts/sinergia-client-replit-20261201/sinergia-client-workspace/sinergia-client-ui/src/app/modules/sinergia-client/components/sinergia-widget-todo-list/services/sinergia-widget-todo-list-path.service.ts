import {Injectable} from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {SinergiaService} from '../../../../../services/sinergia.service';

@Injectable()
export class SinergiaWidgetTodoListPathService {

  private toDoPath = '/clients/users/profiles/entities/todolist';

  /**
   * Provides paths for rest services for SinergiaWidgetTodoList
   * @constructor
   */
  constructor(private _sinergiaSvr: SinergiaService) { }

  /**
   * The paths
   */
  private _ITEMS_REQ_MYACTION = (CONFIG.MOCK.todoList ? CONFIG.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.toDoPath + (CONFIG.MOCK.todoList ? '.json' : '/');

  /**
   * Provide path to items require my action
   * @return {string} return path
   */
  getItemsReqMyAction(): string {
    return this._ITEMS_REQ_MYACTION;
  }
}
