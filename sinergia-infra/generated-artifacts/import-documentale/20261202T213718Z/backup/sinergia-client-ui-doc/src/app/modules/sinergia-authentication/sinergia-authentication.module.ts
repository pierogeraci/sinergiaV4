import {NgModule} from '@angular/core';
import {CommonModule } from '@angular/common';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';

// Modules
import {SinergiaAuthenticationRoutingModule} from './sinergia-authentication-routing.module';
import {SinergiaTranslateForChildsModule} from '../sinergia-translate-for-childs/sinergia-translate-for-childs.module';
import {SinergiaAngularMaterialModule} from '../sinergia-angular-material/sinergia-angular-material.module';
import {RecaptchaModule} from 'ng-recaptcha';

// containers
import {SinergiaAuthenticationComponent} from './containers/sinergia-authentication/sinergia-authentication.component';

// components
import {SinergiaWidgetLoginComponent} from './components/sinergia-widget-login/sinergia-widget-login.component';
import {SinergiaWidgetForgotPasswordComponent} from './components/sinergia-widget-forgot-password/sinergia-widget-forgot-password.component';
import {SinergiaWidgetWelcomeComponent} from './components/sinergia-widget-welcome/sinergia-widget-welcome.component';
import {SinergiaWidgetRecaptchaComponent} from './components/sinergia-widget-recaptcha/sinergia-widget-recaptcha.component';
import {SinergiaWidgetChangePasswordComponent} from './components/sinergia-widget-change-password/sinergia-widget-change-password.component';
import {SinergiaAuthenticationPathService} from './services/sinergia-authentication-path.service';
import {SinergiaAuthenticationHttpService} from './services/sinergia-authentication-http.service';
import {SinergiaRecoveryPasswordComponent} from './components/sinergia-recovery-password/sinergia-recovery-password.component';
import {SinergiaCommonModule} from "../sinergia-common/sinergia-common.module";


@NgModule({
  declarations: [
    SinergiaAuthenticationComponent,
    SinergiaWidgetLoginComponent,
    SinergiaWidgetWelcomeComponent,
    SinergiaWidgetForgotPasswordComponent,
    SinergiaWidgetRecaptchaComponent,
    SinergiaWidgetChangePasswordComponent,
    SinergiaRecoveryPasswordComponent
  ],
    imports: [
        CommonModule,
        FormsModule,
        ReactiveFormsModule,
        RecaptchaModule,
        SinergiaTranslateForChildsModule,
        SinergiaAuthenticationRoutingModule,
        SinergiaAngularMaterialModule,
        SinergiaCommonModule
    ],
  providers: [
    SinergiaAuthenticationPathService,
    SinergiaAuthenticationHttpService
  ]
})
export class SinergiaAuthenticationModule { }
