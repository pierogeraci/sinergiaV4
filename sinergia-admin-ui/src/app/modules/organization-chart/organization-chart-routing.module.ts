import {NgModule} from '@angular/core';
import {RouterModule, Routes} from '@angular/router';

// settings
import {
  APPLICATION_ROLE_FORM_PATH,
  APPLICATION_ROLE_ID_FORM_PATH,
  APPLICATION_ROLE_LIST_PATH,
  GROUP_FORM_PATH,
  GROUP_ID_FORM_PATH,
  HOME_PATH,
  PROFILE_FORM_PATH,
  PROFILE_ID_FORM_PATH,
  ROLE_FORM_PATH,
  ROLE_ID_FORM_PATH,
  ROOT_PATH,
  USER_FORM_PATH,
  USER_ID_FORM_PATH,
  USER_LIST_PATH
} from '../shared/models/settings';

// component
import {OrganizationChartComponent} from './organization-chart.component';
import {
  WidgetOrganizationChartHomeComponent
} from './components/widget-organization-chart-home/widget-organization-chart-home.component';
import {WidgetGroupFormComponent} from './components/widget-group-form/widget-group-form.component';
import {WidgetRoleFormComponent} from './components/widget-role-form/widget-role-form.component';
import {WidgetUserFormComponent} from './components/widget-user-form/widget-user-form.component';
import {WidgetProfileFormComponent} from './components/widget-profile-form/widget-profile-form.component';
import {WidgetUsersListComponent} from './components/widget-users-list/widget-users-list.component';
import {
  WidgetApplicationRoleFormComponent
} from './components/widget-application-role-form/widget-application-role-form.component';
import {
  WidgetApplicationRolesListComponent
} from './components/widget-application-roles-list/widget-application-roles-list.component';

const routes: Routes = [{
  path: ROOT_PATH, component: OrganizationChartComponent,
  children: [
    {path: HOME_PATH, component: WidgetOrganizationChartHomeComponent},
    {path: GROUP_FORM_PATH, component: WidgetGroupFormComponent},
    {path: GROUP_ID_FORM_PATH, component: WidgetGroupFormComponent},
    {path: ROLE_FORM_PATH, component: WidgetRoleFormComponent},
    {path: ROLE_ID_FORM_PATH, component: WidgetRoleFormComponent},
    {path: USER_FORM_PATH, component: WidgetUserFormComponent},
    {path: USER_ID_FORM_PATH, component: WidgetUserFormComponent},
    {path: USER_LIST_PATH, component: WidgetUsersListComponent},
    {path: PROFILE_ID_FORM_PATH, component: WidgetProfileFormComponent},
    {path: PROFILE_FORM_PATH, component: WidgetProfileFormComponent},
    {path: APPLICATION_ROLE_FORM_PATH, component: WidgetApplicationRoleFormComponent},
    {path: APPLICATION_ROLE_ID_FORM_PATH, component: WidgetApplicationRoleFormComponent},
    {path: APPLICATION_ROLE_LIST_PATH, component: WidgetApplicationRolesListComponent},
    {path: ROOT_PATH, redirectTo: HOME_PATH, pathMatch: 'full'}
  ]
}];

WidgetApplicationRoleFormComponent

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule]
})
export class OrganizationChartRoutingModule {
}
