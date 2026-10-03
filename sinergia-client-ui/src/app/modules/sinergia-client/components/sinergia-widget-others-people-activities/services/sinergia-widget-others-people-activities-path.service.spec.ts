import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetOthersPeopleActivitiesPathService } from './sinergia-widget-others-people-activities-path.service';

describe('SinergiaWidgetOthersPeopleActivitiesPathService', () => {
  let service: SinergiaWidgetOthersPeopleActivitiesPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetOthersPeopleActivitiesPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
