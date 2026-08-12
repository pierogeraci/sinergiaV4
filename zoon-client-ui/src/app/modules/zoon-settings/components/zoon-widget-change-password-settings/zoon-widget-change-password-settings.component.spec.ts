import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetChangePasswordSettingsComponent } from './zoon-widget-change-password-settings.component';

describe('ZoonWidgetChangePasswordSettingsComponent', () => {
  let component: ZoonWidgetChangePasswordSettingsComponent;
  let fixture: ComponentFixture<ZoonWidgetChangePasswordSettingsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonWidgetChangePasswordSettingsComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetChangePasswordSettingsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
