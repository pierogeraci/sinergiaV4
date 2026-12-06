import {Component, OnDestroy, OnInit} from '@angular/core';
import {Router} from '@angular/router';
import {MatDialogRef} from '@angular/material/dialog';

// services
import {SinergiaWidgetProfileHttpService} from './services/sinergia-widget-profile-http.service';
import {SinergiaUtilitiesService} from '../../services/sinergia-utilities.service';
import {SinergiaSessionStorageService} from '../../../../services/sinergia-session-storage.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaService} from '../../../../services/sinergia.service';
import {KeycloakAuthService} from "../../../../services/keycloak-auth-service.service";

// models
import {IProfile, ISubscriptionCollection, IUser, SinergiaStore} from '../../../../models';

// const
import {AUTH_PATH, LOGIN_PATH, SETTINGS_PATH} from '../../../../config/config';

@Component({
  selector: 'sinergia-widget-profile',
  templateUrl: './sinergia-widget-profile.component.html',
  styleUrls: ['./sinergia-widget-profile.component.scss']
})
export class SinergiaWidgetProfileComponent implements OnInit, OnDestroy {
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
   * @param {SinergiaWidgetProfileHttpService} zwProfileHttpSrv
   * @param {SinergiaStoreService} _zStoreSrv - Manage sinergia store
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaSessionStorageService} zSessionStorageSrv
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner
   * @param {SinergiaStore} _sinergiaSrv
   * @param {KeycloakAuthService} _keycloakSrv
   */
  constructor(private router: Router,
              private matDialogRef: MatDialogRef<SinergiaWidgetProfileComponent>,
              private zwProfileHttpSrv: SinergiaWidgetProfileHttpService,
              private _zStoreSrv: SinergiaStoreService,
              private zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private zSessionStorageSrv: SinergiaSessionStorageService,
              private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService,
              private _sinergiaSrv: SinergiaService,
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

