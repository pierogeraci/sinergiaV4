import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {HttpClient} from '@angular/common/http';

// ext lib
import {TranslateModule, TranslateLoader} from '@ngx-translate/core';

// services
import {HttpLoaderFactory} from '../../services/sinergia-locale.service';

@NgModule({
  declarations: [],
  imports: [
    CommonModule,
    TranslateModule.forChild({
      loader: {
        provide: TranslateLoader,
        useFactory: HttpLoaderFactory,
        deps: [HttpClient]
      },
      isolate: false
    }),
  ],
  exports: [
    TranslateModule
  ],
})
export class SinergiaTranslateForChildsModule { }
