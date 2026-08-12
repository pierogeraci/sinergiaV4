import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetChangePasswordComponent } from './zoon-widget-change-password.component';

describe('ZoonWidgetChangePasswordComponent', () => {
  let component: ZoonWidgetChangePasswordComponent;
  let fixture: ComponentFixture<ZoonWidgetChangePasswordComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetChangePasswordComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetChangePasswordComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
