import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetProfileHttpService } from './sinergia-widget-profile-http.service';

describe('SinergiaWidgetProfileHttpService', () => {
  let service: SinergiaWidgetProfileHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetProfileHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
