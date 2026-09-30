import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetNotificationsComponent } from './zoon-widget-notifications.component';

describe('ZoonWidgetNotificationsComponent', () => {
  let component: ZoonWidgetNotificationsComponent;
  let fixture: ComponentFixture<ZoonWidgetNotificationsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetNotificationsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetNotificationsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
