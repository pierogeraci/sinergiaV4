import {Component, OnDestroy, OnInit} from '@angular/core';
import {MatDialog} from '@angular/material/dialog';

// services
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';

// models
import {IEntityData, ISubscriptionCollection, IUser} from '../../../../models';

// ext lib
import {filter} from 'rxjs/operators';

// const
import {Z_CHANGE_PROFILE_DIALOG_CONFIG} from '../../config/config';

// components
import {SinergiaWidgetChangeProfileComponent} from '../../../sinergia-common/components/sinergia-widget-change-profile/sinergia-widget-change-profile.component';

@Component({
  selector: 'sinergia-widget-my-profile',
  templateUrl: './sinergia-widget-my-profile.component.html',
  styleUrls: ['./sinergia-widget-my-profile.component.scss']
})
export class SinergiaWidgetMyProfileComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // User
  user: IUser;
  // current language
  language: string;
  // config of the entity
  entityName: string;
  // entity config
  config: IEntityData;
  // rest spinner flag
  isLoading: boolean;
  // global spinner flag
  hideSpinner: boolean;

  /**
   * Widget My profile
   * @constructor
   * @param {SinergiaStoreService} sinergiaStoreSrv - Manage sinergia store
   * @param {SinergiaLocaleService} zLocaleSrv - Manage sinergia store
   * @param {MatDialog} matDialog
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner
   */
  constructor(private sinergiaStoreSrv: SinergiaStoreService,
              private zLocaleSrv: SinergiaLocaleService,
              private matDialog: MatDialog,
              private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService){
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.entityName = 'myProfile';
    this.isLoading = false;
    this.hideSpinner = true;
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // set condition for view spinner
    this.isLoading = true;
    this.subscriptionCollection.getUser =
      this.sinergiaStoreSrv.getPropertySubject$(['auth', 'user'])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (response: any) => {
            this.receiveUser(response);
            // get current language
            this.language = this.zLocaleSrv.getCurrentLanguage();
            // set condition for stop spinner
            this.isLoading = false;
          },
          (err) => {
            // set condition for stop spinner
            this.isLoading = false;
          });

    this.subscriptionCollection.getwidgetsConfig =
      this.sinergiaStoreSrv.getPropertySubject$(['clientConfig', 'widgets', this.entityName])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( response => {
          this.config = response;
        });

    this.subscriptionCollection.fullPageSpinner =
      this._zCheckViewSpinner.getViewSpinnerFullPage$()
        .subscribe(responce => {
          this.hideSpinner = !responce;
        });
  }

  ngOnDestroy(): void {
    // does unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Receive Profiles from Store
   * @param {IUser} user
   */
  receiveUser(user: IUser): void {
    // set user data
    if (!user) {
      this.user = {} as any;
    } else {
      this.user = user;
    }
  }

  /**
   * Receive Profiles from Store
   */
  doViewChangeProfile(): void {
    const config = Z_CHANGE_PROFILE_DIALOG_CONFIG;
    const changeProfileDialogRef = this.matDialog.open(SinergiaWidgetChangeProfileComponent, config);
  }
}
