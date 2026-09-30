import { TestBed } from '@angular/core/testing';

import { ZoonUtilitiesService } from './zoon-utilities.service';

describe('ZoonViewService', () => {
  let service: ZoonUtilitiesService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonUtilitiesService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
