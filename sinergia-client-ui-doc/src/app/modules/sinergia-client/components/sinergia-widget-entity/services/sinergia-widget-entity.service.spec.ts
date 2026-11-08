import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetEntityService } from './sinergia-widget-entity.service';

describe('SinergiaWidgetEntityService', () => {
  let service: SinergiaWidgetEntityService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetEntityService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
