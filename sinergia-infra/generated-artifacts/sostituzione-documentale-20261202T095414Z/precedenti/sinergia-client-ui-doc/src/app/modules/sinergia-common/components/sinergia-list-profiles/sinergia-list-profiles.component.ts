import {Component, OnDestroy, OnInit} from '@angular/core';
import {ActivatedRoute, Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';

// models
import {CurrentState, IProfile, ISubscriptionCollection, IUser} from '../../../../models';

// const
import {HOME_PATH} from '../../../../config/config';


// service
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaWidgetProfileHttpService} from '../sinergia-widget-profile/services/sinergia-widget-profile-http.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaService} from '../../../../services/sinergia.service';

@Component({
  selector: 'sinergia-list-profiles',
  templateUrl: './sinergia-list-profiles.component.html',
  styleUrls: ['./sinergia-list-profiles.component.scss']
})
export class SinergiaListProfilesComponent implements OnInit, OnDestroy {
  // profiles list
  profiles: IProfile[];
  // current user
  user: IUser;
  // current language
  language: string;
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // spinner flag
  isLoading: boolean;

  /**
   * Widget Profiles list
   * @constructor
   * @param {Router} router - Angular Router
   * @param {ActivatedRoute} route - Angular Activated Route
   * @param {MatDialog} matDialog
   * @param {SinergiaWidgetProfileHttpService} zwProfileHttpSrv
   * @param {SinergiaStoreService} _zStoreSrv - Manage sinergia store
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaService} _sinergiaSrv
   */
  constructor(private router: Router,
              private route: ActivatedRoute,
              private matDialog: MatDialog,
              private zwProfileHttpSrv: SinergiaWidgetProfileHttpService,
              private _zStoreSrv: SinergiaStoreService,
              private zLocaleSrv: SinergiaLocaleService,
              private _sinergiaSrv: SinergiaService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;

    // set current language
    this.language = this.zLocaleSrv.getCurrentLanguage();

    // @ts-ignore
    this.user = (this._zStoreSrv.getAuth('user'));

    // get profiles
    this.getProfiles();
  }

  ngOnInit(): void {
  }


  ngOnDestroy(): void {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Get profiles list
   */
  getProfiles(): void {
    // set condition for view spinner
    this.isLoading = true;
    this.subscriptionCollection.getProfiles =
      this.zwProfileHttpSrv.getProfiles()
        .subscribe(
          (response: any) => {
            // set profile list in store
            this._zStoreSrv.setAuth('profiles', response);

            this.profiles = this.filterProfileList(response);
            // set condition for stop spinner
            this.isLoading = false;
          }, (err) => {
            // set condition for stop spinner
            this.isLoading = false;
          }
        );
  }

  /**
   * Filter the list by deleting active profile
   * @param {IProfile[]} list
   * @return IProfile[]
   */
  filterProfileList(list: IProfile[]): IProfile[] {
    return list.map(profile => {
      return profile;
    })
      .filter(elem => elem.jcrUUID !== this.user.profileJcrUUID);
  }

  /**
   * Select onother profile
   * @param {IProfile} profile
   */
  doSelectProfile(profile: IProfile): void {
    this.subscriptionCollection.setUsedProfiles =
      this.zwProfileHttpSrv.getUsedProfile(profile)
        .subscribe(
          (selectedProfile) => {
            // close all matDialog
            this.matDialog.closeAll();

            // reset i filtri nello store
            const entitysStateProp = Object.keys(this._zStoreSrv.getClientState('current').entitysState);
            for (const key of entitysStateProp) {
              this._zStoreSrv.setEntitysState(key, null);
            }

            // reset initConfig
            this._zStoreSrv.setClientConfig('initConfig', {});
            // reset entities list
            this._zStoreSrv.setClientInitConfig('entities', null);
            // reset apps list
            this._zStoreSrv.setClientInitConfig('apps', null);
            // reset le entities config
            const entities = this._zStoreSrv.getClientConfig('entities');
            for (const [key, value] of Object.entries(entities)) {
              this._zStoreSrv.setEntityConfig(key, null);
              // delete key from entities
              delete entities[key];
            }
            // reset le widgets config
            const widgets = this._zStoreSrv.getClientConfig('widgets');
            for (const [key, value] of Object.entries(widgets)) {
              this._zStoreSrv.setEntityConfig(key, null);
              // delete key from entities
              delete widgets[key];
            }

            this._zStoreSrv.setClientState('current', new CurrentState());
            this._zStoreSrv.resetQueue();

            // set profile in store
            this._zStoreSrv.setAuth('user', selectedProfile);

            // navigate to sinergia client home
            // this.router.navigate([HOME_PATH], {relativeTo: this.route});
            this._sinergiaSrv.executeNavigate(HOME_PATH); // todo alex e virgy vedere relativeTo
          }
        );
  }

}
