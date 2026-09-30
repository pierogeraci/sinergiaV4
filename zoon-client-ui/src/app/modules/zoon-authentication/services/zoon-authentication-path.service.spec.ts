import { TestBed } from '@angular/core/testing';

import { ZoonAuthenticationPathService } from './zoon-authentication-path.service';

describe('ZoonAuthenticationPathService', () => {
  let service: ZoonAuthenticationPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonAuthenticationPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
