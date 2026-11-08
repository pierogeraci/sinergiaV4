import { TestBed } from '@angular/core/testing';

import { SinergiaLookupHttpService } from './sinergia-lookup-http.service';

describe('SinergiaLookupHttpService', () => {
  let service: SinergiaLookupHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaLookupHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
