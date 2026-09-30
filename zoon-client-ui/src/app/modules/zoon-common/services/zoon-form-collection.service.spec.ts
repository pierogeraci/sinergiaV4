import { TestBed } from '@angular/core/testing';

import { ZoonFormCollectionService } from './zoon-form-collection.service';

describe('ZoonFormCollectionService', () => {
  let service: ZoonFormCollectionService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonFormCollectionService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
