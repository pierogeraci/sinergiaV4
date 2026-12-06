import { TestBed } from '@angular/core/testing';

import { SinergiaSessionStorageService } from './sinergia-session-storage.service';

describe('SinergiaSessionStorageService', () => {
  let service: SinergiaSessionStorageService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaSessionStorageService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
