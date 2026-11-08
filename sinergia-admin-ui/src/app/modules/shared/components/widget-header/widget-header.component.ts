import {Component, DestroyRef, EventEmitter, OnInit, Output, inject} from '@angular/core';
import {TranslateModule} from '@ngx-translate/core';
import {Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';
import {takeUntilDestroyed} from '@angular/core/rxjs-interop';

// settings
import {DEFAULT_IMPORTS} from '../../models/imports';
import {CLIENT_PATH, HOME_PATH, ZW_PROFILE_DIALOG_CONFIG} from '../../models/settings';

// component
import {WidgetProfileComponent} from '../widget-profile/widget-profile.component';

import {CurrentUserContextService} from '../../services/current-user-context.service';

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
  userInitials: string = '?';
  private readonly destroyRef = inject(DestroyRef);

  /**
   * Constructor componente header
   * @param {Router} _router
   * @param _matDialog
   * @param _currentUserContext
   */
  constructor (private _router: Router,
               private _matDialog: MatDialog,
                private _currentUserContext: CurrentUserContextService) { }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this._currentUserContext.context$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(context => {
        const user = context.user;
        this.userInitials = `${user?.firstName?.[0] ?? ''}${user?.lastName?.[0] ?? ''}` || '?';
      });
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

}
