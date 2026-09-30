import { TestBed } from '@angular/core/testing';

import { ZoonService } from './zoon.service';

describe('ZoonService', () => {
  let service: ZoonService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
