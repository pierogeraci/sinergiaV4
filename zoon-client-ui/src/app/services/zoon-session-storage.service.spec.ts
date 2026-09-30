import { TestBed } from '@angular/core/testing';

import { ZoonSessionStorageService } from './zoon-session-storage.service';

describe('ZoonSessionStorageService', () => {
  let service: ZoonSessionStorageService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonSessionStorageService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
