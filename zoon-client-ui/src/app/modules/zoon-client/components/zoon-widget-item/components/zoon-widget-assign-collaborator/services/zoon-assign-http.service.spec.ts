import { TestBed } from '@angular/core/testing';

import { ZoonAssignHttpService } from './zoon-assign-http.service';

describe('ZoonAssignHttpService', () => {
  let service: ZoonAssignHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonAssignHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
