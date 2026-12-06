import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetUserProfileSettingsComponent } from './sinergia-widget-user-profile-settings.component';

describe('SinergiaWidgetUserProfileSettingsComponent', () => {
  let component: SinergiaWidgetUserProfileSettingsComponent;
  let fixture: ComponentFixture<SinergiaWidgetUserProfileSettingsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetUserProfileSettingsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetUserProfileSettingsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
