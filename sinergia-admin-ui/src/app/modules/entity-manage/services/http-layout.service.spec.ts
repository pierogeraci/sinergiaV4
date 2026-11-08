import { TestBed } from '@angular/core/testing';

import { HttpLayoutService } from './http-layout.service';

describe('HttpLayoutService', () => {
  let service: HttpLayoutService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(HttpLayoutService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
