import { TestBed } from '@angular/core/testing';

import { PathPropertyService } from './path-property.service';

describe('PathPropertyService', () => {
  let service: PathPropertyService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(PathPropertyService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
