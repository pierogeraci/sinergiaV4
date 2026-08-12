import { TestBed } from '@angular/core/testing';

import { ZoonLookupUtilityService } from './zoon-lookup-utility.service';

describe('ZoonLookupUtilityService', () => {
  let service: ZoonLookupUtilityService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonLookupUtilityService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
