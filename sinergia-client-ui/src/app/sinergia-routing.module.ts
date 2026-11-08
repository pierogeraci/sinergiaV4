import {NgModule} from '@angular/core';
import {Routes, RouterModule} from '@angular/router';
import {AUTH_PATH, ROOT_PATH, SETTINGS_PATH} from './config/config';
import {IsAuthGuard} from './services/guards/is-auth.guard';

const routes: Routes = [
  { path: ROOT_PATH,
    canActivate: [IsAuthGuard],
    loadChildren: () => import('./modules/sinergia-client/sinergia-client.module')
      .then(m => m.SinergiaClientModule) },
  { path: AUTH_PATH,
    loadChildren: () => import('./modules/sinergia-authentication/sinergia-authentication.module')
      .then( m => m.SinergiaAuthenticationModule)},
  { path: SETTINGS_PATH,
    canActivate: [IsAuthGuard],
    loadChildren: () => import('./modules/sinergia-settings/sinergia-settings.module')
      .then( m => m.SinergiaSettingsModule)},
  { path: '**', redirectTo: '' }
];

@NgModule({
  imports: [RouterModule.forRoot(routes, {onSameUrlNavigation: 'reload', enableTracing: false})],
  exports: [RouterModule]
})
export class SinergiaRoutingModule { }
