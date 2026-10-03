import { TestBed } from '@angular/core/testing';

import { PathContentService } from './path-content.service';

describe('PathContentService', () => {
  let service: PathContentService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(PathContentService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
