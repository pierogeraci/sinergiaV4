import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';

// modules
import { ClientRoutingModule } from './client-routing.module';
import {AngularMaterialModule} from '../angular-material/angular-material.module';

// settings
import {DEFAULT_IMPORTS} from '../shared/models/imports';

// components
import { ClientComponent } from './client.component';
import {WidgetHeaderComponent} from '../shared/components/widget-header/widget-header.component';
import {WidgetHomeComponent} from './components/widget-home/widget-home.component';
import {WidgetFooterComponent} from '../shared/components/widget-footer/widget-footer.component';
import {WidgetMainMenuComponent} from '../shared/components/widget-main-menu/widget-main-menu.component';
import {WidgetAppsListComponent} from './components/widget-apps-list/widget-apps-list.component';
import {WidgetSecondHeaderComponent} from '../shared/components/widget-second-header/widget-second-header.component';
import { WidgetRulesFormComponent } from './components/widget-rules-form/widget-rules-form.component';
import { WidgetRulesComponent } from './components/widget-rules-list/widget-rules-list.component';
import { WidgetFilterSearchComponent } from '../shared/components/widget-filter-search/widget-filter-search.component';
import { WidgetRuleTestDialogComponent } from './components/widget-rule-test-dialog/widget-rule-test-dialog.component';
import { WidgetIntegrationKeysListComponent } from './components/widget-integration-keys-list/widget-integration-keys-list.component';
import { WidgetIntegrationKeyFormComponent } from './components/widget-integration-key-form/widget-integration-key-form.component';
import { WidgetIntegrationKeyIssuedDialogComponent } from './components/widget-integration-key-issued-dialog/widget-integration-key-issued-dialog.component';



@NgModule({
  declarations: [
    ClientComponent,
    WidgetHomeComponent,
    WidgetAppsListComponent,
    WidgetRulesFormComponent,
    WidgetRulesComponent,
    WidgetRuleTestDialogComponent,
    WidgetIntegrationKeysListComponent,
    WidgetIntegrationKeyFormComponent
  ],
  imports: [
    ClientRoutingModule,
    WidgetHeaderComponent,
    WidgetFooterComponent,
    WidgetSecondHeaderComponent,
    WidgetMainMenuComponent,
    AngularMaterialModule,
    WidgetFilterSearchComponent,
    WidgetIntegrationKeyIssuedDialogComponent,
    ...DEFAULT_IMPORTS
  ]
})
export class ClientModule { }
