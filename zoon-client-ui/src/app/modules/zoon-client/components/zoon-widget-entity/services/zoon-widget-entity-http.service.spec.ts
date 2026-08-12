import { TestBed } from '@angular/core/testing';

import { ZoonWidgetEntityHttpService } from './zoon-widget-entity-http.service';

describe('ZoonWidgetEntityHttpService', () => {
  let service: ZoonWidgetEntityHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetEntityHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
