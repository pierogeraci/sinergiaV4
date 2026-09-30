import { Routes } from '@angular/router';
import { inject } from '@angular/core';

// services
import { KeycloakService } from './modules/shared/services/keycloak.service';

// settings
import { CLIENT_PATH, ENTITY_MANAGE, ORGANIZATION_CHART } from './modules/shared/models/settings';

/** Guard riutilizzabile: funziona sia in mode=keycloak che in mode=local */
function authGuard(): boolean {
  const keycloak = inject(KeycloakService);

  // In local mode controlla il token JWT in localStorage
  if (keycloak.isLocalMode()) {
    if (keycloak.isLoggedIn()) {
      return true;
    }
    keycloak.logout(); // naviga a /auth
    return false;
  }

  // In keycloak mode usa il flag di sessione originale
  if (!sessionStorage.getItem('hasLoggedIn')) {
    keycloak?.logout();
    return false;
  }
  return true;
}

export const routes: Routes = [
  // ----- Rotta di login locale (usata solo in auth.mode=local) -----
  {
    path: 'auth',
    loadChildren: () =>
      import('./modules/auth/auth.module').then(m => m.AuthModule)
  },

  // ----- Rotte applicazione (protette) -----
  {
    path: CLIENT_PATH,
    canActivate: [authGuard],
    loadChildren: () =>
      import('./modules/client/client.module').then(m => m.ClientModule)
  },
  {
    path: ENTITY_MANAGE,
    canActivate: [authGuard],
    loadChildren: () =>
      import('./modules/entity-manage/entity-manage.module').then(m => m.EntityManageModule)
  },
  {
    path: ORGANIZATION_CHART,
    canActivate: [authGuard],
    loadChildren: () =>
      import('./modules/organization-chart/organization-chart.module').then(m => m.OrganizationChartModule)
  }
];
