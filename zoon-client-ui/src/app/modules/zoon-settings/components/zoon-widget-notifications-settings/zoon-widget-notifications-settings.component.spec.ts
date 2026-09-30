import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetNotificationsSettingsComponent } from './zoon-widget-notifications-settings.component';

describe('ZoonWidgetNotificationsSettingsComponent', () => {
  let component: ZoonWidgetNotificationsSettingsComponent;
  let fixture: ComponentFixture<ZoonWidgetNotificationsSettingsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetNotificationsSettingsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetNotificationsSettingsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
