import { TestBed } from '@angular/core/testing';

import { ZoonClientPathService } from './zoon-client-path.service';

describe('ZoonClientPathService', () => {
  let service: ZoonClientPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonClientPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
