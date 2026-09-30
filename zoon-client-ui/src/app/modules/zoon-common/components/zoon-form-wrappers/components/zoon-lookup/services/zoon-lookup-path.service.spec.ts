import { TestBed } from '@angular/core/testing';

import { ZoonLookupPathService } from './zoon-lookup-path.service';

describe('ZoonLookupPathService', () => {
  let service: ZoonLookupPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonLookupPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
