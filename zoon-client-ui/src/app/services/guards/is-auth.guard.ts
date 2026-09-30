import { Injectable } from '@angular/core';
import {
  UrlTree
} from '@angular/router';
import { Observable } from 'rxjs';


// services
import { ZoonStoreService } from '../zoon-store.service';

@Injectable()
export class IsAuthGuard {

  constructor(
      private _zStoreSrv: ZoonStoreService
  ) {}

  canActivate( ): Observable<boolean | UrlTree> | Promise<boolean | UrlTree> | boolean | UrlTree {

    const token = this._zStoreSrv.getAuth('access_token');
    if (!token) {
      return false;
    }
    return true;
  }
}
