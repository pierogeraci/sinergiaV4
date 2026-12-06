import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetNotificationsSettingsComponent } from './sinergia-widget-notifications-settings.component';

describe('SinergiaWidgetNotificationsSettingsComponent', () => {
  let component: SinergiaWidgetNotificationsSettingsComponent;
  let fixture: ComponentFixture<SinergiaWidgetNotificationsSettingsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetNotificationsSettingsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetNotificationsSettingsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
