import { TestBed } from '@angular/core/testing';

import { SinergiaService } from './sinergia.service';

describe('SinergiaService', () => {
  let service: SinergiaService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
