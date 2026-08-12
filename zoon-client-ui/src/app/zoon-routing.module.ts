import {NgModule} from '@angular/core';
import {Routes, RouterModule} from '@angular/router';
import {AUTH_PATH, ROOT_PATH, SETTINGS_PATH} from './config/config';
import {IsAuthGuard} from './services/guards/is-auth.guard';

const routes: Routes = [
  { path: ROOT_PATH,
    canActivate: [IsAuthGuard],
    loadChildren: () => import('./modules/zoon-client/zoon-client.module')
      .then(m => m.ZoonClientModule) },
  { path: AUTH_PATH,
    loadChildren: () => import('./modules/zoon-authentication/zoon-authentication.module')
      .then( m => m.ZoonAuthenticationModule)},
  { path: SETTINGS_PATH,
    canActivate: [IsAuthGuard],
    loadChildren: () => import('./modules/zoon-settings/zoon-settings.module')
      .then( m => m.ZoonSettingsModule)},
  { path: '**', redirectTo: '' }
];

@NgModule({
  imports: [RouterModule.forRoot(routes, {onSameUrlNavigation: 'reload', enableTracing: false})],
  exports: [RouterModule]
})
export class ZoonRoutingModule { }
