import {Component, OnInit} from '@angular/core';
import {MatDialogRef} from '@angular/material/dialog';

// models
import {IApp, IEntity, ISubscriptionCollection} from '../../../../models';

// services
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaClientHttpService} from '../../services';

// ext lib
import {filter} from 'rxjs/operators';
import {cloneDeep, isEqual, keyBy} from 'lodash';

@Component({
  selector: 'sinergia-widget-edit-app',
  templateUrl: './sinergia-widget-edit-app.component.html',
  styleUrls: ['./sinergia-widget-edit-app.component.scss']
})
export class SinergiaWidgetEditAppComponent implements OnInit {
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // view flag
  viewFlag: boolean;
  // entities list
  appEntities: IEntity[];
  // available entities
  availableEntities: IEntity[];
  // 'as default' flag
  asDefault: boolean;
  // original AppEntities' list
  originalAppEntities: IEntity[];
  // check if status has changed
  hasListModified: boolean;

  /**
   * @constructor
   * @param {MatDialog} _matDialogRef
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaClientHttpService} _zClientHttpSrv
   */
  constructor(private _matDialogRef: MatDialogRef<SinergiaWidgetEditAppComponent>,
              private _zStoreSrv: SinergiaStoreService,
              private _zClientHttpSrv: SinergiaClientHttpService) {
    // init  var
    this.viewFlag = true;
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.hasListModified = false;
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {

    // sottoscrizione clientConfig/app
    this.subscriptionCollection.selectedApp$ =
      this._zStoreSrv.getPropertySubject$(['clientState', 'current', 'app'])
        .pipe(
          filter(value => value !== null)
        )
        .subscribe( (app: IApp) => {
          if (app) {
            // get app entities (filter the temporary entity)
            this.appEntities = cloneDeep(app.entityList.filter(elem => !elem.external));

            // set as default flag
            this.asDefault = app.flagDefault;

            // get all entities from store
            const allEntities = this._zStoreSrv.getClientInitConfig('entities');
            // get all entities filtered by app entities
            this.availableEntities = allEntities
              .filter(elem => !this.appEntities.map(appEntities => appEntities.key).includes(elem.key));
            // set origial appEntities' list
            this.originalAppEntities = cloneDeep(this.appEntities);
          }
        });
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Execute Children actions
   * @param {any} event
   */
  executeAction(event: any): void {
    switch (event.action) {
      case 'close': // annulla da figlio drag&drop
        // close dialog
        this._matDialogRef.close();
        break;
      case 'undo': // annulla da entity disponibili ritorno in drag&drop
        this.viewFlag = true;
        // reset availableEntities
        const tmpList = this.availableEntities;
        this.availableEntities = tmpList;
        break;
      case 'viewList': // torno da selezione entity disponibili
        this.viewFlag = true;
        // manage added owner entities
        if (!!event.data) {
          // manage list
          this.appEntities = this.appEntities.concat(event.data);
          const addedEntitiesKeys = event.data.map(entity => entity.key);
          this.availableEntities = this.availableEntities.filter(entity => !addedEntitiesKeys.includes(entity.key));
        }
        break;
      case 'viewAvailableList': // visualizzazione entity disponibili - switch
        this.viewFlag = false;
        break;
      case 'delete': // rimuove entity ancora non slvata da drag&drop
        this.appEntities = event.list;
        const entityIndex = this.appEntities.findIndex(entity => event.data.owner && entity.key === event.data.key);
        if (entityIndex !== -1) {
          this.appEntities.splice(entityIndex, 1).concat([]);
          event.data.owner = false;
          this.availableEntities = this.availableEntities.concat([event.data]);
        }
        break;
      case 'update': // salvataggio lista aggiornata entity (wsrest)
        if (!!event.data) {
          const app = this._zStoreSrv.getCurrentStateProperty('app') as IApp;
          this._zClientHttpSrv.updateUserApp(event.data, app.code)
            .subscribe(response => {
              // call wsRest for app list
              this.subscriptionCollection.getAllApps =
                this._zClientHttpSrv.getAllApps()
                  .subscribe(
                    (list: IApp[]) => {
                      const apps = keyBy(list, 'code');
                      // save updated app list in store
                      this._zStoreSrv.setClientInitConfig('apps', apps);
                    }
                  );

              // close dialog
              this._matDialogRef.close();
            });
        }
        break;
    }
    // Detect if appEntities has changed --> enable/disable button
    this.hasListModified = !isEqual(this.originalAppEntities, this.appEntities);
  }
}
