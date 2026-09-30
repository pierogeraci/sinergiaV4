import { TestBed } from '@angular/core/testing';

import { ZoonWidgetHistoryMyActivitiesHttpService } from './zoon-widget-history-my-activities-http.service';

describe('ZoonWidgetHistoryMyActivitiesHttpService', () => {
  let service: ZoonWidgetHistoryMyActivitiesHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetHistoryMyActivitiesHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
