import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';

// modules
import {SinergiaAngularMaterialModule} from '../sinergia-angular-material/sinergia-angular-material.module';
import {SinergiaTranslateForChildsModule} from '../sinergia-translate-for-childs/sinergia-translate-for-childs.module';
import {SinergiaWidgetConfirmDialogComponent} from './components/sinergia-confirm-dialog/sinergia-widget-confirm-dialog.component';

// services
import {SinergiaDatePipe} from './services/pipes/sinergia-date.pipe';
import {SinergiaOverlayService} from './services/sinergia-overlay.service';
import {SinergiaCommonPathService} from './services/sinergia-common-path.service';
import {SinergiaCommonHttpService} from './services/sinergia-common-http.service';
import {SinergiaUtilitiesService} from './services/sinergia-utilities.service';
import {SinergiaSdkService} from './services/sinergia-sdk.service';
import {SinergiaFormValidationService} from './services/sinergia-form-validation.service';
import {SinergiaFormCollectionService} from './services/sinergia-form-collection.service';
import {SinergiaCommonService} from './services/sinergia-common.service';
import {SinergiaWindowOnresizeService} from './services/sinergia-window-onresize.service';

// component's services
import {SinergiaLookupPathService} from './components/sinergia-form-wrappers/components/sinergia-lookup/services/sinergia-lookup-path.service';
import {SinergiaLookupHttpService} from './components/sinergia-form-wrappers/components/sinergia-lookup/services/sinergia-lookup-http.service';
import {SinergiaAssetPathService} from './components/sinergia-asset/services/sinergia-asset-path.service';
import {SinergiaAssetHttpService} from './components/sinergia-asset/services/sinergia-asset-http.service';

// directives
import {DragDropDirective} from './components/sinergia-asset/sinergia-asset-document/drag-drop/drag-drop.direttive';

// components
import {SinergiaAvailableTimesListComponent} from './components/sinergia-form-wrappers/components/sinergia-date-time-picker/components/available-times-list/sinergia-available-times-list.component';
import {SinergiaAssetDocumentComponent} from './components/sinergia-asset/sinergia-asset-document/sinergia-asset-document.component';
import {SinergiaAssetComponent} from './components/sinergia-asset/sinergia-asset.component';
import {SinergiaAutocompleteComponent} from './components/sinergia-form-wrappers/components/sinergia-autocomplete/sinergia-autocomplete.component';
import {SinergiaBaseFieldComponent} from './components/sinergia-form-wrappers/components/sinergia-base-field/sinergia-base-field.component';
import {SinergiaCheckboxComponent} from './components/sinergia-form-wrappers/components/sinergia-checkbox/sinergia-checkbox.component';
import {SinergiaDateTimePickerComponent} from './components/sinergia-form-wrappers/components/sinergia-date-time-picker/sinergia-date-time-picker.component';
import {SinergiaEmptyComponent} from './components/sinergia-form-wrappers/components/sinergia-empty/sinergia-empty.component';
import {SinergiaFormComponent} from './components/sinergia-form/sinergia-form.component';
import {SinergiaInputComponent} from './components/sinergia-form-wrappers/components/sinergia-input/sinergia-input.component';
import {SinergiaListProfilesComponent} from './components/sinergia-list-profiles/sinergia-list-profiles.component';
import {SinergiaLookupComponent} from './components/sinergia-form-wrappers/components/sinergia-lookup/components/sinergia-lookup/sinergia-lookup.component';
import {SinergiaLookupExtendedComponent} from './components/sinergia-form-wrappers/components/sinergia-lookup/components/sinergia-lookup-extended/sinergia-lookup-extended.component';
import {SinergiaSwitchComponent} from './components/sinergia-form-wrappers/components/sinergia-switch/sinergia-switch.component';
import {SinergiaSelectComponent} from './components/sinergia-form-wrappers/components/sinergia-select/sinergia-select.component';
import {SinergiaSnackBarComponent} from './components/sinergia-snack-bar/sinergia-snack-bar.component';
import {SinergiaStructureComponent} from './components/sinergia-form-wrappers/components/sinergia-structure/sinergia-structure.component';
import {SinergiaStructureFormComponent} from './components/sinergia-form-wrappers/components/sinergia-structure/components/sinergia-structure-form/sinergia-structure-form.component';
import {SinergiaTextAreaComponent} from './components/sinergia-form-wrappers/components/sinergia-text-area/sinergia-text-area.component';
import {SinergiaWidgetNotificationsComponent} from './components/sinergia-widget-notifications/sinergia-widget-notifications.component';
import {SinergiaWidgetProfileComponent} from './components/sinergia-widget-profile/sinergia-widget-profile.component';
import {SinergiaWidgetChangeProfileComponent} from './components/sinergia-widget-change-profile/sinergia-widget-change-profile.component';
import {SinergiaLookupUtilityService} from './components/sinergia-form-wrappers/components/sinergia-lookup/services/sinergia-lookup-utility.service';
import {SinergiaWidgetInfoDialogComponent} from './components/sinergia-widget-info-dialog/sinergia-widget-info-dialog.component';
import {SinergiaInputPasswordComponent} from './components/sinergia-form-wrappers/components/sinergia-input-password/sinergia-input-password.component';
import { SinergiaWidgetUploadDialogComponent } from './components/sinergia-widget-upload-dialog/sinergia-widget-upload-dialog.component';

@NgModule({
  declarations: [
    SinergiaDatePipe,
    SinergiaWidgetConfirmDialogComponent,
    SinergiaWidgetNotificationsComponent,
    SinergiaWidgetProfileComponent,
    SinergiaListProfilesComponent,
    SinergiaWidgetChangeProfileComponent,
    SinergiaSnackBarComponent,

    // form wrappers
    SinergiaFormComponent,
    DragDropDirective,
    SinergiaAvailableTimesListComponent,
    SinergiaAssetComponent,
    SinergiaAssetDocumentComponent,
    SinergiaAutocompleteComponent,
    SinergiaBaseFieldComponent,
    SinergiaCheckboxComponent,
    SinergiaEmptyComponent,
    SinergiaDateTimePickerComponent,
    SinergiaInputComponent,
    SinergiaLookupComponent,
    SinergiaLookupExtendedComponent,
    SinergiaSelectComponent,
    SinergiaStructureComponent,
    SinergiaStructureFormComponent,
    SinergiaSwitchComponent,
    SinergiaTextAreaComponent,
    SinergiaWidgetInfoDialogComponent,
    SinergiaInputPasswordComponent,
    SinergiaWidgetUploadDialogComponent
  ],
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    SinergiaAngularMaterialModule,
    SinergiaTranslateForChildsModule
  ],
  exports: [
    SinergiaSnackBarComponent,
    SinergiaDatePipe,

    // form wrappers
    SinergiaFormComponent,
    DragDropDirective,
    SinergiaAvailableTimesListComponent,
    SinergiaAssetComponent,
    SinergiaAssetDocumentComponent,
    SinergiaAutocompleteComponent,
    SinergiaBaseFieldComponent,
    SinergiaCheckboxComponent,
    SinergiaEmptyComponent,
    SinergiaDateTimePickerComponent,
    SinergiaInputComponent,
    SinergiaLookupComponent,
    SinergiaLookupExtendedComponent,
    SinergiaSelectComponent,
    SinergiaStructureComponent,
    SinergiaStructureFormComponent,
    SinergiaSwitchComponent,
    SinergiaTextAreaComponent
  ],
  providers: [
    SinergiaUtilitiesService,
    SinergiaSdkService,
    SinergiaFormValidationService,
    SinergiaFormCollectionService,
    SinergiaCommonPathService,
    SinergiaCommonHttpService,
    SinergiaCommonService,
    SinergiaWindowOnresizeService,
    SinergiaLookupPathService,
    SinergiaLookupHttpService,
    SinergiaLookupUtilityService,
    SinergiaAssetPathService,
    SinergiaAssetHttpService,
    SinergiaOverlayService
  ]
})
export class SinergiaCommonModule { }
