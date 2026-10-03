import { TestBed } from '@angular/core/testing';

import { PathLayoutService } from './path-layout.service';

describe('PathLayoutService', () => {
  let service: PathLayoutService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(PathLayoutService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
