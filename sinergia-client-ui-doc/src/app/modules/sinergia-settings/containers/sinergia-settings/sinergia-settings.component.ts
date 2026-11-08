import {Component, OnDestroy, OnInit} from '@angular/core';
import {ActivatedRoute, NavigationStart, Router, RouterEvent} from '@angular/router';
import {Location} from '@angular/common';
import {MatDialog} from "@angular/material/dialog";

// components
import {SinergiaWidgetProfileComponent} from '../../../sinergia-common/components/sinergia-widget-profile/sinergia-widget-profile.component';
import {SinergiaWidgetNotificationsComponent} from '../../../sinergia-common/components/sinergia-widget-notifications/sinergia-widget-notifications.component';

// services
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaSettingsHttpService} from '../../services/sinergia-settings-http.service';
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaCommonHttpService} from '../../../sinergia-common/services/sinergia-common-http.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaService} from '../../../../services/sinergia.service';

// Models
import {ISubscriptionCollection, ITab, IUserState} from '../../../../models';

// Const
import {SETTINGS_TABS} from '../../config/config';
import {
  COUNT_TIMER,
  ZW_NOTIFICATIONS_DIALOG_CONFIG,
  ZW_PROFILE_DIALOG_CONFIG
} from '../../../sinergia-client/config/config';
import {HOME_PATH} from '../../../../config/config';

// ext lib
import {filter} from 'rxjs/operators';
import {timer} from 'rxjs';

@Component({
  selector: 'sinergia-settings',
  templateUrl: './sinergia-settings.component.html',
  styleUrls: ['./sinergia-settings.component.scss']
})
export class SinergiaSettingsComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // Settings tabs
  tabs: ITab[];
  // index of active tab
  activeTab: ITab;
  // langualge
  language: string;
  // img avatar
  imgAvatar: string;
  // conditions the display of avatars or initials
  hasProfileImage: boolean;
  // variable for initials
  userInitials: string;
  // user
  user: IUserState;
  // number notifications
  numberNotification: any;
  // timer Notifications Unread
  timerNotificationsUnread = timer(0, COUNT_TIMER);
  // id of settings previous page
  backPageId: number;
  leaveSettingsFlag: boolean;

  /**
   * Settings module container
   * @constructor
   * @param {Router} _router
   * @param activatedRoute
   * @param {SinergiaLocaleService} zLocaleSrv - REST api of sinergia client
   * @param {MatDialog} matDialog
   * @param {SinergiaSettingsHttpService} zSettingsHttpSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv - Common service
   * @param {SinergiaStoreService} _zStoreSrv - Manage sinergia store
   * @param {SinergiaCommonHttpService} zViewHttpSrv
   * @param {Location} location
   * @param {SinergiaService} _sinergiaSrv
   */
  constructor(private _router: Router,
              private activatedRoute: ActivatedRoute,
              private zLocaleSrv: SinergiaLocaleService,
              private matDialog: MatDialog,
              private zSettingsHttpSrv: SinergiaSettingsHttpService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zStoreSrv: SinergiaStoreService,
              private zViewHttpSrv: SinergiaCommonHttpService,
              private location: Location,
              private _sinergiaSrv: SinergiaService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.hasProfileImage = false;
    this.userInitials = '';

    this.leaveSettingsFlag = false;

    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();

    // get data user
    this.getUser();

    this.tabs = SETTINGS_TABS;
    const urlParts = this._router.url.split('/');
    const uuid = urlParts[urlParts.length - 1];
    const path = this._router.url.substr( 1, this._router.url.indexOf(uuid) - 2);

    this.activeTab = this.tabs.filter(elem => elem.path === path)[0];
    if (!this.activeTab) {
      this.activeTab = this.tabs[0];
      this._zStoreSrv.setCurrentStateProperty('activePath', this.activeTab.path + '/' + uuid);
    }
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // emit 0 after 30 second getUnreadNotification
    this.subscriptionCollection.timerNotificationsUnread = this.timerNotificationsUnread.subscribe(val => this.getUnreadNotification() );

    // subscription for updating current language
    this.subscriptionCollection.getConfig =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'locale'])
        .pipe(filter(value => value !== null))
        .subscribe( response => {
          // get current language
          setTimeout(() => {
            this.language = this.zLocaleSrv.getCurrentLanguage();
          }, 2);
        });

    // subscription for updating user prifile info
    this.subscriptionCollection.getUsedProfile =
      this._zStoreSrv.getPropertySubject$(['auth', 'user'])
        .pipe(filter(value => value !== null))
        .subscribe( (response: any) => {
            // reset avatar
            this.getUser();
          });

    // Router's events
    this.subscriptionCollection.routerEvent =
      this._router.events
        .pipe(
          filter((event): event is NavigationStart => event instanceof NavigationStart)
        )
          .subscribe((event: NavigationStart) => {
          let urlParts = (event).url.split('/');
          let uuid = urlParts[urlParts.length - 1];

          // @ts-ignore
          if (event.navigationTrigger === 'popstate') { // eventi generati dai pulsanti Back & Forward del browser
            // buffer current state
            this._zStoreSrv.bufferCurrentState();
            // @ts-ignore
            if (!this._zStoreSrv.getQueueState(uuid)) {
              // goto sinergia-client home
              this._sinergiaSrv.executeNavigate(HOME_PATH);
              return;
            }
          }

          if (!this.leaveSettingsFlag) {
            this._zStoreSrv.storesState();
            this._zStoreSrv.bufferNavigationUUID(uuid);
          }
          // select the active tab
          let eventPath = event.url.substr( 1, event.url.indexOf(uuid) - 2);

          this.activeTab = this.tabs.filter(elem => elem.path === eventPath)[0];
        });
  }

  ngOnDestroy(): void {
    // set in store returnUuidStateFromSettings for last UUID navigation
    this._zStoreSrv.setCurrentStateProperty('returnUuidStateFromSettings', undefined);
    // re-share the item state after browsing among the modules (subscriber initialized in the destroy sinergia-client)
    this._zStoreSrv.reissueItemStateCurrentValue();
    // re-share the filters (entityState) after browsing among the modules (subscriber initialized in the destroy sinergia-client)
    this._zStoreSrv.reissueEntitysStateCurrentValue();
    // re-share the configurations of the entities after browsing among the modules (subscriber initialized in the destroy sinergia-client)
    this._zStoreSrv.reissueEntitiesConfigValue();

    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Navigation from tabs
   * @param tab
   */
  doViewSettingsContent(tab: ITab): void {
    this.activeTab = tab;

    this._zStoreSrv.bufferCurrentState();

    // set current path in the state
    this._sinergiaSrv.executeNavigate(tab.path);
  }

  /**
   * Go Back to the previous page
   */
  doViewPreviousPage(): void {
    // read returnUuidStateFromSettings from store
    const returnUuidStateFromSettings = this._zStoreSrv.getClientState('current').returnUuidStateFromSettings;

    this.leaveSettingsFlag = true;

    // if exist uuid state in queue
    if (!!returnUuidStateFromSettings && this._zStoreSrv.getQueueState(returnUuidStateFromSettings)) {     // se c'è effettuo navigazione

      this._zStoreSrv.storesState();

      // store id navigation for the next state
      this._zStoreSrv.bufferNavigationUUID(returnUuidStateFromSettings);

      this._sinergiaSrv.executeNavigate(this._zStoreSrv.getClientState('current').activePath);
    }
    else {
      // goto sinergia-client home
      this._sinergiaSrv.executeNavigate(HOME_PATH);
    }
  }

  /**
   * Metodo che verifica se tab e attiva
   * @param tab
   */
  isTabActive(tab: any): boolean {
    return this.activeTab === tab; // confronto se hanno lo stesso puntatore (non c'e bisogno di utilizzare isEqual e cloonDeep)
  }

  /**
   * Expand Profile info
   * @param event
   */
  doOpenProfile(event): void {
    const profileDialogRef = this.matDialog.open(SinergiaWidgetProfileComponent, ZW_PROFILE_DIALOG_CONFIG);
  }

  /**
   * View Search Input on small screen
   */
  doViewNotifications(): void {
    const notificationsDialogRef = this.matDialog.open(SinergiaWidgetNotificationsComponent, ZW_NOTIFICATIONS_DIALOG_CONFIG);
    notificationsDialogRef.afterClosed()
      .subscribe(result => {
        // notification/unread (count)
        this.getUnreadNotification();
      });
  }

  /**
   * Get data user from store
   */
  getUser(): void {
    this.user = (this._zStoreSrv.getAuth('user') as IUserState);
    this.imgAvatar = 'data:image/gif;base64,' + this.user.image;
    this.hasProfileImage = !!this.user.image;
    // provide user initials if he has profile image
    if (!this.hasProfileImage) {
      this.userInitials = this._zUtilitiesSrv.initialNameSurname(this.user.firstName, this.user.surname);
    }
  }

  /**
   * Get count unread notifications
   */
  private getUnreadNotification(): void {
    this.subscriptionCollection.getNotificatiosUreadSCount =
      this.zViewHttpSrv.getNotificatiosUreadSCount()
        .subscribe(
          (response: any) => {
            // If the number of unread notifications is greater than 9 then the badge is displayed '9+'
            if (response > 9) {
              this.numberNotification = '9+';
              // If there are no unread notifications, then the Badge is not displayed
            } else if (response === 0) {
              this.numberNotification = null;
            } else {
              this.numberNotification = response;
            }
          }
        );
  }
}
