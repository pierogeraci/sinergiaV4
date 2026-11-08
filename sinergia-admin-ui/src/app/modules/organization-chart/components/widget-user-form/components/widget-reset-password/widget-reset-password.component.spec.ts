import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetResetPasswordComponent } from './widget-reset-password.component';

describe('WidgetResetPasswordComponent', () => {
  let component: WidgetResetPasswordComponent;
  let fixture: ComponentFixture<WidgetResetPasswordComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetResetPasswordComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetResetPasswordComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
