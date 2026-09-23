import {NgModule} from '@angular/core';
import {Routes, RouterModule} from '@angular/router';

// containers
import {ZoonClientComponent} from './containers/zoon-client/zoon-client.component';
import {ZoonWorkplaceComponent} from './containers/zoon-workplace/zoon-workplace.component';
import {ZoonLookupCreateNewComponent} from './containers/zoon-lookup-create-new/zoon-lookup-create-new.component';

// components
import {ZoonWidgetEntityComponent} from './components/zoon-widget-entity/zoon-widget-entity.component';
import {ZoonHierarchyBrowserComponent} from './components/zoon-hierarchy-browser/zoon-hierarchy-browser.component';
import {ZoonAssetPreviewComponent} from './components/zoon-widget-item/components/zoon-asset-preview/zoon-asset-preview.component';
import {ZoonItemAllrelatedComponent} from './components/zoon-widget-item/components/zoon-item-allrelated/zoon-item-allrelated.component';
import {ZoonLookupAdvancedSearchComponent} from './containers/zoon-lookup-advanced-search/zoon-lookup-advanced-search.component';

// widgets
import {ZoonWidgetItemComponent} from './components/zoon-widget-item/zoon-widget-item.component';

// guards
import {CanLeaveItemGuard} from './services/guards/can-leave-item.guard';

// const
import {
  ASSET_PREVIEW_PATH_ID,
  HIERARCHY_BROWSER_PATH_ID,
  HOME_PATH_APP_ID,
  HOME_PATH_ID,
  ITEM_PATH_ID,
  LOOKUP_ADVANCED_SEARCH_PATH_ID,
  LOOKUP_CREATE_NEW_PATH_ID,
  ROOT_PATH,
  SEARCH_PATH_ID,
  VIEW_ALL_RELATED_PATH_ID
} from '../../config/config';

// Routes of zoon-client module
const routes: Routes = [
  {
    path: ROOT_PATH,                          component: ZoonClientComponent, runGuardsAndResolvers: 'always',
    children: [
      {path: HOME_PATH_ID,                    component: ZoonWorkplaceComponent, runGuardsAndResolvers: 'always'},
      {path: HOME_PATH_APP_ID,                component: ZoonWorkplaceComponent, runGuardsAndResolvers: 'always'},
      {path: SEARCH_PATH_ID,                  component: ZoonWidgetEntityComponent, runGuardsAndResolvers: 'always'},
      {path: HIERARCHY_BROWSER_PATH_ID,       component: ZoonHierarchyBrowserComponent, runGuardsAndResolvers: 'always'},
      {path: ASSET_PREVIEW_PATH_ID,           component: ZoonAssetPreviewComponent, runGuardsAndResolvers: 'always'},
      {path: LOOKUP_ADVANCED_SEARCH_PATH_ID,  component: ZoonLookupAdvancedSearchComponent, runGuardsAndResolvers: 'always'},
      {path: LOOKUP_CREATE_NEW_PATH_ID,       component: ZoonLookupCreateNewComponent, runGuardsAndResolvers: 'always'},
      {path: VIEW_ALL_RELATED_PATH_ID,        component: ZoonItemAllrelatedComponent, runGuardsAndResolvers: 'always'},
      {path: ITEM_PATH_ID,                    component: ZoonWidgetItemComponent, runGuardsAndResolvers: 'always', canDeactivate: [CanLeaveItemGuard]}
    ]
  }
];

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule],
  providers: [
    CanLeaveItemGuard
  ]
})
export class ZoonClientRoutingModule {}
