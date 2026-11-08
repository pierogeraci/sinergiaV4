import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetHistoryMyActivitiesPathService } from './sinergia-widget-history-my-activities-path.service';

describe('SinergiaWidgetHistoryMyActivitiesPathService', () => {
  let service: SinergiaWidgetHistoryMyActivitiesPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetHistoryMyActivitiesPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
