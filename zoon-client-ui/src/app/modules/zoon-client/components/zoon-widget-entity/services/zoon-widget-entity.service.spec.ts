import { TestBed } from '@angular/core/testing';

import { ZoonWidgetEntityService } from './zoon-widget-entity.service';

describe('ZoonWidgetEntityService', () => {
  let service: ZoonWidgetEntityService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetEntityService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
