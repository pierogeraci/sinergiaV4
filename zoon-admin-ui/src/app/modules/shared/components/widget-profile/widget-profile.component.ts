import { Component } from '@angular/core';

// service
import {KeycloakService} from '../../services/keycloak.service';

// modules
import {TranslateModule} from '@ngx-translate/core';

// settings
import {DEFAULT_IMPORTS} from '../../models/imports';

@Component({
  selector: 'app-widget-profile',
  standalone: true,
  templateUrl: './widget-profile.component.html',
  styleUrl: './widget-profile.component.scss',
  imports: [
    TranslateModule,
    ...DEFAULT_IMPORTS
  ],
})
export class WidgetProfileComponent {
  userInitials: string;
  email: string;
  nameSurname: string;

  /**
   * Widget Profile
   * @constructor
   * @param _keycloakSrv
   */
  constructor(private _keycloakSrv: KeycloakService) {
    // init var
    this.userInitials = '';
    this.email = '';
    this.nameSurname = '';

    // get user data
    this.getUserData();
  }

  /**
   * Get user data
   * @private
   */
  private getUserData():void {
    const data = this._keycloakSrv.getUserInfo();
    if (!data) return;
    const g = data.given_name  ?? '';
    const f = data.family_name ?? '';
    this.userInitials = (g[0] ?? '') + (f[0] ?? '');
    this.nameSurname  = data.name ?? `${g} ${f}`.trim();
    this.email        = data.email ?? '';
  }

  /**
   * Logout
   */
  doLogout():void {
    this._keycloakSrv.logout();
  }
}
