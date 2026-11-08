import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import {SinergiaWidgetRecaptchaComponent} from './sinergia-widget-recaptcha.component';



describe('SinergiaWidgetRecaptchaComponent', () => {
  let component: SinergiaWidgetRecaptchaComponent;
  let fixture: ComponentFixture<SinergiaWidgetRecaptchaComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetRecaptchaComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetRecaptchaComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
