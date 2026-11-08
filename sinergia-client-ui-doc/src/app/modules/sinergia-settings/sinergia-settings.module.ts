import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';

// Modules
import {SinergiaSettingsRoutingModule} from './sinergia-settings-routing.module';
import {SinergiaTranslateForChildsModule} from '../sinergia-translate-for-childs/sinergia-translate-for-childs.module';
import {SinergiaAngularMaterialModule} from '../sinergia-angular-material/sinergia-angular-material.module';
import {SinergiaCommonModule} from '../sinergia-common/sinergia-common.module';
import {SinergiaClientModule} from '../sinergia-client/sinergia-client.module';

// containers
import {SinergiaSettingsComponent} from './containers/sinergia-settings/sinergia-settings.component';

// widgets
import {SinergiaWidgetUserProfileSettingsComponent} from './components/sinergia-widget-user-profile-settings/sinergia-widget-user-profile-settings.component';
import {SinergiaWidgetTagSettingsComponent} from './components/sinergia-widget-tag-settings/sinergia-widget-tag-settings.component';
import {SinergiaWidgetNotificationsSettingsComponent} from './components/sinergia-widget-notifications-settings/sinergia-widget-notifications-settings.component';
import {SinergiaWidgetGeneralSettingsComponent} from './components/sinergia-widget-general-settings/sinergia-widget-general-settings.component';
import {SinergiaSettingsPathService} from './services/sinergia-settings-path.service';
import {SinergiaSettingsHttpService} from './services/sinergia-settings-http.service';
import { SinergiaNewTagComponent } from './components/sinergia-widget-tag-settings/sinergia-new-tag/sinergia-new-tag.component';
import { SinergiaWidgetChangePasswordSettingsComponent } from './components/sinergia-widget-change-password-settings/sinergia-widget-change-password-settings.component';

@NgModule({
  declarations: [
    SinergiaSettingsComponent,
    SinergiaWidgetUserProfileSettingsComponent,
    SinergiaWidgetTagSettingsComponent,
    SinergiaWidgetNotificationsSettingsComponent,
    SinergiaWidgetGeneralSettingsComponent,
    SinergiaNewTagComponent,
    SinergiaWidgetChangePasswordSettingsComponent
  ],
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    SinergiaTranslateForChildsModule,
    SinergiaAngularMaterialModule,
    SinergiaSettingsRoutingModule,
    SinergiaCommonModule,
    SinergiaClientModule
  ],
  providers: [
    SinergiaSettingsPathService,
    SinergiaSettingsHttpService
  ]
})
export class SinergiaSettingsModule { }
