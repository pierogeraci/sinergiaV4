import {TestBed} from '@angular/core/testing';
import {HttpClient, HTTP_INTERCEPTORS} from '@angular/common/http';
import {HttpClientTestingModule, HttpTestingController} from '@angular/common/http/testing';
import {Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';

import {AuthorizationInterceptor} from './authorization.interceptor';

// services
import {SinergiaStoreService} from './sinergia-store.service';
import {SinergiaSessionStorageService} from './sinergia-session-storage.service';
import {SinergiaCheckViewSpinnerFullPageService} from './sinergia-check-view-spinner-full-page.service';
import {SinergiaService} from './sinergia.service';

// consts
import {AUTH_LOGIN_ENDPOINT} from '../config/config';

describe('AuthorizationInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let sessionStorageSpy: jasmine.SpyObj<SinergiaSessionStorageService>;
  let storeSpy: jasmine.SpyObj<SinergiaStoreService>;
  let routerSpy: jasmine.SpyObj<Router>;

  const LOGIN_URL = '/sinergia-client' + AUTH_LOGIN_ENDPOINT + '/';

  beforeEach(() => {
    sessionStorageSpy = jasmine.createSpyObj('SinergiaSessionStorageService', ['deleteSessionStorage']);
    storeSpy = jasmine.createSpyObj('SinergiaStoreService', ['getAuth', 'initStoreKeepKeySession']);
    routerSpy = jasmine.createSpyObj('Router', ['navigate']);

    // sessione già presente nello store: un 401 sul login non deve cancellarla
    storeSpy.getAuth.and.callFake((key: string) => key === 'access_token' ? 'Bearer token' : null);

    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        AuthorizationInterceptor,
        {provide: HTTP_INTERCEPTORS, useClass: AuthorizationInterceptor, multi: true},
        {provide: SinergiaStoreService, useValue: storeSpy},
        {provide: SinergiaSessionStorageService, useValue: sessionStorageSpy},
        {provide: SinergiaService, useValue: {generateDomainUrl: () => 'domain'}},
        {provide: Router, useValue: routerSpy},
        {provide: SinergiaCheckViewSpinnerFullPageService, useValue: {setViewSpinnerFullPage$: () => null}},
        {provide: MatDialog, useValue: {closeAll: () => null}}
      ]
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should be created', () => {
    expect(TestBed.inject(AuthorizationInterceptor)).toBeTruthy();
  });

  it('should not clear the session when the login request fails with 401', () => {
    http.post(LOGIN_URL, {}).subscribe({next: () => null, error: () => null});

    const request = httpMock.expectOne(LOGIN_URL);
    expect(request.request.headers.has('Authorization')).toBeFalse();

    request.flush(null, {status: 401, statusText: 'Unauthorized'});

    expect(sessionStorageSpy.deleteSessionStorage).not.toHaveBeenCalled();
    expect(storeSpy.initStoreKeepKeySession).not.toHaveBeenCalled();
    expect(routerSpy.navigate).not.toHaveBeenCalled();
  });

  it('should clear the session when another request fails with 401', () => {
    http.get('/sinergia-client/items').subscribe({next: () => null, error: () => null});

    const request = httpMock.expectOne('/sinergia-client/items');
    expect(request.request.headers.get('Authorization')).toBe('Bearer token');

    request.flush(null, {status: 401, statusText: 'Unauthorized'});

    expect(sessionStorageSpy.deleteSessionStorage).toHaveBeenCalled();
    expect(routerSpy.navigate).toHaveBeenCalled();
  });
});
