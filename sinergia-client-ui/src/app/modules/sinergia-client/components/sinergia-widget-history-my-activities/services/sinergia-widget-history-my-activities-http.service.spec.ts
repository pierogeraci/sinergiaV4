import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetHistoryMyActivitiesHttpService } from './sinergia-widget-history-my-activities-http.service';

describe('SinergiaWidgetHistoryMyActivitiesHttpService', () => {
  let service: SinergiaWidgetHistoryMyActivitiesHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetHistoryMyActivitiesHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
