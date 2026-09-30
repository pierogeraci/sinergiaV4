import { TestBed } from '@angular/core/testing';

import { ZoonWidgetItemHttpService } from './zoon-widget-item-http.service';

describe('ZoonWidgetItemHttpService', () => {
  let service: ZoonWidgetItemHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetItemHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
