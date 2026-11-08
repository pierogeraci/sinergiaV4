import { TestBed } from '@angular/core/testing';

import { SinergiaCommonService } from './sinergia-common.service';

describe('SinergiaCommonService', () => {
  let service: SinergiaCommonService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaCommonService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
