import { Routes } from '@angular/router';
import {inject} from '@angular/core';

// services
import {KeycloakService} from './modules/shared/services/keycloak.service';

// settings
import {CLIENT_PATH, ENTITY_MANAGE, ORGANIZATION_CHART} from './modules/shared/models/settings';

// Definizione delle rotte principali
export const routes: Routes = [
  {
    path: CLIENT_PATH,
    canActivate: [() => {
      const keycloak = inject(KeycloakService);
      if (!sessionStorage.getItem('hasLoggedIn')) {
        keycloak?.logout();
        return false;
      }
      return true;
    }],
    loadChildren: () =>
      import('./modules/client/client.module').then(m => m.ClientModule)
  },
  {
    path: ENTITY_MANAGE,
    canActivate: [() => {
      const keycloak = inject(KeycloakService);
      if (!sessionStorage.getItem('hasLoggedIn')) {
        keycloak?.logout();
        return false;
      }
      return true;
    }],
    loadChildren: () =>
      import('./modules/entity-manage/entity-manage.module').then(m => m.EntityManageModule)
  },
  {
    path: ORGANIZATION_CHART,
    canActivate: [() => {
      const keycloak = inject(KeycloakService);
      if (!sessionStorage.getItem('hasLoggedIn')) {
        keycloak?.logout();
        return false;
      }
      return true;
    }],
    loadChildren: () =>
      import('./modules/organization-chart/organization-chart.module').then(m => m.OrganizationChartModule)
  }
];
