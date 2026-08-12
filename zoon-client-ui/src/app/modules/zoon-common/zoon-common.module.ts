import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';

// modules
import {ZoonAngularMaterialModule} from '../zoon-angular-material/zoon-angular-material.module';
import {ZoonTranslateForChildsModule} from '../zoon-translate-for-childs/zoon-translate-for-childs.module';
import {ZoonWidgetConfirmDialogComponent} from './components/zoon-confirm-dialog/zoon-widget-confirm-dialog.component';

// services
import {ZoonDatePipe} from './services/pipes/zoon-date.pipe';
import {ZoonOverlayService} from './services/zoon-overlay.service';
import {ZoonCommonPathService} from './services/zoon-common-path.service';
import {ZoonCommonHttpService} from './services/zoon-common-http.service';
import {ZoonUtilitiesService} from './services/zoon-utilities.service';
import {ZoonSdkService} from './services/zoon-sdk.service';
import {ZoonFormValidationService} from './services/zoon-form-validation.service';
import {ZoonFormCollectionService} from './services/zoon-form-collection.service';
import {ZoonCommonService} from './services/zoon-common.service';
import {ZoonWindowOnresizeService} from './services/zoon-window-onresize.service';

// component's services
import {ZoonLookupPathService} from './components/zoon-form-wrappers/components/zoon-lookup/services/zoon-lookup-path.service';
import {ZoonLookupHttpService} from './components/zoon-form-wrappers/components/zoon-lookup/services/zoon-lookup-http.service';
import {ZoonAssetPathService} from './components/zoon-asset/services/zoon-asset-path.service';
import {ZoonAssetHttpService} from './components/zoon-asset/services/zoon-asset-http.service';

// directives
import {DragDropDirective} from './components/zoon-asset/zoon-asset-document/drag-drop/drag-drop.direttive';

// components
import {ZoonAvailableTimesListComponent} from './components/zoon-form-wrappers/components/zoon-date-time-picker/components/available-times-list/zoon-available-times-list.component';
import {ZoonAssetDocumentComponent} from './components/zoon-asset/zoon-asset-document/zoon-asset-document.component';
import {ZoonAssetComponent} from './components/zoon-asset/zoon-asset.component';
import {ZoonAutocompleteComponent} from './components/zoon-form-wrappers/components/zoon-autocomplete/zoon-autocomplete.component';
import {ZoonBaseFieldComponent} from './components/zoon-form-wrappers/components/zoon-base-field/zoon-base-field.component';
import {ZoonCheckboxComponent} from './components/zoon-form-wrappers/components/zoon-checkbox/zoon-checkbox.component';
import {ZoonDateTimePickerComponent} from './components/zoon-form-wrappers/components/zoon-date-time-picker/zoon-date-time-picker.component';
import {ZoonEmptyComponent} from './components/zoon-form-wrappers/components/zoon-empty/zoon-empty.component';
import {ZoonFormComponent} from './components/zoon-form/zoon-form.component';
import {ZoonInputComponent} from './components/zoon-form-wrappers/components/zoon-input/zoon-input.component';
import {ZoonListProfilesComponent} from './components/zoon-list-profiles/zoon-list-profiles.component';
import {ZoonLookupComponent} from './components/zoon-form-wrappers/components/zoon-lookup/components/zoon-lookup/zoon-lookup.component';
import {ZoonLookupExtendedComponent} from './components/zoon-form-wrappers/components/zoon-lookup/components/zoon-lookup-extended/zoon-lookup-extended.component';
import {ZoonSwitchComponent} from './components/zoon-form-wrappers/components/zoon-switch/zoon-switch.component';
import {ZoonSelectComponent} from './components/zoon-form-wrappers/components/zoon-select/zoon-select.component';
import {ZoonSnackBarComponent} from './components/zoon-snack-bar/zoon-snack-bar.component';
import {ZoonStructureComponent} from './components/zoon-form-wrappers/components/zoon-structure/zoon-structure.component';
import {ZoonStructureFormComponent} from './components/zoon-form-wrappers/components/zoon-structure/components/zoon-structure-form/zoon-structure-form.component';
import {ZoonTextAreaComponent} from './components/zoon-form-wrappers/components/zoon-text-area/zoon-text-area.component';
import {ZoonWidgetNotificationsComponent} from './components/zoon-widget-notifications/zoon-widget-notifications.component';
import {ZoonWidgetProfileComponent} from './components/zoon-widget-profile/zoon-widget-profile.component';
import {ZoonWidgetChangeProfileComponent} from './components/zoon-widget-change-profile/zoon-widget-change-profile.component';
import {ZoonLookupUtilityService} from './components/zoon-form-wrappers/components/zoon-lookup/services/zoon-lookup-utility.service';
import {ZoonWidgetInfoDialogComponent} from './components/zoon-widget-info-dialog/zoon-widget-info-dialog.component';
import {ZoonInputPasswordComponent} from './components/zoon-form-wrappers/components/zoon-input-password/zoon-input-password.component';
import { ZoonWidgetUploadDialogComponent } from './components/zoon-widget-upload-dialog/zoon-widget-upload-dialog.component';

@NgModule({
  declarations: [
    ZoonDatePipe,
    ZoonWidgetConfirmDialogComponent,
    ZoonWidgetNotificationsComponent,
    ZoonWidgetProfileComponent,
    ZoonListProfilesComponent,
    ZoonWidgetChangeProfileComponent,
    ZoonSnackBarComponent,

    // form wrappers
    ZoonFormComponent,
    DragDropDirective,
    ZoonAvailableTimesListComponent,
    ZoonAssetComponent,
    ZoonAssetDocumentComponent,
    ZoonAutocompleteComponent,
    ZoonBaseFieldComponent,
    ZoonCheckboxComponent,
    ZoonEmptyComponent,
    ZoonDateTimePickerComponent,
    ZoonInputComponent,
    ZoonLookupComponent,
    ZoonLookupExtendedComponent,
    ZoonSelectComponent,
    ZoonStructureComponent,
    ZoonStructureFormComponent,
    ZoonSwitchComponent,
    ZoonTextAreaComponent,
    ZoonWidgetInfoDialogComponent,
    ZoonInputPasswordComponent,
    ZoonWidgetUploadDialogComponent
  ],
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    ZoonAngularMaterialModule,
    ZoonTranslateForChildsModule
  ],
  exports: [
    ZoonSnackBarComponent,
    ZoonDatePipe,

    // form wrappers
    ZoonFormComponent,
    DragDropDirective,
    ZoonAvailableTimesListComponent,
    ZoonAssetComponent,
    ZoonAssetDocumentComponent,
    ZoonAutocompleteComponent,
    ZoonBaseFieldComponent,
    ZoonCheckboxComponent,
    ZoonEmptyComponent,
    ZoonDateTimePickerComponent,
    ZoonInputComponent,
    ZoonLookupComponent,
    ZoonLookupExtendedComponent,
    ZoonSelectComponent,
    ZoonStructureComponent,
    ZoonStructureFormComponent,
    ZoonSwitchComponent,
    ZoonTextAreaComponent
  ],
  providers: [
    ZoonUtilitiesService,
    ZoonSdkService,
    ZoonFormValidationService,
    ZoonFormCollectionService,
    ZoonCommonPathService,
    ZoonCommonHttpService,
    ZoonCommonService,
    ZoonWindowOnresizeService,
    ZoonLookupPathService,
    ZoonLookupHttpService,
    ZoonLookupUtilityService,
    ZoonAssetPathService,
    ZoonAssetHttpService,
    ZoonOverlayService
  ]
})
export class ZoonCommonModule { }
