import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetOthersPeopleActivitiesComponent } from './zoon-widget-others-people-activities.component';

describe('ZoonWidgetOthersPeopleActivitiesComponent', () => {
  let component: ZoonWidgetOthersPeopleActivitiesComponent;
  let fixture: ComponentFixture<ZoonWidgetOthersPeopleActivitiesComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetOthersPeopleActivitiesComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetOthersPeopleActivitiesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
