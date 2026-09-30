import { TestBed } from '@angular/core/testing';

import { ZoonCommonService } from './zoon-common.service';

describe('ZoonCommonService', () => {
  let service: ZoonCommonService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonCommonService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
