import { TestBed } from '@angular/core/testing';

import { ZoonWidgetItemPathService } from './zoon-widget-item-path.service';

describe('ZoonWidgetItemPathService', () => {
  let service: ZoonWidgetItemPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetItemPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
