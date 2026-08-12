import {Component, ElementRef, OnDestroy, OnInit} from '@angular/core';
import {Router} from '@angular/router';

// const
import {AUTH_LOGIN_PATH, ITEM_DETAILS, ITEM_PATH, RECOVERY_PASSW, ROOT_PATH} from './config/config';

// services
import {ZoonStoreService} from './services/zoon-store.service';
import {ZoonLocaleService} from './services/zoon-locale.service';
import {ZoonCommonService} from './modules/zoon-common/services/zoon-common.service';
import {ZoonWidgetProfileHttpService} from './modules/zoon-common/components/zoon-widget-profile/services/zoon-widget-profile-http.service';
import {ZoonService} from './services/zoon.service';
import {ZoonWindowOnresizeService} from './modules/zoon-common/services/zoon-window-onresize.service';
import {KeycloakAuthService} from "./services/keycloak-auth-service.service";

@Component({
  selector: 'zoon-root',
  templateUrl: './zoon.component.html',
  styleUrls: ['./zoon.component.scss']
})
export class ZoonComponent implements OnInit, OnDestroy {
  eventF5: boolean;

  /**
   * Zoon Root Constructor - initializing the zoon app
   * @constructor
   * @param {Router} _router - Angular router
   * @param {ZoonService} _zoonSrv
   * @param {ZoonStoreService} _zStoreSrv - Manage zoon store
   * @param {ZoonLocaleService} _zLocaleSrv - Manage Locale of the app
   * @param {ZoonCommonService} _zCommonSrv
   * @param {ZoonWidgetProfileHttpService} _zProfileHttpSrv
   * @param {ZoonWindowOnresizeService} _zWindowOnResizeSrv
   * @param {ElementRef} _elementRef
   * @param {KeycloakAuthService} _keycloakSrv
   */
  constructor(private _router: Router,
              private _zoonSrv: ZoonService,
              private _zStoreSrv: ZoonStoreService,
              private _zLocaleSrv: ZoonLocaleService,
              private _zCommonSrv: ZoonCommonService,
              private _zProfileHttpSrv: ZoonWidgetProfileHttpService,
              private _zWindowOnResizeSrv: ZoonWindowOnresizeService,
              private _elementRef: ElementRef,
              private _keycloakSrv: KeycloakAuthService) {

    this.eventF5 = false;
    this._elementRef.nativeElement.removeAttribute("ng-version");
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    let auth = this._zStoreSrv.getAuth('access_token');
    const locale = this._zStoreSrv.getClientConfig('locale');
    let keySession = this._zStoreSrv.getAuth('keySession');

    // set locale stored in the store
    if (!!locale) {
      this._zLocaleSrv.setLocale(locale);
    }
    else {
      this._zLocaleSrv.useDefaultLang();
    }

    // set key session in store
    if (!keySession) {
      // generate key session
      keySession = this._zCommonSrv.generateKeySession();
      this._zStoreSrv.setAuth('keySession', keySession);
    }

    // manage item navigation
    let item: string[] = null;
    if (window.location.pathname.includes('/' + ITEM_DETAILS + '/')) {
      let params = window.location.pathname.split('/' + ITEM_DETAILS + '/')[1].split('/');

      if (!!params[1] && !this._zoonSrv.hasPathUUID(params[0]) && this._zoonSrv.hasPathUUID(params[1])) {
        item = [];
        // entity & item
        item[0] = params[0];
        item[1] = params[1];
      }
    }

    if (!window.location.pathname.includes('/' + RECOVERY_PASSW + '/')) {
      if (!!auth) {
        if (!!item) { // navigate by external link
          // set store variables
          this._zStoreSrv.setItemState('id', item[1]);
          this._zStoreSrv.setItemState('entityName', item[0]);
          // update activePath
          this._zStoreSrv.setCurrentStateProperty('activePath', ITEM_PATH);
          // goto HOME (zoon-client container)
          this._router.navigate([ROOT_PATH]);
        }
        else { // navigate by active path if exist
          let activePath =  this._zStoreSrv.getCurrentStateProperty('activePath');
          if (!!activePath) {
            this._router.navigate([activePath]);
          } else {
            // go to root path
            this._router.navigate([ROOT_PATH]);
          }
        }
      }
      else {
        if (!!item) {
          // set store variables
          this._zStoreSrv.setItemState('id', item[1]);
          this._zStoreSrv.setItemState('entityName', item[0]);
        }
        // go to su login
        this._router.navigate([AUTH_LOGIN_PATH]);
      }
    }

    // TODO Rivedere tutta la gestione di logout con Reload con implementazione di multitab
    window.addEventListener('keydown', (e) => {
      if (!!e.code && e.key === 'F5') {
        this.eventF5 = true;
      }
    });

    // manage onresize events
    window.onresize = () => {
      this._zWindowOnResizeSrv.setWindowOnResize({width: window.innerWidth, height: window.innerHeight});
    };

    //TODO: cercare soluzione alternativa
    // soluzione non definitiva
    window.onbeforeunload = () => {
      const payload = {
        username : this._keycloakSrv.getUsernameFromToken()|| '' ,
        refreshToken : this._zStoreSrv.getAuth('refresh_token') as string | undefined
      }
      // soluzione non definitiva
      this._zProfileHttpSrv.getLogout(payload);
    }
  }

  ngOnDestroy(): void { }
  // Lifecycle hooks - Angular  (fine)
}
