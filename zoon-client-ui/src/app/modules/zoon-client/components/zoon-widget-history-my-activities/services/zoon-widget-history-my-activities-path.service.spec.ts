import { TestBed } from '@angular/core/testing';

import { ZoonWidgetHistoryMyActivitiesPathService } from './zoon-widget-history-my-activities-path.service';

describe('ZoonWidgetHistoryMyActivitiesPathService', () => {
  let service: ZoonWidgetHistoryMyActivitiesPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetHistoryMyActivitiesPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
