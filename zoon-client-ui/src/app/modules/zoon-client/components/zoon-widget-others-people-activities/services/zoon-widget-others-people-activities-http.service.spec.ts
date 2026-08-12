import { TestBed } from '@angular/core/testing';

import { ZoonWidgetOthersPeopleActivitiesHttpService } from './zoon-widget-others-people-activities-http.service';

describe('ZoonWidgetOthersPeopleActivitiesHttpService', () => {
  let service: ZoonWidgetOthersPeopleActivitiesHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetOthersPeopleActivitiesHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
