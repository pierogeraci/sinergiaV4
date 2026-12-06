import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetHistoryMyActivitiesComponent } from './sinergia-widget-history-my-activities.component';

describe('SinergiaWidgetHistoryMyActivitiesComponent', () => {
  let component: SinergiaWidgetHistoryMyActivitiesComponent;
  let fixture: ComponentFixture<SinergiaWidgetHistoryMyActivitiesComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetHistoryMyActivitiesComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetHistoryMyActivitiesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
