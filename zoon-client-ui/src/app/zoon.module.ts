import {BrowserModule, REMOVE_STYLES_ON_COMPONENT_DESTROY} from '@angular/platform-browser';
import {APP_ID, NgModule} from '@angular/core';
import {BrowserAnimationsModule} from '@angular/platform-browser/animations';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';
import {DatePipe, LocationStrategy, PathLocationStrategy} from '@angular/common';
import {HttpClientModule, HttpClient, HTTP_INTERCEPTORS} from '@angular/common/http';

// modules
import {ZoonAngularMaterialModule} from './modules/zoon-angular-material/zoon-angular-material.module';
import {ZoonRoutingModule} from './zoon-routing.module';
import {ZoonCommonModule} from './modules/zoon-common/zoon-common.module';

// services
import {HttpLoaderFactory} from './services/zoon-locale.service';
import {AuthorizationInterceptor} from './services/authorization.interceptor';
import {ZoonService} from './services/zoon.service';
import {IsAuthGuard} from './services/guards/is-auth.guard';

// components
import {ZoonComponent} from './zoon.component';

// const
import {DEFAULT_LOCALE, LANGUAGES_AVAILABLE} from './config/config';

// ext lib
import {TranslateLoader, TranslateModule} from '@ngx-translate/core';

// register locale
import {registerLocaleData} from '@angular/common';
import localeEn from '@angular/common/locales/en';
import localeIt from '@angular/common/locales/it';
registerLocaleData(localeEn, LANGUAGES_AVAILABLE[1]);
registerLocaleData(localeIt, LANGUAGES_AVAILABLE[0]);

@NgModule({
  declarations: [
    ZoonComponent
  ],
  imports: [
    BrowserModule,
    FormsModule,
    ReactiveFormsModule,
    BrowserAnimationsModule,
    ZoonAngularMaterialModule,
    ZoonCommonModule,
    HttpClientModule,
    TranslateModule.forRoot({
      loader: {
        provide: TranslateLoader,
        useFactory: HttpLoaderFactory,
        deps: [HttpClient]
      },
      defaultLanguage: DEFAULT_LOCALE,
      isolate: false
    }),
    ZoonRoutingModule
  ],
  providers: [
    // {provide: APP_BASE_HREF, useValue: '/zoon/'},
    {provide: LocationStrategy, useClass: PathLocationStrategy},
    {provide: HTTP_INTERCEPTORS, useClass: AuthorizationInterceptor, multi: true},
    DatePipe,
    ZoonService,
    IsAuthGuard,
    {
      provide: APP_ID,
      useFactory: () => {

        let url = window.location.href;
        if (url.indexOf('://') > -1) {
          url = url.split('://')[1];
        }
        const host = url.split('/')[0];

        // L'APP_ID finisce nei nomi degli attributi generati da Angular per
        // l'incapsulamento dei componenti (`_ngcontent-<APP_ID>-cNNN`).
        // I caratteri non ammessi in un identificatore CSS - per esempio il `.`
        // e il `:` di "host:porta" - rendono invalido il selettore di attributo
        // e il browser scarta silenziosamente TUTTE le regole del foglio di
        // stile del componente. Va quindi normalizzato.
        return 'zoon-' + host.replace(/[^a-zA-Z0-9_-]/g, '-');

      }
    },
    { provide: REMOVE_STYLES_ON_COMPONENT_DESTROY, useValue: false }
  ],
  bootstrap: [ZoonComponent]
})
export class ZoonModule { }
