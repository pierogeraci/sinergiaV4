import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetNotificationsComponent } from './sinergia-widget-notifications.component';

describe('SinergiaWidgetNotificationsComponent', () => {
  let component: SinergiaWidgetNotificationsComponent;
  let fixture: ComponentFixture<SinergiaWidgetNotificationsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetNotificationsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetNotificationsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
