import { TestBed } from '@angular/core/testing';

import { ZoonSdkService } from './zoon-sdk.service';

describe('ZoonSdkService', () => {
  let service: ZoonSdkService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonSdkService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
