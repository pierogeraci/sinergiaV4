import { TestBed } from '@angular/core/testing';

import { ZoonClientService } from './zoon-client.service';

describe('ZoonClientService', () => {
  let service: ZoonClientService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonClientService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
