import { TestBed } from '@angular/core/testing';

import { ZoonWidgetNotificationsPathService } from './zoon-widget-notifications-path.service';

describe('ZoonWidgetNotificationsPathService', () => {
  let service: ZoonWidgetNotificationsPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetNotificationsPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
