import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import {MatMenu, MatMenuItem, MatMenuTrigger} from '@angular/material/menu';

// setting
import {DEFAULT_IMPORTS} from '../shared/models/imports';

// components
import {WidgetHeaderComponent} from '../shared/components/widget-header/widget-header.component';
import {WidgetFooterComponent} from '../shared/components/widget-footer/widget-footer.component';
import {WidgetSecondHeaderComponent} from '../shared/components/widget-second-header/widget-second-header.component';
import {WidgetMainMenuComponent} from '../shared/components/widget-main-menu/widget-main-menu.component';
import {OrganizationChartComponent} from './organization-chart.component';

// modules
import {OrganizationChartRoutingModule} from './organization-chart-routing.module';
import {
  WidgetOrganizationChartHomeComponent
} from './components/widget-organization-chart-home/widget-organization-chart-home.component';
import {WidgetGroupFormComponent} from './components/widget-group-form/widget-group-form.component';
import {WidgetRoleFormComponent} from './components/widget-role-form/widget-role-form.component';
import {WidgetUserFormComponent} from './components/widget-user-form/widget-user-form.component';
import {WidgetProfileFormComponent} from './components/widget-profile-form/widget-profile-form.component';
import {WidgetUsersListComponent} from './components/widget-users-list/widget-users-list.component';
import {WidgetFilterSearchComponent} from '../shared/components/widget-filter-search/widget-filter-search.component';
import {OrganizationChartMenuComponent} from './components/organization-chart-menu/organization-chart-menu.component';
import {
  WidgetApplicationRoleFormComponent
} from './components/widget-application-role-form/widget-application-role-form.component';
import {
  WidgetApplicationRolesListComponent
} from './components/widget-application-roles-list/widget-application-roles-list.component';
import {AngularMaterialModule} from '../angular-material/angular-material.module';
import {
  WidgetResetPasswordComponent
} from './components/widget-user-form/components/widget-reset-password/widget-reset-password.component';


@NgModule({
  declarations: [OrganizationChartComponent,
    WidgetOrganizationChartHomeComponent,
    WidgetGroupFormComponent,
    WidgetRoleFormComponent,
    WidgetUserFormComponent,
    WidgetResetPasswordComponent,
    WidgetProfileFormComponent,
    WidgetUsersListComponent,
    OrganizationChartMenuComponent,
    WidgetApplicationRoleFormComponent,
    WidgetApplicationRolesListComponent],
  imports: [
    OrganizationChartRoutingModule,
    CommonModule,
    WidgetHeaderComponent,
    WidgetFooterComponent,
    WidgetSecondHeaderComponent,
    WidgetMainMenuComponent,
    WidgetFilterSearchComponent,
    ...DEFAULT_IMPORTS,
    MatMenuTrigger,
    MatMenu,
    MatMenuItem,
    AngularMaterialModule
  ]
})
export class OrganizationChartModule { }
