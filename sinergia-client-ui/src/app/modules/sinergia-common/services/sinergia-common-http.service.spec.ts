import { TestBed } from '@angular/core/testing';

import { SinergiaCommonHttpService } from './sinergia-common-http.service';

describe('SinergiaCommonHttpService', () => {
  let service: SinergiaCommonHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaCommonHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
