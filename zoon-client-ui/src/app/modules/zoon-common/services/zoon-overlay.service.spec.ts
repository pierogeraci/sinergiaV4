import { TestBed } from '@angular/core/testing';

import { ZoonOverlayService } from './zoon-overlay.service';

describe('ZoonOverlayService', () => {
  let service: ZoonOverlayService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonOverlayService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
