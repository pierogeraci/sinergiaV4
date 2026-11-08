import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetChangePasswordComponent } from './sinergia-widget-change-password.component';

describe('SinergiaWidgetChangePasswordComponent', () => {
  let component: SinergiaWidgetChangePasswordComponent;
  let fixture: ComponentFixture<SinergiaWidgetChangePasswordComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetChangePasswordComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetChangePasswordComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
