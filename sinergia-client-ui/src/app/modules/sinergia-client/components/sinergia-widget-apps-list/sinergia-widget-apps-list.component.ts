import {Component, EventEmitter, Inject, Input, OnDestroy, OnInit, Output} from '@angular/core';
import {Router} from '@angular/router';
import {UntypedFormControl} from '@angular/forms';
import {MatSidenav} from "@angular/material/sidenav";
import {MatDialog} from '@angular/material/dialog';

// services
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaClientService} from '../../services';
import {SinergiaService} from '../../../../services/sinergia.service';

// config
import {ZW_APP_LAUNCHER_DIALOG_CONFIG} from '../../config/config';
import {HOME_PATH} from '../../../../config/config';

// models
import {IApp, IEntity, ISubscriptionCollection} from '../../../../models';

// components
import {SinergiaWidgetAppLauncherComponent} from '../sinergia-widget-app-launcher/sinergia-widget-app-launcher.component';

// ext lib
import {debounceTime, filter, startWith} from 'rxjs/operators';

@Component({
  selector: 'sinergia-widget-apps-list',
  templateUrl: './sinergia-widget-apps-list.component.html',
  styleUrls: ['./sinergia-widget-apps-list.component.scss']
})
export class SinergiaWidgetAppsListComponent implements OnInit, OnDestroy {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  @Input() imageApps: any;
  @Input() sidenav: MatSidenav;
  @Output() viewEntityByAppList: EventEmitter<any> = new EventEmitter();

  // all app list
  allApps: IApp[];
  // all entities list
  allEntities: IEntity[];
  // app list
  appList: any[];
  // entities list
  entitiesList: IEntity[];
  // current language
  language: string;
  // filtered value
  filteredValue = new UntypedFormControl();

  /**
   * @constructor
   * @param {Router} _router
   * @param {SinergiaService} _sinergiaSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {MatDialog} _matDialog
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaClientService} _zClientSvr
   */
  constructor(private _router: Router,
              private _sinergiaSrv: SinergiaService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _matDialog: MatDialog,
              private _zStoreSrv: SinergiaStoreService,
              private _zClientSvr: SinergiaClientService,
  ) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.appList = [];
    this.entitiesList = [];

    // get current language
    this.language = this._zLocaleSrv.getCurrentLanguage();
    this.clearFilterValue();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {

    // sottoscrizione close sidenav
    this.subscriptionCollection.closedSidenav =
      this.sidenav.closedStart
        .subscribe( () => {
           this.clearFilterValue();
        });

    // sottoscrizione clientConfig/initConfig/apps
    this.subscriptionCollection.apps =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'initConfig', 'apps'])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (response: any) => {
          this.allApps = response;
          this.appList = Object.values(this.allApps).slice(0, 5);
        });

    // sottoscrizione clientConfig/initConfig/apps
    this.subscriptionCollection.apps =
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'initConfig', 'entities'])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (response: any) => {
          this.allEntities = this._zStoreSrv.getClientInitConfig('entities');
        });

    // sottoscrizione filteredValue
    this.subscriptionCollection.filteredValue =
    this.filteredValue.valueChanges
      .pipe(
        startWith(''),
        // delay emits
        debounceTime(200))
      .subscribe(value => {
        this.filteredApps();
        if (!!this.filteredValue.value) {
          this.filterdEntities();
        }
        else { // se non c'è nessun filtro di ricerca la sezione delle entity non deve essere visibile
          this.entitiesList = [];
        }
      });
  }

  ngOnDestroy(): void {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Event emitter for change value of input filteredValue to filter apps
   */
  filteredApps(): void {
    if(!!this.allApps) {
      this.appList = Object.values(this.allApps).filter(elem => elem.nameMultilingual[this.language].toLowerCase().includes(this.filteredValue.value.toLowerCase())).slice(0, 5);
    }
  }

  /**
   * Event emitter for change value of input filteredValue to entities
   */
  filterdEntities(): void {
    if(!!this.allEntities) {
      this.entitiesList = this.allEntities.filter(elem => elem.labelMultilingual[this.language].toLowerCase().includes(this.filteredValue.value.toLowerCase())).slice(0, 3);
    }
  }

  /**
   * Clear filter value
   */
  clearFilterValue(): void {
    this.filteredValue.setValue('');
  }

  /**
   * Hidden icon for clear input filter value
   * @return boolean
   */
  clearFilterIconHidden(): boolean {
    return !this.filteredValue.value;
  }

  /**
   * View more apps and entities
   */
  viewMore(): void {
    // open dialog view all
    const config = ZW_APP_LAUNCHER_DIALOG_CONFIG;
    config.data = this.imageApps;
    const appLauncherDialogRef = this._matDialog.open(SinergiaWidgetAppLauncherComponent, config);
    appLauncherDialogRef.afterClosed()
      .subscribe((result: IEntity) => {
        if (!!result) {
          this.viewEntity(result);
        }
        else {
          // close sidenav
          this.sidenav.close();
        }
      });
  }

  /**
   * select app for list
   * @param {IApp} selectedApp
   */
  changeApp(selectedApp: IApp): void {
    // this._matDialogRef.close();

    // buffer current state
    this._zStoreSrv.bufferCurrentState();

    // set app in store
    this._zStoreSrv.setCurrentStateProperty('app', selectedApp);

    let pathToGo = HOME_PATH;
    if (!!selectedApp && selectedApp.code !== 'app-system') {
      // navigate to appen app
      pathToGo = pathToGo + '/' + selectedApp.nameMultilingual[this.language].split(' ').join('-');
    }

    // navigate to sinergia client home
    this._sinergiaSrv.executeNavigate(pathToGo);

    // close sidenav
    this.sidenav.close();
  }

  /**
   * select entiy from list
   * @param {IEntity} entity
   */
  viewEntity(entity: IEntity): void{
    // Add external entity in selectedApp.entityList
    this._zClientSvr.addExternalEntity(entity);

    // emit event for view entity
    this.viewEntityByAppList.emit({
      labelMultilingual: entity.labelMultilingual,
      name: entity.key,
      path: entity.path
    });
    // close sidenav
    this.sidenav.close();
  }
}
