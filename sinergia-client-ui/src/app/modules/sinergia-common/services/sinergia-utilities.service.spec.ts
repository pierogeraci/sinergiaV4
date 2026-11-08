import { TestBed } from '@angular/core/testing';

import { SinergiaUtilitiesService } from './sinergia-utilities.service';

describe('SinergiaViewService', () => {
  let service: SinergiaUtilitiesService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaUtilitiesService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
