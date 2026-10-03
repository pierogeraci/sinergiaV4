import {Component, Inject, OnInit} from '@angular/core';
import {ActivatedRoute, Router} from '@angular/router';
import {UntypedFormControl} from '@angular/forms';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

// services
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaClientService} from '../../services';
import {SinergiaService} from '../../../../services/sinergia.service';

// config
import {HOME_PATH} from '../../../../config/config';

// models
import {IApp, IEntity, ISubscriptionCollection} from '../../../../models';

// ext lib
import {debounceTime, startWith} from 'rxjs/operators';

@Component({
  selector: 'sinergia-widget-app-launcher',
  templateUrl: './sinergia-widget-app-launcher.component.html',
  styleUrls: ['./sinergia-widget-app-launcher.component.scss']
})
export class SinergiaWidgetAppLauncherComponent implements OnInit {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // all app list
  allApps: IApp[];
  // all entities list
  allEntities: IEntity[];
  // app list
  appList: any[];
  // entities list
  entitiesList: any[];
  // current language
  language: string;
  // mat grid list
  breakpoint: number;
  // mat grid list
  breakpointEntity: number;
  // spinner flag
  isLoading: boolean;
  // obj image apps
  imageApps: any;
  // filtered value
  filteredValue = new UntypedFormControl();

  /**
   * @constructor
   * @param {Router} _router
   * @param {ActivatedRoute} _route
   * @param {SinergiaService} _sinergiaSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {MatDialogRef} _matDialogRef
   * @param {SinergiaClientService} _zClientSvr
   * @param {MAT_DIALOG_DATA} data
   */
  constructor(private _router: Router,
              private _route: ActivatedRoute,
              private _sinergiaSrv: SinergiaService,
              private _zStoreSrv: SinergiaStoreService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _matDialogRef: MatDialogRef<SinergiaWidgetAppLauncherComponent>,
              private _zClientSvr: SinergiaClientService,
              @Inject(MAT_DIALOG_DATA) public data: any) {
    // init var
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.allApps = Object.values(this._zStoreSrv.getClientInitConfig('apps'));
    this.allEntities = this._zStoreSrv.getClientInitConfig('entities');
    this.appList = this.allApps;
    this.entitiesList = this.allEntities;

    // set image apps
    this.imageApps = data;

    // get current language
    this.language = this._zLocaleSrv.getCurrentLanguage();

    this.clearFilterValue();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // Breakpoint - Mat GridList Resize in column
    this.breakpoint = (window.innerWidth <= 650) ? 1 : 2;
    this.breakpointEntity = (window.innerWidth <= 650) ? 1 : 4;

    // sottoscrizione filteredValue
    this.subscriptionCollection.filteredValue =
      this.filteredValue.valueChanges
        .pipe(
          startWith(''),
          // delay emits
          debounceTime(200))
        .subscribe(value => {
          this.filterAppsAndEntities();
        });
  }
  // Lifecycle hooks - Angular  (end)

  // Breakpoint - Mat GridList Resize in column
  onResize(event): void {
    this.breakpoint = (event.target.innerWidth <= 650) ? 1 : 2;
    this.breakpointEntity = (event.target.innerWidth <= 650) ? 1 : 4;
  }
  /**
   * Close Dialog
   */
  closeAppEntitiesList(): void {
    this._matDialogRef.close();
  }

  /**
   * Event emitter for change value of input filteredValue to filter voices of menu
   */
  filterAppsAndEntities(): void {
    this.appList = this.allApps.filter(elem =>
        elem.nameMultilingual[this.language].toLowerCase().includes(this.filteredValue.value.toLowerCase()) ||
        elem.descriptionMultilingual[this.language].toLowerCase().includes(this.filteredValue.value.toLowerCase()));

    this.entitiesList = this.allEntities.filter(elem =>
      elem.labelMultilingual[this.language].toLowerCase().includes(this.filteredValue.value.toLowerCase()));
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
   * select app for list
   * @param {IApp} selectedApp
   */
  changeApp(selectedApp: IApp): void {
    this._matDialogRef.close();

    // buffer current state
    this._zStoreSrv.bufferCurrentState();

    this._zStoreSrv.setCurrentStateProperty('app', selectedApp);

    let pathToGo = HOME_PATH;
    if (!!selectedApp && selectedApp.code !== 'app-system') {
      // navigate to appen app
      pathToGo = pathToGo + '/' + selectedApp.nameMultilingual[this.language].split(' ').join('-');
    }
    // navigate to sinergia client home
    this._sinergiaSrv.executeNavigate(pathToGo);
  }

  /**
   * select entiy from list
   * @param {IEntity} entity
   */
  viewEntity(entity: IEntity): void {
    // Add external entity in selectedApp.entityList
    this._zClientSvr.addExternalEntity(entity);

    // close dialog
    this._matDialogRef.close(entity);
  }



}
