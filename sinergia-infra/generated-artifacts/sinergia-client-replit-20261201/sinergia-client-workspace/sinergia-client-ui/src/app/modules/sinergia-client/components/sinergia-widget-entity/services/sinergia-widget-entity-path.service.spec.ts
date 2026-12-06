import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetEntityPathService } from './sinergia-widget-entity-path.service';

describe('SinergiaWidgetEntityPathService', () => {
  let service: SinergiaWidgetEntityPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetEntityPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
