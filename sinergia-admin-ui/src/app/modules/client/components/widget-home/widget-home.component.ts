import {Component, OnInit} from '@angular/core';
import {Router} from '@angular/router';

// services
import {SecondHeaderService} from '../../../shared/components/widget-second-header/services/second-header.service';
import {KeycloakService} from '../../../shared/services/keycloak.service';
import {APPLICATION_ROLE_LIST_PATH, USER_LIST_PATH, BPMN_PROCESS_PATH} from '../../../shared/models/settings';

@Component({
  selector: 'app-widget-home',
  templateUrl: './widget-home.component.html',
  styleUrl: './widget-home.component.scss',
  standalone: false
})
export class WidgetHomeComponent implements OnInit {
  /**
   * Cosntructor home page
   * @param {Router} _router
   * @param {SecondHeaderService} _SecondHeaderSrv
   * @param {KeycloakService} _keycloakSrv
   */
  constructor(private _router: Router,
              private _SecondHeaderSrv: SecondHeaderService,
              private _keycloakSrv: KeycloakService) {

    // set display second line header
    this._SecondHeaderSrv.setDisplaySecondLineHeader$(null);
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit() {
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * go to entity list
   */
  goToEntityList() {
    this._router.navigate(['entity-manage/entities']);
  }

  /**
   * go to organization chart module
   */
  goToOrganizationChart() {
    this._router.navigate(['organization-chart/home']);
  }

  goToApplicationRoles() {
    this._router.navigate(['organization-chart', APPLICATION_ROLE_LIST_PATH]);
  }

  goToUsers() {
    this._router.navigate(['organization-chart', USER_LIST_PATH]);
  }

  goToWorkflows() {
    this._router.navigate(['/', BPMN_PROCESS_PATH]);
  }

  /**
   * go to rule list
   */
  goToRuleList() {
    this._router.navigate(['client/rules']);
  }
}


