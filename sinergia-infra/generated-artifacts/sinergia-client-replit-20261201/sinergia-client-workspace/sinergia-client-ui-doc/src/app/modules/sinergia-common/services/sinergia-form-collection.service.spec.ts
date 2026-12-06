import { TestBed } from '@angular/core/testing';

import { SinergiaFormCollectionService } from './sinergia-form-collection.service';

describe('SinergiaFormCollectionService', () => {
  let service: SinergiaFormCollectionService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaFormCollectionService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
