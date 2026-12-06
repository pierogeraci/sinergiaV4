import { TestBed } from '@angular/core/testing';

import { SinergiaClientPathService } from './sinergia-client-path.service';

describe('SinergiaClientPathService', () => {
  let service: SinergiaClientPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaClientPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
