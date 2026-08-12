import { TestBed } from '@angular/core/testing';

import { ZoonWidgetEntityPathService } from './zoon-widget-entity-path.service';

describe('ZoonWidgetEntityPathService', () => {
  let service: ZoonWidgetEntityPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetEntityPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
