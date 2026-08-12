import { TestBed } from '@angular/core/testing';

import { ZoonAuthenticationHttpService } from './zoon-authentication-http.service';

describe('ZoonAuthenticationHttpService', () => {
  let service: ZoonAuthenticationHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonAuthenticationHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
