import {Component, OnInit} from '@angular/core';
import {Router} from '@angular/router';
import {TranslateService} from '@ngx-translate/core';

// services
import {SecondHeaderService} from '../../../shared/components/widget-second-header/services/second-header.service';
import {KeycloakService} from '../../../shared/services/keycloak.service';
import {APPLICATION_ROLE_LIST_PATH, USER_LIST_PATH, BPMN_PROCESS_PATH, INTEGRATION_KEYS_LIST_PATH} from '../../../shared/models/settings';

type HomeAreaAction = 'entities' | 'organization' | 'users' | 'roles' | 'rules' | 'workflows' | 'integrationKeys';

interface HomeArea {
  title: string;
  description: string;
  icon: string;
  action: HomeAreaAction;
}

@Component({
  selector: 'app-widget-home',
  templateUrl: './widget-home.component.html',
  styleUrl: './widget-home.component.scss',
  standalone: false
})
export class WidgetHomeComponent implements OnInit {
  query = '';

  readonly areas: HomeArea[] = [
    {title: 'home.client.manage-entity', description: 'home.client.manage-entity-sub', icon: 'view_agenda', action: 'entities'},
    {title: 'home.client.manage-organization-chart', description: 'home.client.manage-organization-chart-sub', icon: 'schema', action: 'organization'},
    {title: 'home.client.manage-users', description: 'home.client.manage-users-sub', icon: 'manage_accounts', action: 'users'},
    {title: 'home.client.manage-roles', description: 'home.client.manage-roles-sub', icon: 'admin_panel_settings', action: 'roles'},
    {title: 'home.client.manage-rule', description: 'home.client.manage-rule-sub', icon: 'rule', action: 'rules'},
    {title: 'home.client.manage-workflow', description: 'home.client.manage-workflow-sub', icon: 'account_tree', action: 'workflows'},
    {title: 'home.client.manage-integration-keys', description: 'home.client.manage-integration-keys-sub', icon: 'vpn_key', action: 'integrationKeys'}
  ];

  /**
   * Cosntructor home page
   * @param {Router} _router
   * @param {SecondHeaderService} _SecondHeaderSrv
   * @param {KeycloakService} _keycloakSrv
   */
  constructor(private _router: Router,
              private _SecondHeaderSrv: SecondHeaderService,
               private _keycloakSrv: KeycloakService,
               private _translate: TranslateService) {

    // set display second line header
    this._SecondHeaderSrv.setDisplaySecondLineHeader$(null);
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit() {
  }

  get visibleAreas(): HomeArea[] {
    const query = this.query.trim().toLocaleLowerCase();
    if (!query) return this.areas;
    return this.areas.filter(area =>
      `${this._translate.instant(area.title)} ${this._translate.instant(area.description)}`
        .toLocaleLowerCase()
        .includes(query)
    );
  }

  openArea(area: HomeArea): void {
    switch (area.action) {
      case 'entities': this.goToEntityList(); break;
      case 'organization': this.goToOrganizationChart(); break;
      case 'users': this.goToUsers(); break;
      case 'roles': this.goToApplicationRoles(); break;
      case 'rules': this.goToRuleList(); break;
      case 'workflows': this.goToWorkflows(); break;
      case 'integrationKeys': this.goToIntegrationKeys(); break;
    }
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

  goToIntegrationKeys() {
    this._router.navigate(['client', INTEGRATION_KEYS_LIST_PATH]);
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


