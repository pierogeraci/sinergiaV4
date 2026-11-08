import { TestBed } from '@angular/core/testing';

import { SinergiaLookupUtilityService } from './sinergia-lookup-utility.service';

describe('SinergiaLookupUtilityService', () => {
  let service: SinergiaLookupUtilityService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaLookupUtilityService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
