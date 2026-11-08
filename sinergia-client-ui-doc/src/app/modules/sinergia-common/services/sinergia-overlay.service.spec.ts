import { TestBed } from '@angular/core/testing';

import { SinergiaOverlayService } from './sinergia-overlay.service';

describe('SinergiaOverlayService', () => {
  let service: SinergiaOverlayService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaOverlayService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
