import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetOthersPeopleActivitiesHttpService } from './sinergia-widget-others-people-activities-http.service';

describe('SinergiaWidgetOthersPeopleActivitiesHttpService', () => {
  let service: SinergiaWidgetOthersPeopleActivitiesHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetOthersPeopleActivitiesHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
