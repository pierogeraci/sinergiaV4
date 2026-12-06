import {Component, OnInit} from '@angular/core';
import {MatDialogRef} from '@angular/material/dialog';

// models
import {IUser} from '../../../../models';

// service
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';

@Component({
  selector: 'sinergia-widget-change-profile',
  templateUrl: './sinergia-widget-change-profile.component.html',
  styleUrls: ['./sinergia-widget-change-profile.component.scss']
})
export class SinergiaWidgetChangeProfileComponent implements OnInit {

  // current user
  user: IUser;

/**
 * Filter component - visualizza i filtri, al click cerca effettua update in store dei filtri
 * @constructor
 * @param {MatDialogRef} matDialogRef
 * @param {SinergiaStoreService} _zStoreSrv
 */
  constructor(private matDialogRef: MatDialogRef<SinergiaWidgetChangeProfileComponent>,
              private _zStoreSrv: SinergiaStoreService) {
  // @ts-ignore
    this.user = (this._zStoreSrv.getAuth('user'));
  }

  ngOnInit(): void {
  }
}
