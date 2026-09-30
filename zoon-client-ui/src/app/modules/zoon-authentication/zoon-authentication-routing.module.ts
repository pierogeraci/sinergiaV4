import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {RouterModule, Routes} from '@angular/router';

// containers
import {ZoonAuthenticationComponent} from './containers/zoon-authentication/zoon-authentication.component';

// components
import {ZoonWidgetLoginComponent} from './components/zoon-widget-login/zoon-widget-login.component';
import {ZoonRecoveryPasswordComponent} from './components/zoon-recovery-password/zoon-recovery-password.component';
import {ZoonWidgetChangePasswordComponent} from './components/zoon-widget-change-password/zoon-widget-change-password.component';

// consts
import {CHANGE_PASSW_PATH, LOGIN_PATH} from '../../config/config';

const routes: Routes = [
  {
    path: '', component: ZoonAuthenticationComponent,
    children: [
      {path: LOGIN_PATH, component: ZoonWidgetLoginComponent}
    ]
  },
  {path: 'recovery-password/:id', component: ZoonRecoveryPasswordComponent},
  {path: CHANGE_PASSW_PATH, component: ZoonWidgetChangePasswordComponent}
];

@NgModule({
  declarations: [],
  imports: [
    CommonModule,
    RouterModule.forChild(routes)
  ],
  exports: [RouterModule]
})
export class ZoonAuthenticationRoutingModule { }
