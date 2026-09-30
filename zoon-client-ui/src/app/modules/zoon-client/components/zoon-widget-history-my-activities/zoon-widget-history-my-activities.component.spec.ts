import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetHistoryMyActivitiesComponent } from './zoon-widget-history-my-activities.component';

describe('ZoonWidgetHistoryMyActivitiesComponent', () => {
  let component: ZoonWidgetHistoryMyActivitiesComponent;
  let fixture: ComponentFixture<ZoonWidgetHistoryMyActivitiesComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetHistoryMyActivitiesComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetHistoryMyActivitiesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
