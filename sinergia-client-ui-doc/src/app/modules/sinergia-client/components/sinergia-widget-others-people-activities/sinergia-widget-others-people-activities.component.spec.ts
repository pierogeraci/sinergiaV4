import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetOthersPeopleActivitiesComponent } from './sinergia-widget-others-people-activities.component';

describe('SinergiaWidgetOthersPeopleActivitiesComponent', () => {
  let component: SinergiaWidgetOthersPeopleActivitiesComponent;
  let fixture: ComponentFixture<SinergiaWidgetOthersPeopleActivitiesComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetOthersPeopleActivitiesComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetOthersPeopleActivitiesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
