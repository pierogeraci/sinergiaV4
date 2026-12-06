import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {RouterModule, Routes} from '@angular/router';

// containers
import {SinergiaSettingsComponent} from './containers/sinergia-settings/sinergia-settings.component';

// widgets
import {SinergiaWidgetUserProfileSettingsComponent} from './components/sinergia-widget-user-profile-settings/sinergia-widget-user-profile-settings.component';
import {SinergiaWidgetTagSettingsComponent} from './components/sinergia-widget-tag-settings/sinergia-widget-tag-settings.component';
import {SinergiaWidgetNotificationsSettingsComponent} from './components/sinergia-widget-notifications-settings/sinergia-widget-notifications-settings.component';
import {SinergiaWidgetGeneralSettingsComponent} from './components/sinergia-widget-general-settings/sinergia-widget-general-settings.component';

// const
import {
  GENERAL_PATH_ID,
  USER_PROFILE_PATH_ID,
  NOTIFICATION_PATH_ID,
  TAG_PATH_ID,
  CHANGE_PASSWORD_PATH_ID
} from './config/config';
import {SinergiaWidgetChangePasswordSettingsComponent} from "./components/sinergia-widget-change-password-settings/sinergia-widget-change-password-settings.component";

const routes: Routes = [
  {
    path: '', component: SinergiaSettingsComponent,
    children: [
      { path: GENERAL_PATH_ID, component: SinergiaWidgetGeneralSettingsComponent },
      { path: USER_PROFILE_PATH_ID, component: SinergiaWidgetUserProfileSettingsComponent },
      { path: CHANGE_PASSWORD_PATH_ID, component: SinergiaWidgetChangePasswordSettingsComponent },
      { path: NOTIFICATION_PATH_ID, component: SinergiaWidgetNotificationsSettingsComponent },
      { path: TAG_PATH_ID, component: SinergiaWidgetTagSettingsComponent }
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
export class SinergiaSettingsRoutingModule { }
