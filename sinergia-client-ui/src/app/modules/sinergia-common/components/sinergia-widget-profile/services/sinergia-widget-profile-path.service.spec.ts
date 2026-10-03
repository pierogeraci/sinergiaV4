import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetProfilePathService } from './sinergia-widget-profile-path.service';

describe('SinergiaWidgetProfilePathService', () => {
  let service: SinergiaWidgetProfilePathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetProfilePathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
