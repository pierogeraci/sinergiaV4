import { TestBed } from '@angular/core/testing';

import { SinergiaAssignHttpService } from './sinergia-assign-http.service';

describe('SinergiaAssignHttpService', () => {
  let service: SinergiaAssignHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaAssignHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
