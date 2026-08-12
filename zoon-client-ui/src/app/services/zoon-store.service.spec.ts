import { TestBed } from '@angular/core/testing';

import { ZoonStoreService } from './zoon-store.service';

describe('ZoonStoreService', () => {
  let service: ZoonStoreService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonStoreService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
