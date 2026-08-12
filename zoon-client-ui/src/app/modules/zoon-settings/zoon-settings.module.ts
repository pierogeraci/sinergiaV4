import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';

// Modules
import {ZoonSettingsRoutingModule} from './zoon-settings-routing.module';
import {ZoonTranslateForChildsModule} from '../zoon-translate-for-childs/zoon-translate-for-childs.module';
import {ZoonAngularMaterialModule} from '../zoon-angular-material/zoon-angular-material.module';
import {ZoonCommonModule} from '../zoon-common/zoon-common.module';
import {ZoonClientModule} from '../zoon-client/zoon-client.module';

// containers
import {ZoonSettingsComponent} from './containers/zoon-settings/zoon-settings.component';

// widgets
import {ZoonWidgetUserProfileSettingsComponent} from './components/zoon-widget-user-profile-settings/zoon-widget-user-profile-settings.component';
import {ZoonWidgetTagSettingsComponent} from './components/zoon-widget-tag-settings/zoon-widget-tag-settings.component';
import {ZoonWidgetNotificationsSettingsComponent} from './components/zoon-widget-notifications-settings/zoon-widget-notifications-settings.component';
import {ZoonWidgetGeneralSettingsComponent} from './components/zoon-widget-general-settings/zoon-widget-general-settings.component';
import {ZoonSettingsPathService} from './services/zoon-settings-path.service';
import {ZoonSettingsHttpService} from './services/zoon-settings-http.service';
import { ZoonNewTagComponent } from './components/zoon-widget-tag-settings/zoon-new-tag/zoon-new-tag.component';
import { ZoonWidgetChangePasswordSettingsComponent } from './components/zoon-widget-change-password-settings/zoon-widget-change-password-settings.component';

@NgModule({
  declarations: [
    ZoonSettingsComponent,
    ZoonWidgetUserProfileSettingsComponent,
    ZoonWidgetTagSettingsComponent,
    ZoonWidgetNotificationsSettingsComponent,
    ZoonWidgetGeneralSettingsComponent,
    ZoonNewTagComponent,
    ZoonWidgetChangePasswordSettingsComponent
  ],
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    ZoonTranslateForChildsModule,
    ZoonAngularMaterialModule,
    ZoonSettingsRoutingModule,
    ZoonCommonModule,
    ZoonClientModule
  ],
  providers: [
    ZoonSettingsPathService,
    ZoonSettingsHttpService
  ]
})
export class ZoonSettingsModule { }
