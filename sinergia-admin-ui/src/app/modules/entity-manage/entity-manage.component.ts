import {AfterViewInit, Component, OnDestroy, OnInit, ViewChild} from '@angular/core';
import {MatDrawer} from '@angular/material/sidenav';
import {Router} from '@angular/router';

// interfaces
import {ISecondLineHeader, ISubscriptionCollection} from '../shared/models/general-interface';

// services
import {I18nService} from '../shared/services/i18n.service';
import {SecondHeaderService} from '../shared/components/widget-second-header/services/second-header.service';

@Component({
  selector: 'app-entity-manage',
  standalone: false,
  templateUrl: './entity-manage.component.html',
  styleUrl: './entity-manage.component.scss'
})
export class EntityManageComponent implements OnInit, AfterViewInit, OnDestroy {

  /**
   * MatSidenav element
   */
  @ViewChild('drawer') drawer!: MatDrawer;

  isLoading: boolean;

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // flag for manage view/hide menu
  isOpened: boolean;
  isHideEntitiesMenu: boolean= false; // todo inserire gestione (subscribe)

  /* Use in button for open/close */
  opened: boolean;
  // screen dimension
  screenWidth: number;
  // second line header
  secondLineHeader: ISecondLineHeader;

  /**
   * @constructor
   * @param {Router} _router
   * @param {I18nService} _I18nSrv
   * @param _SecondHeaderSrv
   */
  constructor(private _router: Router,
              private _I18nSrv: I18nService,
              private _SecondHeaderSrv: SecondHeaderService) {

    this.isLoading = false;

    // init var
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.isOpened = true;
    this.opened = true;

    // hide sidenav in mobile
    this.screenWidth = window.innerWidth;
    window.onresize = () => {
      // set screenWidth on screen size change
      this.screenWidth = window.innerWidth;
    };
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
  }

  ngAfterViewInit(): void {
    // sottoscrizione per visualizzazione della seconda riga dell'header
    this.subscriptionCollection.getViewSecondLineHeader =
      this._SecondHeaderSrv.getDisplaySecondLineHeader$()
        .subscribe({
          next: (response: ISecondLineHeader) => {
            this.secondLineHeader = response;
          }
        });
  }

  ngOnDestroy(): void {
    // set display second line header
    this._SecondHeaderSrv.setDisplaySecondLineHeader$(null);
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Calback of the toggleMenu event
   * @param {PointerEvent} event
   */
  onToggleMenu(event: PointerEvent): void {
    this.drawer.toggle();
  }

  /**
   * Return sidenave mode
   * @return {string}
   */
  getSidenavMode(): 'side' | 'over' {
    this.screenWidth = window.innerWidth;
    return this.screenWidth > 767 ? 'side' : 'over';
  }
}
