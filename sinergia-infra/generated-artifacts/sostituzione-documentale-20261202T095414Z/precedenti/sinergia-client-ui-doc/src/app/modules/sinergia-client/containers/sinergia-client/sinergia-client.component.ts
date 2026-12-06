import {Component, inject, OnDestroy, OnInit, TemplateRef, ViewChild} from '@angular/core';
import {NavigationStart, Router, RouterEvent} from '@angular/router';
import {MatSidenav} from '@angular/material/sidenav';
import {MatDialog} from '@angular/material/dialog';

// services
import {SinergiaClientService, SinergiaClientHttpService} from '../../services';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaCommonService} from '../../../sinergia-common/services/sinergia-common.service';
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaCommonHttpService} from '../../../sinergia-common/services/sinergia-common-http.service';
import {SinergiaWidgetProfileHttpService} from '../../../sinergia-common/components/sinergia-widget-profile/services/sinergia-widget-profile-http.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaClientManageViewHeaderService} from '../../services';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';
import {SinergiaService} from '../../../../services/sinergia.service';

// Widgets
import {SinergiaWidgetProfileComponent} from '../../../sinergia-common/components/sinergia-widget-profile/sinergia-widget-profile.component';
import {SinergiaWidgetNotificationsComponent} from '../../../sinergia-common/components/sinergia-widget-notifications/sinergia-widget-notifications.component';
import {SinergiaWidgetEditAppComponent} from '../../components/sinergia-widget-edit-app/sinergia-widget-edit-app.component';
import {SinergiaSearchInputComponent} from './components/sinergia-search-input/sinergia-search-input.component';

// models
import {ISubscriptionCollection, ITab, IUserState, IEntitysFilters, IApp, IEntity} from '../../../../models';

// consts
import {COUNT_TIMER, DEFAULT_TAB, NAME_ENTITY_SEARCH_RESULT} from '../../config/config';
import {IBreadcrumb, SinergiaBreadcrumbService} from '../../services/sinergia-breadcrumb.service';
import {ZW_NOTIFICATIONS_DIALOG_CONFIG, ZW_PROFILE_DIALOG_CONFIG, ZW_SEARCH_INPUT_DIALOG_CONFIG} from '../../config/config';
import {FOLDERS_PATH, HOME_PATH, ITEM_PATH, ROOT_PATH, SEARCH_PAGE_PATH, SETTINGS_GENERAL_PATH} from '../../../../config/config';
import {ConfiguredLogo} from '../../../../config/logo';
import {ENV} from '../../../../../environment/environment.token';

// ext lib
import {keyBy, isEqual} from 'lodash';
import {filter} from 'rxjs/operators';
import {Observable, timer} from 'rxjs';
import {MatTabNavPanel} from "@angular/material/tabs";

@Component({
  selector: 'sinergia-client',
  templateUrl: './sinergia-client.component.html',
  styleUrls: ['./sinergia-client.component.scss']
})
export class SinergiaClientComponent implements OnInit, OnDestroy {

  // logo della testata: chiave LOGO_HEADER di environment.json
  readonly headerLogo = new ConfiguredLogo(inject(ENV), 'LOGO_HEADER');

  // Embedded resources are form components, not standalone navigation destinations.
  private readonly embeddedAssetEntityKeys = new Set<string>(['DocumentoAsset']);

  @ViewChild('sidenav') appSidenav: MatSidenav;

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // language
  language: string;
  // img avatar
  imgAvatar: string;
  // conditions the display of avatars or initials
  hasProfileImage: boolean;
  // variable for initials
  userInitials: string;

  // variable for input search
  searchedValue: string;
  // number notifications
  numberNotification: any;
  // timer Notifications Unread
  timerNotificationsUnread: Observable<any>;

  // sinergia client nav tab
  tabs: ITab[];
  activeTab: ITab;
  // logo
  logo: string;
  // variabile di controllo per la visualizzazione della header
  viewHeaderApp: boolean;
  // selected app for view
  selectedApp: IApp;
  // obj image apps
  imageApps: any;
  // manage spinner full page
  viewSpinner: boolean;
  // screen width
  screenWidth: number;
  // flag for verify view universal search
  viewUniversalSearch: boolean;
  private searchDialogOpen = false;

  /**
   * SinergiaClient Constructor - initializing the sinergia-client app
   * @constructor
   * @param {Router} _router - Angular router
   * @param {MatDialog} _matDialog - Mat Dialog
   * @param {SinergiaService} _sinergiaSrv
   * @param {SinergiaCommonService} _zCommonSrv - Common service
   * @param {SinergiaClientService} _zClientSrv - Utility for SinergiaClientModule
   * @param {SinergiaClientManageViewHeaderService} _zViewHeaderSvr
   * @param {SinergiaLocaleService} _zLocaleSrv - REST api of sinergia client
   * @param {SinergiaStoreService} _zStoreSrv - Manage sinergia store
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv - Common service
   * @param {SinergiaWidgetProfileHttpService} _zwProfileHttpSrv
   * @param {SinergiaClientHttpService} _zClientHttpSrv - REST api of sinergia client
   * @param {SinergiaCommonHttpService} _zCommonHttpSrv
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner
   */
  constructor(private _zBreadcrumbSrv: SinergiaBreadcrumbService,
              private _router: Router,
              private _matDialog: MatDialog,
              private _sinergiaSrv: SinergiaService,
              private _zCommonSrv: SinergiaCommonService,
              private _zClientSrv: SinergiaClientService,
              private _zViewHeaderSvr: SinergiaClientManageViewHeaderService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zwProfileHttpSrv: SinergiaWidgetProfileHttpService,
              private _zClientHttpSrv: SinergiaClientHttpService,
              private _zCommonHttpSrv: SinergiaCommonHttpService,
              private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService) {

    // init variables
    this.language = this._zLocaleSrv.getCurrentLanguage();
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.searchedValue = '';
    this.hasProfileImage = false;
    this.userInitials = '';
    this.selectedApp = {} as IApp;
    this.viewHeaderApp = true;
    this.imageApps = {};
    this.viewSpinner = false;
    this.screenWidth = window.innerWidth;
    this.viewUniversalSearch = this._sinergiaSrv.getViewUniversalSearch();

    // sottoscrizione per visualizzazione della header nell'app
    this.subscriptionCollection.getViewHeaderApp =
      this._zViewHeaderSvr.getViewHeaderApp$()
        .subscribe(viewHeaderApp => {
          this.viewHeaderApp = viewHeaderApp;
        });
  }

  // Lifecycle hooks - Angular  (start)
  get recordControls$(): Observable<TemplateRef<unknown> | null> {
    return this._zBreadcrumbSrv.controls$;
  }

  ngOnInit(): void {
    // sottoscrizione per visualizzazione dello spinner di caricamento full page
    this.subscriptionCollection.getViewSpinner =
      this._zCheckViewSpinner.getViewSpinnerFullPage$()
        .subscribe(spinner => {
          this.viewSpinner = spinner;
        });

    // set configuration for view spinner full page
    this._zCheckViewSpinner.setViewSpinnerFullPage$(true);

    // la voce Cartelle compare solo se esiste almeno un'entità cartella visibile nel Client
    this.loadFoldersAvailability();

    // load profile info
    this.getUsedProfile();

    // set logo organization
    this.getLogoOrganization();

    this.initTab();

    // Router's events
    this.subscriptionCollection.routerEvent =
      this._router.events
        .pipe(
          filter((event): event is NavigationStart => event instanceof NavigationStart)
        )
        .subscribe((event: NavigationStart) => {
          // get assetChange
          const assetChangeFlag = this._zStoreSrv.getAssetsState('assetChanged');

          // update this fragment
          let urlParts = (event as RouterEvent).url.split('/');
          let uuid = urlParts[urlParts.length - 1];
          // ----------------------------------------

          // @ts-ignore
          if (event.navigationTrigger === 'popstate') { // eventi generati dai pulsanti Back & Forward del browser
            // @ts-ignore
            if (!this._zStoreSrv.getQueueState(uuid)) {
              // buffer current state
              this._zStoreSrv.bufferCurrentState();
              // store buffered state
              this._zStoreSrv.storesState();
              // set default tab
              this.activeTab = this.tabs[0];
              // store idEntity in the state
              this._zStoreSrv.setCurrentStateProperty('entityName', this.activeTab.name);

              this._sinergiaSrv.executeNavigate(this.activeTab.path);
              return;
            }

            // event for item state with old value
            this._zStoreSrv.reissueItemStateCurrentValue();
          }

          // delete itemState if navigation is different to /item or /item/asset_preview (assetChangeFlag)
          if (!event.url.includes('/item') || !!assetChangeFlag) {
            // delete in buffer!!!
            this._zStoreSrv.resetItemStore();
          }

          this._zStoreSrv.storesState();
          // store id navigation for the next state
          this._zStoreSrv.bufferNavigationUUID(uuid);

          // select the active tab
          let isTab = false;
          const eventPath = decodeURI(event.url.substr(1));
          // @ts-ignore
          if (!(event.navigationTrigger === 'popstate' && eventPath === '')) {
            for (const tab of this.tabs) {
              if (eventPath.includes(tab.path + '/') || eventPath.includes('workplace')) {
                this.activeTab = tab;
                isTab = true;
                break;
              }
            }
          }
          else if (eventPath === '' && !!this.activeTab) {
            isTab = true;
          }
          if (!isTab) {
            this.activeTab = null;
          }
        });

    // set timer notification count
    this.timerNotificationsUnread = timer(0, COUNT_TIMER);

    // TODO non eliminare, per adesso non vienne utilizzato
    // load dynamic i18n key-value - caricamento delle label tradotte secondo la lingua selezionata
    // this.subscriptionCollection.getDynamicTranslation =
    //   this.sinergiaClientHttpSrv.getDynamicTranslation(this.zLocaleSrv.getCurrentLanguage())
    //     .subscribe((response: any) => {
    //         this.zLocaleSrv.setTranslation(response);
    //       }
    //     );

    // emit 0 after 30 second getUnreadNotification
    this.subscriptionCollection.timerNotificationsUnread =
      this.timerNotificationsUnread
        .subscribe(val => this.getUnreadNotification());

    // sottoscrizione auth/user
    this.subscriptionCollection.getUser =
      this._zStoreSrv.getPropertySubject$(['auth', 'user'])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (response: IUserState) => {
          // init config -> all apps and all entities
          this.initConfig();

          // widgets config
          this.getWidgetsConfig();

          // unread notifications
          this.getUnreadNotification();

          // check initial rule
          this.checkInitialRule();
        });

    // sottoscrizione clientConfig/initConfig/apps
    this.subscriptionCollection.apps =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'initConfig', 'apps'])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (response: any) => {
          // set selected app in store
          let selectedApp =
            Object.values(response)
              .filter((elem: any) => !!elem.flagOpen)[0] as IApp;

          const storedApp = this._zStoreSrv.getCurrentStateProperty('app') as IApp;

          // for Refresh: if selectedApp by rest is equal to storedApp add old 'temporary' entity
          if (!!storedApp && selectedApp?.code === storedApp.code) {
            const selectedAppEntityList = selectedApp.entityList.map(entity => entity.key);
            for (const entity of storedApp.entityList) {
              if (!selectedAppEntityList.includes(entity.key) && !!entity.external) {
                selectedApp.entityList.push(entity);
              }
            }
          } else if (!selectedApp) {
            // se dal wsRest non mi ritorna nessuna app con flagOpen = true, setto come selezionata la prima della lista
            selectedApp = Object.values(response)[0] as IApp;
          }

          // set selected app in store
          this._zStoreSrv.setCurrentStateProperty('app', selectedApp);
        });

    // sottoscrizione clientState/current/app
    this.subscriptionCollection.selectedApp =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'app'])
        .pipe(
          filter(value => !!value)
        )
        .subscribe( (app: IApp) => {
          if (!!app && !isEqual(app, this.selectedApp)) {
            // set selected app label for view
            this.selectedApp = app;
            // set entity tab
            this.refreshTabBySelectedApp();

            // set path tab workplace
            this.tabs[0].path = HOME_PATH + '/' + this.selectedApp.nameMultilingual[this.language].split(' ').join('-');

            let pathToGo = this._zStoreSrv.getCurrentStateProperty('activePath');

            // avoid reloading the same page (selecting an app the path will be different due to uuid)
            if (window.location.pathname.includes(pathToGo as string)) {
              // cancel active tab
              this.activeTab = this.tabs.filter(tab => (pathToGo as string).includes(tab.path))[0];
              return;
            }

            if (!pathToGo) {
              // build path for go to workplace
              pathToGo = HOME_PATH;
              if (!! this.selectedApp &&  this.selectedApp.code !== 'app-system') {
                // navigate to appen app
                pathToGo = pathToGo + '/' +  this.selectedApp.nameMultilingual[this.language].split(' ').join('-');
              }
            }

            // navigate to sinergia client home
            this._sinergiaSrv.executeNavigate(pathToGo as string);

            // wsRest for update last app open -> don't call for the default app that has code 'app-system'
            if (this.selectedApp.code !== 'app-system') {
              this._zClientHttpSrv.updateLastAppOpen(app.code)
                .subscribe( (result) => { });
            }
          }
        });

    // sottoscrizione clientState/current/app/entityList
    this.subscriptionCollection.selectedAppEntityList =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'app', 'entityList'])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe(response => {
          this.refreshTabs();
        });
  }

  ngOnDestroy(): void {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }

    // init del subscribers per non avere l'ultimo valore condiviso di BS.
    this._zStoreSrv.initStoreSubscribers();
  }
  // Lifecycle hooks - Angular  (fine)

  // APPS //////////////////////////////////////
  /**
   * Open the component editing entity list
   */
  openEditingAppEntitiesList(): void {
    const editingAppEntitiesListMDRef = this._matDialog.open(SinergiaWidgetEditAppComponent);
  }
  //////////////////////////////////////////////


  /**
   * Init Tab
   */
  initTab(): void {
    this.tabs = [];
    this.tabs.push(DEFAULT_TAB);

    if (this.activeTab === undefined) {
      this.activeTab = this.tabs[0];
    }
  }

  /**
   *  Funzione che determina se il pannello di un tab deve essere visibile
   * @param tab
   * @param panel
   */
  assignPanel(tab): boolean {
    // Restituisce true solo se il tab è attivo
    return this.isTabActive(tab);
  }

  /**
   * Get currently used profile & entities condif info
   */
  getUsedProfile(): void {
    // const getProfile$ = this.sinergiaClientServ.getProfile(); // <- modalita di scrittura se ci servera un Obs   per for forkJoin
    this.subscriptionCollection.getProfile =
      this._zClientHttpSrv.getUsedProfile()
        .subscribe(
          (response: IUserState) => {
            // set profile in store
            this._zStoreSrv.setAuth('user', response);
            this.hasProfileImage = !!response.image;
            // provide user initials if he has profile image
            if (!this.hasProfileImage) {
              this.userInitials = this._zUtilitiesSrv.initialNameSurname(response.firstName, response.surname);
            } else {
              this.imgAvatar = 'data:image/gif;base64,' + response.image;
            }
          }
        );
  }

  /**
   * Get initial config all apps and all entities
   */
  catalogLoadError = false;

  initConfig(): void {
    this.catalogLoadError = false;
    // get all apps
    this.getAllApps();

    // get all entities
    this.getAllEntities();
  }

  /**
   * Get count unread notifications
   */
  private getUnreadNotification(): void {
    // lettura della form di advanced search da service
    this.subscriptionCollection.getNotificatiosUreadSCount =
      this._zCommonHttpSrv.getNotificatiosUreadSCount()
        .subscribe(
          (response: any) => {
            // If the number of unread notifications is greater than 9 then the badge is displayed '9+'
            if (response > 9) {
              this.numberNotification = '9+';
              // If there are no unread notifications, then the Badge is not displayed
            }
            else if (response === 0) {
              this.numberNotification = null;
            }
            else {
              this.numberNotification = response;
            }
          }
        );
  }

  /**
   * Get filters list with config
   */
  getFiltersConfig(entities: IEntity[]): void {
    // read filters configuration
    this.subscriptionCollection.getFiltersConfig =
      this._zClientHttpSrv.getFiltersConfig()
        .subscribe(
          (response: any) => {
            const entityFilter = response.find(elem => elem.filterName === 'entity');
            if (!entityFilter) {
              this._zUtilitiesSrv.viewSnackBar('error', {
                it: 'Configurazione del filtro Entità non disponibile.',
                en: 'Entity filter configuration is unavailable.'
              });
              return;
            }
            entityFilter.filterDataList = entityFilter.filterDataList || [];

            // The server can return an empty entity list. All searchable entities
            // must remain selectable without requiring a separate tab in the app.
            if (!entityFilter.filterDataList.some(option => option.filterDataCatalog?.rsql === '==0')) {
              entityFilter.filterDataList.unshift({
                idFilterConfig: entityFilter.id,
                filterDataCatalog: {
                  key: '0',
                  labelDataMultilingual: {it: 'Tutte le entità', en: 'All entities'},
                  active: '1',
                  selected: entityFilter.filterDataList.some(option => option.filterDataCatalog?.selected === '1') ? '0' : '1',
                  rsql: '==0'
                }
              });
            }
            for (const entity of entities.filter(value => value.type?.toLowerCase() === 'entity')) {
              if (!entityFilter.filterDataList.some(option => option.filterDataCatalog?.key === entity.key)) {
                entityFilter.filterDataList.push({
                  idFilterConfig: entityFilter.id,
                  filterDataCatalog: {
                    key: entity.key,
                    labelDataMultilingual: entity.labelMultilingual,
                    rsql: '==' + entity.key
                  }
                });
              }
            }

            response = keyBy(
              response
                .map(
                  elem => {
                    const id = {
                      key: elem.filterName
                    };
                    return Object.assign(id, elem);
                  }),
              'key');

            // set filters in store
            this._zStoreSrv.setClientConfig('research', response);
          }
        );
  }

  /**
   * get entire apps list
   */
  getAllApps(): void {
    this._zClientHttpSrv.getAllApps()
      .subscribe(
        (response: IApp[]) => {

          // save image app
          // Only store actual image URLs (data: or http/https/blob//).
          // Icon class names like "folder" must NOT be used as <img src> — they
          // cause a GET /folder → 404.  Store null for those so the *ngIf guard hides the <img>.
          this.imageApps = keyBy(response
            .map(elem => ({
              code: elem.code,
              image: (elem.image && (elem.image.startsWith('data:') || elem.image.startsWith('http') || elem.image.startsWith('/')))
                ? elem.image
                : null
            })), 'code');

          // remove image from app list
          response = response
            .map (elem => {
              delete elem.image;
              return elem;
            });
          const apps = keyBy(response, 'code');
          // set all apps in store
          this._zStoreSrv.setClientInitConfig('apps', apps);
        },
        (error) => {
          this.catalogLoadError = true;
          this._zStoreSrv.setClientInitConfig('apps', {});
          this._zCheckViewSpinner.setViewSpinnerFullPage$(false);
          this._zUtilitiesSrv.viewSnackBar('error', {
            it: 'Impossibile caricare le applicazioni. Riprovare.',
            en: 'Unable to load applications. Please retry.'
          });
        },
        () => {
          // set configuration for view spinner full page
          this._zCheckViewSpinner.setViewSpinnerFullPage$(false);
        }
      );
  }

  /**
   * Get entity onTab and get widget entity list with config
   */
  getAllEntities(): void {
    this._zClientHttpSrv.getAllEntities()
      .subscribe(
        (response: IEntity[]) => {
            // add path to entity: folder entities (sinergiaFolder) use the same list page as any
            // other entity, with the folder tree in a side panel
            for (const entity of response) {
              entity.path = this._zCommonSrv.generateEntitysPath(entity.key);
            }

            // set all entities in store
            this._zStoreSrv.setClientInitConfig('entities', response);
            // The selected app may already contain entities saved before publication was
            // revoked. Rebuild tabs once the published, permitted catalog has arrived.
            this.refreshTabs();
            // add paths to added tabs. ROOT_PATH specifies which module to add
            this._zClientSrv.addChildrenPath(ROOT_PATH, response);
          },
          (error) => {
            this.catalogLoadError = true;
            this._zStoreSrv.setClientInitConfig('entities', []);
            this.refreshTabs();
            this._zCheckViewSpinner.setViewSpinnerFullPage$(false);
            this._zUtilitiesSrv.viewSnackBar('error', error?.messageMultilingual || {
              it: 'Impossibile caricare il catalogo delle entità del profilo.',
              en: 'Unable to load the profile entity catalog.'
            });
          });

    this._zClientHttpSrv.getSearchableEntities()
      .subscribe(
        (response: IEntity[]) => {
          for (const entity of response) {
            entity.path = this._zCommonSrv.generateEntitysPath(entity.key);
          }

          this._zStoreSrv.setClientInitConfig('searchableEntities', response);
          this.getFiltersConfig(response);
          this._zClientSrv.addChildrenPath(ROOT_PATH, response);
        },
        (error) => {
          // The searchable catalog is required for global and advanced search; do not
          this.catalogLoadError = true;
          this._zCheckViewSpinner.setViewSpinnerFullPage$(false);
          // silently substitute the smaller tab catalog if this request fails.
          this._zStoreSrv.setClientInitConfig('searchableEntities', []);
          this._zUtilitiesSrv.viewSnackBar('error', error?.messageMultilingual || {
            it: 'Impossibile caricare il catalogo delle entità ricercabili.',
            en: 'Unable to load the searchable entity catalog.'
          });
        }
      );
  }

  /**
   * Refresh entities on tab
   */
  refreshTabs(): void {
    // init tabs
    this.initTab();

    // App entityList is persisted separately and may still refer to drafts/unpublished
    // entities. The server-owned catalog is the source of truth for visible tabs.
    const availableEntities = this._zStoreSrv.getClientInitConfig('entities') as IEntity[];
    const publishedEntityKeys = new Set((availableEntities || []).map(entity => entity.key));
    const appsKeyEntities = (this._zStoreSrv.getCurrentStateProperty('app') as IApp)?.entityList || [];

    const tabs: ITab[] = [];
    // configuration processing
    for (const entity of appsKeyEntities) {
      if (this.embeddedAssetEntityKeys.has(entity.key) || !publishedEntityKeys.has(entity.key)) {
        continue;
      }
      const path = this._zCommonSrv.generateEntitysPath(entity.key);
      tabs.push({
        name: entity.key,
        labelMultilingual: entity.labelMultilingual,
        path,
        panel: undefined // todo
      });
    }

    this.tabs.push(...tabs);
  }

  /**
   * Refresh entities tab by selected app
   */
  refreshTabBySelectedApp(): void {
    // refresh view tabs
    this.refreshTabs();

    // filtri gia ri-emessi in store constructor
    // navigate to path from the state store
/*    const currentState = this._zStoreSrv.getClientState('current');
    if (!!currentState?.activePath) {
      if (!currentState.activePath.includes(HOME_PATH)) {
        if (!!currentState.entityName) {
          // todo sostituire con reuse value
           this._zStoreSrv.setEntitysState( currentState.entityName, currentState.entitysState[currentState.entityName] as IEntitysFilters);
        }
      }
    }*/
  }

  /**
   * Expand Profile info
   * @param event
   */
  doOpenProfile(event): void {
    const profileDialogRef = this._matDialog.open(SinergiaWidgetProfileComponent, ZW_PROFILE_DIALOG_CONFIG);
  }

  /**
   * View Search Input on small screen
   */
  doViewNotifications(): void {
    const notificationsDialogRef = this._matDialog.open(SinergiaWidgetNotificationsComponent, ZW_NOTIFICATIONS_DIALOG_CONFIG);
    notificationsDialogRef.afterClosed()
      .subscribe(result => {
        // notification/unread (count)
        this.getUnreadNotification();
      });
  }

  /**
   * Go to entity by app list
   */
  viewEntityByAppList($event: any) {
    if(!!$event) {
      this.viewEntity($event);
    }
  }

  /**
   * Navigation from tabs
   * @param {ITab} tab
   */
  viewEntity(tab: ITab): void {
    // buffer the state
    this._zStoreSrv.bufferCurrentState();

    // store idEntity in the state
    this._zStoreSrv.setCurrentStateProperty('entityName', tab.name);

    this.activeTab = tab;

    const entities = this._zStoreSrv.getClientInitConfig('entities');
    const typeEntity = entities.find(elem => elem.key === tab.name);
    if (tab.name) {
      if (typeEntity.type === 'note') { // if type 'note' generate filter for note
        this._zClientSrv.generateDefaultNotesFilter(tab.name);
      }
      else { // if type 'entity' generate default filter
        const filters = this._zStoreSrv.getEntitysState(tab.name);
        if (!filters || filters.search.length === 0) {
          this._zClientSrv.generateDefaultEntitysFilter(tab.name);
        }
      }
    }
    // close sidenav
    this.appSidenav.close();
    // each explicit navigation will have its uuid key
    this._sinergiaSrv.executeNavigate(tab.path);
  }

  /**
   * Navigate to settings
   */
  doViewSettings(): void {
    const current = this._zStoreSrv.getClientState('current');

    let urlParts = current.activePath.split('/');
    let uuid = urlParts[urlParts.length - 1];

    // set in store returnUuidStateFromSettings for last UUID navigation
    this._zStoreSrv.setCurrentStateProperty('returnUuidStateFromSettings', uuid);
    // buffer the state
    this._zStoreSrv.bufferCurrentState();

    // goto/load settings module
    this._sinergiaSrv.executeNavigate(SETTINGS_GENERAL_PATH);
  }

  /**
   * Navigation to Workplace
   */
  doGotoHome(): void {
    this.searchDialogOpen = false;
    // buffer current state
    this._zStoreSrv.bufferCurrentState();

    // build path for go to workplace
    let pathToGo = HOME_PATH;
    if (!!this.selectedApp && this.selectedApp.code !== 'app-system') {
      // navigate to appen app
      pathToGo = pathToGo + '/' + this.selectedApp.nameMultilingual[this.language].split(' ').join('-');
    }

    // navigate to sinergia client home
    this._sinergiaSrv.executeNavigate(pathToGo);
  }

  /**
   * Apre la pagina di ricerca dedicata; i criteri precedenti sono conservati nello store.
   */
  doGotoSearch(): void {
    this._zStoreSrv.bufferCurrentState();
    this._sinergiaSrv.executeNavigate(SEARCH_PAGE_PATH);
  }

  /** Vero se il profilo ha almeno un'entità cartella pubblicata, nel catalogo e accessibile. */
  foldersAvailable = false;

  /** Una lettura fallita nasconde la voce: meglio nessun menu di uno non verificato. */
  private loadFoldersAvailability(): void {
    this._zClientHttpSrv.getHierarchyRootEntities().subscribe({
      next: entities => this.foldersAvailable = (entities || []).some(entity => !!entity?.key),
      error: () => this.foldersAvailable = false
    });
  }

  /** Apre la nuova pagina Cartelle. */
  doGotoFolders(): void {
    this._zStoreSrv.bufferCurrentState();
    this._sinergiaSrv.executeNavigate(FOLDERS_PATH);
  }

  /** Torna all'elenco dei risultati dell'ultima ricerca, con filtri, ordinamento e paginazione conservati. */
  private doGotoResults(): void {
    const widgets = this._zStoreSrv.getClientConfig('widgets');
    this._zStoreSrv.bufferCurrentState();
    this._zStoreSrv.setCurrentStateProperty('entityName', NAME_ENTITY_SEARCH_RESULT);
    this._sinergiaSrv.executeNavigate(widgets[NAME_ENTITY_SEARCH_RESULT].path);
  }

  doGotoBreadcrumb(crumb: IBreadcrumb): void {
    if (crumb.kind === 'home') {
      this.doGotoHome();
    } else if (crumb.kind === 'search') {
      this.doGotoSearch();
    } else if (crumb.kind === 'results') {
      this.doGotoResults();
    } else if (crumb.kind === 'folders') {
      this.doGotoFolders();
    } else if (crumb.kind === 'folder') {
      if (this.isFoldersPageRoute()) {
        this._zBreadcrumbSrv.selectFolder(crumb);
      } else if (crumb.folder) {
        // da un documento: la pagina Cartelle riapre la cartella scelta (stesso ripristino del ritorno)
        this._zStoreSrv.setCurrentStateProperty('foldersPage', {
          folderId: crumb.folder.id,
          entityName: crumb.folder.entityName,
          title: crumb.folder.title,
          tab: 'detail'
        });
        this.doGotoFolders();
      }
    }
  }

  isHomeNavigationActive(): boolean {
    const itemFromHome = this.isItemPageRoute()
      && !this.isItemOpenedFrom('search')
      && !this.isItemOpenedFrom('results')
      && !this.isItemOpenedFrom('folders');
    return (this._router.url.includes('/workplace') || this._router.url === '/' || itemFromHome) &&
      !this.isSearchNavigationActive();
  }

  isWorkplaceRoute(): boolean {
    return this._router.url.includes('/workplace');
  }

  isSearchNavigationActive(): boolean {
    return this._router.url.includes('search-results') ||
      /^\/search(\/|$|\?)/.test(this._router.url) ||
      this.isItemOpenedFrom('search') ||
      this.isItemOpenedFrom('results');
  }

  isSearchPageRoute(): boolean {
    return /^\/search(\/|$|\?)/.test(this._router.url);
  }

  private isFoldersPageRoute(): boolean {
    return /^\/folders(\/|$|\?)/.test(this._router.url);
  }

  isFoldersNavigationActive(): boolean {
    return /^\/folders(\/|$|\?)/.test(this._router.url) ||
      this.isItemOpenedFrom('folders');
  }

  isItemPageRoute(): boolean {
    return /^\/item(\/|$|\?)/.test(this._router.url);
  }

  private isItemOpenedFrom(kind: IBreadcrumb['kind']): boolean {
    return this.isItemPageRoute() &&
      this._zBreadcrumbSrv.trail$.value.some(crumb => crumb.kind === kind);
  }

  /**
   * Metodo che verifica se tab e attiva
   * @param tab
   */
  isTabActive(tab: any): boolean {
    return this.activeTab === tab; // confronto se hanno lo stesso puntatore (non c'e bisogno di utilizzare isEqual e cloonDeep)
  }

  /**
   * Get widget entity list with config
   */
  getWidgetsConfig(): void {
    // read filters configuration
    this.subscriptionCollection.getWidgetsConfig =
      this._zClientHttpSrv.getWidgetsConfig()
        .subscribe(
          (response: any) => {
            const widgets = keyBy(response, (elem) => elem.name);
            // save entities widget in the store keyBy per additional col entity/asset actions
            this._zStoreSrv.setClientConfig('widgets', widgets);
          });
  }

  /**
   * get logo organization
   */
  getLogoOrganization(): void {
    // undefined: non è mai stato caricato
    if (this._zStoreSrv.getClientConfig('logo') === undefined) {
      this.subscriptionCollection.getOrganizationLogo =
        this._zCommonHttpSrv.getOrganizationLogo()
          .subscribe(
            // tslint:disable-next-line:no-shadowed-variable
            (response: string) => {
              if (!!response) {
                // save logo in store
                this._zStoreSrv.setClientConfig('logo', response);
                this.logo = 'data:image/gif;base64,' + response;
              } else {
                // save logo in store
                this._zStoreSrv.setClientConfig('logo', null);
                this.logo = null;
              }
            });
    }
    // null: già effettuata chiamata rest in precedenza, ma il logo non è stato caricato nel framework
    else if (this._zStoreSrv.getClientConfig('logo') === null) {
      this.logo = null;
    } else {
      // altrimenti visualizzazione del logo settato nel framework e già restituito dal wsRest
      this.logo = 'data:image/gif;base64,' + this._zStoreSrv.getClientConfig('logo');
    }
  }

  /**
   * Check if the entity on the tab is external
   * @param {ITab} tab
   */
  isEntityExternal(tab: ITab): boolean {
    if (tab.path.includes(HOME_PATH)) {
      return false;
    }
    const selectedApp = this._zStoreSrv.getCurrentStateProperty('app') as IApp;
    const entity = selectedApp?.entityList.filter(elem => elem.key === tab.name);

    if (!entity) {
      return false;
    }
    else if (entity.length === 0) { // se non sono presenti entity nell'app selezionata
      return true;
    }
    else {
      return !!entity[0].external;
    }
  }

  /**
   * Remove external entity form tab nav
   * @param {ITab} tab
   * @param {MouseEvent} event
   */
  removeExternalEntity(tab: ITab, event: MouseEvent): void {
    // stop event propagation
    event.stopPropagation();
    // buffer current state
    this._zStoreSrv.bufferCurrentState();
    // remove temporary entity on tab
    this._zStoreSrv.updateCurrentAppEntitiesList(tab.name, 'remove');

    // build path for go to workplace
    let pathToGo = HOME_PATH;
    if (!!this.selectedApp && this.selectedApp.code !== 'app-system') {
      // navigate to appen app
      pathToGo = pathToGo + '/' + this.selectedApp.nameMultilingual[this.language].split(' ').join('-');
    }

    // navigate to sinergia client home
    this._sinergiaSrv.executeNavigate(pathToGo);
  }

  /**
   * Execute check inital rule
   */
  checkInitialRule(): void {
    const user = this._zStoreSrv.getAuth('user');
    const payload =  {
        name: "InitialRule",
        parameters: {
          idProfile: user.profileJcrUUID
        },
        entityIdList: [ ]
      }
    this.subscriptionCollection.getExecuteRule =
      this._zClientHttpSrv.getExecuteRule(payload)
        .subscribe(
          (response) => {
            if  (response && !response.validation && !!response.navigation) {
              this._zStoreSrv.bufferCurrentState();
              // save entityName of Item in store
              this._zStoreSrv.setItemState('entityName', response.navigation.entityJcrName);
              // set in the store id item & id entity to view
              this._zStoreSrv.setItemState('id', response.navigation.jcrUUIDItem);
              this._sinergiaSrv.executeNavigate(ITEM_PATH);
            }
          },
          (_err) => {
            // InitialRule not found or not configured — continue normally without initial navigation
          }
        );
  }
}

