import { TestBed } from '@angular/core/testing';

import { ZoonLookupHttpService } from './zoon-lookup-http.service';

describe('ZoonLookupHttpService', () => {
  let service: ZoonLookupHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonLookupHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
