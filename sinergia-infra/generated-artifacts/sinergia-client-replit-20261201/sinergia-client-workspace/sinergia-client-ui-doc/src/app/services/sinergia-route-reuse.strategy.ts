import {Injectable} from '@angular/core';
import {ActivatedRouteSnapshot, BaseRouteReuseStrategy} from '@angular/router';

import {LOOKUP_CREATE_NEW_PATH_ID} from '../config/config';

/**
 * Una creazione da lookup può aprirne un'altra dalla propria form (più livelli). Ogni livello
 * deve avere un componente proprio: riusare quello del livello precedente lascerebbe a video
 * il record di partenza e, al ritorno, non ricaricherebbe lo stato salvato per quel livello.
 * Tutte le altre rotte mantengono il comportamento standard di Angular.
 */
@Injectable()
export class SinergiaRouteReuseStrategy extends BaseRouteReuseStrategy {
  override shouldReuseRoute(future: ActivatedRouteSnapshot, curr: ActivatedRouteSnapshot): boolean {
    if (future.routeConfig === curr.routeConfig
      && future.routeConfig?.path === LOOKUP_CREATE_NEW_PATH_ID
      && future.params['id'] !== curr.params['id']) {
      return false;
    }
    return super.shouldReuseRoute(future, curr);
  }
}
