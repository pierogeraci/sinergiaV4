import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetItemHttpService } from './sinergia-widget-item-http.service';

describe('SinergiaWidgetItemHttpService', () => {
  let service: SinergiaWidgetItemHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetItemHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
