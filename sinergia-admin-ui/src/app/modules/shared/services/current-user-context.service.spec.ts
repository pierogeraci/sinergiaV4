import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import {
  CurrentUserContextService
} from './current-user-context.service';
import { EnvironmentService } from './environment.service';

describe('CurrentUserContextService', () => {
  let service: CurrentUserContextService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: EnvironmentService, useValue: { basePath: '' } }
      ]
    });
    service = TestBed.inject(CurrentUserContextService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('uses the configured application profile when an authenticated user has multiple profiles', () => {
    service.refresh().subscribe();
    const request = http.expectOne('api/users/current');
    request.flush({
      user: { id: 'user-1', firstName: 'Giulia', lastName: 'Bianchi', email: 'giulia@example.test' },
      activeProfile: null,
      defaultProfile: { id: 'profile-1', name: 'Default', label: 'Profilo predefinito', roleName: 'Operatore', current: false },
      profiles: [
        { id: 'profile-1', name: 'Default', label: 'Profilo predefinito', roleName: 'Operatore', current: true },
        { id: 'profile-2', name: 'Manager', label: 'Responsabile', roleName: 'Manager', current: false }
      ]
    });

    expect(service.snapshot.user?.firstName).toBe('Giulia');
    expect(service.snapshot.activeProfile?.id).toBe('profile-1');
    expect(service.snapshot.activeProfile?.roleName).toBe('Operatore');
    expect(service.snapshot.profiles.length).toBe(2);
  });

  it('keeps an explicit safe fallback when the application identity is unavailable', () => {
    service.refresh().subscribe();
    const request = http.expectOne('api/users/current');
    request.flush('not available', { status: 404, statusText: 'Not Found' });

    expect(service.snapshot.loaded).toBeTrue();
    expect(service.snapshot.unavailable).toBeTrue();
    expect(service.snapshot.user).toBeNull();
    expect(service.snapshot.activeProfile).toBeNull();
  });
});