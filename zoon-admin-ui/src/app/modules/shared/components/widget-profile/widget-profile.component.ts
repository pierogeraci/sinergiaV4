import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatDialogRef } from '@angular/material/dialog';
import { take } from 'rxjs';

// service
import {KeycloakService} from '../../services/keycloak.service';
import {
  ApplicationProfile,
  CurrentUserContext,
  CurrentUserContextService
} from '../../services/current-user-context.service';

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
export class WidgetProfileComponent implements OnInit {
  userInitials: string;
  email: string;
  nameSurname: string;
  activeProfile: ApplicationProfile | null = null;
  profiles: ApplicationProfile[] = [];
  unavailable = false;
  isSelectingProfile = false;
  private readonly destroyRef = inject(DestroyRef);

  /**
   * Widget Profile
   * @constructor
   * @param _keycloakSrv
   */
  constructor(
    private _keycloakSrv: KeycloakService,
    private _currentUserContext: CurrentUserContextService,
    private _dialogRef: MatDialogRef<WidgetProfileComponent>
  ) {
    // init var
    this.userInitials = '';
    this.email = '';
    this.nameSurname = '';

  }

  ngOnInit(): void {
    this._currentUserContext.context$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(context => this.setUserData(context));

    // Il popup può essere aperto dopo un riavvio del backend o dopo una
    // modifica dell'organigramma: rilegge sempre il contesto applicativo.
    this._currentUserContext.refresh()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe();
  }

  /**
   * Get user data
   * @private
   */
  private setUserData(context: CurrentUserContext): void {
    const firstName = context.user?.firstName?.trim() ?? '';
    const lastName = context.user?.lastName?.trim() ?? '';
    this.userInitials = `${firstName[0] ?? ''}${lastName[0] ?? ''}` || '?';
    this.nameSurname = `${firstName} ${lastName}`.trim() || 'Dati anagrafici non disponibili';
    this.email = context.user?.email?.trim() || 'E-mail non disponibile';
    this.activeProfile = context.activeProfile ?? context.defaultProfile;
    this.profiles = context.profiles;
    this.unavailable = context.unavailable;
  }

  selectProfile(profile: ApplicationProfile): void {
    if (!profile.id || profile.current || this.isSelectingProfile) {
      return;
    }
    this.isSelectingProfile = true;
    this._currentUserContext.selectProfile(profile.id)
      .subscribe({
        error: () => this.isSelectingProfile = false,
        complete: () => this.isSelectingProfile = false
      });
  }

  /**
   * Logout
   */
  doLogout(): void {
    // Wait for the exit animation before clearing the user context, so the
    // still-visible dialog never renders the signed-out placeholder fields.
    this._dialogRef.afterClosed().pipe(take(1))
      .subscribe(() => this._keycloakSrv.logout());
    this._dialogRef.close();
  }
}
