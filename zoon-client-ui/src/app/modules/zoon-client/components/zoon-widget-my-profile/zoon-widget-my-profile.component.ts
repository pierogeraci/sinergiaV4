import {Component, OnDestroy, OnInit} from '@angular/core';
import {MatDialog} from '@angular/material/dialog';

// services
import {ZoonLocaleService} from '../../../../services/zoon-locale.service';
import {ZoonStoreService} from '../../../../services/zoon-store.service';
import {ZoonCheckViewSpinnerFullPageService} from '../../../../services/zoon-check-view-spinner-full-page.service';

// models
import {IEntityData, ISubscriptionCollection, IUser} from '../../../../models';

// ext lib
import {filter} from 'rxjs/operators';

// const
import {Z_CHANGE_PROFILE_DIALOG_CONFIG} from '../../config/config';

// components
import {ZoonWidgetChangeProfileComponent} from '../../../zoon-common/components/zoon-widget-change-profile/zoon-widget-change-profile.component';

@Component({
  selector: 'zoon-widget-my-profile',
  templateUrl: './zoon-widget-my-profile.component.html',
  styleUrls: ['./zoon-widget-my-profile.component.scss']
})
export class ZoonWidgetMyProfileComponent implements OnInit, OnDestroy {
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
   * @param {ZoonStoreService} zoonStoreSrv - Manage zoon store
   * @param {ZoonLocaleService} zLocaleSrv - Manage zoon store
   * @param {MatDialog} matDialog
   * @param {ZoonCheckViewSpinnerFullPageService} _zCheckViewSpinner
   */
  constructor(private zoonStoreSrv: ZoonStoreService,
              private zLocaleSrv: ZoonLocaleService,
              private matDialog: MatDialog,
              private _zCheckViewSpinner: ZoonCheckViewSpinnerFullPageService){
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
      this.zoonStoreSrv.getPropertySubject$(['auth', 'user'])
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
      this.zoonStoreSrv.getPropertySubject$(['clientConfig', 'widgets', this.entityName])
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
    const changeProfileDialogRef = this.matDialog.open(ZoonWidgetChangeProfileComponent, config);
  }
}
