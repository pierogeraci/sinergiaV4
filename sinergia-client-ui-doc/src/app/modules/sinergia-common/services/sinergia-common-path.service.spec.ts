import { TestBed } from '@angular/core/testing';

import { SinergiaCommonPathService } from './sinergia-common-path.service';

describe('SinergiaViewPathService', () => {
  let service: SinergiaCommonPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaCommonPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
