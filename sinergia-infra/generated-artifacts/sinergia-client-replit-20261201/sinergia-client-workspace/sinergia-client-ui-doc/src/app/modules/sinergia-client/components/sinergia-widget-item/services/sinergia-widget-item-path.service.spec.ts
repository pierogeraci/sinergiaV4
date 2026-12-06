import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetItemPathService } from './sinergia-widget-item-path.service';

describe('SinergiaWidgetItemPathService', () => {
  let service: SinergiaWidgetItemPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetItemPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
