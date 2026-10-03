import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';

// settings
import {
  APPS_LIST_PATH,
  HOME_PATH,
  ROOT_PATH,
  RULE_FORM_PATH,
  RULE_ID_FORM_PATH,
  RULES_LIST_PATH
} from '../shared/models/settings';

// component
import { ClientComponent } from './client.component';
import {WidgetHomeComponent} from './components/widget-home/widget-home.component';
import {WidgetAppsListComponent} from './components/widget-apps-list/widget-apps-list.component';
import { WidgetRulesFormComponent } from './components/widget-rules-form/widget-rules-form.component';
import { WidgetRulesComponent } from './components/widget-rules-list/widget-rules-list.component';

const routes: Routes = [{
  path: ROOT_PATH, component: ClientComponent,
  children: [
    {path: HOME_PATH, component: WidgetHomeComponent},
    {path: APPS_LIST_PATH, component: WidgetAppsListComponent},
    {path: RULES_LIST_PATH, component: WidgetRulesComponent },
    {path: RULE_FORM_PATH, component: WidgetRulesFormComponent },
    {path: RULE_ID_FORM_PATH, component: WidgetRulesFormComponent },
    {path: ROOT_PATH, redirectTo: HOME_PATH, pathMatch: 'full'}
  ]
}];

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule]
})
export class ClientRoutingModule { }
