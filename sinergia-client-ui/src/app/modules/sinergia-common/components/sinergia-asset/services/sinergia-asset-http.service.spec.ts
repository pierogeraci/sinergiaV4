import {TestBed} from '@angular/core/testing';

import {SinergiaAssetHttpService} from './sinergia-asset-http.service';

describe('SinergiaAssetHttpService', () => {
  let service: SinergiaAssetHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaAssetHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
