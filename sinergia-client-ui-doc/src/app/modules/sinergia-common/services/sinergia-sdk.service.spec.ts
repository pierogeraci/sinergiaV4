import { TestBed } from '@angular/core/testing';

import { SinergiaSdkService } from './sinergia-sdk.service';

describe('SinergiaSdkService', () => {
  let service: SinergiaSdkService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaSdkService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
