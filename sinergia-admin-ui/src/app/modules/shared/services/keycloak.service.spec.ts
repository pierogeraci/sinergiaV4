import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';

import { KeycloakService } from './keycloak.service';
import { CurrentUserContextService } from './current-user-context.service';
import { EnvironmentService } from './environment.service';
import { ENV } from '../../../../main';

describe('KeycloakService', () => {
  let service: KeycloakService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: ENV, useValue: { AUTH_MODE: 'local' } },
        {
          provide: EnvironmentService,
          useValue: {
            basePathKeycloak: '',
            clientKeycloak: '',
            getTenant: () => 'master'
          }
        },
        {
          provide: CurrentUserContextService,
          useValue: {
            refresh: () => of({}),
            clear: () => {}
          }
        }
      ]
    });
    service = TestBed.inject(KeycloakService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
