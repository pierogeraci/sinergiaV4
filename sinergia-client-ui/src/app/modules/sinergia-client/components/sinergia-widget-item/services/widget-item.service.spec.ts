import { TestBed } from '@angular/core/testing';

import { WidgetItemService } from './widget-item.service';

describe('WidgetItemService', () => {
  let service: WidgetItemService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(WidgetItemService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
