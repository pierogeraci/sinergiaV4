import {Component, EventEmitter, OnInit, Output} from '@angular/core';
import {TranslateModule} from '@ngx-translate/core';
import {Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';

// settings
import {DEFAULT_IMPORTS} from '../../models/imports';
import {CLIENT_PATH, HOME_PATH, ZW_PROFILE_DIALOG_CONFIG} from '../../models/settings';

// component
import {WidgetProfileComponent} from '../widget-profile/widget-profile.component';

// services
import {KeycloakService} from '../../services/keycloak.service';

@Component({
  selector: 'app-widget-header',
  templateUrl: './widget-header.component.html',
  styleUrl: './widget-header.component.scss',
  imports: [
    TranslateModule,
    ...DEFAULT_IMPORTS,
    WidgetProfileComponent
  ],
  standalone: true
})
export class WidgetHeaderComponent implements OnInit {
  /**
   * toggleMenu event
   */
  @Output() toggleMenu: EventEmitter<any> = new EventEmitter();

  // logo
  logo: string = '';
  // user initial
  userInitials: string = 'VS';

  /**
   * Constructor componente header
   * @param {Router} _router
   * @param _matDialog
   * @param _keycloakSrv
   */
  constructor (private _router: Router,
               private _matDialog: MatDialog,
               private _keycloakSrv: KeycloakService) { }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.getUserInitial();
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Toggle menu (generate toggleMenu event)
   * @param {MouseEvent} $event mouse event
   */

  onToggleMenu($event: MouseEvent) {
    this.toggleMenu.emit($event);
  }

  /**
   * Go to Home path
   */
  goToHome(): void {
    this._router.navigate([CLIENT_PATH +'/' + HOME_PATH]);
  }

  /**
   * Open profile dialog
   */
  openProfile(): void {
    const profileDialogRef = this._matDialog.open(WidgetProfileComponent, ZW_PROFILE_DIALOG_CONFIG);
  }

  /**
   * Get user initial
   * @private
   */
  private getUserInitial(): void {
    const user = this._keycloakSrv.getUserInfo();
    if (!user) return;
    this.userInitials = `${user.given_name?.[0] ?? ''}${user.family_name?.[0] ?? ''}`;
  }
}
