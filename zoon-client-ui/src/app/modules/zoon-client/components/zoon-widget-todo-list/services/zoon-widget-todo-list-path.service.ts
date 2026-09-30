import {Injectable} from '@angular/core';

// const
import * as CONFIG from '../../../../../config/config';

// services
import {ZoonService} from '../../../../../services/zoon.service';

@Injectable()
export class ZoonWidgetTodoListPathService {

  private toDoPath = '/clients/users/profiles/entities/todolist';

  /**
   * Provides paths for rest services for ZoonWidgetTodoList
   * @constructor
   */
  constructor(private _zoonSvr: ZoonService) { }

  /**
   * The paths
   */
  private _ITEMS_REQ_MYACTION = (CONFIG.MOCK.todoList ? CONFIG.ZOON_MOCK_PATH : this._zoonSvr.getBuildCongif().zoonBasePath) + this.toDoPath + (CONFIG.MOCK.todoList ? '.json' : '/');

  /**
   * Provide path to items require my action
   * @return {string} return path
   */
  getItemsReqMyAction(): string {
    return this._ITEMS_REQ_MYACTION;
  }
}
