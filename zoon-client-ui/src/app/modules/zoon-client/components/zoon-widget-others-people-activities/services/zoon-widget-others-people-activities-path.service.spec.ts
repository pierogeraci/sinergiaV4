import { TestBed } from '@angular/core/testing';

import { ZoonWidgetOthersPeopleActivitiesPathService } from './zoon-widget-others-people-activities-path.service';

describe('ZoonWidgetOthersPeopleActivitiesPathService', () => {
  let service: ZoonWidgetOthersPeopleActivitiesPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetOthersPeopleActivitiesPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
