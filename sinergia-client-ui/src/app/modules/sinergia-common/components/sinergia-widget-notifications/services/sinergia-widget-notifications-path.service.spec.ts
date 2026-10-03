import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetNotificationsPathService } from './sinergia-widget-notifications-path.service';

describe('SinergiaWidgetNotificationsPathService', () => {
  let service: SinergiaWidgetNotificationsPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetNotificationsPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
