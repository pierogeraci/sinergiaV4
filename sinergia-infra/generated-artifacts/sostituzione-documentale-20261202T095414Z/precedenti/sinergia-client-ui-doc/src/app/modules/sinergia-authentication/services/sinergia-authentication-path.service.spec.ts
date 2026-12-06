import { TestBed } from '@angular/core/testing';

import { SinergiaAuthenticationPathService } from './sinergia-authentication-path.service';

describe('SinergiaAuthenticationPathService', () => {
  let service: SinergiaAuthenticationPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaAuthenticationPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
