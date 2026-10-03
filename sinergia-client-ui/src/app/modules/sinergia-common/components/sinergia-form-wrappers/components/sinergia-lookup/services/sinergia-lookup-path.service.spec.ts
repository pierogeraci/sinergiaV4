import { TestBed } from '@angular/core/testing';

import { SinergiaLookupPathService } from './sinergia-lookup-path.service';

describe('SinergiaLookupPathService', () => {
  let service: SinergiaLookupPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaLookupPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
