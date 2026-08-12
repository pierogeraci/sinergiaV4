import {Component, OnInit} from '@angular/core';
import {MatDialogRef} from '@angular/material/dialog';

// models
import {IUser} from '../../../../models';

// service
import {ZoonStoreService} from '../../../../services/zoon-store.service';

@Component({
  selector: 'zoon-widget-change-profile',
  templateUrl: './zoon-widget-change-profile.component.html',
  styleUrls: ['./zoon-widget-change-profile.component.scss']
})
export class ZoonWidgetChangeProfileComponent implements OnInit {

  // current user
  user: IUser;

/**
 * Filter component - visualizza i filtri, al click cerca effettua update in store dei filtri
 * @constructor
 * @param {MatDialogRef} matDialogRef
 * @param {ZoonStoreService} _zStoreSrv
 */
  constructor(private matDialogRef: MatDialogRef<ZoonWidgetChangeProfileComponent>,
              private _zStoreSrv: ZoonStoreService) {
  // @ts-ignore
    this.user = (this._zStoreSrv.getAuth('user'));
  }

  ngOnInit(): void {
  }
}
