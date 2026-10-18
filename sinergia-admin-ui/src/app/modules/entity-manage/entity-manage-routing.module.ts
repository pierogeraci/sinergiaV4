import {NgModule} from '@angular/core';
import {RouterModule, Routes} from '@angular/router';

// settings
import {
  ACTION_FORM_ID_FORM_PATH,
  CONTENT_FORM_PATH,
  ENTITY_FORM_PATH,
  ENTITY_ID_FORM_PATH,
  ENTITY_LIST_PATH,
  JOB_FORM_PATH,
  JOB_ID_FORM_PATH,
  SIMPLE_PROPERTY_FORM_PATH,
  ACTION_FORM_PATH,
  SIMPLE_PROPERTY_ID_FORM_PATH,
  SYSTEM_ACTION_FORM_ID_FORM_PATH,
  SYSTEM_JOB_FORM_ID_FORM_PATH,
  SYSTEM_SIMPLE_PROPERTY_ID_FORM_PATH,
  WORKFLOW_FORM_PATH,
  WORKFLOW_ID_FORM_PATH,
  ROOT_PATH,
  PERMISSION_FORM_PATH,
  PERMISSION_ID_FORM_PATH,
  CONTENT_ID_FORM_PATH,
  SYSTEM_CONTENT_ID_FORM_PATH,
  SYSTEM_WORKFLOW_ID_FORM_PATH,
  SYSTEM_PERMISSION_ID_FORM_PATH,
  STRUCTURED_PROPERTY_FORM_PATH,
  STRUCTURED_PROPERTY_ID_FORM_PATH,
  SYSTEM_STRUCTURED_PROPERTY_ID_FORM_PATH,
  SUB_SIMPLE_PROPERTY_FORM_PATH,
  SUB_SIMPLE_PROPERTY_ID_FORM_PATH,
  POLICY_FORM_PATH,
  POLICY_ID_FORM_PATH,
  SYSTEM_POLICY_ID_FORM_PATH,
  LAYOUT_FORM_PATH,
  LAYOUT_FORM_ID_FORM_PATH
} from '../shared/models/settings';

// component
import {WidgetEntityFormComponent} from './components/widget-entity-form/widget-entity-form.component';
import {WidgetPropertyFormComponent} from './components/widget-property-form/widget-property-form.component';
import {EntityManageComponent} from './entity-manage.component';
import {WidgetContentsFormComponent} from './components/widget-contents-form/widget-contents-form.component';
import {WidgetPermissionsFormComponent} from './components/widget-permissions-form/widget-permissions-form.component';
import {WidgetActionsFormComponent} from './components/widget-actions-form/widget-actions-form.component';
import {WidgetPolicyFormComponent} from './components/widget-policies-form/widget-policies-form.component';
import {WidgetWorkflowFormComponent} from './components/widget-workflow-form/widget-workflow-form.component';
import {WidgetEntitiesListComponent} from './components/widget-entities-list/widget-entities-list.component';
import {WidgetJobFormComponent} from './components/widget-job-form/widget-job-form.component';
import {
  WidgetStructuredPropertyFormComponent
} from './components/widget-structured-property-form/widget-structured-property-form.component';
import {WidgetLayoutFormComponent} from './components/widget-layout-form/widget-layout-form.component';
import {unsavedChangesGuard} from './utils/unsaved-changes.guard';

const routes: Routes = [{
  path: ROOT_PATH, component: EntityManageComponent,
  children: [
    {path: ENTITY_FORM_PATH, component: WidgetEntityFormComponent},
    {path: ENTITY_ID_FORM_PATH, component: WidgetEntityFormComponent},
    {path: ENTITY_LIST_PATH, component: WidgetEntitiesListComponent},
    {path: SIMPLE_PROPERTY_FORM_PATH, component: WidgetPropertyFormComponent},
    {path: SIMPLE_PROPERTY_ID_FORM_PATH, component: WidgetPropertyFormComponent},
    {path: SIMPLE_PROPERTY_FORM_PATH, component: WidgetPropertyFormComponent},
    {path: SUB_SIMPLE_PROPERTY_FORM_PATH, component: WidgetPropertyFormComponent},
    {path: SUB_SIMPLE_PROPERTY_ID_FORM_PATH, component: WidgetPropertyFormComponent},
    {path: STRUCTURED_PROPERTY_FORM_PATH, component: WidgetStructuredPropertyFormComponent},
    {path: STRUCTURED_PROPERTY_ID_FORM_PATH, component: WidgetStructuredPropertyFormComponent},
    {path: SYSTEM_STRUCTURED_PROPERTY_ID_FORM_PATH, component: WidgetStructuredPropertyFormComponent},
    {path: SYSTEM_SIMPLE_PROPERTY_ID_FORM_PATH, component: WidgetPropertyFormComponent},
    {path: CONTENT_FORM_PATH, component: WidgetContentsFormComponent},
    {path: CONTENT_ID_FORM_PATH, component: WidgetContentsFormComponent},
    {path: CONTENT_ID_FORM_PATH, component: WidgetContentsFormComponent},
    {path: SYSTEM_CONTENT_ID_FORM_PATH, component: WidgetContentsFormComponent},
    {path: ACTION_FORM_PATH, component: WidgetActionsFormComponent},
    {path: ACTION_FORM_ID_FORM_PATH, component: WidgetActionsFormComponent},
    {path: SYSTEM_ACTION_FORM_ID_FORM_PATH, component: WidgetActionsFormComponent},
    {path: JOB_FORM_PATH, component: WidgetJobFormComponent},
    {path: JOB_ID_FORM_PATH, component: WidgetJobFormComponent},
    {path: SYSTEM_JOB_FORM_ID_FORM_PATH, component: WidgetJobFormComponent},
    {path: WORKFLOW_FORM_PATH, component: WidgetWorkflowFormComponent},
    {path: WORKFLOW_ID_FORM_PATH, component: WidgetWorkflowFormComponent},
    {path: SYSTEM_WORKFLOW_ID_FORM_PATH, component: WidgetWorkflowFormComponent},
    {path: PERMISSION_FORM_PATH, component: WidgetPermissionsFormComponent},
    {path: PERMISSION_ID_FORM_PATH, component: WidgetPermissionsFormComponent},
    {path: SYSTEM_PERMISSION_ID_FORM_PATH, component: WidgetPermissionsFormComponent},
    {path: POLICY_FORM_PATH, component: WidgetPolicyFormComponent},
    {path: POLICY_ID_FORM_PATH, component: WidgetPolicyFormComponent},
    {path: SYSTEM_POLICY_ID_FORM_PATH, component: WidgetPolicyFormComponent},
    {path: LAYOUT_FORM_PATH, component: WidgetLayoutFormComponent, canDeactivate: [unsavedChangesGuard]},
    {path: LAYOUT_FORM_ID_FORM_PATH, component: WidgetLayoutFormComponent, canDeactivate: [unsavedChangesGuard]},
    {path: '', redirectTo: SIMPLE_PROPERTY_FORM_PATH, pathMatch: 'full'} // todo verificare

  ]
}];

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule]
})
export class EntityManageRoutingModule {
}
