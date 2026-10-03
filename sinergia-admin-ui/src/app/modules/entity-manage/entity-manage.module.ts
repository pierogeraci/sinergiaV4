import { NgModule } from '@angular/core';
import { WidgetFilterSearchComponent } from '../shared/components/widget-filter-search/widget-filter-search.component';

// componets
import {WidgetEntityFormComponent} from './components/widget-entity-form/widget-entity-form.component';
import {WidgetPropertyFormComponent} from './components/widget-property-form/widget-property-form.component';
import {WidgetHeaderComponent} from '../shared/components/widget-header/widget-header.component';
import {EntityManageComponent} from './entity-manage.component';
import {EntitiesMenuComponent} from './components/entities-menu/entities-menu.component';
import {WidgetFooterComponent} from '../shared/components/widget-footer/widget-footer.component';
import {WidgetMainMenuComponent} from '../shared/components/widget-main-menu/widget-main-menu.component';
import {WidgetContentsFormComponent} from './components/widget-contents-form/widget-contents-form.component';
import {WidgetIconInfoComponent} from './components/widget-entity-form/components/widget-icon-info/widget-icon-info.component';
import {WidgetSecondHeaderComponent} from '../shared/components/widget-second-header/widget-second-header.component';
import { WidgetPermissionsFormComponent } from './components/widget-permissions-form/widget-permissions-form.component';
import { WidgetActionsFormComponent } from './components/widget-actions-form/widget-actions-form.component';
import { WidgetJobFormComponent } from './components/widget-job-form/widget-job-form.component';
import { WidgetPolicyFormComponent } from './components/widget-policies-form/widget-policies-form.component';
import { WidgetWorkflowFormComponent } from './components/widget-workflow-form/widget-workflow-form.component';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import {WidgetEntitiesListComponent} from './components/widget-entities-list/widget-entities-list.component';
import {
  WidgetStructuredPropertyFormComponent
} from './components/widget-structured-property-form/widget-structured-property-form.component';
import {
  WidgetSelectPropertyTypeComponent
} from './components/entities-menu/components/widget-select-property-type/widget-select-property-type.component';
import {WidgetLayoutFormComponent} from './components/widget-layout-form/widget-layout-form.component';

  // modules
import {EntityManageRoutingModule} from './entity-manage-routing.module';
import {AngularMaterialModule} from '../angular-material/angular-material.module';
import {CommonModule} from '@angular/common';
import {TranslateModule} from '@ngx-translate/core';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';
import {
  WidgetInsertNewAccordionComponent
} from './components/widget-layout-form/components/widget-insert-new-accordion/widget-insert-new-accordion.component';
import {DragDropModule} from '@angular/cdk/drag-drop';

@NgModule({
  declarations: [
    EntityManageComponent,
    WidgetEntityFormComponent,
    WidgetPropertyFormComponent,
    EntitiesMenuComponent,
    WidgetContentsFormComponent,
    WidgetPermissionsFormComponent,
    WidgetActionsFormComponent,
    WidgetJobFormComponent,
    WidgetPolicyFormComponent,
    WidgetWorkflowFormComponent,
    WidgetIconInfoComponent,
    WidgetLayoutFormComponent,
    WidgetEntitiesListComponent,
    WidgetStructuredPropertyFormComponent,
    WidgetSelectPropertyTypeComponent,
    WidgetInsertNewAccordionComponent],
  imports: [
    DragDropModule,
    EntityManageRoutingModule,
    WidgetHeaderComponent,
    WidgetFooterComponent,
    WidgetMainMenuComponent,
    MatTooltipModule,
    MatProgressSpinnerModule,
    TranslateModule,
    WidgetSecondHeaderComponent,
    CommonModule,
    ReactiveFormsModule,
    FormsModule,
    TranslateModule,
    AngularMaterialModule,
    // NgxMonacoEditorComponent,
    WidgetFilterSearchComponent
  ]
})
export class EntityManageModule { }
