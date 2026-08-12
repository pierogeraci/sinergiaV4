import {WidgetSnackBarComponent} from '../components/widget-snackbar/widget-snackbar.component';
import {CommonModule} from '@angular/common';
import {TranslateModule} from '@ngx-translate/core';
import {AngularMaterialModule} from '../../angular-material/angular-material.module';

export const SHARED_IMPORTS = [
  WidgetSnackBarComponent
];


export const DEFAULT_IMPORTS = [
  CommonModule,
  TranslateModule,
  AngularMaterialModule
];
