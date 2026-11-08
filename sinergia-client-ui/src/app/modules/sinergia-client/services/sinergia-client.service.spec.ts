import { TestBed } from '@angular/core/testing';

import { SinergiaClientService } from './sinergia-client.service';

describe('SinergiaClientService', () => {
  let service: SinergiaClientService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaClientService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
