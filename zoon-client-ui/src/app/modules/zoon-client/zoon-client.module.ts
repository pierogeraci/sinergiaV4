import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';

// modules
import {ZoonClientRoutingModule} from './zoon-client-routing.module';
import {ZoonAngularMaterialModule} from '../zoon-angular-material/zoon-angular-material.module';
import {ZoonTranslateForChildsModule} from '../zoon-translate-for-childs/zoon-translate-for-childs.module';
import {ZoonCommonModule} from '../zoon-common/zoon-common.module';
import {CKEditorModule} from '@ckeditor/ckeditor5-angular';

// containers
import {ZoonClientComponent} from './containers/zoon-client/zoon-client.component';
import {ZoonWorkplaceComponent} from './containers/zoon-workplace/zoon-workplace.component';
import {ZoonLookupCreateNewComponent} from './containers/zoon-lookup-create-new/zoon-lookup-create-new.component';

// widgets
import {ZoonWidgetEntityComponent} from './components/zoon-widget-entity/zoon-widget-entity.component';
import {ZoonWidgetMyProfileComponent} from './components/zoon-widget-my-profile/zoon-widget-my-profile.component';
import {ZoonWidgetTodoListComponent} from './components/zoon-widget-todo-list/zoon-widget-todo-list.component';
import {ZoonWidgetHistoryMyActivitiesComponent} from './components/zoon-widget-history-my-activities/zoon-widget-history-my-activities.component';
import {ZoonWidgetOthersPeopleActivitiesComponent} from './components/zoon-widget-others-people-activities/zoon-widget-others-people-activities.component';
import {ZoonWidgetNewsComponent} from './components/zoon-widget-news/zoon-widget-news.component';
import {ZoonSearchInputComponent} from './containers/zoon-client/components/zoon-search-input/zoon-search-input.component';
import {ZoonWidgetAdvancedSearchComponent} from './components/zoon-widget-advanced-search/zoon-widget-advanced-search.component';
import {ZoonWidgetAssignCollaboratorComponent} from './components/zoon-widget-item/components/zoon-widget-assign-collaborator/zoon-widget-assign-collaborator.component';
import {ZoonWidgetAppsListComponent} from './components/zoon-widget-apps-list/zoon-widget-apps-list.component';
import {ZoonWidgetAppLauncherComponent} from './components/zoon-widget-app-launcher/zoon-widget-app-launcher.component';
import {ZoonWidgetEditAppComponent} from './components/zoon-widget-edit-app/zoon-widget-edit-app.component';
import {ZoonWidgetNoteComponent} from './components/zoon-widget-note/zoon-widget-note.component';

// components
import {ZoonAssetPreviewComponent} from './components/zoon-widget-item/components/zoon-asset-preview/zoon-asset-preview.component';
import {ZoonCreateNewNoteComponent} from './components/zoon-widget-item/components/zoon-create-new-note/zoon-create-new-note.component';
import {ZoonFiltersComponent} from './components/zoon-widget-entity/components/zoon-filters/zoon-filters.component';
import {SinergiaFolderTreeComponent} from './components/zoon-widget-entity/components/zoon-folder-tree/zoon-folder-tree.component';
import {ZoonItemDetailsComponent} from './components/zoon-widget-item/components/zoon-item-details/zoon-item-details.component';
import {ZoonItemAssetsComponent} from './components/zoon-widget-item/components/zoon-item-assets/zoon-item-assets.component';
import {ZoonItemInfoAssetComponent} from './components/zoon-widget-item/components/zoon-item-info-asset/zoon-item-info-asset.component';
import {ZoonItemHistoryComponent} from './components/zoon-widget-item/components/zoon-item-history/zoon-item-history.component';
import {ZoonItemRelatedComponent} from './components/zoon-widget-item/components/zoon-item-related/zoon-item-related.component';
import {ZoonItemTagComponent} from './components/zoon-widget-item/components/zoon-item-tag/zoon-item-tag.component';
import {ZoonItemWorkflowChartComponent} from './components/zoon-widget-item/components/zoon-item-workflow-chart/zoon-item-workflow-chart.component';
import {SinergiaNotesAttachsComponent} from './components/zoon-widget-item/components/zoon-notes-attachs/zoon-notes-attachs.component';
import {ZoonWidgetItemComponent} from './components/zoon-widget-item/zoon-widget-item.component';
import {ZoonLookupAdvancedSearchComponent} from './containers/zoon-lookup-advanced-search/zoon-lookup-advanced-search.component';
import {ZoonItemAllrelatedComponent} from './components/zoon-widget-item/components/zoon-item-allrelated/zoon-item-allrelated.component';
import {ZoonAppEntitiesComponent} from './components/zoon-widget-edit-app/components/zoon-app-entities/zoon-app-entities.component';
import {ZoonAvailableEntitiesListComponent} from './components/zoon-widget-edit-app/components/zoon-available-entities-list/zoon-available-entities-list.component';
import {ZoonWidgetWorkplaceEntityComponent} from './components/zoon-workplace-entity/zoon-widget-workplace-entity.component';
import {SinergiaNoteEditorComponent} from './components/zoon-widget-note/components/zoon-note-editor/zoon-note-editor.component';
import {ZoonAddToItemComponent} from './components/zoon-widget-note/components/zoon-add-to-item/zoon-add-to-item.component';
import {ZoonRestoreVersionDialogComponent} from './components/zoon-widget-item/components/zoon-asset-preview/components/zoon-restore-version-dialog/zoon-restore-version-dialog.component';
import {ZoonWidgetNotePreviewComponent} from './components/zoon-widget-note/components/zoon-widget-note-preview/zoon-widget-note-preview.component';

// services
import {ZoonChartsRedrawService, ZoonClientHttpService, ZoonClientManageViewHeaderService, ZoonClientPathService, ZoonClientService} from './services';
import {ZoonWidgetTodoListPathService} from './components/zoon-widget-todo-list/services/zoon-widget-todo-list-path.service';
import {ZoonWidgetTodoListHttpService} from './components/zoon-widget-todo-list/services/zoon-widget-todo-list-http.service';
import {ZoonWidgetOthersPeopleActivitiesPathService} from './components/zoon-widget-others-people-activities/services/zoon-widget-others-people-activities-path.service';
import {ZoonWidgetOthersPeopleActivitiesHttpService} from './components/zoon-widget-others-people-activities/services/zoon-widget-others-people-activities-http.service';
import {ZoonWidgetItemPathService} from './components/zoon-widget-item/services/zoon-widget-item-path.service';
import {ZoonWidgetItemHttpService} from './components/zoon-widget-item/services/zoon-widget-item-http.service';
import {ZoonAssignPathService} from './components/zoon-widget-item/components/zoon-widget-assign-collaborator/services/zoon-assign-path.service';
import {ZoonAssignHttpService} from './components/zoon-widget-item/components/zoon-widget-assign-collaborator/services/zoon-assign-http.service';
import {SinergiaNotesAttachsService} from './components/zoon-widget-item/components/zoon-notes-attachs/services/zoon-notes-attachs.service';
import {SinergiaNotesAttachsHttpService} from './components/zoon-widget-item/components/zoon-notes-attachs/services/zoon-notes-attachs-http.service';
import {SinergiaTagsListsManageService} from './components/zoon-widget-item/components/zoon-item-tag/services/zoon-tags-lists-manage.service';
import {ZoonWidgetHistoryMyActivitiesPathService} from './components/zoon-widget-history-my-activities/services/zoon-widget-history-my-activities-path.service';
import {ZoonWidgetHistoryMyActivitiesHttpService} from './components/zoon-widget-history-my-activities/services/zoon-widget-history-my-activities-http.service';
import {ZoonWidgetEntityPathService} from './components/zoon-widget-entity/services/zoon-widget-entity-path.service';
import {ZoonWidgetEntityHttpService} from './components/zoon-widget-entity/services/zoon-widget-entity-http.service';
import {ZoonWidgetEntityService} from './components/zoon-widget-entity/services/zoon-widget-entity.service';
import {WidgetItemService} from './components/zoon-widget-item/services/widget-item.service';

// Pipes
import {ZoonColsManagerPipe} from './components/zoon-widget-entity/services/pipes/zoon-cols-manager.pipe';
import {SinergiaEntityColsPipe} from './components/zoon-widget-entity/services/pipes/zoon-entity-cols.pipe';
import {SinergiaEntityHeaderActionsPipe} from './components/zoon-widget-entity/services/pipes/zoon-entity-header-actions.pipe';

// external lib
import {GoogleChartsModule} from 'angular-google-charts';
import {MatChipsModule} from "@angular/material/chips";
@NgModule({
  declarations: [
    ZoonAssetPreviewComponent,
    ZoonClientComponent,
    ZoonCreateNewNoteComponent,
    ZoonFiltersComponent,
    SinergiaFolderTreeComponent,
    ZoonItemAllrelatedComponent,
    ZoonItemAssetsComponent,
    ZoonItemDetailsComponent,
    ZoonItemInfoAssetComponent,
    ZoonItemHistoryComponent,
    ZoonItemRelatedComponent,
    ZoonItemTagComponent,
    ZoonItemWorkflowChartComponent,
    ZoonLookupCreateNewComponent,
    SinergiaNotesAttachsComponent,
    ZoonSearchInputComponent,
    ZoonWidgetAdvancedSearchComponent,
    ZoonWidgetEntityComponent,
    ZoonWidgetItemComponent,
    ZoonWidgetMyProfileComponent,
    ZoonWidgetWorkplaceEntityComponent,
    ZoonWidgetNewsComponent,
    ZoonWidgetHistoryMyActivitiesComponent,
    ZoonWidgetOthersPeopleActivitiesComponent,
    ZoonWidgetTodoListComponent,
    ZoonWorkplaceComponent,
    ZoonColsManagerPipe,
    SinergiaEntityColsPipe,
    SinergiaEntityHeaderActionsPipe,
    ZoonLookupAdvancedSearchComponent,
    ZoonWidgetAssignCollaboratorComponent,
    ZoonWidgetAppsListComponent,
    ZoonWidgetAppLauncherComponent,
    ZoonAppEntitiesComponent,
    ZoonAvailableEntitiesListComponent,
    ZoonWidgetEditAppComponent,
    ZoonWidgetNoteComponent,
    SinergiaNoteEditorComponent,
    ZoonAddToItemComponent,
    ZoonWidgetNotePreviewComponent,
    ZoonRestoreVersionDialogComponent
  ],
  exports: [
    SinergiaEntityColsPipe
  ],
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    GoogleChartsModule,
    ZoonAngularMaterialModule,
    ZoonCommonModule,
    ZoonTranslateForChildsModule,
    CKEditorModule,
    ZoonClientRoutingModule,
    MatChipsModule
  ],
  providers: [
    ZoonClientPathService,
    ZoonClientManageViewHeaderService,
    ZoonClientHttpService,
    ZoonClientService,
    ZoonChartsRedrawService,
    ZoonWidgetTodoListPathService,
    ZoonWidgetTodoListHttpService,
    ZoonWidgetOthersPeopleActivitiesPathService,
    ZoonWidgetOthersPeopleActivitiesHttpService,
    ZoonWidgetItemPathService,
    ZoonWidgetItemHttpService,
    ZoonAssignPathService,
    ZoonAssignHttpService,
    SinergiaNotesAttachsHttpService,
    SinergiaNotesAttachsService,
    SinergiaTagsListsManageService,
    ZoonWidgetHistoryMyActivitiesPathService,
    ZoonWidgetHistoryMyActivitiesHttpService,
    ZoonWidgetEntityPathService,
    ZoonWidgetEntityHttpService,
    ZoonWidgetEntityService,
    WidgetItemService
  ]
})
export class ZoonClientModule { }
