import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';

// modules
import {SinergiaClientRoutingModule} from './sinergia-client-routing.module';
import {SinergiaAngularMaterialModule} from '../sinergia-angular-material/sinergia-angular-material.module';
import {SinergiaTranslateForChildsModule} from '../sinergia-translate-for-childs/sinergia-translate-for-childs.module';
import {SinergiaCommonModule} from '../sinergia-common/sinergia-common.module';
import {CKEditorModule} from '@ckeditor/ckeditor5-angular';

// containers
import {SinergiaClientComponent} from './containers/sinergia-client/sinergia-client.component';
import {SinergiaWorkplaceComponent} from './containers/sinergia-workplace/sinergia-workplace.component';
import {SinergiaLookupCreateNewComponent} from './containers/sinergia-lookup-create-new/sinergia-lookup-create-new.component';

// widgets
import {SinergiaWidgetEntityComponent} from './components/sinergia-widget-entity/sinergia-widget-entity.component';
import {SinergiaWidgetMyProfileComponent} from './components/sinergia-widget-my-profile/sinergia-widget-my-profile.component';
import {SinergiaWidgetTodoListComponent} from './components/sinergia-widget-todo-list/sinergia-widget-todo-list.component';
import {SinergiaWidgetHistoryMyActivitiesComponent} from './components/sinergia-widget-history-my-activities/sinergia-widget-history-my-activities.component';
import {SinergiaWidgetOthersPeopleActivitiesComponent} from './components/sinergia-widget-others-people-activities/sinergia-widget-others-people-activities.component';
import {SinergiaWidgetNewsComponent} from './components/sinergia-widget-news/sinergia-widget-news.component';
import {SinergiaSearchInputComponent} from './containers/sinergia-client/components/sinergia-search-input/sinergia-search-input.component';
import {SinergiaWidgetAdvancedSearchComponent} from './components/sinergia-widget-advanced-search/sinergia-widget-advanced-search.component';
import {SinergiaWidgetAssignCollaboratorComponent} from './components/sinergia-widget-item/components/sinergia-widget-assign-collaborator/sinergia-widget-assign-collaborator.component';
import {SinergiaWidgetAppsListComponent} from './components/sinergia-widget-apps-list/sinergia-widget-apps-list.component';
import {SinergiaWidgetAppLauncherComponent} from './components/sinergia-widget-app-launcher/sinergia-widget-app-launcher.component';
import {SinergiaWidgetEditAppComponent} from './components/sinergia-widget-edit-app/sinergia-widget-edit-app.component';
import {SinergiaWidgetNoteComponent} from './components/sinergia-widget-note/sinergia-widget-note.component';

// components
import {SinergiaAssetPreviewComponent} from './components/sinergia-widget-item/components/sinergia-asset-preview/sinergia-asset-preview.component';
import {SinergiaCreateNewNoteComponent} from './components/sinergia-widget-item/components/sinergia-create-new-note/sinergia-create-new-note.component';
import {SinergiaFiltersComponent} from './components/sinergia-widget-entity/components/sinergia-filters/sinergia-filters.component';
import {SinergiaFolderTreeComponent} from './components/sinergia-widget-entity/components/sinergia-folder-tree/sinergia-folder-tree.component';
import {SinergiaItemDetailsComponent} from './components/sinergia-widget-item/components/sinergia-item-details/sinergia-item-details.component';
import {SinergiaItemAssetsComponent} from './components/sinergia-widget-item/components/sinergia-item-assets/sinergia-item-assets.component';
import {SinergiaItemPreviewComponent} from './components/sinergia-widget-item/components/sinergia-item-preview/sinergia-item-preview.component';
import {SinergiaItemInfoAssetComponent} from './components/sinergia-widget-item/components/sinergia-item-info-asset/sinergia-item-info-asset.component';
import {SinergiaItemHistoryComponent} from './components/sinergia-widget-item/components/sinergia-item-history/sinergia-item-history.component';
import {SinergiaItemRelatedComponent} from './components/sinergia-widget-item/components/sinergia-item-related/sinergia-item-related.component';
import {SinergiaItemTagComponent} from './components/sinergia-widget-item/components/sinergia-item-tag/sinergia-item-tag.component';
import {SinergiaItemWorkflowChartComponent} from './components/sinergia-widget-item/components/sinergia-item-workflow-chart/sinergia-item-workflow-chart.component';
import {SinergiaNotesAttachsComponent} from './components/sinergia-widget-item/components/sinergia-notes-attachs/sinergia-notes-attachs.component';
import {SinergiaWidgetItemComponent} from './components/sinergia-widget-item/sinergia-widget-item.component';
import {SinergiaSearchPageComponent} from './containers/sinergia-search-page/sinergia-search-page.component';
import {SinergiaSearchResultsComponent} from './containers/sinergia-search-results/sinergia-search-results.component';
import {SinergiaFoldersPageComponent} from './containers/sinergia-folders-page/sinergia-folders-page.component';
import {SinergiaFoldersTreeComponent} from './containers/sinergia-folders-page/components/sinergia-folders-tree/sinergia-folders-tree.component';
import {SinergiaFoldersCellComponent} from './components/sinergia-folders-cell/sinergia-folders-cell.component';
import {SinergiaFolderPathService} from './services/sinergia-folder-path.service';
import {SinergiaTableCellComponent} from './components/sinergia-table-cell/sinergia-table-cell.component';
import {SinergiaFolderContentsComponent} from './containers/sinergia-folders-page/components/sinergia-folder-contents/sinergia-folder-contents.component';
import {SinergiaFolderHistoryComponent} from './containers/sinergia-folders-page/components/sinergia-folder-history/sinergia-folder-history.component';
import {SinergiaFolderInsertDialogComponent} from './containers/sinergia-folders-page/components/sinergia-folder-insert-dialog/sinergia-folder-insert-dialog.component';
import {SinergiaFolderRemoveDialogComponent} from './containers/sinergia-folders-page/components/sinergia-folder-remove-dialog/sinergia-folder-remove-dialog.component';
import {SinergiaFolderDeleteDialogComponent} from './containers/sinergia-folders-page/components/sinergia-folder-delete-dialog/sinergia-folder-delete-dialog.component';
import {SinergiaFolderDetailComponent} from './containers/sinergia-folders-page/components/sinergia-folder-detail/sinergia-folder-detail.component';
import {SinergiaFolderScopeDialogComponent} from './containers/sinergia-search-page/components/sinergia-folder-scope-dialog/sinergia-folder-scope-dialog.component';
import {SinergiaNewEntityButtonComponent} from './components/sinergia-new-entity-button/sinergia-new-entity-button.component';
import {SinergiaBreadcrumbComponent} from './components/sinergia-breadcrumb/sinergia-breadcrumb.component';
import {SinergiaLookupAdvancedSearchComponent} from './containers/sinergia-lookup-advanced-search/sinergia-lookup-advanced-search.component';
import {SinergiaItemAllrelatedComponent} from './components/sinergia-widget-item/components/sinergia-item-allrelated/sinergia-item-allrelated.component';
import {SinergiaAppEntitiesComponent} from './components/sinergia-widget-edit-app/components/sinergia-app-entities/sinergia-app-entities.component';
import {SinergiaAvailableEntitiesListComponent} from './components/sinergia-widget-edit-app/components/sinergia-available-entities-list/sinergia-available-entities-list.component';
import {SinergiaWidgetWorkplaceEntityComponent} from './components/sinergia-workplace-entity/sinergia-widget-workplace-entity.component';
import {SinergiaNoteEditorComponent} from './components/sinergia-widget-note/components/sinergia-note-editor/sinergia-note-editor.component';
import {SinergiaAddToItemComponent} from './components/sinergia-widget-note/components/sinergia-add-to-item/sinergia-add-to-item.component';
import {SinergiaRestoreVersionDialogComponent} from './components/sinergia-widget-item/components/sinergia-asset-preview/components/sinergia-restore-version-dialog/sinergia-restore-version-dialog.component';
import {SinergiaWidgetNotePreviewComponent} from './components/sinergia-widget-note/components/sinergia-widget-note-preview/sinergia-widget-note-preview.component';

// services
import {SinergiaChartsRedrawService, SinergiaClientHttpService, SinergiaClientManageViewHeaderService, SinergiaClientPathService, SinergiaClientService} from './services';
import {SinergiaWidgetTodoListPathService} from './components/sinergia-widget-todo-list/services/sinergia-widget-todo-list-path.service';
import {SinergiaWidgetTodoListHttpService} from './components/sinergia-widget-todo-list/services/sinergia-widget-todo-list-http.service';
import {SinergiaWidgetOthersPeopleActivitiesPathService} from './components/sinergia-widget-others-people-activities/services/sinergia-widget-others-people-activities-path.service';
import {SinergiaWidgetOthersPeopleActivitiesHttpService} from './components/sinergia-widget-others-people-activities/services/sinergia-widget-others-people-activities-http.service';
import {SinergiaWidgetItemPathService} from './components/sinergia-widget-item/services/sinergia-widget-item-path.service';
import {SinergiaWidgetItemHttpService} from './components/sinergia-widget-item/services/sinergia-widget-item-http.service';
import {SinergiaAssignPathService} from './components/sinergia-widget-item/components/sinergia-widget-assign-collaborator/services/sinergia-assign-path.service';
import {SinergiaAssignHttpService} from './components/sinergia-widget-item/components/sinergia-widget-assign-collaborator/services/sinergia-assign-http.service';
import {SinergiaNotesAttachsService} from './components/sinergia-widget-item/components/sinergia-notes-attachs/services/sinergia-notes-attachs.service';
import {SinergiaNotesAttachsHttpService} from './components/sinergia-widget-item/components/sinergia-notes-attachs/services/sinergia-notes-attachs-http.service';
import {SinergiaTagsListsManageService} from './components/sinergia-widget-item/components/sinergia-item-tag/services/sinergia-tags-lists-manage.service';
import {SinergiaWidgetHistoryMyActivitiesPathService} from './components/sinergia-widget-history-my-activities/services/sinergia-widget-history-my-activities-path.service';
import {SinergiaWidgetHistoryMyActivitiesHttpService} from './components/sinergia-widget-history-my-activities/services/sinergia-widget-history-my-activities-http.service';
import {SinergiaWidgetEntityPathService} from './components/sinergia-widget-entity/services/sinergia-widget-entity-path.service';
import {SinergiaWidgetEntityHttpService} from './components/sinergia-widget-entity/services/sinergia-widget-entity-http.service';
import {SinergiaWidgetEntityService} from './components/sinergia-widget-entity/services/sinergia-widget-entity.service';
import {WidgetItemService} from './components/sinergia-widget-item/services/widget-item.service';

// Pipes
import {SinergiaColsManagerPipe} from './components/sinergia-widget-entity/services/pipes/sinergia-cols-manager.pipe';
import {SinergiaEntityColsPipe} from './components/sinergia-widget-entity/services/pipes/sinergia-entity-cols.pipe';
import {SinergiaEntityHeaderActionsPipe} from './components/sinergia-widget-entity/services/pipes/sinergia-entity-header-actions.pipe';

// external lib
import {GoogleChartsModule} from 'angular-google-charts';
import {MatChipsModule} from "@angular/material/chips";
@NgModule({
  declarations: [
    SinergiaAssetPreviewComponent,
    SinergiaClientComponent,
    SinergiaCreateNewNoteComponent,
    SinergiaFiltersComponent,
    SinergiaFolderTreeComponent,
    SinergiaItemAllrelatedComponent,
    SinergiaItemAssetsComponent,
    SinergiaItemPreviewComponent,
    SinergiaItemDetailsComponent,
    SinergiaItemInfoAssetComponent,
    SinergiaItemHistoryComponent,
    SinergiaItemRelatedComponent,
    SinergiaItemTagComponent,
    SinergiaItemWorkflowChartComponent,
    SinergiaLookupCreateNewComponent,
    SinergiaNotesAttachsComponent,
    SinergiaSearchInputComponent,
    SinergiaWidgetAdvancedSearchComponent,
    SinergiaWidgetEntityComponent,
    SinergiaWidgetItemComponent,
    SinergiaWidgetMyProfileComponent,
    SinergiaWidgetWorkplaceEntityComponent,
    SinergiaWidgetNewsComponent,
    SinergiaWidgetHistoryMyActivitiesComponent,
    SinergiaWidgetOthersPeopleActivitiesComponent,
    SinergiaWidgetTodoListComponent,
    SinergiaWorkplaceComponent,
    SinergiaColsManagerPipe,
    SinergiaEntityColsPipe,
    SinergiaEntityHeaderActionsPipe,
    SinergiaLookupAdvancedSearchComponent,
    SinergiaSearchPageComponent,
    SinergiaFoldersPageComponent,
    SinergiaFoldersTreeComponent,
    SinergiaFolderDetailComponent,
    SinergiaFolderContentsComponent,
    SinergiaTableCellComponent,
    SinergiaFoldersCellComponent,
    SinergiaFolderHistoryComponent,
    SinergiaFolderInsertDialogComponent,
    SinergiaFolderRemoveDialogComponent,
    SinergiaFolderDeleteDialogComponent,
    SinergiaFolderScopeDialogComponent,
    SinergiaSearchResultsComponent,
    SinergiaBreadcrumbComponent,
    SinergiaNewEntityButtonComponent,
    SinergiaWidgetAssignCollaboratorComponent,
    SinergiaWidgetAppsListComponent,
    SinergiaWidgetAppLauncherComponent,
    SinergiaAppEntitiesComponent,
    SinergiaAvailableEntitiesListComponent,
    SinergiaWidgetEditAppComponent,
    SinergiaWidgetNoteComponent,
    SinergiaNoteEditorComponent,
    SinergiaAddToItemComponent,
    SinergiaWidgetNotePreviewComponent,
    SinergiaRestoreVersionDialogComponent
  ],
  exports: [
    SinergiaEntityColsPipe
  ],
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    GoogleChartsModule,
    SinergiaAngularMaterialModule,
    SinergiaCommonModule,
    SinergiaTranslateForChildsModule,
    CKEditorModule,
    SinergiaClientRoutingModule,
    MatChipsModule
  ],
  providers: [
    SinergiaClientPathService,
    SinergiaClientManageViewHeaderService,
    SinergiaClientHttpService,
    SinergiaClientService,
    SinergiaChartsRedrawService,
    SinergiaWidgetTodoListPathService,
    SinergiaWidgetTodoListHttpService,
    SinergiaWidgetOthersPeopleActivitiesPathService,
    SinergiaWidgetOthersPeopleActivitiesHttpService,
    SinergiaWidgetItemPathService,
    SinergiaWidgetItemHttpService,
    SinergiaAssignPathService,
    SinergiaAssignHttpService,
    SinergiaNotesAttachsHttpService,
    SinergiaNotesAttachsService,
    SinergiaTagsListsManageService,
    SinergiaWidgetHistoryMyActivitiesPathService,
    SinergiaWidgetHistoryMyActivitiesHttpService,
    SinergiaWidgetEntityPathService,
    SinergiaWidgetEntityHttpService,
    SinergiaFolderPathService,
    SinergiaWidgetEntityService,
    WidgetItemService
  ]
})
export class SinergiaClientModule { }
