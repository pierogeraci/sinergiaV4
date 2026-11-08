import {Injectable} from '@angular/core';
import { ActivatedRouteSnapshot, RouterStateSnapshot, UrlTree } from '@angular/router';

// const
import {ASSET_PREVIEW_PATH, LOOKUP_ADVANCED_SEARCH_PATH, LOOKUP_CREATE_NEW_PATH} from '../../../../config/config';
import {Z_CONFIRM_DIALOG_CONFIG} from '../../../sinergia-common/config/config';

// ext lib
import {isEqual} from 'lodash';
import {Observable} from 'rxjs';

// components
import {SinergiaWidgetConfirmDialogComponent} from '../../../sinergia-common/components/sinergia-confirm-dialog/sinergia-widget-confirm-dialog.component';

// services
import {SinergiaService} from '../../../../services/sinergia.service';
import {MatDialog} from "@angular/material/dialog";

@Injectable()
export class CanLeaveItemGuard  {

  /**
   *
   * @constructor
   * @param {SinergiaService} _sinergiaSrv
   * @param {MatDialog} _matDialog
   */
  constructor(private _sinergiaSrv: SinergiaService,
              private _matDialog: MatDialog) {}

  canDeactivate(component: any,
                currentRoute: ActivatedRouteSnapshot,
                currentState: RouterStateSnapshot,
                nextState?: RouterStateSnapshot): Observable<boolean | UrlTree> | Promise<boolean | UrlTree> | boolean | UrlTree | any {

    if (nextState.url.includes(LOOKUP_ADVANCED_SEARCH_PATH) ||   // se  sto accendendo in advanced search lookup
        nextState.url.includes(LOOKUP_CREATE_NEW_PATH) ||        // se  sto accendendo in create new lookup
        nextState.url.includes(ASSET_PREVIEW_PATH)) {            // se  sto accendendo in asset preview)
      return true;
    }
    else {
      if (!!component._zStoreSrv.store?.clientState?.queue[currentRoute.params.id] &&
        this.verifyItemUUID(component._zStoreSrv.store?.clientState?.queue[currentRoute.params.id].activePath) &&
            !isEqual(component._zStoreSrv.store?.clientState?.queue[currentRoute.params.id].itemState?.itemStore?.original?.data,
                      component._zStoreSrv.store?.clientState?.queue[currentRoute.params.id].itemState?.itemStore?.current?.data)) {
        return this.confirmLeaveItem(currentRoute, component);
      }
      else { // per tutte le altre navigazioni pulisco item state original e current in stateBuffer
        // reset itemState original e current nel stateBuffer
        component._zStoreSrv.resetStoreItemQueue(currentRoute.params.id);

        return true;
      }
    }
  }

  /**
   * Confirm leave item (async)
   * @param {ActivatedRouteSnapshot} currentRoute
   * @param {any} component
   * @return {Promise<boolean>}
   */
  async confirmLeaveItem(currentRoute: ActivatedRouteSnapshot, component: any): Promise<boolean> {
    return await this.openConfirmDialog(currentRoute, component);
  }

  /**
   * Open confirm dialog for leave item (async)
   * @param currentRoute
   * @param {any} component
   * @return {Promise<boolean>}
   */
  async openConfirmDialog(currentRoute, component: any): Promise<boolean> {
    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data = {
      title: 'sinergia-client.widget-item.title-confirm',
      message: 'sinergia-client.widget-item.message-confirm',
      labelButtonConfim: null,
      styleButtonConfim: 'zs-bg-darkblue'
    };

    const confirmDialogRef = this._matDialog.open(SinergiaWidgetConfirmDialogComponent, config);

    return confirmDialogRef.afterClosed()
      .toPromise()
      .then(result => {
        if (!!result) {
          // reset itemState original e current nel stateBuffer
          component._zStoreSrv.resetStoreItemQueue(currentRoute.params.id);
          return Promise.resolve(true);
        } else {
          // set current from queue
          component._zStoreSrv.getQueueState(currentRoute.params.id);
          // store id navigation for the next state
          component._zStoreSrv.bufferNavigationUUID(currentRoute.params.id);
          // event for item state with old value
          component._zStoreSrv.reissueItemStateCurrentValue();
          return Promise.resolve(false);
        }
      });
  }

  /**
   * Verify current path is item/uuid
   * @param {string} path
   * @return boolean
   */
  verifyItemUUID(path: string): boolean {
    if (!path) {
      return false;
    }
    const split = path.split('/');
    return split[0] === 'item' && this._sinergiaSrv.hasPathUUID(path);
  }
}
