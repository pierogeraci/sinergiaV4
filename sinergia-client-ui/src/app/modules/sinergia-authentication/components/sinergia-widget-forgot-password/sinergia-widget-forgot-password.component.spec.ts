import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import {SinergiaWidgetForgotPasswordComponent} from './sinergia-widget-forgot-password.component';

describe('SinergiaWidgetForgotPasswordComponent', () => {
  let component: SinergiaWidgetForgotPasswordComponent;
  let fixture: ComponentFixture<SinergiaWidgetForgotPasswordComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetForgotPasswordComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetForgotPasswordComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
