import { TestBed } from '@angular/core/testing';

import { ZoonAssetPathService } from './zoon-asset-path.service';

describe('ZoonAssetPathService', () => {
  let service: ZoonAssetPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonAssetPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
