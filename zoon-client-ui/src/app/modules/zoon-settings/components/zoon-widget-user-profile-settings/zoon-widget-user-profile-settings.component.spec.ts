import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetUserProfileSettingsComponent } from './zoon-widget-user-profile-settings.component';

describe('ZoonWidgetUserProfileSettingsComponent', () => {
  let component: ZoonWidgetUserProfileSettingsComponent;
  let fixture: ComponentFixture<ZoonWidgetUserProfileSettingsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetUserProfileSettingsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetUserProfileSettingsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
