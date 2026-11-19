import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {RouterModule, Routes} from '@angular/router';

// containers
import {SinergiaAuthenticationComponent} from './containers/sinergia-authentication/sinergia-authentication.component';

// components
import {SinergiaWidgetLoginComponent} from './components/sinergia-widget-login/sinergia-widget-login.component';
import {SinergiaRecoveryPasswordComponent} from './components/sinergia-recovery-password/sinergia-recovery-password.component';
import {SinergiaWidgetChangePasswordComponent} from './components/sinergia-widget-change-password/sinergia-widget-change-password.component';

// consts
import {CHANGE_PASSW_PATH, LOGIN_PATH} from '../../config/config';

const routes: Routes = [
  {
    path: '', component: SinergiaAuthenticationComponent,
    children: [
      {path: LOGIN_PATH, component: SinergiaWidgetLoginComponent},
      {path: CHANGE_PASSW_PATH, component: SinergiaWidgetChangePasswordComponent},
      {path: 'recovery-password/:id', component: SinergiaRecoveryPasswordComponent}
    ]
  }
];

@NgModule({
  declarations: [],
  imports: [
    CommonModule,
    RouterModule.forChild(routes)
  ],
  exports: [RouterModule]
})
export class SinergiaAuthenticationRoutingModule { }
