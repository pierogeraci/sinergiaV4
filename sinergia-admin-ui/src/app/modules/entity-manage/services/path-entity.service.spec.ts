import { TestBed } from '@angular/core/testing';

import { PathEntityService } from './path-entity.service';

describe('PathEntityService', () => {
  let service: PathEntityService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(PathEntityService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
