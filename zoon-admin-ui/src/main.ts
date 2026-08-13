import { bootstrapApplication } from '@angular/platform-browser';
import { AppComponent } from './app/app.component';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { importProvidersFrom, InjectionToken } from '@angular/core';
import { provideAnimations } from '@angular/platform-browser/animations';
import { provideRouter, Router } from '@angular/router';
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
      case 'json':       return 'assets/monaco/vs/language/json/json.worker.js';
      case 'css': case 'scss': case 'less': return 'assets/monaco/vs/language/css/css.worker.js';
      case 'html': case 'handlebars': case 'razor': return 'assets/monaco/vs/language/html/html.worker.js';
      case 'typescript': case 'javascript': return 'assets/monaco/vs/language/typescript/ts.worker.js';
      default: return 'assets/monaco/vs/editor/editor.worker.js';
    }
  }
};
(window as any).require = { paths: { vs: 'assets/monaco/vs' } };

const monacoConfig: NgxMonacoEditorConfig = {
  baseUrl: 'assets/monaco/vs',
  defaultOptions: { theme: 'vs-light', automaticLayout: true }
};

export function httpLoaderFactory(http: HttpClient): TranslateHttpLoader {
  return new TranslateHttpLoader(http, './assets/i18n/', '.json');
}

function bootstrapWithEnv(env: any) {
  bootstrapApplication(AppComponent, {
    providers: [
      provideHttpClient(withInterceptors([authorizationInterceptor])),
      provideRouter(routes),
      provideNativeDateAdapter(),
      { provide: MAT_DATE_LOCALE, useValue: 'it-IT' },
      KeycloakService,
      EnvironmentService,
      { provide: ENV, useValue: { ...environment, ...env } },
      provideAnimations(),
      { provide: NGX_MONACO_EDITOR_CONFIG, useValue: monacoConfig },
      importProvidersFrom(
        TranslateModule.forRoot({
          loader: { provide: TranslateLoader, useFactory: httpLoaderFactory, deps: [HttpClient] }
        }),
        MonacoEditorModule
      )
    ]
  }).then(appRef => {
    const injector       = appRef.injector;
    const keycloakService = injector.get(KeycloakService);
    const router          = injector.get(Router);
    const authMode        = (env.AUTH_MODE || environment.AUTH_MODE || 'keycloak').toLowerCase();

    if (authMode === 'local') {
      // ---- Modalità locale: nessun Keycloak ----
      if (keycloakService.isLoggedIn()) {
        // Token valido in localStorage → imposta flag sessione e lascia navigare
        sessionStorage.setItem('hasLoggedIn', 'true');
      } else {
        // Nessun token → vai al form di login
        router.navigate(['/auth']);
      }
    } else {
      // ---- Modalità Keycloak (default) ----
      keycloakService.init().catch(err =>
        console.error('Keycloak initialization error:', err));
    }
  }).catch(err => console.error('Bootstrap error:', err));
}

fetch('/assets/environment/environment.json')
  .then(res => res.json())
  .then(env => bootstrapWithEnv(env))
  .catch(() => bootstrapWithEnv(environment));
