import {HttpInterceptorFn} from '@angular/common/http';
import {KeycloakService} from './keycloak.service';
import {inject} from '@angular/core';
import {from, switchMap} from 'rxjs';

export const authorizationInterceptor: HttpInterceptorFn = (req, next) => {
  const keycloakService = inject(KeycloakService);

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
