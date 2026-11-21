import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';

// settings
import {
  APPS_LIST_PATH,
  HOME_PATH,
  INTEGRATION_KEY_FORM_PATH,
  INTEGRATION_KEY_ID_FORM_PATH,
  INTEGRATION_KEYS_LIST_PATH,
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
import { WidgetIntegrationKeysListComponent } from './components/widget-integration-keys-list/widget-integration-keys-list.component';
import { WidgetIntegrationKeyFormComponent } from './components/widget-integration-key-form/widget-integration-key-form.component';

const routes: Routes = [{
  path: ROOT_PATH, component: ClientComponent,
  children: [
    {path: HOME_PATH, component: WidgetHomeComponent},
    {path: APPS_LIST_PATH, component: WidgetAppsListComponent},
    {path: RULES_LIST_PATH, component: WidgetRulesComponent },
    {path: RULE_FORM_PATH, component: WidgetRulesFormComponent },
    {path: RULE_ID_FORM_PATH, component: WidgetRulesFormComponent },
    {path: INTEGRATION_KEYS_LIST_PATH, component: WidgetIntegrationKeysListComponent },
    {path: INTEGRATION_KEY_FORM_PATH, component: WidgetIntegrationKeyFormComponent },
    {path: INTEGRATION_KEY_ID_FORM_PATH, component: WidgetIntegrationKeyFormComponent },
    {path: ROOT_PATH, redirectTo: HOME_PATH, pathMatch: 'full'}
  ]
}];

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule]
})
export class ClientRoutingModule { }
