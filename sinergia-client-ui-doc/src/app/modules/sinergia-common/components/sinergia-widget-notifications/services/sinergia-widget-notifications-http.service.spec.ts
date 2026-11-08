import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetNotificationsHttpService } from './sinergia-widget-notifications-http.service';

describe('SinergiaWidgetNotificationsHttpService', () => {
  let service: SinergiaWidgetNotificationsHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetNotificationsHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
