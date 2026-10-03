import { TestBed } from '@angular/core/testing';

import { HttpEntityService } from './http-entity.service';

describe('HttpEntityService', () => {
  let service: HttpEntityService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(HttpEntityService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
