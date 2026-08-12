import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {RouterModule, Routes} from '@angular/router';

// containers
import {ZoonSettingsComponent} from './containers/zoon-settings/zoon-settings.component';

// widgets
import {ZoonWidgetUserProfileSettingsComponent} from './components/zoon-widget-user-profile-settings/zoon-widget-user-profile-settings.component';
import {ZoonWidgetTagSettingsComponent} from './components/zoon-widget-tag-settings/zoon-widget-tag-settings.component';
import {ZoonWidgetNotificationsSettingsComponent} from './components/zoon-widget-notifications-settings/zoon-widget-notifications-settings.component';
import {ZoonWidgetGeneralSettingsComponent} from './components/zoon-widget-general-settings/zoon-widget-general-settings.component';

// const
import {
  GENERAL_PATH_ID,
  USER_PROFILE_PATH_ID,
  NOTIFICATION_PATH_ID,
  TAG_PATH_ID,
  CHANGE_PASSWORD_PATH_ID
} from './config/config';
import {ZoonWidgetChangePasswordSettingsComponent} from "./components/zoon-widget-change-password-settings/zoon-widget-change-password-settings.component";

const routes: Routes = [
  {
    path: '', component: ZoonSettingsComponent,
    children: [
      { path: GENERAL_PATH_ID, component: ZoonWidgetGeneralSettingsComponent },
      { path: USER_PROFILE_PATH_ID, component: ZoonWidgetUserProfileSettingsComponent },
      { path: CHANGE_PASSWORD_PATH_ID, component: ZoonWidgetChangePasswordSettingsComponent },
      { path: NOTIFICATION_PATH_ID, component: ZoonWidgetNotificationsSettingsComponent },
      { path: TAG_PATH_ID, component: ZoonWidgetTagSettingsComponent }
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
export class ZoonSettingsRoutingModule { }
