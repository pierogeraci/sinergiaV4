import {ComponentFixture, TestBed} from '@angular/core/testing';
import {NO_ERRORS_SCHEMA} from '@angular/core';
import {UntypedFormControl, UntypedFormGroup} from '@angular/forms';
import {Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';
import {of, throwError} from 'rxjs';

import {SinergiaWidgetLoginComponent} from './sinergia-widget-login.component';

// services
import {SinergiaAuthenticationHttpService} from '../../services/sinergia-authentication-http.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaCheckViewSpinnerFullPageService} from '../../../../services/sinergia-check-view-spinner-full-page.service';
import {SinergiaFormValidationService} from '../../../sinergia-common/services/sinergia-form-validation.service';
import {SinergiaService} from '../../../../services/sinergia.service';

// consts
import {AUTH_CHANGE_PASSW_PATH, ROOT_PATH} from '../../../../config/config';

describe('SinergiaWidgetLoginComponent', () => {
  let component: SinergiaWidgetLoginComponent;
  let fixture: ComponentFixture<SinergiaWidgetLoginComponent>;

  let authHttpSpy: jasmine.SpyObj<SinergiaAuthenticationHttpService>;
  let routerSpy: jasmine.SpyObj<Router>;
  let storeSpy: jasmine.SpyObj<SinergiaStoreService>;
  let spinnerSpy: jasmine.SpyObj<SinergiaCheckViewSpinnerFullPageService>;
  let dialogSpy: jasmine.SpyObj<MatDialog>;

  const buildForm = (): UntypedFormGroup => new UntypedFormGroup({
    email: new UntypedFormControl('user'),
    password: new UntypedFormControl('pwd'),
    rememberMe: new UntypedFormControl(false)
  });

  beforeEach(async () => {
    authHttpSpy = jasmine.createSpyObj('SinergiaAuthenticationHttpService', ['getLogin', 'getLogout']);
    routerSpy = jasmine.createSpyObj('Router', ['navigate']);
    storeSpy = jasmine.createSpyObj('SinergiaStoreService',
      ['setAuth', 'setClientConfig', 'getItemState', 'setCurrentStateProperty']);
    spinnerSpy = jasmine.createSpyObj('SinergiaCheckViewSpinnerFullPageService', ['setViewSpinnerFullPage$']);
    dialogSpy = jasmine.createSpyObj('MatDialog', ['open']);

    storeSpy.getItemState.and.returnValue(null);

    await TestBed.configureTestingModule({
      declarations: [SinergiaWidgetLoginComponent],
      schemas: [NO_ERRORS_SCHEMA],
      providers: [
        {provide: Router, useValue: routerSpy},
        {provide: SinergiaStoreService, useValue: storeSpy},
        {provide: SinergiaAuthenticationHttpService, useValue: authHttpSpy},
        {provide: MatDialog, useValue: dialogSpy},
        {provide: SinergiaLocaleService, useValue: {getCurrentLanguage: () => 'it', getCurrentLocale: () => 'it-IT'}},
        {provide: SinergiaUtilitiesService, useValue: {initializeFormGroup: () => buildForm()}},
        {provide: SinergiaCheckViewSpinnerFullPageService, useValue: spinnerSpy},
        {provide: SinergiaFormValidationService, useValue: {checkReqFormFieldValidity: () => null}},
        {provide: SinergiaService, useValue: {getViewResetPassword: () => true}}
      ]
    })
      .overrideComponent(SinergiaWidgetLoginComponent, {set: {template: ''}})
      .compileComponents();

    fixture = TestBed.createComponent(SinergiaWidgetLoginComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should navigate to the home page on a successful login', () => {
    authHttpSpy.getLogin.and.returnValue(of({code: 200, data: 'token', refreshToken: 'refresh'} as any));

    component.doSignin();

    expect(storeSpy.setAuth).toHaveBeenCalledWith('access_token', 'Bearer token');
    expect(routerSpy.navigate).toHaveBeenCalledWith([ROOT_PATH]);
    expect(spinnerSpy.setViewSpinnerFullPage$).toHaveBeenCalledWith(false);
  });

  it('should stay on the login form and stop the spinner on wrong credentials (401)', () => {
    authHttpSpy.getLogin.and.returnValue(throwError(() => ({
      code: 401,
      messageMultilingual: {it: 'Username o password non corretti', en: 'Incorrect username or password'}
    })));

    component.doSignin();

    expect(routerSpy.navigate).not.toHaveBeenCalled();
    expect(storeSpy.setAuth).not.toHaveBeenCalled();
    expect(dialogSpy.open).not.toHaveBeenCalled();
    expect(spinnerSpy.setViewSpinnerFullPage$).toHaveBeenCalledWith(false);
  });

  it('should stop the spinner also when the 401 error has no body', () => {
    authHttpSpy.getLogin.and.returnValue(throwError(() => ({code: 401, messageMultilingual: {it: 'x', en: 'x'}})));

    component.doSignin();

    expect(routerSpy.navigate).not.toHaveBeenCalled();
    expect(spinnerSpy.setViewSpinnerFullPage$).toHaveBeenCalledWith(false);
  });

  it('should go to the change password page on a 403 (expired password)', () => {
    authHttpSpy.getLogin.and.returnValue(throwError(() => ({code: 403})));

    component.doSignin();

    expect(storeSpy.setAuth).toHaveBeenCalledWith('user', {emailAddress: 'user'} as any);
    expect(routerSpy.navigate).toHaveBeenCalledWith([AUTH_CHANGE_PASSW_PATH]);
    expect(spinnerSpy.setViewSpinnerFullPage$).toHaveBeenCalledWith(false);
  });

  it('should open the confirm dialog on a 409 (concurrent session)', () => {
    dialogSpy.open.and.returnValue({afterClosed: () => of(false)} as any);
    authHttpSpy.getLogin.and.returnValue(throwError(() => ({code: 409})));

    component.doSignin();

    expect(dialogSpy.open).toHaveBeenCalled();
    expect(routerSpy.navigate).not.toHaveBeenCalled();
    expect(spinnerSpy.setViewSpinnerFullPage$).toHaveBeenCalledWith(false);
  });
});
