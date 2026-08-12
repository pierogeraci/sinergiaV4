import {Component, OnDestroy, OnInit} from '@angular/core';
import {Router} from '@angular/router';
import {MatDialogRef} from '@angular/material/dialog';

// services
import {ZoonWidgetProfileHttpService} from './services/zoon-widget-profile-http.service';
import {ZoonUtilitiesService} from '../../services/zoon-utilities.service';
import {ZoonSessionStorageService} from '../../../../services/zoon-session-storage.service';
import {ZoonStoreService} from '../../../../services/zoon-store.service';
import {ZoonCheckViewSpinnerFullPageService} from '../../../../services/zoon-check-view-spinner-full-page.service';
import {ZoonLocaleService} from '../../../../services/zoon-locale.service';
import {ZoonService} from '../../../../services/zoon.service';
import {KeycloakAuthService} from "../../../../services/keycloak-auth-service.service";

// models
import {IProfile, ISubscriptionCollection, IUser, ZoonStore} from '../../../../models';

// const
import {AUTH_PATH, LOGIN_PATH, SETTINGS_PATH} from '../../../../config/config';

@Component({
  selector: 'zoon-widget-profile',
  templateUrl: './zoon-widget-profile.component.html',
  styleUrls: ['./zoon-widget-profile.component.scss']
})
export class ZoonWidgetProfileComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // Profiles
  profiles: IProfile[];
  // User
  user: IUser;
  // current language
  language: string;
  // current avatar
  img: string;
  // conditions the display of avatars or initials
  hasProfileImage: boolean;
  // variable for initials
  userInitials: string;
  // check in settings module
  isSettings: boolean;

  /**
   * Widget Profile
   * @constructor
   * @param {Router} router - Angular Router
   * @param {MatDialogRef} matDialogRef
   * @param {ZoonWidgetProfileHttpService} zwProfileHttpSrv
   * @param {ZoonStoreService} _zStoreSrv - Manage zoon store
   * @param {ZoonLocaleService} zLocaleSrv
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   * @param {ZoonSessionStorageService} zSessionStorageSrv
   * @param {ZoonCheckViewSpinnerFullPageService} _zCheckViewSpinner
   * @param {ZoonStore} _zoonSrv
   * @param {KeycloakAuthService} _keycloakSrv
   */
  constructor(private router: Router,
              private matDialogRef: MatDialogRef<ZoonWidgetProfileComponent>,
              private zwProfileHttpSrv: ZoonWidgetProfileHttpService,
              private _zStoreSrv: ZoonStoreService,
              private zLocaleSrv: ZoonLocaleService,
              private _zUtilitiesSrv: ZoonUtilitiesService,
              private zSessionStorageSrv: ZoonSessionStorageService,
              private _zCheckViewSpinner: ZoonCheckViewSpinnerFullPageService,
              private _zoonSrv: ZoonService,
              private _keycloakSrv: KeycloakAuthService) {

    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.hasProfileImage = false;
    this.userInitials = '';
    this.isSettings = false;

    // set current language
    this.language = this.zLocaleSrv.getCurrentLanguage();

    // get user data
    this.getUser();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    if (this.router.url.includes(SETTINGS_PATH)) {
      this.isSettings = true;
    }
  }

  ngOnDestroy(): void {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Get data user
   */
  getUser(): void {
    // @ts-ignore
    this.user = this._zStoreSrv.getAuth('user');
    this.img = 'data:image/gif;base64,' + this.user?.image;
    this.hasProfileImage = !!this.user?.image;
    // provide user initials if he has profile image
    if (!this.hasProfileImage) {
      this.userInitials = this._zUtilitiesSrv.initialNameSurname(this.user?.firstName, this.user?.surname);
    }
  }

  /**
   * Logout
   */
  doLogout(): void {
    // set configuration for view spinner full page
    this._zCheckViewSpinner.setViewSpinnerFullPage$(true);

    const payload = {
      username : this._keycloakSrv.getUsernameFromToken(),
      refreshToken : this._zStoreSrv.getAuth('refresh_token') as string | undefined
    }

    this.subscriptionCollection.getLogout =
      this.zwProfileHttpSrv.getLogout(payload)
        .subscribe(response => {
            // del profile from localStorege
            this.zSessionStorageSrv.deleteSessionStorage();

            // del profile from store
            this._zStoreSrv.initStoreKeepKeySession();

            // navigate to authentication
            this.router.navigate([AUTH_PATH + '/' + LOGIN_PATH]); // lasciata la navigazione del Router e non tramite apposito servizio manageNavigation
            // close dialog
            this.matDialogRef.close();
          },
          (error) => {},
          () => {
            // set configuration for view spinner full page
            this._zCheckViewSpinner.setViewSpinnerFullPage$(false);
          });
  }
}

