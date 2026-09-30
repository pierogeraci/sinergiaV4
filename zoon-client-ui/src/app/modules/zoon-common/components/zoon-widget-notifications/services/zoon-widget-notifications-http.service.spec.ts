import { TestBed } from '@angular/core/testing';

import { ZoonWidgetNotificationsHttpService } from './zoon-widget-notifications-http.service';

describe('ZoonWidgetNotificationsHttpService', () => {
  let service: ZoonWidgetNotificationsHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetNotificationsHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
