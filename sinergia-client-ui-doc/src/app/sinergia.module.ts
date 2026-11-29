import {BrowserModule, REMOVE_STYLES_ON_COMPONENT_DESTROY} from '@angular/platform-browser';
import {APP_ID, NgModule} from '@angular/core';
import {BrowserAnimationsModule} from '@angular/platform-browser/animations';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';
import {DatePipe, LocationStrategy, PathLocationStrategy} from '@angular/common';
import {HttpClientModule, HttpClient, HTTP_INTERCEPTORS} from '@angular/common/http';

// modules
import {SinergiaAngularMaterialModule} from './modules/sinergia-angular-material/sinergia-angular-material.module';
import {SinergiaRoutingModule} from './sinergia-routing.module';
import {SinergiaCommonModule} from './modules/sinergia-common/sinergia-common.module';

// services
import {HttpLoaderFactory} from './services/sinergia-locale.service';
import {AuthorizationInterceptor} from './services/authorization.interceptor';
import {SinergiaService} from './services/sinergia.service';
import {IsAuthGuard} from './services/guards/is-auth.guard';

// components
import {SinergiaComponent} from './sinergia.component';

// const
import {DEFAULT_LOCALE, LANGUAGES_AVAILABLE} from './config/config';
import {RouteReuseStrategy} from '@angular/router';
import {SinergiaRouteReuseStrategy} from './services/sinergia-route-reuse.strategy';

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
    SinergiaComponent
  ],
  imports: [
    BrowserModule,
    FormsModule,
    ReactiveFormsModule,
    BrowserAnimationsModule,
    SinergiaAngularMaterialModule,
    SinergiaCommonModule,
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
    SinergiaRoutingModule
  ],
  providers: [
    // {provide: APP_BASE_HREF, useValue: '/sinergia/'},
    {provide: LocationStrategy, useClass: PathLocationStrategy},
    {provide: RouteReuseStrategy, useClass: SinergiaRouteReuseStrategy},
    {provide: HTTP_INTERCEPTORS, useClass: AuthorizationInterceptor, multi: true},
    DatePipe,
    SinergiaService,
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
        return 'sinergia-' + host.replace(/[^a-zA-Z0-9_-]/g, '-');

      }
    },
    { provide: REMOVE_STYLES_ON_COMPONENT_DESTROY, useValue: false }
  ],
  bootstrap: [SinergiaComponent]
})
export class SinergiaModule { }
