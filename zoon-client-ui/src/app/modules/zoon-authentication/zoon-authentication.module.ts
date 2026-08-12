import {NgModule} from '@angular/core';
import {CommonModule } from '@angular/common';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';

// Modules
import {ZoonAuthenticationRoutingModule} from './zoon-authentication-routing.module';
import {ZoonTranslateForChildsModule} from '../zoon-translate-for-childs/zoon-translate-for-childs.module';
import {ZoonAngularMaterialModule} from '../zoon-angular-material/zoon-angular-material.module';
import {RecaptchaModule} from 'ng-recaptcha';

// containers
import {ZoonAuthenticationComponent} from './containers/zoon-authentication/zoon-authentication.component';

// components
import {ZoonWidgetLoginComponent} from './components/zoon-widget-login/zoon-widget-login.component';
import {ZoonWidgetForgotPasswordComponent} from './components/zoon-widget-forgot-password/zoon-widget-forgot-password.component';
import {ZoonWidgetWelcomeComponent} from './components/zoon-widget-welcome/zoon-widget-welcome.component';
import {ZoonWidgetRecaptchaComponent} from './components/zoon-widget-recaptcha/zoon-widget-recaptcha.component';
import {ZoonWidgetChangePasswordComponent} from './components/zoon-widget-change-password/zoon-widget-change-password.component';
import {ZoonAuthenticationPathService} from './services/zoon-authentication-path.service';
import {ZoonAuthenticationHttpService} from './services/zoon-authentication-http.service';
import {ZoonRecoveryPasswordComponent} from './components/zoon-recovery-password/zoon-recovery-password.component';
import {ZoonCommonModule} from "../zoon-common/zoon-common.module";


@NgModule({
  declarations: [
    ZoonAuthenticationComponent,
    ZoonWidgetLoginComponent,
    ZoonWidgetWelcomeComponent,
    ZoonWidgetForgotPasswordComponent,
    ZoonWidgetRecaptchaComponent,
    ZoonWidgetChangePasswordComponent,
    ZoonRecoveryPasswordComponent
  ],
    imports: [
        CommonModule,
        FormsModule,
        ReactiveFormsModule,
        RecaptchaModule,
        ZoonTranslateForChildsModule,
        ZoonAuthenticationRoutingModule,
        ZoonAngularMaterialModule,
        ZoonCommonModule
    ],
  providers: [
    ZoonAuthenticationPathService,
    ZoonAuthenticationHttpService
  ]
})
export class ZoonAuthenticationModule { }
