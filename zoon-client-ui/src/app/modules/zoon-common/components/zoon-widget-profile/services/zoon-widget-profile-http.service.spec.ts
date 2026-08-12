import { TestBed } from '@angular/core/testing';

import { ZoonWidgetProfileHttpService } from './zoon-widget-profile-http.service';

describe('ZoonWidgetProfileHttpService', () => {
  let service: ZoonWidgetProfileHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetProfileHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
