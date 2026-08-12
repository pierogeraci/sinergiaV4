import { TestBed } from '@angular/core/testing';

import { ZoonClientHttpService } from './zoon-client-http.service';

describe('ZoonClientHttpService', () => {
  let service: ZoonClientHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonClientHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
