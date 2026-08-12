import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import {ZoonWidgetForgotPasswordComponent} from './zoon-widget-forgot-password.component';

describe('ZoonWidgetForgotPasswordComponent', () => {
  let component: ZoonWidgetForgotPasswordComponent;
  let fixture: ComponentFixture<ZoonWidgetForgotPasswordComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetForgotPasswordComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetForgotPasswordComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
