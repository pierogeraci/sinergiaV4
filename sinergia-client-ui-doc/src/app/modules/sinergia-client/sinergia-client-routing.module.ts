import {NgModule} from '@angular/core';
import {Routes, RouterModule} from '@angular/router';

// containers
import {SinergiaClientComponent} from './containers/sinergia-client/sinergia-client.component';
import {SinergiaWorkplaceComponent} from './containers/sinergia-workplace/sinergia-workplace.component';
import {SinergiaLookupCreateNewComponent} from './containers/sinergia-lookup-create-new/sinergia-lookup-create-new.component';

// components
import {SinergiaWidgetEntityComponent} from './components/sinergia-widget-entity/sinergia-widget-entity.component';
import {SinergiaAssetPreviewComponent} from './components/sinergia-widget-item/components/sinergia-asset-preview/sinergia-asset-preview.component';
import {SinergiaItemAllrelatedComponent} from './components/sinergia-widget-item/components/sinergia-item-allrelated/sinergia-item-allrelated.component';
import {SinergiaSearchPageComponent} from './containers/sinergia-search-page/sinergia-search-page.component';
import {SinergiaSearchResultsComponent} from './containers/sinergia-search-results/sinergia-search-results.component';
import {SinergiaFoldersPageComponent} from './containers/sinergia-folders-page/sinergia-folders-page.component';
import {SinergiaLookupAdvancedSearchComponent} from './containers/sinergia-lookup-advanced-search/sinergia-lookup-advanced-search.component';

// widgets
import {SinergiaWidgetItemComponent} from './components/sinergia-widget-item/sinergia-widget-item.component';

// guards
import {CanLeaveItemGuard} from './services/guards/can-leave-item.guard';

// const
import {
  ASSET_PREVIEW_PATH_ID,
  HOME_PATH_APP_ID,
  HOME_PATH_ID,
  FOLDERS_PATH_ID,
  ITEM_PATH_ID,
  LOOKUP_ADVANCED_SEARCH_PATH_ID,
  LOOKUP_CREATE_NEW_PATH_ID,
  ROOT_PATH,
  SEARCH_PAGE_PATH_ID,
  SEARCH_PATH_ID,
  VIEW_ALL_RELATED_PATH_ID
} from '../../config/config';

// Routes of sinergia-client module
const routes: Routes = [
  {
    path: ROOT_PATH,                          component: SinergiaClientComponent, runGuardsAndResolvers: 'always',
    children: [
      {path: HOME_PATH_ID,                    component: SinergiaWorkplaceComponent, runGuardsAndResolvers: 'always'},
      {path: HOME_PATH_APP_ID,                component: SinergiaWorkplaceComponent, runGuardsAndResolvers: 'always'},
      {path: SEARCH_PAGE_PATH_ID,             component: SinergiaSearchPageComponent, runGuardsAndResolvers: 'always'},
      {path: FOLDERS_PATH_ID,                 component: SinergiaFoldersPageComponent, runGuardsAndResolvers: 'always'},
      {path: SEARCH_PATH_ID,                  component: SinergiaSearchResultsComponent, runGuardsAndResolvers: 'always'},
      {path: ASSET_PREVIEW_PATH_ID,           component: SinergiaAssetPreviewComponent, runGuardsAndResolvers: 'always'},
      {path: LOOKUP_ADVANCED_SEARCH_PATH_ID,  component: SinergiaLookupAdvancedSearchComponent, runGuardsAndResolvers: 'always'},
      {path: LOOKUP_CREATE_NEW_PATH_ID,       component: SinergiaLookupCreateNewComponent, runGuardsAndResolvers: 'always'},
      {path: VIEW_ALL_RELATED_PATH_ID,        component: SinergiaItemAllrelatedComponent, runGuardsAndResolvers: 'always'},
      {path: ITEM_PATH_ID,                    component: SinergiaWidgetItemComponent, runGuardsAndResolvers: 'always', canDeactivate: [CanLeaveItemGuard]}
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
export class SinergiaClientRoutingModule {}
