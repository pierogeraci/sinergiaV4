import {TestBed} from '@angular/core/testing';

import {ZoonAssetHttpService} from './zoon-asset-http.service';

describe('ZoonAssetHttpService', () => {
  let service: ZoonAssetHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonAssetHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
