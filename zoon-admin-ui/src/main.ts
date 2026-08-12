import { bootstrapApplication } from '@angular/platform-browser';
import { AppComponent } from './app/app.component';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { importProvidersFrom, InjectionToken } from '@angular/core';
import { provideAnimations } from '@angular/platform-browser/animations';
import { provideRouter } from '@angular/router';
import { MAT_DATE_LOCALE, provideNativeDateAdapter } from '@angular/material/core';

import { TranslateLoader, TranslateModule } from '@ngx-translate/core';
import { TranslateHttpLoader } from '@ngx-translate/http-loader';

import { MonacoEditorModule, NGX_MONACO_EDITOR_CONFIG, NgxMonacoEditorConfig } from 'ngx-monaco-editor-v2';

import { routes } from './app/app.routes';
import { authorizationInterceptor } from './app/modules/shared/services/authorization.interceptor';
import { KeycloakService } from './app/modules/shared/services/keycloak.service';
import { EnvironmentService } from './app/modules/shared/services/environment.service';

import { environment } from './environments/environment';

// Injection token for environment variables
export const ENV = new InjectionToken<any>('env');


// Monaco Editor setup
(window as any).MonacoEnvironment = {
  getWorkerUrl: function (_: string, label: string): string {
    switch (label) {
      case 'json': return 'assets/monaco/vs/language/json/json.worker.js';
      case 'css': case 'scss': case 'less': return 'assets/monaco/vs/language/css/css.worker.js';
      case 'html': case 'handlebars': case 'razor': return 'assets/monaco/vs/language/html/html.worker.js';
      case 'typescript': case 'javascript': return 'assets/monaco/vs/language/typescript/ts.worker.js';
      default: return 'assets/monaco/vs/editor/editor.worker.js';
    }
  }
};
(window as any).require = { paths: { vs: 'assets/monaco/vs' } };

// Monaco Editor configuration
const monacoConfig: NgxMonacoEditorConfig = {
  baseUrl: 'assets/monaco/vs',
  defaultOptions: {
    theme: 'vs-light',
    automaticLayout: true
  }
};

// Translate loader factory
export function httpLoaderFactory(http: HttpClient): TranslateHttpLoader {
  return new TranslateHttpLoader(http, './assets/i18n/', '.json');
}

// Bootstrap function with environment
function bootstrapWithEnv(env: any) {
  // Angular DI will handle KeycloakService and EnvironmentService
  bootstrapApplication(AppComponent, {
    providers: [
      provideHttpClient(withInterceptors([authorizationInterceptor])),
      provideRouter(routes),
      provideNativeDateAdapter(),
      { provide: MAT_DATE_LOCALE, useValue: 'it-IT' },
      KeycloakService,          // will be injected automatically
      EnvironmentService,       // will be injected automatically
      { provide: ENV, useValue: { ...environment, ...env } }, // merge environment.ts with environment.json
      provideAnimations(),
      { provide: NGX_MONACO_EDITOR_CONFIG, useValue: monacoConfig },
      importProvidersFrom(
        TranslateModule.forRoot({
          loader: {
            provide: TranslateLoader,
            useFactory: httpLoaderFactory,
            deps: [HttpClient]
          }
        }),
        MonacoEditorModule
      )
    ]
  }).then(appRef => {
    // Get KeycloakService from the injector
    const injector = appRef.injector;
    const keycloakService = injector.get(KeycloakService);

    // Initialize Keycloak after bootstrap
    keycloakService.init().catch(err => console.error('Keycloak initialization error:', err));
  }).catch(err => console.error('Bootstrap error:', err));
}

// Load environment.json first; fallback to environment.ts
fetch('/assets/environment/environment.json')
  .then(res => res.json())
  .then(env => bootstrapWithEnv(env))
  .catch(() => bootstrapWithEnv(environment));
