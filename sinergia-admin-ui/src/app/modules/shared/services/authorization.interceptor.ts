import {HttpInterceptorFn} from '@angular/common/http';
import {KeycloakService} from './keycloak.service';
import {inject} from '@angular/core';
import {from, switchMap} from 'rxjs';

export const authorizationInterceptor: HttpInterceptorFn = (req, next) => {
  const keycloakService = inject(KeycloakService);

  // FIX (Piero Geraci): le chiamate pubbliche (es. /public/local-auth/login) e gli
  // asset statici non richiedono il token. In precedenza l'interceptor invocava
  // getValidToken() anche sulla pagina di login, generando in console l'errore
  // "Non autenticato" prima ancora dell'autenticazione. Ora tali richieste
  // passano senza header Authorization.
  if (req.url.includes('/public/') || req.url.includes('/assets/')) {
    return next(req);
  }

  return from(keycloakService.getValidToken()).pipe(
    switchMap(token => {
      const cloned = req.clone({
        setHeaders: {
          Authorization: `Bearer ${token}`
        }
      });
      return next(cloned);
    })
  );
};
