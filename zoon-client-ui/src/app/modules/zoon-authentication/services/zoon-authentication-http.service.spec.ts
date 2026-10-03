import {TestBed} from '@angular/core/testing';
import {HttpClientTestingModule, HttpTestingController} from '@angular/common/http/testing';

import {ZoonAuthenticationHttpService} from './zoon-authentication-http.service';
import {ZoonAuthenticationPathService} from './zoon-authentication-path.service';
import {ZoonLocaleService} from '../../../services/zoon-locale.service';
import {ZoonUtilitiesService} from '../../zoon-common/services/zoon-utilities.service';

// models
import {IAuthenticationPayload} from '../../../models';

// utils
import {LOGIN_GENERIC_ERROR_MESSAGE, LOGIN_INVALID_CREDENTIALS_MESSAGE} from '../utils/login-error.util';

const LOGIN_URL = '/sinergia-client/authenticate/login/';

describe('ZoonAuthenticationHttpService', () => {
  let service: ZoonAuthenticationHttpService;
  let httpMock: HttpTestingController;
  let utilitiesSpy: jasmine.SpyObj<ZoonUtilitiesService>;

  const payload: IAuthenticationPayload = {language: 'it', username: 'user', password: 'pwd'} as IAuthenticationPayload;

  beforeEach(() => {
    utilitiesSpy = jasmine.createSpyObj('ZoonUtilitiesService', ['viewSnackBar']);

    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        ZoonAuthenticationHttpService,
        {provide: ZoonAuthenticationPathService, useValue: {getLogin: () => LOGIN_URL}},
        {provide: ZoonLocaleService, useValue: {getCurrentLanguage: () => 'it'}},
        {provide: ZoonUtilitiesService, useValue: utilitiesSpy}
      ]
    });

    service = TestBed.inject(ZoonAuthenticationHttpService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should return the response on a successful login', () => {
    let response: any = null;
    let failure: any = null;

    service.getLogin(payload).subscribe({next: res => response = res, error: err => failure = err});

    httpMock.expectOne(LOGIN_URL).flush({code: 200, data: 'token', refreshToken: 'refresh'});

    expect(response.data).toBe('token');
    expect(failure).toBeNull();
    expect(utilitiesSpy.viewSnackBar).not.toHaveBeenCalled();
  });

  it('should show the backend message on a structured 401', () => {
    let failure: any = null;
    const body = {code: 401, messageMultilingual: {it: 'Credenziali non valide', en: 'Invalid credentials'}};

    service.getLogin(payload).subscribe({next: () => null, error: err => failure = err});

    httpMock.expectOne(LOGIN_URL).flush(body, {status: 401, statusText: 'Unauthorized'});

    expect(utilitiesSpy.viewSnackBar).toHaveBeenCalledWith('error', body.messageMultilingual);
    expect(failure.code).toBe(401);
    expect(failure.messageMultilingual.it).toBe('Credenziali non valide');
  });

  it('should show the fallback message on an empty 401', () => {
    let failure: any = null;

    service.getLogin(payload).subscribe({next: () => null, error: err => failure = err});

    httpMock.expectOne(LOGIN_URL).flush(null, {status: 401, statusText: 'Unauthorized'});

    expect(utilitiesSpy.viewSnackBar).toHaveBeenCalledWith('error', LOGIN_INVALID_CREDENTIALS_MESSAGE);
    expect(failure.code).toBe(401);
  });

  it('should not show technical details when the 401 body is not structured', () => {
    let failure: any = null;

    service.getLogin(payload).subscribe({next: () => null, error: err => failure = err});

    httpMock.expectOne(LOGIN_URL)
      .flush('java.lang.RuntimeException: invalid_grant', {status: 401, statusText: 'Unauthorized'});

    expect(utilitiesSpy.viewSnackBar).toHaveBeenCalledWith('error', LOGIN_INVALID_CREDENTIALS_MESSAGE);
    expect(failure.code).toBe(401);
  });

  it('should not show the snackbar on a 403 (expired password)', () => {
    let failure: any = null;

    service.getLogin(payload).subscribe({next: () => null, error: err => failure = err});

    httpMock.expectOne(LOGIN_URL).flush(null, {status: 403, statusText: 'Forbidden'});

    expect(utilitiesSpy.viewSnackBar).not.toHaveBeenCalled();
    expect(failure.code).toBe(403);
  });

  it('should not show the snackbar on a 409 (concurrent session)', () => {
    let failure: any = null;

    service.getLogin(payload).subscribe({next: () => null, error: err => failure = err});

    httpMock.expectOne(LOGIN_URL).flush({code: 409}, {status: 409, statusText: 'Conflict'});

    expect(utilitiesSpy.viewSnackBar).not.toHaveBeenCalled();
    expect(failure.code).toBe(409);
  });

  it('should show a generic message on a server error', () => {
    let failure: any = null;

    service.getLogin(payload).subscribe({next: () => null, error: err => failure = err});

    httpMock.expectOne(LOGIN_URL).flush(null, {status: 500, statusText: 'Server Error'});

    expect(utilitiesSpy.viewSnackBar).toHaveBeenCalledWith('error', LOGIN_GENERIC_ERROR_MESSAGE);
    expect(failure.code).toBe(500);
  });
});
