import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetChangePasswordSettingsComponent } from './sinergia-widget-change-password-settings.component';

describe('SinergiaWidgetChangePasswordSettingsComponent', () => {
  let component: SinergiaWidgetChangePasswordSettingsComponent;
  let fixture: ComponentFixture<SinergiaWidgetChangePasswordSettingsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetChangePasswordSettingsComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetChangePasswordSettingsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
