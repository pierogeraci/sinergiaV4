import { TestBed } from '@angular/core/testing';

import { SinergiaAssetPathService } from './sinergia-asset-path.service';

describe('SinergiaAssetPathService', () => {
  let service: SinergiaAssetPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaAssetPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
