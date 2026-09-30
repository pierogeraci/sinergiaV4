import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import {ZoonWidgetRecaptchaComponent} from './zoon-widget-recaptcha.component';



describe('ZoonWidgetRecaptchaComponent', () => {
  let component: ZoonWidgetRecaptchaComponent;
  let fixture: ComponentFixture<ZoonWidgetRecaptchaComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetRecaptchaComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetRecaptchaComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
