import { TestBed } from '@angular/core/testing';

import { ZoonCommonHttpService } from './zoon-common-http.service';

describe('ZoonCommonHttpService', () => {
  let service: ZoonCommonHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonCommonHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
