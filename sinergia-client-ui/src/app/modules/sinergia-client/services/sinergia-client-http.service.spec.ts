import { TestBed } from '@angular/core/testing';

import { SinergiaClientHttpService } from './sinergia-client-http.service';

describe('SinergiaClientHttpService', () => {
  let service: SinergiaClientHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaClientHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
