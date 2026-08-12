import { TestBed } from '@angular/core/testing';

import { ZoonCommonPathService } from './zoon-common-path.service';

describe('ZoonViewPathService', () => {
  let service: ZoonCommonPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonCommonPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
